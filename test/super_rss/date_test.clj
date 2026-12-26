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
           (sut/strip-edge-dates "Building systems - 13 Jan 2022 - Jan van der Berg")))
    (is (= "Building systems"
           (sut/strip-edge-dates "Building systems - 13 Jan 2022 - Maria de la Cruz")))
    (is (= "Building systems"
           (sut/strip-edge-dates "Building systems - 13 Jan 2022 - Bernard Labno")))
    (is (= "Title"
           (sut/strip-edge-dates "Title 5 Jan 2024 by Jane Doe")))
    (is (= "Changelog"
           (sut/strip-edge-dates "Changelog - 14 Sep 2023 - Jane Doe")))
    (is (= "Changelog"
           (sut/strip-edge-dates "Changelog 2026-11-12"))))

  (testing "preserves mid-sentence dates, date ranges, versions, leading prose dates, and non-author trailing text"
    (are [title] (= title (sut/strip-edge-dates title))
      "The May 12, 2022 outage postmortem"
      "The May 12, 2022 Outage Postmortem"
      "Our November 2, 2026 product launch"
      "Our November 2, 2026 Product Launch"
      "AWS November 5, 2025 Outage Explained"
      "Amazon AWS November 5, 2025 Outage Explained"
      "Apache Kafka March 12, 2025 Release Notes"
      "Cloudflare Workers 2025-11-05 Incident Report"
      "Never Forgetting September 11, 2001 Twenty Years Later"
      "How to Build Reliable Systems March 12, 2025 Release Notes"
      "Release 2026-03-15 brings streaming support"
      "Release 2026-03-15 Brings Streaming Support"
      "Remembering September 11, 2001 twenty years later"
      "What happened on January 19, 2021"
      "Changes between 2025-01-01 and 2025-02-01"
      "Conference May 1, 2026 - May 3, 2026"
      "Changes 2025-01-01 – 2025-02-01"
      "2025-01-01 to 2025-02-01"
      "2025-01-01 - 2025-02-01"
      "September 11, 2001 was a turning point"
      "Ubuntu LTS 2024-04-25 24.04"
      "PostgreSQL Release 2025-03-15 v17.2"
      "Title 2026-11-12 ..."))

  (testing "handles pathological dotted, punctuation, and whitespace inputs without overflowing or stalling"
    (let [long-dotted (str "Title 14 Sep 2023 " (apply str (repeat 4000 "a.")) "!")
          long-spaces (str "Title" (apply str (repeat 4000 " ")) "14 Sep 2023" (apply str (repeat 4000 " ")) "end")
          long-prefix (str (apply str (repeat 15000 "a")) " end")
          long-punct (str "A" (apply str (repeat 15000 "!")) "A Bar 14 Sep 2023 Jane Doe")]
      (is (= long-dotted (sut/strip-edge-dates long-dotted)))
      (is (= long-spaces (sut/strip-edge-dates long-spaces)))
      (is (= long-prefix (sut/strip-edge-dates (str long-prefix " 14 Sep 2023"))))
      (is (= long-punct (sut/strip-edge-dates long-punct))))))
