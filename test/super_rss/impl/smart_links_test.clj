(ns super-rss.impl.smart-links-test
  (:require [clojure.java.io :as io]
            [clojure.string :as string]
            [clojure.test :refer [is deftest testing]]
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
                 :title "AutoFill Technologies pre-Series A funding",
                 :description
                 "AutoFill, a Dutch deep tech company specialising in inspection workflow processes for the automotive and rail industries, has secured €2.6 million in pre-series A funding.",
                 :published-date #inst "2021-10-28T00:00:00.000-00:00"}
                {:link "http://company.com/news/axelera-launches-seed-round",
                 :title "Dutch AI semiconductor startup Axelera AI launches with $12 million seed round",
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
                 :title "Portfolio company PhiX enters next growth phase",
                 :description nil,
                 :published-date #inst "2022-07-27T00:00:00.000-00:00"}
                {:link "http://company.com/news/protealis-extended-a-round",
                 :title "Sustainable protein seed start-up Protealis doubles capital upon closing its extended A-round",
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

(defn- snippet->post-node [html-str]
  (->> (html->content-tree html-str "https://example.com/blog")
       :content
       (some #(when (= :html (:tag %)) %))
       :content
       (some #(when (= :body (:tag %)) %))
       :content
       (filter map?)
       first))

(deftest extract-feed-information-dom-title-test
  (testing "extracts heading inside anchor card instead of flattening date and description"
    (let [node (snippet->post-node
                "<div><a href=\"/blog/what-multiplayer-ai-unlocks\">
                   <img alt=\"Cover\" src=\"/img.png\"/>
                   <div>
                     <span>November 2, 2026</span>
                     <h3>What does multiplayer AI actually unlock for my business?</h3>
                     <p>Stories from the field As a Solutions Engineer I spend a lot of time talking to teams.</p>
                   </div>
                 </a></div>")
          entry (sut/extract-feed-information node)]
      (is (= "What does multiplayer AI actually unlock for my business?" (:title entry)))
      (is (= #inst "2026-11-02T00:00:00.000-00:00" (:published-date entry)))))

  (testing "extracts heading sibling when anchor only says Read more"
    (let [node (snippet->post-node
                "<article>
                   <h2>Scaling Distributed Queues</h2>
                   <p>How we scaled our message queue past a million events per second.</p>
                   <a href=\"/blog/scaling-distributed-queues\">Read more</a>
                 </article>")
          entry (sut/extract-feed-information node)]
      (is (= "Scaling Distributed Queues" (:title entry)))))

  (testing "extracts title span and ignores sibling date span when no heading exists"
    (let [node (snippet->post-node
                "<li><a href=\"/blog/what-is-agentic-automation\">
                   <span class=\"title\">What is agentic automation?</span>
                   <span class=\"date\">November 12, 2026</span>
                 </a></li>")
          entry (sut/extract-feed-information node)]
      (is (= "What is agentic automation?" (:title entry)))
      (is (= #inst "2026-11-12T00:00:00.000-00:00" (:published-date entry)))))

  (testing "ignores <time> child elements inside anchor"
    (let [node (snippet->post-node
                "<li><a href=\"/blog/release-notes\">
                   <time datetime=\"2026-11-12\">12 Nov 2026</time>
                   <span>November Release Notes</span>
                 </a></li>")
          entry (sut/extract-feed-information node)]
      (is (= "November Release Notes" (:title entry)))))

  (testing "prefers non-paragraph title matching URL slug over category badge and summary paragraph"
    (let [node (snippet->post-node
                "<div><a href=\"/blog/how-clojure-spec-works\">
                   <span>Engineering</span>
                   <span>How Clojure Spec Works</span>
                   <p>A deep dive into generative testing and data validation in Clojure.</p>
                 </a></div>")
          entry (sut/extract-feed-information node)]
      (is (= "How Clojure Spec Works" (:title entry)))))

  (testing "preserves inline markup inside anchor text"
    (let [node (snippet->post-node
                "<li><a href=\"/blog/clojure-spec\">How <em>Clojure</em> <code>spec</code> works</a></li>")
          entry (sut/extract-feed-information node)]
      (is (= "How Clojure spec works" (:title entry)))))

  (testing "strips duplicated description appended to flat anchor text"
    (let [node (snippet->post-node
                "<article>
                   <a href=\"/blog/flat-card-post\">Building Resilient Feeds This article explains how to handle retries and timeouts gracefully across flaky websites.</a>
                   <p>This article explains how to handle retries and timeouts gracefully across flaky websites.</p>
                 </article>")
          entry (sut/extract-feed-information node)]
      (is (= "Building Resilient Feeds" (:title entry)))))

  (testing "preserves title when title equals description"
    (let [node (snippet->post-node
                "<article>
                   <a href=\"/blog/same-text-post\">Building Resilient Feeds</a>
                   <p>Building Resilient Feeds</p>
                 </article>")
          entry (sut/extract-feed-information node)]
      (is (= "Building Resilient Feeds" (:title entry)))))

  (testing "strips duplicated multi-line HTML description and trailing CTA"
    (let [node (snippet->post-node
                "<article>
                   <a href=\"/blog/flat-card-post\">Building Resilient Feeds
                     This article explains how to handle retries
                     and timeouts gracefully across flaky websites. Read more</a>
                   <p>This article explains how to handle retries
                      and timeouts gracefully across flaky websites.</p>
                 </article>")
          entry (sut/extract-feed-information node)]
      (is (= "Building Resilient Feeds" (:title entry)))))

  (testing "does not strip description suffix that starts inside a hyphenated compound"
    (let [node (snippet->post-node
                "<article>
                   <a href=\"/blog/microservices-post\">Introducing super-microservices architecture</a>
                   <p>microservices architecture</p>
                 </article>")
          entry (sut/extract-feed-information node)]
      (is (= "Introducing super-microservices architecture" (:title entry)))))

  (testing "prefers anchor text over sibling category or author headings"
    (let [category-node (snippet->post-node
                         "<li>
                            <h4>Engineering</h4>
                            <a href=\"/blog/scaling-our-queues\">Scaling our queues</a>
                          </li>")
          author-node (snippet->post-node
                       "<li>
                          <a href=\"/blog/scaling-our-queues\">Scaling our queues</a>
                          <h5>Jane Doe</h5>
                        </li>")
          h6-author-node (snippet->post-node
                          "<li>
                             <a href=\"/blog/scaling-our-queues\">Scaling our queues</a>
                             <h6>Jane Doe</h6>
                           </li>")]
      (is (= "Scaling our queues" (:title (sut/extract-feed-information category-node))))
      (is (= "Scaling our queues" (:title (sut/extract-feed-information author-node))))
      (is (= "Scaling our queues" (:title (sut/extract-feed-information h6-author-node))))))

  (testing "skips date-only heading, prefers slug-matching heading, and tie-breaks by heading rank"
    (let [date-heading-node (snippet->post-node
                             "<article>
                                <h5>November 12, 2026</h5>
                                <h2>Scaling Distributed Queues</h2>
                                <a href=\"/blog/scaling-distributed-queues\">Read more</a>
                              </article>")
          eyebrow-node (snippet->post-node
                        "<article>
                           <h5>Category</h5>
                           <h2><a href=\"/blog/scaling-distributed-queues\">Scaling Distributed Queues</a></h2>
                         </article>")
          higher-rank-category-node (snippet->post-node
                                     "<article>
                                        <h3>Engineering</h3>
                                        <h4>Scaling our queues</h4>
                                        <a href=\"/blog/scaling-our-queues\">Read more</a>
                                      </article>")
          rank-tiebreak-node (snippet->post-node
                              "<article>
                                 <h5>Category</h5>
                                 <h2>Scaling Distributed Queues</h2>
                                 <a href=\"/blog/post-42\">Read more</a>
                               </article>")
          same-rank-node (snippet->post-node
                          "<article>
                             <h2>Category</h2>
                             <h2>Scaling Distributed Queues</h2>
                             <a href=\"/blog/scaling-distributed-queues\">Read more</a>
                           </article>")]
      (is (= "Scaling Distributed Queues" (:title (sut/extract-feed-information date-heading-node))))
      (is (= "Scaling Distributed Queues" (:title (sut/extract-feed-information eyebrow-node))))
      (is (= "Scaling our queues" (:title (sut/extract-feed-information higher-rank-category-node))))
      (is (= "Scaling Distributed Queues" (:title (sut/extract-feed-information rank-tiebreak-node))))
      (is (= "Scaling Distributed Queues" (:title (sut/extract-feed-information same-rank-node))))))

  (testing "does not strip inline elements inside anchor or sibling tags/headings as descriptions"
    (let [em-node (snippet->post-node
                   "<article><a href=\"/blog/intro-to-fp\">Introduction to <em>Functional Programming</em></a></article>")
          flat-em-node (snippet->post-node
                        "<a href=\"/blog/intro-to-fp\">Introduction to <em>Functional Programming</em></a>")
          span-node (snippet->post-node
                     "<article><a href=\"/blog/building-apps\">Building apps with <span>ClojureScript and React</span></a></article>")
          div-span-node (snippet->post-node
                         "<a href=\"/blog/clojure-guide\"><div>Building systems: <span>A guide to Clojure</span></div></a>")
          tag-node (snippet->post-node
                    "<article><a href=\"/blog/distributed-systems\">Understanding Distributed Systems</a><span class=\"tag\">Distributed Systems</span></article>")
          heading-node (snippet->post-node
                        "<article><a href=\"/blog/resilient-feeds\">Building Resilient Feeds</a><h3>Resilient Feeds</h3></article>")]
      (is (= "Introduction to Functional Programming" (:title (sut/extract-feed-information em-node))))
      (is (= "Introduction to Functional Programming" (:title (sut/extract-feed-information flat-em-node))))
      (is (= "Building apps with ClojureScript and React" (:title (sut/extract-feed-information span-node))))
      (is (= "Building systems: A guide to Clojure" (:title (sut/extract-feed-information div-span-node))))
      (is (= "Understanding Distributed Systems" (:title (sut/extract-feed-information tag-node))))
      (is (= "Building Resilient Feeds" (:title (sut/extract-feed-information heading-node))))))

  (testing "keeps <p> atomic when wrapping <span> and rejoins split <span> titles"
    (let [p-span-node (snippet->post-node
                       "<div><a href=\"/blog/how-we-scaled-kafka\">
                          <div>Kafka</div>
                          <p><span>How we scaled Kafka across three regions</span></p>
                        </a></div>")
          split-span-node (snippet->post-node
                           "<li><a href=\"/blog/how-we-built-super-rss\"><span class=\"hi\">How we built</span> <span>Super RSS</span></a></li>")
          two-word-split-node (snippet->post-node
                               "<li><a href=\"/blog/super-rss\"><span>Super</span><span>RSS</span></a></li>")]
      (is (= "Kafka" (:title (sut/extract-feed-information p-span-node))))
      (is (= "How we built Super RSS" (:title (sut/extract-feed-information split-span-node))))
      (is (= "Super RSS" (:title (sut/extract-feed-information two-word-split-node))))))

  (testing "prefers full multi-word titles over 1-word badges and eyebrows on short URL slugs"
    (let [security-badge-node (snippet->post-node
                               "<div><a href=\"/blog/security-practices\">
                                  <span>Security</span>
                                  <span>Our Latest Security Practices for Modern Cloud Workloads</span>
                                </a></div>")
          clojure-badge-node (snippet->post-node
                              "<div><a href=\"/blog/clojure-spec?utm_source=home\">
                                 <span>Clojure</span>
                                 <span>A Deep Dive Into Clojure Spec and Generative Testing</span>
                               </a></div>")
          eyebrow-h5-node (snippet->post-node
                           "<article>
                              <h5>Security</h5>
                              <h2>Our Latest Security Practices for Modern Cloud Workloads</h2>
                              <a href=\"/blog/security-practices\">Read more →</a>
                            </article>")
          eyebrow-3word-node (snippet->post-node
                              "<article>
                                 <h5>Engineering</h5>
                                 <h2>How Our Engineering Team Reduced CI Build Times by Eighty Percent</h2>
                                 <a href=\"/blog/engineering-build-times\">Read more</a>
                               </article>")
          div-summary-node (snippet->post-node
                            "<div><a href=\"/blog/how-we-scaled-kafka\">
                               <div>Scaling Kafka</div>
                               <div>In this post we walk through how we scaled Kafka to handle ten million messages per second across three regions with zero downtime and predictable latency.</div>
                             </a></div>")
          badge-node (snippet->post-node
                      "<div><a href=\"/blog/how-we-scaled-kafka\">
                         <span>Kafka</span>
                         <span>How We Scaled Kafka for Millions</span>
                       </a></div>")]
      (is (= "Our Latest Security Practices for Modern Cloud Workloads" (:title (sut/extract-feed-information security-badge-node))))
      (is (= "A Deep Dive Into Clojure Spec and Generative Testing" (:title (sut/extract-feed-information clojure-badge-node))))
      (is (= "Our Latest Security Practices for Modern Cloud Workloads" (:title (sut/extract-feed-information eyebrow-h5-node))))
      (is (= "How Our Engineering Team Reduced CI Build Times by Eighty Percent" (:title (sut/extract-feed-information eyebrow-3word-node))))
      (is (= "Scaling Kafka" (:title (sut/extract-feed-information div-summary-node))))
      (is (= "How We Scaled Kafka for Millions" (:title (sut/extract-feed-information badge-node))))))

  (testing "ignores <time> and <svg> elements inside headings and anchors without breaking inline spacing"
    (let [svg-time-node (snippet->post-node
                         "<article>
                            <a href=\"/blog/release-notes\">
                              <h3><svg><title>External</title></svg>November Release Notes <time>Nov 12, 2026</time></h3>
                            </a>
                          </article>")
          em-time-node (snippet->post-node
                        "<article><a href=\"/blog/cljs\"><h3>Clojure<em>Script</em> <time>Nov 12, 2026</time></h3></a></article>")
          code-time-node (snippet->post-node
                          "<article><a href=\"/blog/fn\"><h3>Using <code>map</code>, <code>filter</code>, and <code>reduce</code> <time>2026-01-01</time></h3></a></article>")
          anchor-inline-time-node (snippet->post-node
                                   "<article><a href=\"/blog/spec\">How <em>Clojure</em>'s <code>spec</code> works <time>Nov 12, 2026</time></a></article>")]
      (is (= "November Release Notes" (:title (sut/extract-feed-information svg-time-node))))
      (is (= "ClojureScript" (:title (sut/extract-feed-information em-time-node))))
      (is (= "Using map, filter, and reduce" (:title (sut/extract-feed-information code-time-node))))
      (is (= "How Clojure's spec works" (:title (sut/extract-feed-information anchor-inline-time-node)))))))

(deftest clean-title-test
  (testing "strips trailing and leading full-month and abbreviated dates"
    (is (= "What is agentic automation?"
           (#'sut/clean-title "What is agentic automation? November 12, 2026")))
    (is (= "What does multiplayer AI actually unlock?"
           (#'sut/clean-title "November 2, 2026 What does multiplayer AI actually unlock?")))
    (is (= "Funding announcement"
           (#'sut/clean-title "Oct 28, 2021 Funding announcement")))
    (is (= "Funding announcement"
           (#'sut/clean-title "Oct 28, 2021 - Funding announcement")))
    (is (= "Release notes"
           (#'sut/clean-title "Release notes | 14 August, 2017"))))

  (testing "strips leading and trailing numeric dates"
    (is (= "Building with Clojure"
           (#'sut/clean-title "2026-11-12 Building with Clojure")))
    (is (= "Building with Clojure"
           (#'sut/clean-title "Building with Clojure - 2026-11-12")))
    (is (= "Release notes"
           (#'sut/clean-title "2026/11/12 Release notes")))
    (is (= "Release notes"
           (#'sut/clean-title "Release notes | 11/12/2026"))))

  (testing "strips trailing date with Unicode or domain author names"
    (is (= "The value of principles"
           (#'sut/clean-title "The value of principles 16 Dec 2021 João Paulo Soares")))
    (is (= "Selected as Presenting Company"
           (#'sut/clean-title "Selected as Presenting Company 14 Sep 2023 company.com"))))

  (testing "preserves dates inside prose and standalone years"
    (is (= "What happened on January 19, 2021"
           (#'sut/clean-title "What happened on January 19, 2021")))
    (is (= "The May 12, 2022 outage postmortem"
           (#'sut/clean-title "The May 12, 2022 outage postmortem")))
    (is (= "Release 2026-03-15 brings streaming support"
           (#'sut/clean-title "Release 2026-03-15 brings streaming support")))
    (is (= "Venture Dallas 2023 Presenting Company"
           (#'sut/clean-title "Venture Dallas 2023 Presenting Company"))))

  (testing "strips CTA text and adjacent dates without corrupting sentence-case titles"
    (is (nil? (#'sut/clean-title "read more")))
    (is (nil? (#'sut/clean-title "READ MORE")))
    (is (nil? (#'sut/clean-title "LEARN MORE")))
    (is (nil? (#'sut/clean-title "Read more →")))
    (is (nil? (#'sut/clean-title "Read more...")))
    (is (nil? (#'sut/clean-title "14 Sep 2023 Read more")))
    (is (nil? (#'sut/clean-title "Read more 14 Sep 2023")))
    (is (= "My title"
           (#'sut/clean-title "My title 14 Sep 2023 Read more")))
    (is (= "My title"
           (#'sut/clean-title "My title 14 Sep 2023 - read more")))
    (is (= "Title"
           (#'sut/clean-title "Title - Read more - Blog")))
    (is (= "How to read more"
           (#'sut/clean-title "How to read more 14 Sep 2023")))
    (is (= "Scaling Queues"
           (#'sut/clean-title "Scaling Queues — read more")))
    (is (= "Scaling Queues."
           (#'sut/clean-title "Scaling Queues. learn more")))
    (is (= "Scaling Queues"
           (#'sut/clean-title "Scaling Queues Read more")))
    (is (= "Scaling Queues"
           (#'sut/clean-title "Scaling Queues Read More")))
    (is (= "Scaling Queues"
           (#'sut/clean-title "Scaling Queues READ MORE")))
    (is (= "How to read more"
           (#'sut/clean-title "How to read more")))
    (is (= "Why engineers should learn more"
           (#'sut/clean-title "Why engineers should learn more")))
    (is (= "When to continue reading"
           (#'sut/clean-title "When to continue reading"))))

  (testing "handles pathological separator, whitespace, and query inputs without quadratic backtracking"
    (let [dashes (str "Title" (apply str (repeat 8000 "-")) " foo")
          arrows (str "Title" (apply str (repeat 8000 "→")) " foo")
          desc-dashes (str "Title" (apply str (repeat 8000 "-")) "X Some description text here")
          newline-query-url (str "https://example.com/blog/my-post" (apply str (repeat 15000 "?")) "\nx")]
      (is (= dashes (#'sut/clean-title dashes)))
      (is (= arrows (#'sut/clean-title arrows)))
      (is (= (str "Title" (apply str (repeat 8000 "-")) "X")
             (#'sut/strip-description desc-dashes "Some description text here")))
      (is (= "my post" (#'sut/extract-title-from-url newline-query-url))))))
