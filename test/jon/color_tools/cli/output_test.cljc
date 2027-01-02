(ns jon.color-tools.cli.output-test
  (:require
   #?(:clj [clojure.edn :as reader] :cljs [cljs.reader :as reader])
   [clojure.string :as str]
   [clojure.test :refer [are deftest is testing]]
   [jon.color-tools :as ct]
   [jon.color-tools.cli.output :as out]))

(def ^:private blue (ct/color "#3498db"))
(def ^:private glass (ct/color 52 152 219 0.5))

(defn- text
  ([tree] (text tree {}))
  ([tree options]
   (out/text (out/resolve tree (merge {:format :text} options)) nil)))

(deftest format-number-test
  (are [x expected] (= expected (out/format-number x))
    219 "219"
    219.0 "219"
    0.5 "0.5"
    0.0 "0"
    -42.06 "-42.06"
    0.00001 "0.00001"
    1.5E-9 "0.0000000015"
    1.0E21 "1000000000000000000000"))

(deftest color-text-test
  (testing "each --to format"
    (are [fmt expected] (= (str expected "\n") (text blue {:to fmt}))
      nil "#3498db"
      :hex "#3498db"
      :hex8 "#3498dbff"
      :rgb "rgb(52, 152, 219)"
      :rgba "rgba(52, 152, 219, 1)"
      :hsl "hsl(204.0719, 69.8745%, 53.1373%)"
      :hsv "hsv(204.0719, 76.2557%, 85.8824%)"
      :lab "lab(60.157 -6.096 -42.2295)"
      :oklab "oklab(0.6531 -0.0618 -0.1197)"
      :oklch "oklch(0.6531 0.1347 242.6867)"
      :name "teal"))
  (testing "kelvin, with and without a temperature"
    (is (= "6503K\n" (text (ct/color "#ffffff") {:to :kelvin})))
    (is (= "none\n" (text (ct/color "#ff0000") {:to :kelvin}))))
  (testing "translucent colors keep their alpha by default"
    (is (= "rgba(52, 152, 219, 0.5)\n" (text glass)))
    (is (= "#3498db\n" (text glass {:to :hex})))
    (is (= "#3498db80\n" (text glass {:to :hex8})))
    (is (= "#00000000\n" (text (ct/color 0 0 0 0) {:to :hex8}))))
  (testing "rounding options"
    (is (= "oklch(0.65 0.13 242.69)\n"
           (text blue {:to :oklch :precision 2})))
    (is (= "oklch(0.653 0.135 243)\n"
           (text blue {:to :oklch :significant 3})))))

(deftest text-layout-test
  (testing "sequences print one value per line"
    (is (= "#3498db\n#ffffff\n" (text [blue (ct/color "#fff")]))))
  (testing "nested sequences share a line"
    (is (= "#3498db #ffffff\n0.5\n"
           (text [[blue (ct/color "#fff")] [0.5]]))))
  (testing "maps align keys, indent nested maps and name nil"
    (is (= (str "ratio   3.15\n"
                "level   aa\n"
                "pass    false\n"
                "kelvin  none\n"
                "scale\n"
                "  50   #ffffff\n"
                "  500  #3498db\n")
           (text (array-map :ratio 3.15 :level :aa :pass false :kelvin nil
                            :scale (array-map :50 (ct/color "#fff")
                                              :500 blue))))))
  (testing "sequences of maps are separated by a blank line"
    (is (= "a  1\n\na  2\n" (text [{:a 1} {:a 2}]))))
  (testing "pinned formats ignore --to"
    (is (= "rgb(52, 152, 219)\n"
           (text (out/shown blue :rgb) {:to :hsl})))))

(deftest swatch-test
  (let [resolved (out/resolve blue {:format :text})]
    (is (= "\u001b[48;2;52;152;219m  \u001b[0m #3498db\n"
           (out/text resolved :truecolor)))
    (is (= "\u001b[48;5;68m  \u001b[0m #3498db\n"
           (out/text resolved :256)))
    (is (not (str/includes? (out/text resolved nil) "\u001b")))))

(deftest ansi-palette-test
  (testing "every fixed xterm color uses its exact RGB match"
    (doseq [[index rgb]
            (concat
             (for [r (range 6) g (range 6) b (range 6)
                   :let [levels [0 95 135 175 215 255]]]
               [(+ 16 (* 36 r) (* 6 g) b) (mapv levels [r g b])])
             (for [i (range 24)]
               [(+ 232 i) (vec (repeat 3 (+ 8 (* 10 i))))]))]
      (let [color (ct/color rgb)
            resolved (out/resolve color {:format :text})]
        (is (= (str "\u001b[48;5;" index "m  \u001b[0m " (ct/->hex color) "\n")
               (out/text resolved :256))
            (pr-str rgb))))))

