(ns resume.templates.text
  "Plain text resume and CV for automated parsing systems."
  (:require [clojure.string :as str]))

(defn- datestr->mm-yyyy
  "Convert `Oct 2023` to `10/2023`; a bare year passes through."
  [datestr]
  (if (re-matches #"\d{4}" datestr)
    datestr
    (-> (java.time.YearMonth/parse
         datestr
         (java.time.format.DateTimeFormatter/ofPattern "MMM yyyy" java.util.Locale/ENGLISH))
        (.format (java.time.format.DateTimeFormatter/ofPattern "MM/yyyy")))))

(defn- personal-info
  "Render the personal info block as labeled lines."
  [{:keys [headline email location profiles] :as basics}]
  (let [{:keys [city state zipcode]} location
        url-of (fn [network]
                 (->> profiles (filter #(= network (:network %))) first :url))]
    (str/join
     "\n"
     ["plain-text version for automated parsers, for a human-readable, visit:"
      "https://agzam.github.io/resume"
      ""
      (str "Name: " (:name basics))
      (str "Title: " headline)
      (str "Email: " email)
      (str "LinkedIn: " (url-of "LinkedIn"))
      (str "GitHub: " (url-of "GitHub"))
      (str "City: " city)
      (str "State: " state)
      (str "Zipcode: " zipcode)])))

(defn- role-entry
  "Render a single work entry as labeled lines."
  [{:keys [company position location start end keywords brief highlights]}]
  (str/join
   "\n"
   (concat
    [(str "Company: " company)
     (str "Job Title: " position)
     (str "Location: " location)
     (str "From: " (datestr->mm-yyyy start))
     (str "To: " (if end (datestr->mm-yyyy end) "Present"))
     (str "Skills: " (str/join ", " keywords))
     "Description:"]
    (when brief [(str "- " brief)])
    (map #(str "- " %) highlights))))

(defn- section [title lines]
  (str "# " title ":\n" (str/join "\n" lines) "\n"))

(defn render
  "Render VIEW, built by `resume.view/view`, as plain text."
  [{:keys [basics skills work projects education]}]
  (str/join
   "\n"
   [(str (personal-info basics) "\n")
    (section "Summary" [(str/join " " (:summary basics))])
    (section "Skills"
             (for [{:keys [items] :as group} skills]
               (str (:name group) ": " (str/join ", " items))))
    (section "Work history"
             (concat
              (mapcat (fn [role] ["---" (role-entry role)]) (:roles work))
              (when-let [note (:note work)] ["---" note])))
    (section "Projects"
             (for [{:keys [link text] :as item} (:items projects)]
               (str "- " (:name item) ": " text (when link (str " " link)))))
    (section "Education"
             (concat
              (for [{:keys [study-type area institution]} (:content education)]
                (str "- " study-type " of " area ", " institution))
              (for [{:keys [link note] :as course} (:training education)]
                (str "- " (:name course) (when note (str " (" note ")"))
                     (when link (str " " link))))))]))
