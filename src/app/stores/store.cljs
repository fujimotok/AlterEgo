(ns app.stores.store
  (:require
    [app.logics.items :refer [get-items]]
    [clojure.string :as str]
    [cljs.core.async :refer [<!]]
    [reagent.core :as r])
  (:require-macros
    [cljs.core.async.macros :refer [go]]))


(def items (r/atom []))
(def cache-items (r/atom []))
(def open (r/atom false))
(def search-text (r/atom ""))


(defn- get-hostname
  [url-str]
  (try
    (let [u (js/URL. url-str)]
      (.-hostname u))
    (catch js/Error _
      url-str)))


(defn search-items
  [text]
  (let [query (str/lower-case (or text ""))]
    (->> @cache-items
         (filter (fn [item]
                   (let [title (str/lower-case (or (:title item) ""))
                         url (str/lower-case (or (:url item) ""))
                         hostname (str/lower-case (or (get-hostname (:url item)) ""))]
                     (or (str/includes? title query)
                         (str/includes? url query)
                         (str/includes? hostname query)))))
         (reset! items))))


(defn handle-share-target
  []
  (let [params (js/URLSearchParams. (.-search js/window.location))
        shared-url (.get params "url")
        shared-text (.get params "text")
        shared-title (.get params "title")
        target (or shared-url shared-text shared-title)]
    (when-not (str/blank? target)
      (let [query (get-hostname target)]
        (reset! search-text query)
        (search-items query)
        (when-let [el (.getElementById js/document "search")]
          (set! (.-value el) query)
          (.dispatchEvent el (js/Event. "input" #js {:bubbles true})))))))


(defn init-items
  []
  (go (reset! items (<! (get-items)))
      (reset! cache-items @items)
      (handle-share-target)))
