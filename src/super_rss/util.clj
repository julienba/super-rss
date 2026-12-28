(ns super-rss.util
  (:import (java.net URL)))

(defn get-base-url
  "Scheme, host and non-default port of an url, without a trailing `/`"
  [website-url]
  (let [url (URL. website-url)
        port (.getPort url)]
    (str (.getProtocol url) "://" (.getHost url)
         ; -1 when the url names no port
         (when-not (contains? #{-1 (.getDefaultPort url)} port)
           (str ":" port)))))

(defn url->absolute-url [root-url url]
  (if (re-matches #"^(javascript:|mailto:|tel:).*" url)
    url
    (let [root-url (URL. root-url)
          url (URL. root-url url)]
      (str url))))
