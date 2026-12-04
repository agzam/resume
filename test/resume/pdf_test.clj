(ns resume.pdf-test
  "Prints the real data and reads the PDFs back the way a parser does."
  (:require [babashka.fs :as fs]
            [babashka.process :as p]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing]]
            [resume.core :as core]
            [resume.pdf :as pdf]
            [resume.view :as view]))

(def data (core/load-data))

(defn- pdf-text
  "Extract the text of PDF-FILE with whitespace runs collapsed."
  [pdf-file]
  (-> (p/shell {:out :string} "pdftotext" (str pdf-file) "-")
      :out
      (str/replace #"\s+" " ")))

(defn- role-parts
  "The strings a parser needs from ROLE, in reading order."
  [{:keys [position company start end]}]
  [(str position ", " company) (view/interval start end)])

(defn- first-missing
  "Return the first of PARTS that TEXT lacks after the part before it."
  [text parts]
  (loop [from 0
         [part & more] parts]
    (when part
      (if-let [at (str/index-of text part from)]
        (recur (+ at (count part)) more)
        part))))

(deftest round-trip-test
  (fs/with-temp-dir [dir {:prefix "resume-test-"}]
    (with-out-str (core/generate data {:out-dir (str dir)}))
    (testing "the resume fits one page"
      (is (= 1 (pdf/page-count (fs/path dir "resume.pdf")))))
    (doseq [variant [:resume :cv]]
      (testing variant
        (let [{:keys [basics work projects education]} (view/view data variant)
              text (pdf-text (fs/path dir (str (name variant) ".pdf")))
              parts (concat [(:name basics) (:headline basics) (:email basics)
                             "Summary" "Skills" (:title work)]
                            (mapcat role-parts (:roles work))
                            [(:title projects) (:title education)])]
          (is (nil? (first-missing text parts)))
          (is (not (re-find #"company address:|role:|keywords:" text)))
          (testing "links survive into the PDF"
            (is (str/includes? (:out (p/shell {:out :string} "pdfinfo" "-url"
                                              (str (fs/path dir (str (name variant) ".pdf")))))
                               "https://www.sans.org/cyber-security-courses/hacker-techniques-incident-handling"))))))
    (testing "Education never sits alone on the CV's last page"
      (let [cv (str (fs/path dir "cv.pdf"))
            n (str (pdf/page-count cv))
            last-page (:out (p/shell {:out :string} "pdftotext" "-f" n "-l" n cv "-"))]
        (is (str/includes? last-page "Education"))
        (is (some #(str/includes? last-page (:name %)) (-> data :projects :content)))))
    (testing "every PDF the web page links to is built"
      (let [hrefs (->> (slurp (str (fs/path dir "index.html")))
                       (re-seq #"href=\"([^\"]+\.pdf)\"")
                       (map second))]
        (is (seq hrefs))
        (is (every? #(fs/exists? (fs/path dir %)) hrefs))))
    (testing "the former simple-format file is the CV"
      (is (= (pdf-text (fs/path dir "cv.pdf"))
             (pdf-text (fs/path dir "simple-format.pdf")))))))

(deftest one-page-guard-test
  (fs/with-temp-dir [dir {:prefix "resume-test-"}]
    (let [doubled (update-in data [:work :content] #(vec (concat % %)))
          error (try
                  (with-out-str (core/generate doubled {:out-dir (str dir)}))
                  nil
                  (catch clojure.lang.ExceptionInfo e e))]
      (is (some? error))
      (is (< 1 (:pages (ex-data error)))))))
