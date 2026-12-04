(ns resume.render-test
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing]]
            [resume.core :as core]
            [resume.html :as html]
            [resume.view :as view]))

(def data (core/load-data))

(def outputs (core/outputs data))

(defn- ordered?
  "True when every string of PARTS occurs in TEXT, each after the previous one."
  [text parts]
  (some? (reduce (fn [from part]
                   (if-let [at (and from (str/index-of text part from))]
                     (+ at (count part))
                     (reduced nil)))
                 0
                 parts)))

(deftest data-integrity-test
  (is (string? (-> data :basics :headline)))
  (doseq [{:keys [company position start end highlights]} (-> data :work :content)]
    (testing company
      (is (not (str/blank? company)))
      (is (not (str/blank? position)))
      (is (re-matches #"([A-Z][a-z]{2} )?\d{4}" start))
      (is (or (nil? end) (re-matches #"([A-Z][a-z]{2} )?\d{4}" end)))
      (is (seq highlights))
      (is (every? #(not (str/blank? (:text %))) highlights)))))

(deftest html-escaping-test
  (testing "text is escaped"
    (is (= "<p>a &lt; b</p>" (html/render [:p "a < b"]))))
  (testing "a stylesheet is emitted as written"
    (is (= "<style>a > b { content: \"x\" }</style>"
           (html/render [:style "a > b { content: \"x\" }"]))))
  (testing "a script is emitted as written"
    (is (= "<script>if (a > b && c) f(\"x\");</script>"
           (html/render [:script "if (a > b && c) f(\"x\");"])))))

(deftest no-hidden-text-test
  (doseq [[file content] outputs
          :when (str/ends-with? file ".html")]
    (testing file
      (is (not (str/includes? content "hidden-label"))))))

(deftest projects-heading-test
  (testing "Selected Projects says the list is partial; no note repeats it"
    (doseq [[file content] outputs]
      (testing file
        (is (not (str/includes? content "comprehensive list")))))))

(deftest new-tab-test
  (let [index (get outputs "index.html")]
    (testing "every link on the web page opens in a new tab"
      (is (ordered? index ["<head>" "<base target=\"_blank\">" "</head>"]))
      (is (not (re-find #"<a [^>]*target=" index))))))

(def ^:private sans-url
  "https://www.sans.org/cyber-security-courses/hacker-techniques-incident-handling")

(deftest training-link-test
  (testing "the SEC504 line links to the course"
    (doseq [file ["index.html" "cv.html" "resume.html"]]
      (testing file
        (is (str/includes? (get outputs file)
                           (str "<a href=\"" sans-url "\">SANS SEC504 training")))))
    (doseq [file ["cv.txt" "resume.txt"]]
      (testing file
        (is (str/includes? (get outputs file) sans-url))))))

(deftest pdf-picker-test
  (let [index (get outputs "index.html")]
    (testing "the PDF icon opens a picker of both documents"
      (is (ordered? index ["<details class=\"pdf-picker\">"
                           "<summary>" "img/pdf-icon.svg" "</summary>"
                           "<a href=\"resume.pdf\">Resume</a>"
                           "<a href=\"cv.pdf\">Full CV</a>"
                           "</details>"])))
    (testing "the compiled script that closes the picker follows it, unescaped"
      (is (ordered? index ["</details>" "<script type=\"module\">"
                           "document.addEventListener(\"click\"" "== null"
                           "document.addEventListener(\"keydown\"" "\"Escape\" === "
                           "</script>"])))
    (testing "the compiled script needs no module from outside the page"
      (let [script (second (re-find #"(?s)<script type=\"module\">(.*?)</script>" index))]
        (is (not (re-find #"\b(import|export)\b" script)))))))

(deftest plain-pages-test
  (let [resume (get outputs "resume.html")
        cv (get outputs "cv.html")
        cv-only "Fixed a critical token-auth flaw"]
    (is (str/includes? resume "<title>Ag Ibragimov - Resume</title>"))
    (is (str/includes? cv "<title>Ag Ibragimov - CV</title>"))
    (is (str/includes? resume "Jul 2024 - Present"))
    (testing "a CV-only bullet stays off the resume"
      (is (str/includes? cv cv-only))
      (is (not (str/includes? resume cv-only))))
    (testing "the CV reaches back to 2009, the resume does not"
      (is (str/includes? cv "Self-employed"))
      (is (not (str/includes? resume "Self-employed"))))
    (testing "the former simple page is the CV"
      (is (= cv (get outputs "simple.html"))))
    (testing "the web page shows every CV role"
      (is (ordered? (get outputs "index.html")
                    (map :company (:roles (:work (view/view data :cv)))))))))

(deftest text-test
  (let [resume (get outputs "resume.txt")
        cv (get outputs "cv.txt")]
    (is (ordered? resume ["# Summary:" "# Skills:" "# Work history:"
                          "# Projects:" "# Education:"]))
    (testing "the current job has an end"
      (is (ordered? resume ["Company: Qlik (Stitch)" "From: 07/2024" "To: Present"])))
    (testing "skills carry display names"
      (is (str/includes? resume "GitHub Actions"))
      (is (not (re-find #"github_actions|ms_sql_server|k8s" (str resume cv)))))
    (testing "a role dated by year only"
      (is (ordered? cv ["Company: Bunk1.com" "From: 2011" "To: 2011"])))
    (is (not (str/includes? resume "Company: Bunk1.com")))))
