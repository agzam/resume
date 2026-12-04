(ns resume.templates.full
  "Two-column web page with thread decorations; it shows the full CV."
  (:require [resume.components :as c]
            [resume.html :as html]
            [resume.view :as view]))

(defn- experience
  "Render work experience with thread decorations and the stack of each job."
  [{:keys [work]}]
  (let [{:keys [title roles note]} work]
    [:div.experience
     [:h2 title]
     [:ul.experience
      (for [{:keys [company website position start end
                    about highlights keywords]} roles]
        [:li.company
         [:div
          [:div.summary
           (if website
             [:a.name {:href website} company]
             [:div.name company])
           [:div.thread-decor-h]
           [:div.role position]
           [:div.interval (view/interval start end)]
           (c/keywords-block keywords)]
          [:div.details
           [:div.thread-decor-v]
           [:div.text
            (when about [:p about])
            [:ul (for [h highlights] [:li h])]]]]])
      (when note
        [:li.prior-exp-not-provided
         [:p note]])]]))

(defn- projects
  "Render the projects section."
  [{:keys [projects]}]
  (let [{:keys [title items]} projects]
    [:div.projects
     [:h2 title]
     [:ul.projects
      (for [{:keys [link text] :as item} items]
        [:li.project
         [:div
          [:div.summary
           (if link
             [:a.name {:href link} (:name item)]
             [:div.name (:name item)])
           [:div.thread-decor-h]]
          [:div.description
           [:div.thread-decor-v]
           [:div.text text]]]])]]))

(defn- education
  "Render the education section: degrees first, then training."
  [{:keys [education]}]
  (let [{:keys [title content training]} education]
    [:div.education
     [:h2 title]
     [:ul
      (for [{:keys [institution website area study-type]} content]
        [:li
         [:p (str study-type " of " area)]
         [:p.institution [:a {:href website} institution]]])
      (for [{:keys [link note] :as course} training]
        [:li
         [:p (if link [:a {:href link} (:name course)] (:name course))]
         (when note [:p.institution note])])]]))

(defn- updated
  "Render the 'last updated' footer date."
  []
  (let [now (java.time.YearMonth/now)
        fmt (java.time.format.DateTimeFormatter/ofPattern "MMM yyyy")]
    [:div.updated-date
     (str "updated:" (.format now fmt))]))

(defn- content [view]
  [:div.content-container
   c/pdf-picker
   (for [f [c/header c/summary c/skills
            experience projects education]]
     (f view))
   (updated)])

(defn render
  "Render VIEW, built by `resume.view/view`, as the two-column web page."
  [{:keys [basics] :as view}]
  (html/html5
   [:head
    (c/metas view)
    [:base {:target "_blank"}]
    (html/include-css "styles.css")
    (html/include-css "https://fonts.googleapis.com/css?family=Maven%20Pro")
    [:title (str (:name basics) ". " (:headline basics))]]
   [:body
    (content view)
    (c/pdf-picker-script)]))
