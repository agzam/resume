(ns resume.pdf-picker)

;; A <details> element stays open until its summary is clicked again.
;; Close it on every other click, a menu choice included, so this tab
;; shows the menu shut once the PDF opens in its own tab; close it on Escape too.
(let [picker (js/document.querySelector ".pdf-picker")]
  (js/document.addEventListener
   "click"
   (fn [e]
     (when (nil? (.closest (.-target e) ".pdf-picker summary"))
       (set! (.-open picker) false))))
  (js/document.addEventListener
   "keydown"
   (fn [e]
     (when (= "Escape" (.-key e))
       (set! (.-open picker) false)))))
