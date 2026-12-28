(ns super-rss.util-test
  (:require [clojure.test :refer [are deftest is testing]]
            [super-rss.util :as sut]))

(deftest get-base-url-test
  (is (= "https://website.com" (sut/get-base-url "https://website.com/posts"))
      "Base url is ending without '/'")
  (are [expected url] (= expected (sut/get-base-url url))
    "http://localhost:3000" "http://localhost:3000/posts?page=1"
    "https://website.com:8443" "https://website.com:8443"
    ; The default port is left out, as it is in most links
    "https://website.com" "https://website.com:443/posts"
    "http://website.com" "http://website.com:80/posts"
    "https://website.com" "HTTPS://website.com/posts"
    ; Relative links resolved against the page keep the case of its host
    "https://Website.com" "https://Website.com/posts"))

(deftest url->absolute-url-test
  (is (= "https://website.com/blog/1" (sut/url->absolute-url "https://website.com/" "/blog/1")))
  (is (= "https://website.com/1" (sut/url->absolute-url "https://website.com/" "/1")))
  (is (= "https://website.com/1" (sut/url->absolute-url "https://website.com/" "1")))
  (is (= "https://website.com/1" (sut/url->absolute-url "https://website.com/blog" "/1")))
  (is (= "https://website.com/blog/1" (sut/url->absolute-url "https://website.com/blog/" "1")))
  (is (= "http://a.com/1" (sut/url->absolute-url "https://website.com/" "http://a.com/1")))
  (is (= "http://company.com/news/inn" (sut/url->absolute-url "http://company.com/news" "/news/inn"))))

(deftest url->absolute-url-not-a-page-test
  (testing "a link that is not to a web page, or is malformed, is left as is"
    (doseq [url ["javascript:void(0)" "mailto:me@website.com?subject=Hi" "tel:+33123456789"
                 "whatsapp://send?text=Hello" "sms:?body=Hello" "data:text/plain,hello" "http://[website.com"]]
      (is (= url (sut/url->absolute-url "https://website.com/" url))))))
