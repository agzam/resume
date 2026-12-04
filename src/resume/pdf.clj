(ns resume.pdf
  "Prints the single-column pages to PDF with a headless Chromium-family browser."
  (:require [babashka.fs :as fs]
            [babashka.process :as p]))

(def ^:private browsers
  ["/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
   "/Applications/Brave Browser.app/Contents/MacOS/Brave Browser"
   "/Applications/Chromium.app/Contents/MacOS/Chromium"
   "google-chrome"
   "chromium"
   "chromium-browser"
   "brave-browser"])

(defn- browser
  "Return the first installed browser, as an app path or a name on PATH."
  []
  (or (some #(if (fs/absolute? %)
               (when (fs/executable? %) %)
               (some-> (fs/which %) str))
            browsers)
      (throw (ex-info "No Chromium-family browser found to print the PDFs."
                      {:tried browsers}))))

(defn print!
  "Print the page at HTML-FILE to PDF-FILE.
  The throwaway profile keeps the run apart from a browser the user has open."
  [html-file pdf-file]
  (fs/with-temp-dir [profile {:prefix "resume-browser-"}]
    (p/shell {:out :string :err :string}
             (browser)
             "--headless=new"
             "--disable-gpu"
             "--no-pdf-header-footer"
             (str "--user-data-dir=" profile)
             (str "--print-to-pdf=" (fs/absolutize pdf-file))
             (str (.toUri (fs/absolutize html-file))))))

(defn page-count
  "Return the number of pages of PDF-FILE, as pdfinfo reports it."
  [pdf-file]
  (->> (p/shell {:out :string} "pdfinfo" (str pdf-file))
       :out
       (re-find #"Pages:\s+(\d+)")
       second
       parse-long))

(defn build!
  "Print resume.pdf and cv.pdf in DIR from the pages there.
  simple-format.pdf is the CV under the file name of the former simple format.
  Throws when the resume does not fit one page."
  [dir]
  (doseq [doc ["resume" "cv"]]
    (print! (fs/path dir (str doc ".html")) (fs/path dir (str doc ".pdf")))
    (println (str "  " (fs/path dir (str doc ".pdf")))))
  (fs/copy (fs/path dir "cv.pdf") (fs/path dir "simple-format.pdf")
           {:replace-existing true})
  (let [pages (page-count (fs/path dir "resume.pdf"))]
    (when (< 1 pages)
      (throw (ex-info (str "resume.pdf has " pages " pages and must fit one: "
                           "trim the :resume? bullets or the resume skills.")
                      {:pages pages})))))
