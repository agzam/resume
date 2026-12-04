(ns resume.view
  "Selects what each variant shows: the one-page resume or the full CV.")

(defn interval
  "Format a date range: `Jul 2024 - Present`, or `2011` for a single year."
  [start end]
  (cond
    (= start end) start
    (nil? end) (str start " - Present")
    :else (str start " - " end)))

(defn- cv-role
  "Show every bullet of ROLE and drop its one-line resume form."
  [role]
  (-> role
      (update :highlights #(mapv :text %))
      (dissoc :brief)))

(defn- resume-role
  "Keep the bullets marked :resume?; without any, fall back to :brief.
  A role with neither is not on the resume."
  [{:keys [highlights brief] :as role}]
  (let [picked (->> highlights (filter :resume?) (mapv :text))]
    (cond
      (seq picked) (-> role (assoc :highlights picked) (dissoc :brief))
      brief (assoc role :highlights [])
      :else nil)))

(defn- project-items [projects cv?]
  (if cv?
    (mapv #(assoc % :text (:description %)) (:content projects))
    (->> (:content projects)
         (filter :brief)
         (mapv #(assoc % :text (:brief %))))))

(defn view
  "Return what a template renders for VARIANT, :resume or :cv."
  [{:keys [basics skills work projects education]} variant]
  (let [cv? (= :cv variant)]
    {:variant variant
     :basics basics
     :skills (get skills variant)
     :work {:title (:title work)
            :note (when cv? (:earlier-note work))
            :roles (if cv?
                     (mapv cv-role (:content work))
                     (vec (keep resume-role (:content work))))}
     :projects {:title (:title projects)
                :note (when cv? (:note projects))
                :items (project-items projects cv?)}
     :education education}))
