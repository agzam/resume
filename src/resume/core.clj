(ns resume.core
  "Entry point. Loads data, renders every output, writes it under docs/."
  (:require [babashka.fs :as fs]
            [clojure.edn :as edn]
            [resume.pdf :as pdf]
            [resume.templates.full :as full]
            [resume.templates.plain :as plain]
            [resume.templates.text :as text]
            [resume.view :as view]))

(def default-data-file "data/fullstack-dev.edn")

(defn load-data
  "Read an EDN data file."
  ([] (load-data default-data-file))
  ([path]
   (-> path slurp edn/read-string)))

(defn outputs
  "Map each output file name to its rendered content.
  simple.html is the CV under the URL of the former simple format."
  [data]
  (let [cv (view/view data :cv)
        resume (view/view data :resume)
        cv-page (plain/render cv)]
    {"index.html"  (full/render cv)
     "cv.html"     cv-page
     "simple.html" cv-page
     "resume.html" (plain/render resume)
     "cv.txt"      (text/render cv)
     "resume.txt"  (text/render resume)}))

(defn generate
  "Write every output file into :out-dir, docs/ by default.
  Prints the PDFs as well unless :pdf? is false."
  ([] (generate (load-data) {}))
  ([data {:keys [out-dir pdf?] :or {out-dir "docs" pdf? true}}]
   (fs/create-dirs out-dir)
   (doseq [[file content] (sort (outputs data))]
     (spit (str (fs/path out-dir file)) content)
     (println (str "  " (fs/path out-dir file))))
   (when pdf?
     (pdf/build! out-dir))
   (println "done.")))

(defn -main [& _args]
  (println "generating resume...")
  (generate))
