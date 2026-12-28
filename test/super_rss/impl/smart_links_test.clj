(ns super-rss.impl.smart-links-test
  (:require [clojure.java.io :as io]
            [clojure.string :as string]
            [clojure.test :refer [is deftest testing]]
            [super-rss.impl.common-test :as common-test]
            [super-rss.impl.smart-links :as sut]
            [super-rss.impl.flat-smart-links :as flat-sut]
            [super-rss.html :as rss.html]))

(defn- load-html [file-path]
  (slurp (io/resource file-path)))

(defn- html->content-tree [body url]
  (#'rss.html/body->content-tree body url))

(def sample1 (load-html "smart_links/sample1.html"))
(def sample2 (load-html "smart_links/sample2.html"))
(def sample3 (load-html "smart_links/sample3.html"))
(def sample4 (load-html "smart_links/sample4.html"))
(def sample5 (load-html "smart_links/sample5.html"))

(deftest find-all-links-test
  (is (= ["http://company.com/framework/"
          "http://company.com/company-selected-as-a-venture-atlanta-2023-presenting-company/"
          "http://company.com/company-expands-into-tiruchirappalli-india/"
          "http://company.com/writing-a-simple-mcumgr-client-with-rust/"
          "http://company.com/finding-our-rhythm-a-creative-approach-to-documentation-woes/"
          "http://company.com/company-io-recognized-as-one-of-atlantas-fastest-growing-companies-at-the-2022-atlanta-pacesetter-awards/"
          "http://company.com/a-simple-tool-for-load-testing-stateful-systems-using-clojure/"
          "http://company.com/the-value-of-principles/"
          "http://company.com/how-we-use-react-context-to-customize-our-apps-for-our-clients/"
          "http://company.com/develop-a-digital-key-app-using-company-sdk/"
          "http://company.com/developing-mobile-digital-key-applications-with-clojurescript/"
          "http://company.com/return-of-the-fob/"
          "http://company.com/reversing-sherlock/"
          "http://company.com/betting-the-company-on-clojurescript/"
          "http://company.com/is-1-password-still-1-password-too-many/"]
         (#'sut/find-all-links "http://company.com/" (html->content-tree sample1 "http://company.com/")))
      "Links are found")
  (is (= ["http://company.com/2024-03-15-america-running-out-Elec-big-tech-demand-power.html"
          "http://company.com/2024-03-01-biden-green-tax-credit-plan-gift-china.html"
          "http://company.com/2024-02-19-environmentally-unfriendly-ev-roads-strain-infrastructure.html"
          "http://company.com/2024-02-16-net-zero-pulling-plug-americas-electrical-life-support.html"
          "http://company.com/2024-02-01-states-likely-to-suffer-power-grid-collapse.html"
          "http://company.com/2024-01-26-utility-bills-record-highs-heating-home-luxury.html"
          "http://company.com/2024-01-24-solar-storm-kill-population-year-quaid-warns.html"
          "http://company.com/2024-01-23-sixt-drops-tesla-evs-poor-resale-value.html"
          "http://company.com/2024-01-18-texas-electric-grid-collapse-intense-winter-weather.html"
          "http://company.com/2024-01-12-appeals-court-cancels-bidens-capricious-energy-regulations.html"
          "http://company.com/2024-01-03-scotlands-wind-turbines-using-generators-fossil-fuels.html"
          "http://company.com/2023-12-22-rolls-royce-mini-nuclear-power-plants-ukraine.html"
          "http://company.com/2023-12-19-new-study-charging-electric-vehicle-more-expensive.html"
          "http://company.com/2023-12-13-chinas-4th-generation-nuclear-plant-fully-operational.html"
          "http://company.com/2023-12-11-germany-greens-deforestation-enchanted-forest-wind-turbines.html"
          "http://company.com/2023-12-06-green-energy-shift-disrupts-power-grid-reliability.html"
          "http://company.com/2023-12-04-plug-power-shares-plummet-premarket-trading-ny.html"
          "http://company.com/2023-11-30-ford-resumes-michigan-ev-plant-reduces-capacity.html"
          "http://company.com/2023-11-27-things-you-need-to-prepare-blackouts-emergencies.html"
          "http://company.com/2023-11-21-me-war-becomes-obsolete-once-lenr-allowed.html"
          "http://company.com/2024-03-10-hydrogen-fuel-cells-could-save-ev-industry.html"
          "http://company.com/2024-02-19-putin-is-the-new-climate-change.html"
          "http://company.com/2024-02-18-texas-Elec-grid-demand-winter-storm-uri.html"
          "http://company.com/2024-02-05-heartless-globalists-celebrate-demise-poor-people-collapse.html"
          "http://company.com/2024-01-30-jury-orders-pacificorp-pay-62m-damages-wildfires.html"
          "http://company.com/2024-01-25-nyc-drivers-long-waiting-times-ev-chargers.html"
          "http://company.com/2024-01-23-germanys-Elec-price-doubles-green-nightmare-kicks-in.html"
          "http://company.com/2024-01-18-evs-struggle-with-depleted-batteries-freezing-temperature.html"
          "http://company.com/2024-01-18-623-million-grants-ev-charging-network-construction.html"
          "http://company.com/2024-01-05-uk-homes-left-without-power-storm-henk.html"
          "http://company.com/2024-01-01-just-stop-oil-climate-protesters-billions-die.html"
          "http://company.com/2023-12-20-rosemount-minnesota-15-minute-city-zuckerberg-meta.html"
          "http://company.com/2023-12-15-uae-bill-gates-build-advanced-nuclear-reactors.html"
          "http://company.com/2023-12-11-ev-charging-power-usage-exceeds-280-homes.html"
          "http://company.com/2023-12-10-no-ev-chargers-completed-under-nevi-plan.html"
          "http://company.com/2023-12-06-peter-koenig-west-energy-suicide-globalist-agenda.html"
          "http://company.com/2023-12-04-countries-investing-nuclear-energy-america-languishing-renewables.html"
          "http://company.com/2023-11-29-insiders-warn-dangers-of-going-green-catastrophic.html"
          "http://company.com/2023-11-22-greatest-threats-preppers-in-us-are-facing.html"
          "http://company.com/2023-11-20-charging-stations-use-energy-280-homes-hourly.html"]
         (#'sut/find-all-links "http://company.com/" (html->content-tree sample2 "http://company.com/")))))

(deftest poor-man-rss-html-test
  (testing "urls are prefixed by blog"
    (with-redefs [rss.html/fetch-hickory (fn [& _] (html->content-tree sample1 "http://company.com/blog"))]

      (is (= (->> [{:link "http://company.com/a-simple-tool-for-load-testing-stateful-systems-using-clojure/",
                    :title "A simple tool for load testing stateful systems using Clojure",
                    :description "A simple tool for load testing stateful systems using Clojure",
                    :published-date #inst "2022-01-13T00:00:00.000-00:00"}
                   {:link "http://company.com/betting-the-company-on-clojurescript/",
                    :title "Betting the Company on ClojureScript",
                    :description "Betting the Company on ClojureScript",
                    :published-date #inst "2019-02-20T00:00:00.000-00:00"}
                   {:link "http://company.com/company-expands-into-tiruchirappalli-india/",
                    :title "Expanding Horizons and embracing opportunities in Tiruchirappalli, India",
                    :description "Expanding Horizons and embracing opportunities in Tiruchirappalli, India",
                    :published-date #inst "2023-07-22T00:00:00.000-00:00"}
                   {:link
                    "http://company.com/company-io-recognized-as-one-of-atlantas-fastest-growing-companies-at-the-2022-atlanta-pacesetter-awards/",
                    :title
                    "company.com recognized as one of Atlanta's fastest-growing companies at the 2022 Atlanta Pacesetter Awards",
                    :description nil,
                    :published-date #inst "2022-04-29T00:00:00.000-00:00"}
                   {:link "http://company.com/company-selected-as-a-venture-atlanta-2023-presenting-company/",
                    :title "company.com Selected as a Venture Dallas 2023 Presenting Company",
                    :description nil,
                    :published-date #inst "2023-09-14T00:00:00.000-00:00"}
                   {:link "http://company.com/develop-a-digital-key-app-using-company-sdk/",
                    :title "Develop a Digital Key app using company.com",
                    :description nil,
                    :published-date #inst "2021-11-23T00:00:00.000-00:00"}
                   {:link "http://company.com/developing-mobile-digital-key-applications-with-clojurescript/",
                    :title "Developing mobile digital key applications with ClojureScript",
                    :description nil,
                    :published-date #inst "2021-05-20T00:00:00.000-00:00"}
                   {:link "http://company.com/finding-our-rhythm-a-creative-approach-to-documentation-woes/",
                    :title
                    "Finding Our Rhythm - A Creative Approach to Documentation Woes",
                    :description "Finding Our Rhythm - A Creative Approach to Documentation Woes",
                    :published-date #inst "2023-04-24T00:00:00.000-00:00"}
                   ; TODO Ideally it should not be found
                   {:link "http://company.com/framework/", :title "Framework", :description nil, :published-date nil}
                   {:link "http://company.com/how-we-use-react-context-to-customize-our-apps-for-our-clients/",
                    :title "How we use React Context to customize our apps for our clients",
                    :description "How we use React Context to customize our apps for our clients",
                    :published-date #inst "2021-12-07T00:00:00.000-00:00"}
                   {:link "http://company.com/is-1-password-still-1-password-too-many/",
                    :title "Is \"1\" password still \"1\" password too many?",
                    :description "Is \"1\" password still \"1\" password too many?",
                    :published-date #inst "2019-02-18T00:00:00.000-00:00"}
                   {:link "http://company.com/return-of-the-fob/",
                    :title "Return of the fob",
                    :description "Return of the fob",
                    :published-date #inst "2021-03-25T00:00:00.000-00:00"}
                   {:link "http://company.com/reversing-sherlock/",
                    :title "Reversing Sherlock",
                    :description "Reversing Sherlock",
                    :published-date #inst "2020-06-24T00:00:00.000-00:00"}
                   {:link "http://company.com/the-value-of-principles/",
                    :title "The value of principles",
                    :description "The value of principles",
                    :published-date #inst "2021-12-16T00:00:00.000-00:00"}
                   {:link "http://company.com/writing-a-simple-mcumgr-client-with-rust/",
                    :title "Writing a simple mcumgr client with Rust",
                    :description nil,
                    :published-date #inst "2023-05-03T00:00:00.000-00:00"}]
                  (sort-by :link))
             (->> (sut/poor-man-rss-html "http://company.com/blog")
                  (sort-by :link))))))
  (testing "handle url without '/'"
    (with-redefs [rss.html/fetch-hickory (fn [& _] (html->content-tree sample2 "http://company.com/"))]
      (let [expected (->> [{:link "http://company.com/2023-11-21-me-war-becomes-obsolete-once-lenr-allowed.html",
                            :title
                            "War in the Middle East will become OBSOLETE once Low Energy Nuclear Reactions are allowed to flourish, providing low-cost energy to the world",
                            :description nil,
                            :published-date #inst "2023-06-12T00:00:00.000-00:00"}
                           {:link "http://company.com/2023-11-27-things-you-need-to-prepare-blackouts-emergencies.html",
                            :title "Things you need to prepare in order to deal with blackouts and emergencies",
                            :description nil,
                            :published-date #inst "2023-11-27T00:00:00.000-00:00"}
                           {:link "http://company.com/2023-11-30-ford-resumes-michigan-ev-plant-reduces-capacity.html",
                            :title "Ford resumes Michigan EV battery plant but reduces production capacity by 40%, drops about 800 jobs",
                            :description nil,
                            :published-date #inst "2023-11-30T00:00:00.000-00:00"}
                           {:link "http://company.com/2023-12-04-plug-power-shares-plummet-premarket-trading-ny.html",
                            :title "Renewable energy company Plug Power’s shares PLUMMET by 30% in premarket trading in New York",
                            :description nil,
                            :published-date #inst "2023-04-12T00:00:00.000-00:00"}
                           {:link "http://company.com/2023-12-06-green-energy-shift-disrupts-power-grid-reliability.html",
                            :title "Insiders warn shifting to green energy could disrupt power grid reliability",
                            :description nil,
                            :published-date #inst "2023-06-12T00:00:00.000-00:00"}
                           ; NOTE I'm under the impression that there is something flacky here
                           {:link "http://company.com/2023-12-06-peter-koenig-west-energy-suicide-globalist-agenda.html",
                            :title "2023 12 06 peter koenig west energy suicide globalist agenda",
                            :description nil,
                            :published-date nil}]
                          (sort-by :link))
            actual (->> (sut/poor-man-rss-html "http://company.com/")
                        (sort-by :link)
                        (take 6))]
        (is (= expected (sort-by :link actual))))))
  (testing "handle url without the suffix of the root-url being similar to the prefix of the link"
    (with-redefs [rss.html/fetch-hickory (fn [& _] (html->content-tree sample3 "http://company.com/news"))]
      (let [results (sort-by :link (sut/poor-man-rss-html "http://company.com/news"))]
        (is (= [{:link "http://company.com/news/autofill-technologies-pre-series-a-funding",
                 :title
                 "AutoFill Technologies pre-Series A funding",
                 :description
                 "AutoFill, a Dutch deep tech company specialising in inspection workflow processes for the automotive and rail industries, has secured €2.6 million in pre-series A funding.",
                 :published-date #inst "2021-10-28T00:00:00.000-00:00"}
                {:link "http://company.com/news/axelera-launches-seed-round",
                 :title
                 "Dutch AI semiconductor startup Axelera AI launches with $12 million seed round",
                 :description
                 "Stealth company incubated by blockchain unicorn Bitfury Group and global nanoelectronics R &D center imec launches with $12 million seed round",
                 :published-date #inst "2021-09-15T00:00:00.000-00:00"}
                {:link
                 "http://company.com/news/dutch-spatial-ald-company-sparknano-secures-further-funding-to-scale-up-spatial-atomic-layer-deposition-for-energy-applications",
                 :title
                 "Dutch Spatial-ALD company SparkNano secures further funding to scale-up Spatial Atomic Layer Deposition for energy applications",
                 :description
                 "SparkNano B.V. announced today that it has closed a funding round of 5.5M EUR. The investment was led by Air Liquide Venture Capital (ALIAD, France) and was supported by Dutch investors Somerset Capital Partners and Invest-NL as well as the existing investors Innovation Industries, the Brabant Development Company (BOM) and TNO.",
                 :published-date nil}]
               (take 3 results)))
        (is (= [{:link
                 "http://company.com/news/pharrowtech-raises-eu15-million-in-series-a-funding-to-develop-worlds-first-viable-wireless-alternative-for-optical-fiber",
                 :title
                 "Pharrowtech raises €15 million in Series A funding to develop world 's first viable wireless alternative for optical fiber",
                 :description
                 "Pharrowtech, a leader in the design and development of millimeter wave (mmWave) hardware and software for next-generation wireless applications, today announces the closure of its €15 million Series A funding round to continue developing next-generation 60 GHz wireless RF transceivers and antenna technology.",
                 :published-date #inst "2022-05-12T00:00:00.000-00:00"}
                {:link "http://company.com/news/portfolio-company-phix-enters-next-growth-phase",
                 :title
                 "Portfolio company PhiX enters next growth phase",
                 :description nil,
                 :published-date #inst "2022-07-27T00:00:00.000-00:00"}
                {:link "http://company.com/news/protealis-extended-a-round",
                 :title
                 "Sustainable protein seed start-up Protealis doubles capital upon closing its extended A-round",
                 :description
                 "The Ghent-based company Protealis, a spin-off from VIB and ILVO, was incorporated earlier this year backed by 6 Mio EUR VC funds. Now, Protealis raised an additional 5.7 Mio EUR in its extended A-round.",
                 :published-date nil}]
               (take-last 3 results))
            "All the results are prefix by 'news'"))))
  (testing "filter out pagination links like ?page=1"
    (with-redefs [rss.html/fetch-hickory (fn [& _] (html->content-tree sample4 "https://www.usertesting.com/blog"))]
      (let [results (sut/poor-man-rss-html "https://www.usertesting.com/blog")]
        ;; Verify that no pagination links are included in the results
        (is (not-any? #(re-find #"\?page=" (:link %)) results)
            "No pagination links with ?page= should be included")
        ;; Verify that "Load more" links are filtered out
        (is (not-any? #(re-find #"load\s*more" (string/lower-case (or (:title %) ""))) results)
            "No links with 'load more' in title should be included")
        ;; Verify that we still get some valid results
        (is (pos? (count results))
            "Should still return some valid blog post links")))))

(deftest heading-title-test
  (testing "the heading alone is the title, whatever its level"
    (let [card (fn [level]
                 (format "<div><a href=\"/blog/article-level-%1$s\"><span>December 1, 2026</span><h%1$s>Heading of level %1$s</h%1$s><p>Some longer description of the article</p></a></div>"
                         level))
          body (str "<html><body><div>" (string/join (map card (range 1 7))) "</div></body></html>")]
      (with-redefs [rss.html/fetch-hickory (fn [& _] (html->content-tree body "http://company.com/blog"))]
        (is (= (map #(str "Heading of level " %) (range 1 7))
               (->> (sut/poor-man-rss-html "http://company.com/blog")
                    (sort-by :link)
                    (map :title)))))))
  (testing "words in separate child nodes of a heading stay separated"
    (doseq [heading ["<h2>Real title<br>second line</h2>"
                     "<h2><span>Real title</span><span>second line</span></h2>"]]
      (let [card (fn [n]
                   (format "<div><a href=\"/blog/article-number-%s\">%s<p>Some longer description</p></a></div>" n heading))
            body (str "<html><body><div>" (string/join (map card ["a" "b" "c"])) "</div></body></html>")]
        (with-redefs [rss.html/fetch-hickory (fn [& _] (html->content-tree body "http://company.com/blog"))]
          (is (= (repeat 3 "Real title second line")
                 (map :title (sut/poor-man-rss-html "http://company.com/blog")))
              heading))))))

;; The parser wraps a body in <html>, so a link right under it is 2 levels below the root
(deftest shallow-link-test
  (let [links (fn [n]
                (string/join (map #(format "<a href=\"/blog/article-number-%s\">Title of article %s</a>" % %)
                                  (range n))))
        run (fn [body]
              (with-redefs [rss.html/fetch-hickory (fn [& _] (html->content-tree body "http://company.com/"))]
                (sut/poor-man-rss-html "http://company.com/")))]
    (testing "the search for a list stops at the root of the document"
      (is (empty? (run (links 1))))
      (is (empty? (run (str "<div>" (links 2) "</div>")))))
    (testing "a list right under the body is found"
      (is (= 3 (count (run (links 3))))))))

(deftest find-list-levels-test
  (let [run (fn [depth]
              (let [card (fn [n]
                           (str (string/join (repeat depth "<div>"))
                                (format "<a href=\"/blog/article-number-%s\">Title of article %s</a>" n n)
                                (string/join (repeat depth "</div>"))))
                    body (str "<main>" (string/join (map card (range 3))) "</main>")]
                (with-redefs [rss.html/fetch-hickory (fn [& _] (html->content-tree body "http://company.com/"))]
                  (count (sut/poor-man-rss-html "http://company.com/")))))]
    (is (= [3 3 3 3 3 0] (map run (range 6)))
        "A list is looked for up to 5 levels above the link")))

(deftest port-is-kept-test
  (testing "links of a site on a non-default port are its own"
    (let [url "http://localhost:3000/"
          body "<ul><li><a href=\"/blog/first-article\">First article</a></li>
                    <li><a href=\"/blog/second-article\">Second article</a></li>
                    <li><a href=\"http://localhost:3000/blog/third-article\">Third article</a></li></ul>"
          expected ["http://localhost:3000/blog/first-article"
                    "http://localhost:3000/blog/second-article"
                    "http://localhost:3000/blog/third-article"]]
      (with-redefs [rss.html/fetch-hickory (fn [& _] (html->content-tree body url))]
        (is (= expected (sort (map :link (sut/poor-man-rss-html url)))))
        (is (= expected (sort (map :link (flat-sut/flat-poor-man-rss-html url)))))))))

(deftest find-all-links-pagination-test
  (testing "filter out pagination links from find-all-links"
    (let [html-content (html->content-tree sample4 "https://www.usertesting.com/blog")
          all-links (#'sut/find-all-links "https://www.usertesting.com/blog" html-content)]
      ;; Verify that no pagination links are included in the results
      (is (not-any? #(re-find #"\?page=" %) all-links)
          "No pagination links with ?page= should be included in find-all-links results")
      ;; Verify that we still get some valid results
      (is (pos? (count all-links))
          "Should still return some valid links"))))

(deftest pagination-link?-test
  (testing "by URL"
    (doseq [url common-test/pagination-urls]
      (is (sut/pagination-link? url "Some title") url))
    (doseq [url common-test/article-urls]
      (is (not (sut/pagination-link? url "Some title")) url)))
  (testing "by title"
    (doseq [title ["Next" "Older posts" "2" "Page 2"]]
      (is (sut/pagination-link? "http://a.com/blog/some-article" title) title))
    (is (not (sut/pagination-link? "http://a.com/blog/some-article" nil)))))

(deftest dated-urls-test
  (testing "articles with a date or a number in their URL are found, pagination and archives are not"
    (let [articles ["/blog/2024/05/my-post" "/blog/2024/04/another-post" "/blog/10-tips-for-x"]
          others ["/blog/2024/05/" "/blog/2" "/blog/page/3/" "/blog?page=4"]
          body (str "<ul>"
                    (string/join (map #(format "<li><a href=\"%s\">Title of the page %s</a></li>" % %)
                                      (concat articles others)))
                    "</ul>")
          expected (sort (map #(str "http://company.com" %) articles))]
      (with-redefs [rss.html/fetch-hickory (fn [& _] (html->content-tree body "http://company.com/blog"))]
        (is (= expected (sort (map :link (sut/poor-man-rss-html "http://company.com/blog")))))
        (is (= expected (sort (map :link (flat-sut/flat-poor-man-rss-html "http://company.com/blog")))))))))

(deftest flat-poor-man-rss-html-test
  (testing "extract articles from beehiiv-style isolated containers using URL-to-title extraction"
    (with-redefs [rss.html/fetch-hickory (fn [& _] (html->content-tree sample5 "https://builders-newsletter.beehiiv.com/"))]
      (let [results (flat-sut/flat-poor-man-rss-html "https://builders-newsletter.beehiiv.com/")]
        (is (pos? (count results))
            "Should return some article links")

        (is (some #(= (:link %) "https://builders-newsletter.beehiiv.com/p/the-future-belongs-to-those-who-build") results)
            "Should find the future belongs to those who build article")

        (is (some #(= (:link %) "https://builders-newsletter.beehiiv.com/p/bullsh-t-builds-nothing-this-does") results)
            "Should find the bullsh-t builds nothing this does article")

        (let [future-article (first (filter #(= (:link %) "https://builders-newsletter.beehiiv.com/p/the-future-belongs-to-those-who-build") results))
              bullshit-article (first (filter #(= (:link %) "https://builders-newsletter.beehiiv.com/p/bullsh-t-builds-nothing-this-does") results))]

          (is (= "the future belongs to those who build" (:title future-article))
              "Should extract title from URL for future article")

          (is (= "bullsh t builds nothing this does" (:title bullshit-article))
              "Should extract title from URL for bullshit article")

          (let [article-links (filter #(re-find #"/p/" (:link %)) results)]
            (is (>= (count article-links) 10)
                "Should find multiple article links with /p/ pattern")

            (is (every? #(not (string/blank? (:title %))) article-links)
                "All article links should have non-blank titles")))))))
