(ns resume.templates.plain
  "Single-column page for the resume and the CV; both PDFs print from it."
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [resume.html :as html]
            [resume.view :as view]))

(def ^:private css
  (delay (slurp (io/resource "resume/templates/plain.css"))))

(defn- contact
  "Render email, profile links and location as one text line."
  [{:keys [email profiles location]}]
  (let [url-of (fn [network]
                 (->> profiles (filter #(= network (:network %))) first :url))
        link (fn [url]
               [:a {:href url} (str/replace url #"^https://(www\.)?" "")])
        {:keys [city state metro]} location]
    [:p.contact
     [:a {:href (str "mailto:" email)} email]
     " | " (link (url-of "LinkedIn"))
     " | " (link (url-of "GitHub"))
     " | " (str city ", " state (when metro (str " (" metro " area)")))]))

(defn- role
  "Render one job; the CV adds the company line and the stack."
  [cv? {:keys [company position location start end
               about brief highlights keywords]}]
  [:article.role
   [:div.role-head
    [:h3 position ", " company [:span.where ", " location]]
    [:span.dates (view/interval start end)]]
   (when (and cv? about) [:p.about about])
   (when brief [:p.brief brief])
   (when (seq highlights)
     [:ul (for [h highlights] [:li h])])
   (when (and cv? (seq keywords))
     [:p.stack "Stack: " (str/join ", " keywords)])])

(defn- skills [groups]
  [:section
   [:h2 "Skills"]
   [:ul.skills
    (for [{:keys [items] :as group} groups]
      [:li [:strong (:name group) ":"] " " (str/join ", " items)])]])

(defn- experience [cv? {:keys [title roles note]}]
  [:section
   [:h2 title]
   (map #(role cv? %) roles)
   (when note [:p.note note])])

(defn- projects [{:keys [title items]}]
  [:section
   [:h2 title]
   [:ul.projects
    (for [{:keys [link text] :as item} items]
      [:li
       (if link
         [:a {:href link} [:strong (:name item)]]
         [:strong (:name item)])
       " - " text])]])

(defn- education [{:keys [title content training]}]
  [:section
   [:h2 title]
   [:ul.education
    (for [{:keys [study-type area institution]} content]
      [:li (str study-type " of " area ", " institution)])
    (for [{:keys [link note] :as course} training]
      [:li (if link [:a {:href link} (:name course)] (:name course))
       (when note (str " (" note ")"))])]])

(defn render
  "Render VIEW, built by `resume.view/view`, as a self-contained HTML page."
  [{:keys [variant basics work] :as view}]
  (let [cv? (= :cv variant)
        {:keys [headline summary]} basics
        person (:name basics)]
    (html/html5
     [:head
      [:meta {:charset "utf-8"}]
      [:meta {:name "viewport" :content "initial-scale=1, width=device-width"}]
      [:meta {:name "author" :content person}]
      [:meta {:name "description" :content (str person ". " headline)}]
      [:title (str person " - " (if cv? "CV" "Resume"))]
      [:style @css]]
     [:body {:class (name variant)}
      [:header
       [:h1 person]
       [:p.headline headline]
       (contact basics)]
      [:section
       [:h2 "Summary"]
       [:p (str/join " " summary)]]
      (skills (:skills view))
      (experience cv? work)
      (projects (:projects view))
      (education (:education view))])))
