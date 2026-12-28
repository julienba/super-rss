(ns super-rss.util
  (:import (java.net MalformedURLException URL)))

(defn get-base-url
  "Scheme, host and non-default port of an url, without a trailing `/`"
  [website-url]
  (let [url (URL. website-url)
        port (.getPort url)]
    (str (.getProtocol url) "://" (.getHost url)
         ; -1 when the url names no port
         (when-not (contains? #{-1 (.getDefaultPort url)} port)
           (str ":" port)))))

(defn url->absolute-url
  "Resolve a link of the page `root-url`. One that is not an url Java knows, such as
   `whatsapp://send` or `javascript:void(0)`, is returned as is."
  [root-url url]
  (let [root-url (URL. root-url)]
    (try
      (str (URL. root-url url))
      (catch MalformedURLException _ url))))
