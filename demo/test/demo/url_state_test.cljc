(ns demo.url-state-test
  (:require
   [clojure.test :refer [deftest is testing]]
   [demo.url-state :as u]))

(deftest normalize-hex-test
  (testing "normalizes valid 6- and 3-digit hex strings with or without #"
    (is (= "#3498db" (u/normalize-hex "#3498db")))
    (is (= "#3498db" (u/normalize-hex "3498DB")))
    (is (= "#112a46" (u/normalize-hex " 112A46 ")))
    (is (= "#ff00aa" (u/normalize-hex "#f0a")))
    (is (= "#000000" (u/normalize-hex "000"))))
  (testing "rejects invalid hex strings"
    (is (nil? (u/normalize-hex "zzzzzz")))
    (is (nil? (u/normalize-hex "#12345")))
    (is (nil? (u/normalize-hex "")))
    (is (nil? (u/normalize-hex nil)))
    (is (nil? (u/normalize-hex 123456)))))

(deftest parse-int-in-range-test
  (testing "parses integers within bounds"
    (is (= 10 (u/parse-int-in-range "10" 3 20)))
    (is (= 3 (u/parse-int-in-range 3 3 20)))
    (is (= 20 (u/parse-int-in-range "20" 3 20))))
  (testing "rejects out-of-range or malformed values"
    (is (nil? (u/parse-int-in-range "999" 3 20)))
    (is (nil? (u/parse-int-in-range "2" 3 20)))
    (is (nil? (u/parse-int-in-range "-5" 3 20)))
    (is (nil? (u/parse-int-in-range "10abc" 3 20)))
    (is (nil? (u/parse-int-in-range "10.5" 3 20)))
    (is (nil? (u/parse-int-in-range nil 3 20)))))

(deftest palette-param-roundtrip-test
  (let [colors ["#264653" "#2a9d8f" "#e9c46a" "#f4a261" "#e76f51"]]
    (is (= "264653-2a9d8f-e9c46a-f4a261-e76f51"
           (u/encode-palette-param colors)))
    (is (= colors
           (u/parse-palette-param "264653-2a9d8f-e9c46a-f4a261-e76f51")))
    (is (nil? (u/parse-palette-param "264653-zzzzzz")))
    (is (nil? (u/parse-palette-param "")))
    (is (nil? (u/parse-palette-param
               (clojure.string/join "-" (repeat 13 "112233")))))))

(deftest hydrate-state-contrast-and-palette-test
  (testing "contrast query params hydrate bg and fg"
    (let [st (u/hydrate-state nil "?bg=112a46&fg=acc8e5")]
      (is (= "#112a46" (get-in st [:contrast :bg])))
      (is (= "#acc8e5" (get-in st [:contrast :fg])))))
  (testing "pal query param loads exact swatches without regenerating"
    (let [st (u/hydrate-state nil "?pal=264653-2a9d8f-e9c46a-f4a261-e76f51")]
      (is (= ["#264653" "#2a9d8f" "#e9c46a" "#f4a261" "#e76f51"]
             (get-in st [:palette :colors])))
      (is (= 5 (get-in st [:palette :count])))))
  (testing "pbase/pstrat/pcount without pal regenerates palette"
    (let [st (u/hydrate-state nil "?pbase=ff0000&pstrat=monochromatic&pcount=4")]
      (is (= "#ff0000" (get-in st [:palette :base])))
      (is (= "monochromatic" (get-in st [:palette :strategy])))
      (is (= 4 (get-in st [:palette :count])))
      (is (= 4 (count (get-in st [:palette :colors])))))))

(deftest hydrate-state-precedence-and-fallback-test
  (let [draft {:color-picker "#111111"
               :format "rgba"
               :contrast {:bg "#222222" :fg "#333333"}
               :kelvin {:temp 3200}
               :delta {:color1 "#123456" :color2 "#654321"}
               :gradient {:start "#aaaaaa" :end "#bbbbbb" :steps 12 :space "hsl"}}]
    (testing "URL params override localStorage draft while preserving other tools"
      (let [st (u/hydrate-state draft "?bg=112a46&fg=acc8e5&gsteps=15")]
        (is (= "#111111" (:color-picker st)))
        (is (= "rgba" (:format st)))
        (is (= 3200 (get-in st [:kelvin :temp])))
        (is (= "#123456" (get-in st [:delta :color1])))
        (is (= "#112a46" (get-in st [:contrast :bg])))
        (is (= "#acc8e5" (get-in st [:contrast :fg])))
        (is (= 15 (get-in st [:gradient :steps])))
        (is (= "hsl" (get-in st [:gradient :space])))))
    (testing "invalid URL params fall back silently without crashing"
      (let [st (u/hydrate-state nil "?base=zzzzzz&gsteps=999&tmode=invalid&fg=acc8e5")]
        (is (= u/default-color (:color-picker st)))
        (is (= 10 (get-in st [:gradient :steps])))
        (is (= "light" (get-in st [:theme-generator :mode])))
        (is (= "#acc8e5" (get-in st [:contrast :fg])))))))

(deftest state-to-query-string-omits-defaults-test
  (testing "default state produces empty query string"
    (is (= "" (u/state->query-string (u/default-state)))))
  (testing "only non-default core params are emitted"
    (let [st (-> (u/default-state)
                 (assoc-in [:contrast :bg] "#112a46")
                 (assoc-in [:contrast :fg] "#acc8e5")
                 (assoc-in [:theme-generator :mode] "dark"))]
      (is (= "bg=112a46&fg=acc8e5&tmode=dark"
             (u/state->query-string st))))))

(deftest build-tool-share-url-test
  (let [base-url "https://color-tools.jonramos.dev/"
        st (-> (u/default-state)
               (assoc :color-picker "#e76f51" :format "rgba")
               (assoc-in [:contrast :bg] "#112a46")
               (assoc-in [:contrast :fg] "#acc8e5")
               (assoc-in [:palette :colors] ["#264653" "#2a9d8f" "#e9c46a"])
               (assoc-in [:palette :count] 3)
               (assoc-in [:gradient :start] "#ff0000")
               (assoc-in [:gradient :end] "#00ff00")
               (assoc-in [:gradient :steps] 8)
               (assoc-in [:gradient :space] "hsl")
               (assoc-in [:theme-generator :base] "#264653")
               (assoc-in [:theme-generator :mode] "dark")
               (assoc-in [:theme-generator :level] "aaa"))]
    (is (= "https://color-tools.jonramos.dev/?base=e76f51&fmt=rgba#picker"
           (u/build-tool-share-url base-url :picker st)))
    (is (= "https://color-tools.jonramos.dev/?bg=112a46&fg=acc8e5#contrast"
           (u/build-tool-share-url base-url :contrast st)))
    (is (= "https://color-tools.jonramos.dev/?pal=264653-2a9d8f-e9c46a#palette"
           (u/build-tool-share-url base-url :palette st)))
    (is (= "https://color-tools.jonramos.dev/?gstart=ff0000&gend=00ff00&gsteps=8&gspace=hsl#gradient"
           (u/build-tool-share-url base-url :gradient st)))
    (is (= "https://color-tools.jonramos.dev/?tbase=264653&tmode=dark&tlevel=aaa#theme"
           (u/build-tool-share-url base-url :theme st)))))