(deftest json-test
  (testing "colors follow --to; numbers keep full precision"
    (is (= "\"#3498db\"\n" (out/json (out/resolve blue {:format :json}))))
    (is (= "[204.0719, 69.8745, 53.1373]\n"
           (out/json (out/resolve blue {:format :json :to :hsl
                                        :precision 4}))))
    (is (= "[0.653091517685353, 0.13470212300578396, 242.68666272850191]\n"
           (out/json (out/resolve blue {:format :json :to :oklch}))))
    (is (= "[0.65, 0.13, 242.69]\n"
           (out/json (out/resolve blue {:format :json :to :oklch
                                        :precision 2})))))
  (testing "objects span lines and keep their order"
    (is (= (str "{\n"
                "  \"ratio\": 3.15,\n"
                "  \"level\": \"aa\",\n"
                "  \"pass\": false,\n"
                "  \"kelvin\": null,\n"
                "  \"colors\": [\"#3498db\", \"rgba(52, 152, 219, 0.5)\"],\n"
                "  \"scale\": {\n"
                "    \"500\": \"#3498db\"\n"
                "  }\n"
                "}\n")
           (out/json
            (out/resolve
             (array-map :ratio 3.15 :level :aa :pass false :kelvin nil
                        :colors [blue glass] :scale {:500 blue})
             {:format :json})))))
  (testing "arrays of objects span lines; empty collections stay short"
    (is (= "[\n  {\n    \"a\": 1\n  },\n  {\n    \"a\": 2\n  }\n]\n"
           (out/json [{:a 1} {:a 2}])))
    (is (= "[]\n" (out/json [])))
    (is (= "{}\n" (out/json {}))))
  (testing "strings are escaped"
    (is (= "\"a\\\"b\\\\c\\n\\u0001\"\n" (out/json "a\"b\\c\n\u0001")))))

(deftest edn-test
  (testing "scalars and vectors of scalars stay on one line"
    (is (= "\"#3498db\"\n" (out/edn (out/resolve blue {:format :edn}))))
    (is (= "[204.0719 69.8745 53.1373]\n"
           (out/edn (out/resolve blue {:format :edn :to :hsl
                                       :precision 4})))))
  (testing "maps print one entry per line, nested ones aligned"
    (is (= (str "{:mode :light\n"
                " :primary \"#3498db\"\n"
                " :hsl [204.0719 69.8745 53.1373]\n"
                " :kelvin nil\n"
                " :scale {:50 \"#ffffff\"\n"
                "         :500 \"#3498db\"}}\n")
           (out/edn (out/resolve
                     (array-map :mode :light :primary blue
                                :hsl (out/shown blue :hsl) :kelvin nil
                                :scale (array-map :50 (ct/color "#fff")
                                                  :500 blue))
                     {:format :edn :precision 4})))))
  (testing "vectors of collections print one item per line"
    (is (= "[{:a 1\n  :b 2}\n {:a 3}]\n"
           (out/edn [(array-map :a 1 :b 2) {:a 3}])))
    (is (= "[[1 2]\n [3]]\n" (out/edn [[1 2] [3]]))))
  (testing "empty collections"
    (is (= "{}\n" (out/edn {})))
    (is (= "[]\n" (out/edn [])))))

(deftest css-test
  (is (= ":root {\n  --ct-primary: #3498db;\n  --ct-accent: oklch(1 0 0);\n}\n"
         (out/css (out/resolve
                   (array-map "--ct-primary" blue
                              "--ct-accent"
                              (out/shown (ct/color "#fff") :oklch))
                   {:format :css :precision 2})
                  ":root"))))

(deftest control-char-sanitization-test
  (testing "escape-control-chars neutralizes C0, DEL, and C1 while keeping UTF-8"
    (is (= "\\u0000\\u0009\\u000a\\u000d\\u001b[31m\\u001f\\u007f\\u0080\\u009b31m\\u009f"
           (out/escape-control-chars
            "\u0000\t\n\r\u001b[31m\u001f\u007f\u0080\u009b31m\u009f")))
    (is (= "café 色 🎨 #3498db"
           (out/escape-control-chars "café 色 🎨 #3498db"))))
  (testing "text escapes untrusted strings but preserves intentional ANSI swatches"
    (let [resolved (out/resolve (array-map :input "\u001b[31mMARKER\u001b[0m"
                                           :color blue)
                                {:format :text})
          plain-out (out/text resolved nil)
          ansi-out (out/text resolved :truecolor)]
      (is (not (str/includes? plain-out "\u001b")))
      (is (str/includes? plain-out "\\u001b[31mMARKER\\u001b[0m"))
      (is (str/includes? ansi-out "\\u001b[31mMARKER\\u001b[0m"))
      (is (str/includes? ansi-out "\u001b[48;2;52;152;219m  \u001b[0m #3498db"))))
  (testing "json escapes C0 codes only while edn escapes C0, DEL, and C1"
    (let [sample "\u0000\u001b\u001f\u007f\u0080\u009b\u009f"]
      (is (= "\"\\u0000\\u001b\\u001f\u007f\u0080\u009b\u009f\"\n"
             (out/json sample)))
      (is (= "\"\\u0000\\u001b\\u001f\\u007f\\u0080\\u009b\\u009f\"\n"
             (out/edn sample)))))
  (testing "edn escapes control characters and stays readable by EDN readers"
    (let [evil "\u0000\u001b[31mMARKER\u001b[0m\r\n\t\u007f\u0080\u009b31m\u009f café"
          data {:input evil :items [evil]}
          rendered (out/edn data)]
      (is (not (str/includes? rendered "\u001b")))
      (is (not (str/includes? rendered "\r")))
      (is (not (str/includes? rendered "\u007f")))
      (is (not (str/includes? rendered "\u009b")))
      (is (= data (reader/read-string rendered))))))
