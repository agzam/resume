(ns resume.components
  "Hiccup components of the two-column web page."
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [resume.squint :as squint]))

(defn- links-block
  "Render profile links (email, github, linkedin, etc.)."
  [{:keys [email profiles]}]
  (let [link (fn [{:keys [url icon label]}]
               [:li [:a {:href url}
                     (when icon [:img {:src (str "img/" icon)}])
                     (or label (str/replace url #"https://|mailto:" ""))]])]
    [:ul.links
     (link {:url (str "mailto:" email)
            :icon "email-icon.svg"})
     (map link profiles)]))

(def pdf-picker
  "The PDF icon; a click on it offers the resume and the full CV."
  [:details.pdf-picker
   [:summary [:img {:src "img/pdf-icon.svg" :alt "PDF"}]]
   [:ul
    [:li [:a {:href "resume.pdf" :target "_blank" :rel "noopener"} "Resume"]]
    [:li [:a {:href "cv.pdf" :target "_blank" :rel "noopener"} "Full CV"]]]])

(defn pdf-picker-script
  "Return the picker's ClojureScript, compiled by Squint, as an inline module."
  []
  [:script {:type "module"}
   (squint/compile-string (slurp (io/resource "resume/pdf_picker.cljs")))])

(defn header
  "Render the page header with name, headline, and profile links."
  [{:keys [basics]}]
  [:div.header
   [:div.title
    [:h1.name (:name basics)]
    [:p.role (:headline basics)]]
   (links-block basics)])

(defn summary
  "Render the summary section, one paragraph per sentence."
  [{:keys [basics]}]
  [:div.summary
   [:h2 "Summary"]
   (for [sentence (:summary basics)]
     [:p sentence])])

(defn skills
  "Render the skills section, one list item per group."
  [{:keys [skills]}]
  [:div.skills
   [:h2 "Skills"]
   [:ul.skills
    (for [{:keys [items] :as group} skills]
      [:li
       [:span.label (str (:name group) ":")]
       [:p (str/join ", " items)]])]])

(defn keywords-block
  "Render the stack of a work entry."
  [kws]
  [:div.keywords
   [:p (str/join ", " (sort-by str/lower-case kws))]])

(defn metas
  "Render meta tags for SEO and OpenGraph."
  [{:keys [basics]}]
  (let [{:keys [headline] person :name} basics
        title (str person ". " headline)]
    (list
     [:meta {:charset "utf-8"}]
     [:meta {:name "copyright"
             :content (str person ". All registered trademarks belong to their respective owners")}]
     [:meta {:name "author" :content person}]
     [:meta {:name "description" :content (str title ". CV")}]
     [:meta {:name "keywords"
             :content (str "front-end, back-end, fullstack, developer, engineer, clojure, clojurescript, "
                           "javascript, react, object-oriented, functional, FP, Emacs, Vim, "
                           "d3, css3, cybersecurity.")}]
     [:meta {:name "revisit-after" :content "2 days"}]
     [:meta {:http-equiv "cache-control" :content "no-cache"}]
     [:meta {:name "viewport" :content "initial-scale=1, width=device-width"}]
     (for [[prop content] {:title title
                           :type "website"
                           :url "https://agzam.github.io/resume"
                           :description (first (:summary basics))
                           :image "img/avatar.jpeg"}]
       [:meta {:property (str "og:" (name prop))
               :content content}]))))
