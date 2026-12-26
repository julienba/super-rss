(ns super-rss.date-test
  (:require [clojure.test :refer [deftest testing are is]]
            [super-rss.date :as sut]))

(deftest parse-test
  (testing "Most common data format are parsed"
    (are [x y] (= x (sut/local-date->date (sut/str->date y)))
         #inst "2021-01-19T00:00:00.000-00:00" "January 19, 2021"
         #inst "2020-10-14T00:00:00.000-00:00" "2020/10/14"
         #inst "2017-08-14T00:00:00.000-00:00" "14 August, 2017"
         #inst "2021-02-04T00:00:00.000-00:00" "4 February, 2021"
         #inst "2021-01-21T00:00:00.000-00:00" "Jan 21 2021"
         #inst "2019-09-10T00:00:00.000-00:00" "Sep 10 2019"
         #inst "2020-10-05T00:00:00.000-00:00" "October 5, 2020"
         #inst "2017-11-27T00:00:00.000-00:00" "Nov 27, 2017")))

(deftest strip-edge-dates-test
  (testing "strips whole dates and trailing date+author attributions"
    (is (= "" (sut/strip-edge-dates "November 12, 2026")))
    (is (= "The value of principles"
           (sut/strip-edge-dates "The value of principles 16 Dec 2021 João Paulo Soares")))
    (is (= "Selected as Presenting Company"
           (sut/strip-edge-dates "Selected as Presenting Company 14 Sep 2023 company.com")))
    (is (= "Building systems"
           (sut/strip-edge-dates "Building systems - 13 Jan 2022 - Michael van Lier")))
    (is (= "Building systems"
           (sut/strip-edge-dates "Building systems - 13 Jan 2022 - Bernard Labno"))))

  (testing "preserves mid-sentence dates and non-author trailing text"
    (are [title] (= title (sut/strip-edge-dates title))
      "The May 12, 2022 outage postmortem"
      "The May 12, 2022 Outage Postmortem"
      "Our November 2, 2026 product launch"
      "Our November 2, 2026 Product Launch"
      "Release 2026-03-15 brings streaming support"
      "Remembering September 11, 2001 twenty years later"
      "What happened on January 19, 2021"
      "Title 2026-11-12 ...")))
