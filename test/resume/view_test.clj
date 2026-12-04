(ns resume.view-test
  (:require [clojure.test :refer [deftest is testing]]
            [resume.view :as view]))

(def data
  {:basics {:name "Jo Doe" :headline "Engineer"}
   :skills {:resume [{:name "Languages" :items ["Clojure"]}]
            :cv [{:name "Languages" :items ["Clojure" "Lua"]}
                 {:name "Testing" :items ["test.check"]}]}
   :work {:title "Experience"
          :earlier-note "Jobs before 2009 are not listed."
          :content [{:company "Acme" :position "Senior Developer" :start "Jul 2024"
                     :highlights [{:text "on both" :resume? true}
                                  {:text "cv only"}]}
                    {:company "Old Co" :position "Developer" :start "Jan 2012" :end "May 2014"
                     :brief "one line"
                     :highlights [{:text "old detail"}]}
                    {:company "Older Co" :position "Developer" :start "2011" :end "2011"
                     :highlights [{:text "oldest detail"}]}]}
   :projects {:title "Projects"
              :note "more on GitHub"
              :content [{:name "Tool" :description "long text" :brief "short text"}
                        {:name "Toy" :description "cv text"}]}
   :education {:title "Education"}})

(deftest interval-test
  (is (= "Jul 2024 - Present" (view/interval "Jul 2024" nil)))
  (is (= "Oct 2023 - Jan 2024" (view/interval "Oct 2023" "Jan 2024")))
  (is (= "2011" (view/interval "2011" "2011"))))

(deftest resume-view-test
  (let [{:keys [skills work projects]} (view/view data :resume)
        [recent old :as roles] (:roles work)]
    (testing "a role without resume bullets or a brief line is left out"
      (is (= ["Acme" "Old Co"] (map :company roles))))
    (testing "only the bullets marked for the resume remain"
      (is (= ["on both"] (:highlights recent)))
      (is (nil? (:brief recent))))
    (testing "an older role is its one-line form"
      (is (= "one line" (:brief old)))
      (is (empty? (:highlights old))))
    (is (= ["Clojure"] (-> skills first :items)))
    (is (= [["Tool" "short text"]] (map (juxt :name :text) (:items projects))))
    (is (nil? (:note work)))
    (is (nil? (:note projects)))))

(deftest cv-view-test
  (let [{:keys [skills work projects]} (view/view data :cv)
        roles (:roles work)]
    (is (= ["Acme" "Old Co" "Older Co"] (map :company roles)))
    (is (= [["on both" "cv only"] ["old detail"] ["oldest detail"]]
           (map :highlights roles)))
    (is (every? #(nil? (:brief %)) roles))
    (is (= ["Languages" "Testing"] (map :name skills)))
    (is (= [["Tool" "long text"] ["Toy" "cv text"]]
           (map (juxt :name :text) (:items projects))))
    (is (= "Jobs before 2009 are not listed." (:note work)))
    (is (= "more on GitHub" (:note projects)))))
