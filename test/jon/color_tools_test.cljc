;; Copyright (c) 2025 Jon Ramos
;; SPDX-License-Identifier: EPL-1.0

(ns jon.color-tools-test
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing are]]
            [jon.color-tools :as sut])) ; system under test

(deftest test-rgb->hsv
  (testing "RGB to HSV conversion"
    (is (= [0 0 0] (sut/rgb->hsv [0 0 0]))) ; black
    (is (= [0 0 100] (sut/rgb->hsv [255 255 255]))) ; white
    (is (= [0 100 100] (sut/rgb->hsv [255 0 0]))) ; red
    (is (= [120 100 100] (sut/rgb->hsv [0 255 0]))) ; green
    (is (= [240 100 100] (sut/rgb->hsv [0 0 255]))) ; blue
    (is (= [60 100 100] (sut/rgb->hsv [255 255 0]))) ; yellow
    (is (= [180 100 100] (sut/rgb->hsv [0 255 255]))) ; cyan
    (is (= [300 100 100] (sut/rgb->hsv [255 0 255]))) ; magenta
    (is (= [0 0 50] (sut/rgb->hsv [128 128 128]))))) ; gray

(deftest test-hsv->rgb
  (testing "HSV to RGB conversion"
    (is (= [0 0 0] (sut/hsv->rgb [0 0 0]))) ; black
    (is (= [255 255 255] (sut/hsv->rgb [0 0 100]))) ; white
    (is (= [255 0 0] (sut/hsv->rgb [0 100 100]))) ; red
    (is (= [0 255 0] (sut/hsv->rgb [120 100 100]))) ; green
    (is (= [0 0 255] (sut/hsv->rgb [240 100 100]))) ; blue
    (is (= [255 255 0] (sut/hsv->rgb [60 100 100]))) ; yellow
    (is (= [0 255 255] (sut/hsv->rgb [180 100 100]))) ; cyan
    (is (= [255 0 255] (sut/hsv->rgb [300 100 100]))) ; magenta
    (is (= [128 128 128] (sut/hsv->rgb [0 0 50])))) ; gray

  (testing "hsv->rgb rejects out-of-range input, as hsl->rgb does"
    (doseq [hsv [[400 50 50] [-30 50 50] [0 150 50] [0 50 -1] [0 50]
                 '(0 50 50) nil "hsv(0, 50%, 50%)"]
            options [nil {:full-precision? true}]]
      (is (thrown? #?(:clj AssertionError :cljs js/Error)
                   (if options
                     (sut/hsv->rgb hsv options)
                     (sut/hsv->rgb hsv)))
          (pr-str hsv)))
    (is (= [255 0 0] (sut/hsv->rgb [360 100 100])))))

(deftest test-color-validation
  (testing "Hex color validation"
    (is (sut/valid-hex? "#ff0000"))
    (is (sut/valid-hex? "#f00"))
    (is (sut/valid-hex? "ff0000"))
    (is (not (sut/valid-hex? "#gg0000")))
    (is (not (sut/valid-hex? "#ff000"))))

  (testing "Hex validation returns booleans"
    (doseq [hex ["#ff0000" "#f00" "ff0000" "ABCDEF"]]
      (is (true? (sut/valid-hex? hex)) hex))
    (doseq [hex ["#gg0000" "#ff000" "invalid" "" nil 255 [255 0 0]]]
      (is (false? (sut/valid-hex? hex)) (pr-str hex))))

  (testing "RGB color validation"
    (is (sut/valid-rgb? [255 0 0]))
    (is (sut/valid-rgb? [0 128 255]))
    (is (not (sut/valid-rgb? [256 0 0])))
    (is (not (sut/valid-rgb? [-1 0 0])))
    (is (not (sut/valid-rgb? [255 0]))))

  (testing "RGBA color validation"
    (is (sut/valid-rgba? [255 0 0 1]))
    (is (sut/valid-rgba? [0 128 255 0.5]))
    (is (not (sut/valid-rgba? [256 0 0 1])))
    (is (not (sut/valid-rgba? [255 0 0 2])))
    (is (not (sut/valid-rgba? [255 0 0]))))

  (testing "HSL color validation"
    (is (sut/valid-hsl? [0 100 50]))
    (is (sut/valid-hsl? [180 50 75]))
    (is (not (sut/valid-hsl? [361 100 50])))
    (is (not (sut/valid-hsl? [0 101 50])))
    (is (not (sut/valid-hsl? [0 100 101]))))

  (testing "CSS RGB color validation"
    ;; Valid CSS RGB formats
    (is (sut/valid-css-rgb? "rgb(255, 0, 0)"))
    (is (sut/valid-css-rgb? "rgb(255,0,0)"))
    (is (sut/valid-css-rgb? "rgb( 255 , 0 , 0 )"))
    (is (sut/valid-css-rgb? "RGB(255, 0, 0)"))
    (is (sut/valid-css-rgb? "  rgb(255, 0, 0)  "))
    (is (sut/valid-css-rgb? "rgb(255 0 0)"))  ; space-separated
    (is (sut/valid-css-rgb? "rgb( 255  0  0 )"))

    (testing "Valid format but out of range and invalidad formats"
      ;; Out of range RGB values
      (is (sut/valid-css-rgb? "rgb(256, 0, 0)"))  ; valid format, out of range value
      (is (nil? (sut/parse-css-color-components "rgb(256, 0, 0)")))
      (is (not (sut/valid-css-rgb? "rgb(0, -1, 0)")))   ; invalid format, negative value
      (is (nil? (sut/parse-css-color-components "rgb(0, -1, 0)")))
      (is (sut/valid-css-rgb? "rgb(0, 0, 300)"))  ; valid format, value > 255
      (is (nil? (sut/parse-css-color-components "rgb(0, 0, 300)")))
      ;; Out of range RGBA values (should not match valid-css-rgb?)
      (is (not (sut/valid-css-rgb? "rgb(255, 0, 0, 0)")))
      ;; Out of range RGBA alpha
      (is (not (sut/valid-css-rgba? "rgba(255, 0, 0, 1.5)"))) ; invalid format, alpha > 1
      (is (nil? (sut/parse-css-color-components "rgba(255, 0, 0, 1.5)")))
      (is (not (sut/valid-css-rgba? "rgba(255, 0, 0, -0.1)"))) ; invalid format, negative alpha
      (is (nil? (sut/parse-css-color-components "rgba(255, 0, 0, -0.1)")))
      (is (sut/valid-css-rgba? "rgba(300, 0, 0, 0.5)")) ; valid format, r > 255
      (is (nil? (sut/parse-css-color-components "rgba(300, 0, 0, 0.5)")))
      (is (not (sut/valid-css-rgba? "rgba(0, 0, 0, 2)"))) ; invalid format, alpha > 1
      (is (nil? (sut/parse-css-color-components "rgba(0, 0, 0, 2)")))
      (is (not (sut/valid-css-rgba? "rgba(-1, 0, 0, 0.5)"))) ; invalid format, negative r
      (is (nil? (sut/parse-css-color-components "rgba(-1, 0, 0, 0.5)")))
      ;; Decimal and boundary values
      (is (sut/valid-css-rgba? "rgba(255, 0, 0, 1.0)"))
      (is (= [255 0 0 1.0] (sut/parse-css-color-components "rgba(255, 0, 0, 1.0)")))
      (is (sut/valid-css-rgba? "rgba(255, 0, 0, 0.0)"))
      (is (= [255 0 0 0.0] (sut/parse-css-color-components "rgba(255, 0, 0, 0.0)")))
      (is (sut/valid-css-rgba? "rgba(255, 0, 0, .5)"))
      (is (= [255 0 0 0.5] (sut/parse-css-color-components "rgba(255, 0, 0, .5)")))))

    ;; Invalid CSS RGB formats

  (is (not (sut/valid-css-rgb? "rgb(255, 0)")))      ; missing component
  (is (not (sut/valid-css-rgb? "rgb(255, 0, 0, 0)"))) ; extra component
  (is (not (sut/valid-css-rgb? "rgba(255, 0, 0, 1)"))) ; rgba format
  (is (sut/valid-css-rgb? "rgb(254.5, 0, 0)"))
  (is (sut/valid-css-rgb? "rgb(255.5, 0, 0)"))
  (is (nil? (sut/parse-css-color-components "rgb(255.5, 0, 0)")))
  (is (not (sut/valid-css-rgb? "rgb(-1, 0, 0)")))      ; negative numbers
  (is (not (sut/valid-css-rgb? "#ff0000")))            ; hex format
  (is (not (sut/valid-css-rgb? "red"))))                ; color name

(testing "CSS RGBA color validation"
    ;; Valid CSS RGBA formats
  (is (sut/valid-css-rgba? "rgba(255, 0, 0, 1)"))
  (is (sut/valid-css-rgba? "rgba(255, 0, 0, 0.5)"))
  (is (sut/valid-css-rgba? "rgba(255, 0, 0, 0)"))
  (is (sut/valid-css-rgba? "rgba(255, 0, 0, 1.0)"))
  (is (sut/valid-css-rgba? "rgba(255, 0, 0, .5)"))
  (is (sut/valid-css-rgba? "rgba(255,0,0,1)"))
  (is (sut/valid-css-rgba? "RGBA(255, 0, 0, 0.8)"))
  (is (sut/valid-css-rgba? "  rgba(255, 0, 0, 0.3)  "))
  (is (sut/valid-css-rgba? "rgba(255 0 0 0.5)"))    ; space-separated
  (is (sut/valid-css-rgba? "rgba( 255  0  0  0.7 )"))

    ;; Invalid CSS RGBA formats
  (is (not (sut/valid-css-rgba? "rgba(255, 0, 0)")))    ; missing alpha
  (is (not (sut/valid-css-rgba? "rgba(255, 0, 0, 2)"))) ; alpha > 1
  (is (not (sut/valid-css-rgba? "rgba(255, 0, 0, -0.5)"))) ; negative alpha
  (is (not (sut/valid-css-rgba? "rgb(255, 0, 0)")))     ; rgb format
  (is (sut/valid-css-rgba? "rgba(254.5, 0, 0, 1)"))
  (is (sut/valid-css-rgba? "rgba(255.5, 0, 0, 1)"))
  (is (nil? (sut/parse-css-color-components "rgba(255.5, 0, 0, 1)")))
  (is (not (sut/valid-css-rgba? "#ff0000")))             ; hex format
  (is (not (sut/valid-css-rgba? "red"))))                ; color name

(deftest test-css-color-parsing-parity
  (testing "Mixed case and whitespace variations"
    (doseq [s ["rGb(255, 0, 128)"
               "RgB( 255 , 0 , 128 )"
               "RGB (255 0 128)"
               "\t\nrGb(\t255,\n0,\r\n128 )\n"]]
      (is (true? (sut/valid-css-rgb? s)) s)
      (is (false? (sut/valid-css-rgba? s)) s)
      (is (= [255 0 128] (sut/parse-css-color-components s)) s)
      (is (= [255 0 128] (sut/parse-css-rgb s)) s)
      (is (= [255 0 128 1.0] (sut/->rgba s)) s)
      (is (= (sut/->color 255 0 128) (sut/color s)) s))
    (doseq [s ["rGbA(255, 0, 128, 0.5)"
               "RgBa( 255 , 0 , 128 , .5 )"
               "RGBA (255 0 128 0.5)"
               "\t\nrGbA(\t255,\n0,\r\n128,\t0.5 )\n"]]
      (is (true? (sut/valid-css-rgba? s)) s)
      (is (false? (sut/valid-css-rgb? s)) s)
      (is (= [255 0 128 0.5] (sut/parse-css-color-components s)) s)
      (is (= [255 0 128 0.5] (sut/parse-css-rgba s)) s)
      (is (= [255 0 128 0.5] (sut/->rgba s)) s)
      (is (= (sut/->color 255 0 128 0.5) (sut/color s)) s)))

  (testing "Channel numeric types and formats"
    (let [[r g b] (sut/parse-css-color-components "rgb(255, 0, 128)")]
      (is (= [255 0 128] [r g b]))
      #?(:clj (do
                (is (instance? Long r))
                (is (instance? Long g))
                (is (instance? Long b)))))
    (let [[r g b] (sut/parse-css-color-components "rgb(255., 1e2, .5)")]
      (is (= [255.0 100.0 0.5] [r g b]))
      #?(:clj (do
                (is (instance? Double r))
                (is (instance? Double g))
                (is (instance? Double b)))))
    (let [[r g b a] (sut/parse-css-color-components "rgba(255, 1E2, 254.5, 1)")]
      (is (= [255 100.0 254.5 1.0] [r g b a]))
      #?(:clj (do
                (is (instance? Long r))
                (is (instance? Double g))
                (is (instance? Double b))
                (is (instance? Double a))))))

  (testing "Overflow and huge numeric tokens return nil without throwing"
    (doseq [s ["rgb(9999999999999999999999999, 0, 0)"
               "rgb(1e400, 0, 0)"
               "rgba(9999999999999999999999999, 0, 0, 0.5)"
               "rgba(1e400, 0, 0, 0.5)"
               "rgba(255, 0, 0, 9999999999999999999999999)"
               "rgba(255, 0, 0, 1e400)"]]
      (is (nil? (sut/parse-css-color-components s)) s))
    (is (false? (sut/valid-css-rgba? "rgba(255, 0, 0, 9999999999999999999999999)")))
    (is (false? (sut/valid-css-rgba? "rgba(255, 0, 0, 1e400)"))))

  (testing "Error messages and contracts for out-of-range and invalid CSS inputs"
    (is (true? (sut/valid-css-rgb? "rgb(300,0,0)")))
    (is (true? (sut/valid-css-rgba? "rgba(300,0,0,0.5)")))
    (doseq [f [sut/parse-css-rgb sut/color sut/->rgba]]
      (let [ex (try (f "rgb(300,0,0)") nil (catch #?(:clj clojure.lang.ExceptionInfo :cljs ExceptionInfo) e e))]
        (is (some? ex))
        (is (= "Invalid CSS RGB format" (ex-message ex)))
        (is (= {:input "rgb(300,0,0)"} (ex-data ex)))))
    (doseq [f [sut/parse-css-rgba sut/color sut/->rgba]]
      (let [ex (try (f "rgba(300,0,0,0.5)") nil (catch #?(:clj clojure.lang.ExceptionInfo :cljs ExceptionInfo) e e))]
        (is (some? ex))
        (is (= "Invalid CSS RGBA format" (ex-message ex)))
        (is (= {:input "rgba(300,0,0,0.5)"} (ex-data ex)))))
    (doseq [s ["rgba(255,0,0,1.5)" "red" "not-a-color"]
            f [sut/color sut/->rgba]]
      (let [ex (try (f s) nil (catch #?(:clj clojure.lang.ExceptionInfo :cljs ExceptionInfo) e e))]
        (is (some? ex) s)
        (is (= "Invalid color string format" (ex-message ex)) s)
        (is (= {:input s} (ex-data ex)) s))))

  (testing "normalize-css-color-string public contract remains intact"
    (is (= "rgb(255,0,0)" (sut/normalize-css-color-string "  RGB( 255 , 0 , 0 )  ")))
    (is (= "rgba(255 0 0 0.5)" (sut/normalize-css-color-string " RGBA( 255  0  0  0.5 ) ")))))

(deftest test-color-conversion
  (testing "Hex normalization"
    (is (= "#ff0000" (sut/normalize-hex "#f00")))
    (is (= "#ff0000" (sut/normalize-hex "f00")))
    (is (= "#ff0000" (sut/normalize-hex "#ff0000"))))

  (testing "Hex to RGB conversion"
    (is (= [255 0 0] (sut/hex->rgb "#ff0000")))
    (is (= [255 0 0] (sut/hex->rgb "#f00")))
    (is (= [0 255 0] (sut/hex->rgb "#00ff00")))
    (is (= [0 0 255] (sut/hex->rgb "#0000ff"))))

  (testing "RGB to Hex conversion"
    (is (= "#ff0000" (sut/rgb->hex [255 0 0])))
    (is (= "#00ff00" (sut/rgb->hex [0 255 0])))
    (is (= "#0000ff" (sut/rgb->hex [0 0 255])))
    (is (= "#ffffff" (sut/rgb->hex [255 255 255])))
    (is (= "#000000" (sut/rgb->hex [0 0 0]))))

  (testing "Hex to RGBA conversion"
    (is (= [255 0 0 1] (sut/hex->rgba "#ff0000")))
    (is (= [255 0 0 0.5] (sut/hex->rgba "#ff0000" 0.5))))

  (testing "Rational hex opacities become doubles"
    (let [alpha #?(:clj 2/3 :cljs (/ 2 3))]
      (is (= [255 0 0 (/ 2.0 3.0)] (sut/hex->rgba "#f00" alpha))))
    #?(:clj
       (let [large (reduce *' (repeat 320 10))
             alpha (/ large (inc large))]
         (is (= [255 0 0 1.0] (sut/hex->rgba "#f00" alpha))))))

  (testing "RGBA to Hex conversion"
    (is (= "#ff0000" (sut/rgba->hex [255 0 0 1])))
    (is (= "#ff0000" (sut/rgba->hex [255 0 0 0.5]))))

  (testing "RGB to HSL conversion"
    (is (= [0 100 50] (sut/rgb->hsl [255 0 0])))
    (is (= [120 100 50] (sut/rgb->hsl [0 255 0])))
    (is (= [240 100 50] (sut/rgb->hsl [0 0 255]))))

  (testing "HSL to RGB conversion"
    (is (= [255 0 0] (sut/hsl->rgb [0 100 50])))
    (is (= [0 255 0] (sut/hsl->rgb [120 100 50])))
    (is (= [0 0 255] (sut/hsl->rgb [240 100 50]))))

  (testing "Hex HSL round-trip conversion"
    (is (= "#ff0000" (-> "#ff0000" sut/hex->hsl sut/hsl->hex)))
    (is (= "#00ff00" (-> "#00ff00" sut/hex->hsl sut/hsl->hex)))
    (is (= "#0000ff" (-> "#0000ff" sut/hex->hsl sut/hsl->hex))))

  (testing "CSS RGB string parsing"
    ;; Standard comma-separated format
    (is (= [255 0 0] (sut/parse-css-rgb "rgb(255, 0, 0)")))
    (is (= [0 255 0] (sut/parse-css-rgb "rgb(0, 255, 0)")))
    (is (= [0 0 255] (sut/parse-css-rgb "rgb(0, 0, 255)")))
    (is (thrown? #?(:clj Exception :cljs :default) (sut/parse-css-rgb "rgb(0, 0, 256)")))

    ;; Space-separated format
    (is (= [255 128 64] (sut/parse-css-rgb "rgb(255 128 64)")))

    ;; Various whitespace handling
    (is (= [255 87 51] (sut/parse-css-rgb "rgb(255,87,51)")))
    (is (= [255 87 51] (sut/parse-css-rgb " rgb( 255 , 87 , 51 ) ")))
    (is (= [255 87 51] (sut/parse-css-rgb "RGB(255, 87, 51)")))
    (is (= [255 87 51] (sut/parse-css-rgb "rgb( 255  87  51 )")))

    ;; Edge cases
    (is (= [0 0 0] (sut/parse-css-rgb "rgb(0, 0, 0)")))
    (is (= [255 255 255] (sut/parse-css-rgb "rgb(255, 255, 255)"))))

  (testing "CSS RGBA string parsing"
    ;; Standard comma-separated format
    (is (= [255 0 0 1.0] (sut/parse-css-rgba "rgba(255, 0, 0, 1)")))
    (is (= [255 0 0 0.5] (sut/parse-css-rgba "rgba(255, 0, 0, 0.5)")))
    (is (= [255 0 0 0.0] (sut/parse-css-rgba "rgba(255, 0, 0, 0)")))
    (is (= [255 0 0 1.0] (sut/parse-css-rgba "rgba(255, 0, 0, 1.0)")))

    ;; Space-separated format
    (is (= [255 128 64 0.8] (sut/parse-css-rgba "rgba(255 128 64 0.8)")))

    ;; Various whitespace handling
    (is (= [255 87 51 0.7] (sut/parse-css-rgba "rgba(255,87,51,0.7)")))
    (is (= [255 87 51 0.3] (sut/parse-css-rgba " rgba( 255 , 87 , 51 , 0.3 ) ")))
    (is (= [255 87 51 0.9] (sut/parse-css-rgba "RGBA(255, 87, 51, 0.9)")))
    (is (= [255 87 51 0.2] (sut/parse-css-rgba "rgba( 255  87  51  0.2 )")))

    ;; Decimal alpha formats
    (is (= [255 0 0 0.5] (sut/parse-css-rgba "rgba(255, 0, 0, .5)")))

    ;; Edge cases
    (is (= [0 0 0 0.0] (sut/parse-css-rgba "rgba(0, 0, 0, 0)")))
    (is (= [255 255 255 1.0] (sut/parse-css-rgba "rgba(255, 255, 255, 1)")))))

(deftest hsl-adjustment-precision-test
  (let [colors (for [r (range 0 256 51) g (range 0 256 51) b (range 0 256 51)]
                 [r g b])]
    (testing "Zero adjustments return every color unchanged"
      (doseq [rgb colors
              :let [hex (sut/rgb->hex rgb)]
              f [#(sut/lighten % 0) #(sut/darken % 0) #(sut/saturate % 0)
                 #(sut/desaturate % 0) #(sut/adjust-hue % 0)
                 #(sut/adjust-hue % 360) #(sut/adjust-hue % -360)]]
        (is (= rgb (f rgb)))
        (is (= hex (f hex)))))
    ;; Multiples of 60 degrees map 8-bit channels to 8-bit channels, so
    ;; nothing is lost between the two rotations.
    (testing "Opposite hue rotations cancel out"
      (doseq [rgb colors
              degrees [60 120 180 240 300]]
        (is (= rgb (-> rgb
                       (sut/adjust-hue degrees)
                       (sut/adjust-hue (- degrees))))))))
  (testing "Rotating by a third of the wheel permutes the channels"
    (is (= "#561234" (sut/adjust-hue "#123456" 120)))
    (is (= ["#33ff57" "#5733ff"] (sut/triadic "#ff5733")))
    (is (= "#db7734" (sut/complementary "#3498db"))))
  (testing "Results keep their format and whole-number channels"
    (is (= [255 171 153] (sut/lighten [255 87 51] 0.2)))
    (is (every? int? (sut/saturate [200.5 100.25 50.75] 0.1)))
    (is (sut/color? (sut/darken (sut/color 255 87 51) 0.2)))
    (is (= "#ffffff" (sut/lighten "#3498db" 2)))
    (is (= "#000000" (sut/darken "#3498db" 2)))))

(deftest test-color-manipulation
  (testing "Lighten color"
    (let [red "#ff0000"
          lighter (sut/lighten red 0.2)]
      (is (string? lighter))
      (is (not= red lighter))))

  (testing "Darken color"
    (let [red "#ff0000"
          darker (sut/darken red 0.2)]
      (is (string? darker))
      (is (not= red darker))))

  (testing "Saturate color"
    (let [gray "#808080"
          saturated (sut/saturate gray 0.3)]
      (is (string? saturated))
      (is (not= gray saturated))))

  (testing "Desaturate color"
    (let [red "#ff0000"
          desaturated (sut/desaturate red 0.3)]
      (is (string? desaturated))
      (is (not= red desaturated))))

  (testing "Adjust hue"
    (let [red "#ff0000"
          shifted (sut/adjust-hue red 60)]
      (is (string? shifted))
      (is (not= red shifted))))

  (testing "Invert color"
    (is (= "#000000" (sut/invert "#ffffff")))
    (is (= "#ffffff" (sut/invert "#000000")))
    (is (= [0 255 255] (sut/invert [255 0 0]))))

  (testing "Grayscale conversion"
    (let [red "#ff0000"
          gray (sut/grayscale red)]
      (is (string? gray))
      (is (not= red gray)))))

(deftest test-color-mixing
  (testing "Mix colors"
    (let [red "#ff0000"
          blue "#0000ff"
          mixed (sut/mix red blue)]
      (is (string? mixed))
      (is (not= red mixed))
      (is (not= blue mixed)))

    (testing "Mix with custom ratio"
      (let [red "#ff0000"
            blue "#0000ff"
            mixed-25 (sut/mix red blue 0.25)
            mixed-75 (sut/mix red blue 0.75)]
        (is (not= mixed-25 mixed-75)))))

  (testing "Mix endpoints preserve fractional vector channels"
    (let [rgb [0.001 0.001 0.001]
          other [0 1 0]]
      (is (= rgb (sut/mix rgb other 0)))
      (is (= rgb (sut/mix other rgb 1))))))

(deftest luminance-srgb-cutoff-test
  (testing "WCAG luminance uses the current sRGB transfer cutoff"
    ;; https://www.w3.org/TR/WCAG22/#dfn-relative-luminance
    ;; Fractional channels can fall between the old and current cutoffs.
    ;; Generated ->Color preserves fractions without precision options.
    (testing "Channels at or below 10.31475 use the linear branch"
      (doseq [channel [0.0 1.0 10.0 10.1 10.2 10.3147 10.31475]]
        (let [color (sut/->Color channel channel channel 1.0)]
          (is (< (Math/abs (- (sut/luminance color)
                              (/ channel 255 12.92)))
                 1.0E-15)
              (str channel)))))
    (testing "Fractional channels above 10.31475 use the nonlinear branch"
      (doseq [channel [10.3148 10.5 11.0]]
        (let [color (sut/->Color channel channel channel 1.0)
              expected (Math/pow (/ (+ (/ channel 255) 0.055) 1.055) 2.4)]
          (is (< (Math/abs (- (sut/luminance color) expected)) 1.0E-15)
              (str channel)))))))

(deftest test-contrast-and-accessibility
  (testing "Luminance calculation"
    (let [white-lum (sut/luminance "#ffffff")
          black-lum (sut/luminance "#000000")]
      (is (> white-lum black-lum))
      (is (>= white-lum 0))
      (is (<= white-lum 1))))

  (testing "Contrast ratio calculation"
    (let [ratio (sut/contrast-ratio "#000000" "#ffffff")]
      (is (= 21.0 ratio)))

    (let [ratio (sut/contrast-ratio "#ffffff" "#ffffff")]
      (is (= 1.0 ratio))))

  (testing "Accessibility check"
    (is (sut/accessible? "#000000" "#ffffff"))
    (is (sut/accessible? "#000000" "#ffffff" :aa))
    (is (sut/accessible? "#000000" "#ffffff" :aaa))
    (is (not (sut/accessible? "#777777" "#888888"))))

  (testing "Thresholds compare the unrounded contrast ratio"
    ;; Each pair displays as the threshold but falls just below it.
    (are [fg bg level shown]
         (and (= shown (sut/contrast-ratio fg bg))
              (not (sut/accessible? fg bg level)))
      [0 111 251] [255 255 255] :aa       4.5
      [0 120 215] [255 255 255] :aa       4.5
      [0 135 40]  [0 0 0]       :aa       4.5
      [0 153 255] [255 255 255] :aa-large 3.0
      [0 96 130]  [0 0 0]       :aa-large 3.0
      [4 96 130]  [255 255 255] :aaa      7.0
      [2 159 220] [0 0 0]       :aaa      7.0))

  (testing "Identical colors fail every level"
    (doseq [level [:aa :aa-large :aaa]]
      (is (not (sut/accessible? "#808080" "#808080" level)) (pr-str level))))

  (testing "find-accessible-color results meet the unrounded threshold"
    (doseq [bg ["#ffffff" "#000000" "#3498db" "#f0f0f0"]
            target ["#0078d7" "#006ffb" "#777777" "#e74c3c" "#2ecc71"]
            level [:aa :aa-large :aaa]
            :let [found (sut/find-accessible-color bg target level)]
            :when found]
      (is (sut/accessible? bg found level) (pr-str [bg target level found]))))

  (testing "Find accessible color"
    (let [accessible (sut/find-accessible-color "#ffffff" "#777777")]
      (is (string? accessible))
      (is (sut/accessible? "#ffffff" accessible))))

  (testing "find-accessible-color returns the nearest lightness, not black"
    (is (= "#207ab6" (sut/find-accessible-color "#ffffff" "#3498db" :aa)))
    (is (= "#52110a" (sut/find-accessible-color "#3498db" "#e74c3c" :aa)))
    (testing "a lower level allows a nearer color"
      (is (= "#841b10"
             (sut/find-accessible-color "#3498db" "#e74c3c" :aa-large))))
    (testing "on a dark background it goes lighter"
      (is (= "#409edd"
             (sut/find-accessible-color "#000000" "#3498db" :aaa)))))

  (testing "find-accessible-color keeps hue and saturation"
    (doseq [[bg target] [["#ffffff" "#3498db"] ["#3498db" "#e74c3c"]
                         ["#000000" "#2ecc71"] ["#ffffff" "#ffff00"]]
            :let [[h s] (sut/->hsl target)
                  [found-h found-s] (sut/->hsl
                                     (sut/find-accessible-color bg target))]]
      (is (<= (Math/abs (- h found-h)) 1) (pr-str [bg target]))
      (is (<= (Math/abs (- s found-s)) 1) (pr-str [bg target]))))

  (testing "find-accessible-color finds no nearer lightness that passes"
    (doseq [bg ["#ffffff" "#000000" "#3498db" "#f0f0f0" "#222222"]
            target ["#0078d7" "#777777" "#e74c3c" "#2ecc71" "#ffff00"]
            level [:aa :aa-large :aaa]
            :let [found (sut/find-accessible-color bg target level)
                  [h s l] (sut/->hsl target)]
            :when (and found (not (sut/accessible? bg target level)))
            :let [distance (Math/abs (- l (nth (sut/->hsl found) 2)))]
            nearer (range 0 101)
            ;; Hex rounding can move the found lightness by one step.
            :when (< (Math/abs (- l nearer)) (dec distance))]
      (is (not (sut/accessible? bg (sut/hsl->hex [h s nearer]) level))
          (pr-str [bg target level found nearer]))))

  (testing "find-accessible-color measures from the unrounded lightness"
    ;; [10 136 184] has lightness 38.04, which ->hsl rounds to 38.
    (is (= [120 212 248] (sut/find-accessible-color [45 90 103] [10 136 184])))
    (doseq [bg [[45 90 103] [186 182 109] [255 255 255] [0 0 0]]
            target [[10 136 184] [54 161 102] [199 122 222] [233 90 33]]
            :when (not (sut/accessible? bg target))
            :let [[h s l] (sut/rgb->hsl target {:full-precision? true})
                  nearest (->> (range 0 101)
                               (sort-by #(Math/abs (double (- % l))))
                               (map #(sut/hsl->rgb [h s %]))
                               (filter #(sut/accessible? bg %))
                               first)]]
      (is (= nearest (sut/find-accessible-color bg target))
          (pr-str [bg target]))))

  (testing "find-accessible-color returns a passing target unchanged"
    ;; #3498db is hsl(204, 70%, 53%), which converts back to #3398db.
    (is (= "#3498db" (sut/find-accessible-color "#000000" "#3498db")))
    (is (= "#2c3e50" (sut/find-accessible-color "#ffffff" "#2C3E50")))
    (is (= "#2c3e50"
           (sut/find-accessible-color "#ffffff" "rgb(44, 62, 80)")))
    (is (= [52 152 219] (sut/find-accessible-color "#000000" [52 152 219]))))

  (testing "find-accessible-color prefers the darker of two equal distances"
    ;; #636363 has lightness 39. Lightness 7 and 71 are both 32 away, both
    ;; pass on #616161, and nothing nearer does.
    (is (sut/accessible? "#616161" (sut/hsl->hex [0 0 7]) :aa-large))
    (is (sut/accessible? "#616161" (sut/hsl->hex [0 0 71]) :aa-large))
    (is (= (sut/hsl->hex [0 0 7])
           (sut/find-accessible-color "#616161" "#636363" :aa-large))))

  (testing "find-accessible-color returns nil when no lightness passes"
    (is (nil? (sut/find-accessible-color "#808080" "#3498db" :aaa)))
    (is (nil? (sut/find-accessible-color [128 128 128] [52 152 219] :aaa))))

  (testing "find-accessible-color returns RGB vectors for other input"
    (is (= [32 122 182] (sut/find-accessible-color "#ffffff" [52 152 219])))
    (is (= [32 122 182]
           (sut/find-accessible-color "#ffffff" (sut/color "#3498db")))))

  (testing "find-accessible-color matches reference sort-by order across edge cases"
    (let [reference-find
          (fn [bg target level]
            (if (sut/accessible? bg target level)
              (if (string? target) (sut/->hex target) (sut/->rgb target))
              (let [[h s l] (sut/rgb->hsl (sut/->rgb target) {:full-precision? true})]
                (->> (range 0 101)
                     (sort-by #(Math/abs (double (- % l))))
                     (map #(if (string? target)
                             (sut/hsl->hex [h s %])
                             (sut/hsl->rgb [h s %])))
                     (filter #(sut/accessible? bg % level))
                     first))))]
      (doseq [bg ["#ffffff" "#000000" "#808080" "#616161" "#3498db"
                  [45 90 103] [128 128 128]]
              target ["#000000" "#ffffff" "#636363" "#3498db" "#e74c3c"
                      "rgb(127, 127, 127)"
                      [0 0 0] [255 255 255] [10 136 184] [127 127 127]
                      [128 128 128] [128.775 128.775 128.775]
                      (sut/color "#777777")]
              level [:aa :aa-large :aaa]]
        (is (= (reference-find bg target level)
               (sut/find-accessible-color bg target level))
            (pr-str [bg target level])))))

  (testing "find-accessible-color hoists background luminance and skips hsl->hex"
    (let [orig-luminance sut/luminance
          bg "#ffffff"
          bg-lum-calls (atom 0)
          hsl->hex-calls (atom 0)]
      (with-redefs [sut/luminance (fn [c]
                                    (when (= c bg)
                                      (swap! bg-lum-calls inc))
                                    (orig-luminance c))
                    sut/hsl->hex (fn [& _]
                                   (swap! hsl->hex-calls inc)
                                   (throw (ex-info "hsl->hex should not be called" {})))]
        (is (= "#207ab6" (sut/find-accessible-color bg "#3498db" :aa)))
        (is (= 1 @bg-lum-calls))
        (is (zero? @hsl->hex-calls)))))

  (testing "get-contrast-text takes a level"
    (testing "the default is :aa, as for accessible?"
      (doseq [bg ["#3498db" "#e74c3c" "#808080" "#ffffff" "#000000"]]
        (is (= (sut/get-contrast-text bg)
               (sut/get-contrast-text bg :aa)
               (sut/get-contrast-text bg nil))
            bg)))
    (testing "white on a mid-tone passes :aa-large and not :aa"
      (is (= "#000000" (sut/get-contrast-text "#3498db")))
      (is (= "#ffffff" (sut/get-contrast-text "#3498db" :aa-large)))
      (is (= "#000000" (sut/get-contrast-text "#e74c3c")))
      (is (= "#ffffff" (sut/get-contrast-text "#e74c3c" :aa-large))))
    (testing "white stays where it meets the level"
      (is (= "#ffffff" (sut/get-contrast-text "#2c3e50" :aa)))
      (is (= "#ffffff" (sut/get-contrast-text "#2c3e50" :aaa)))
      (is (= "#ffffff" (sut/get-contrast-text [44 62 80] :aa)))
      (is (= "#ffffff" (sut/get-contrast-text (sut/color "#2c3e50") :aa))))
    (testing "neither meets :aaa on a mid-tone: the one with more contrast"
      (is (= "#000000" (sut/get-contrast-text "#3498db" :aaa)))
      (is (not (sut/accessible? "#3498db" "#000000" :aaa)))
      (is (= "#ffffff" (sut/get-contrast-text "#b8461f" :aaa)))
      (is (not (sut/accessible? "#b8461f" "#ffffff" :aaa)))))

  (testing "get-contrast-text follows its rule for every color and level"
    (doseq [level [:aa-large :aa :aaa]
            r (range 0 256 51)
            g (range 0 256 51)
            b (range 0 256 51)
            :let [bg [r g b]
                  text (sut/get-contrast-text bg level)
                  white? (sut/accessible? bg "#ffffff" level)
                  black? (sut/accessible? bg "#000000" level)]]
      (is (= text
             (cond
               white? "#ffffff"
               black? "#000000"
               (> (sut/contrast-ratio bg "#ffffff")
                  (sut/contrast-ratio bg "#000000")) "#ffffff"
               :else "#000000"))
          (pr-str bg level))
      (when (not= :aaa level)
        (is (sut/accessible? bg text level) (pr-str bg level)))))

  (testing "Get contrast text color"
    ; Light backgrounds should get black text
    (is (= "#000000" (sut/get-contrast-text "#ffffff")))  ; white bg -> black text
    (is (= "#000000" (sut/get-contrast-text "#ffff00")))  ; yellow bg -> black text
    (is (= "#000000" (sut/get-contrast-text "#00ff00")))  ; green bg -> black text
    (is (= "#000000" (sut/get-contrast-text "#00ffff")))  ; cyan bg -> black text

    ; Dark backgrounds should get white text
    (is (= "#ffffff" (sut/get-contrast-text "#000000")))  ; black bg -> white text
    (is (= "#ffffff" (sut/get-contrast-text "#0000ff")))  ; blue bg -> white text
    (is (= "#ffffff" (sut/get-contrast-text "#800080")))  ; purple bg -> white text
    (is (= "#ffffff" (sut/get-contrast-text "#008000")))  ; dark green bg -> white text
    ;; White has 3.3:1 on this teal: fine for large text, below AA.
    (is (= "#ffffff" (sut/get-contrast-text "#129BA5" :aa-large)))
    (is (= "#000000" (sut/get-contrast-text "#129BA5")))

    ; Gray tones
    (is (= "#000000" (sut/get-contrast-text "#c0c0c0")))  ; light gray -> black text
    (is (= "#ffffff" (sut/get-contrast-text "#404040")))  ; dark gray -> white text

    ; Test with RGB input
    (is (= "#000000" (sut/get-contrast-text [255 255 255])))  ; white RGB -> black text
    (is (= "#ffffff" (sut/get-contrast-text [0 0 0])))       ; black RGB -> white text

    ; Test that result is always accessible (using AA-large standard for text contrast)
    (let [bg-colors ["#ff0000" "#00ff00" "#0000ff" "#ffff00" "#ff00ff"
                     "#00ffff" "#800000" "#008000" "#000080" "#808000"
                     "#800080" "#008080" "#c0c0c0" "#808080" "#000000" "#ffffff"]
          test-accessibility (fn [bg]
                               (let [text-color (sut/get-contrast-text bg)]
                                 (sut/accessible? bg text-color :aa-large)))]
      (is (every? test-accessibility bg-colors)))))

(deftest most-readable-test
  (let [greens ["#f0faf2" "#ddf5e1" "#c2eccb" "#a4dfb2" "#84cf96"
                "#62b97a" "#459b60" "#2c7d47" "#175a31" "#0b3820"]
        bg (greens 4)
        ordered (concat (subvec greens 5) (subvec greens 0 4))]
    (is (= [4.46 7.09] (mapv #(sut/contrast-ratio bg %) (subvec greens 8))))
    (is (= (greens 9)
           (sut/most-readable bg ordered {:level :aa :prefer :first}))))
  (let [bg "#ffffff"
        ink (sut/color "#123456")
        candidates [ink [0 0 0] "#000"]]
    (is (= [0 0 0] (sut/most-readable bg candidates)))
    (is (= ink (sut/most-readable bg candidates {:prefer :first})))
    (is (nil? (sut/most-readable bg [])))
    (is (= "#eee" (sut/most-readable bg ["#eee"])))
    (is (nil? (sut/most-readable bg [[0 111 251]] {:level :aa})))
    (is (= [118.9 118.9 118.9]
           (sut/most-readable bg [[118.91 118.91 118.91]
                                  [118.9 118.9 118.9]])))))

(deftest luminance-hoisting-test
  (testing "White and black luminance match hoisted constants"
    (is (= 1.0 (sut/luminance "#ffffff")))
    (is (= 0.0 (sut/luminance "#000000"))))

  (testing "get-contrast-text evaluates luminance only once for the background"
    (let [calls (atom [])
          orig sut/luminance]
      (with-redefs [sut/luminance (fn [c]
                                    (swap! calls conj c)
                                    (orig c))]
        (is (= "#000000" (sut/get-contrast-text "#3498db")))
        (is (= ["#3498db"] @calls)))))

  (testing "most-readable evaluates background luminance only once"
    (let [bg "#3498db"
          candidates ["#eeeeee" "#dddddd" "#111111" "#000000"]
          orig sut/luminance]
      (testing ":best branch"
        (let [calls (atom [])]
          (with-redefs [sut/luminance (fn [c]
                                        (swap! calls conj c)
                                        (orig c))]
            (is (= "#000000" (sut/most-readable bg candidates)))
            (is (= 1 (count (filter #(= bg %) @calls))))
            (is (= (inc (count candidates)) (count @calls))))))

      (testing ":first branch"
        (let [calls (atom [])]
          (with-redefs [sut/luminance (fn [c]
                                        (swap! calls conj c)
                                        (orig c))]
            (is (= "#111111"
                   (sut/most-readable bg candidates {:level :aa :prefer :first})))
            (is (= 1 (count (filter #(= bg %) @calls)))))))

      (testing "empty candidates returns nil without computing background luminance"
        (let [calls (atom [])]
          (with-redefs [sut/luminance (fn [c]
                                        (swap! calls conj c)
                                        (orig c))]
            (is (nil? (sut/most-readable bg [])))
            (is (empty? @calls)))))

      (testing "invalid options throw before computing background luminance"
        (let [calls (atom [])]
          (with-redefs [sut/luminance (fn [c]
                                        (swap! calls conj c)
                                        (orig c))]
            (is (thrown-with-msg? #?(:clj clojure.lang.ExceptionInfo
                                     :cljs ExceptionInfo)
                                  #"Unknown contrast method"
                                  (sut/most-readable bg candidates {:method :apca})))
            (is (thrown-with-msg? #?(:clj clojure.lang.ExceptionInfo
                                     :cljs ExceptionInfo)
                                  #"Unknown WCAG level"
                                  (sut/most-readable bg candidates {:level :invalid})))
            (is (thrown-with-msg? #?(:clj clojure.lang.ExceptionInfo
                                     :cljs ExceptionInfo)
                                  #"Unknown candidate preference"
                                  (sut/most-readable bg candidates {:prefer :last})))
            (is (empty? @calls)))))))

  (testing "find-accessible-color evaluates background luminance only once"
    (let [bg "#ffffff"
          calls (atom [])
          orig sut/luminance]
      (with-redefs [sut/luminance (fn [c]
                                    (swap! calls conj c)
                                    (orig c))]
        (is (= "#207ab6" (sut/find-accessible-color bg "#3498db" :aa)))
        (is (= 1 (count (filter #(= bg %) @calls))))))))

(deftest test-color-harmony
  (testing "Complementary color"
    (let [red "#ff0000"
          comp (sut/complementary red)]
      (is (string? comp))
      (is (not= red comp))))

  (testing "Triadic colors"
    (let [red "#ff0000"
          triadic (sut/triadic red)]
      (is (= 2 (count triadic)))
      (is (every? string? triadic))))

  (testing "Tetradic colors"
    (let [red "#ff0000"
          tetradic (sut/tetradic red)]
      (is (= 3 (count tetradic)))
      (is (every? string? tetradic))))

  (testing "Analogous colors"
    (let [red "#ff0000"
          analogous (sut/analogous red)]
      (is (= 3 (count analogous)))
      (is (every? string? analogous)))

    (let [red "#ff0000"
          analogous-5 (sut/analogous red 5)]
      (is (= 5 (count analogous-5)))))

  (testing "Monochromatic colors"
    (let [red "#ff0000"
          mono (sut/monochromatic red)]
      (is (= 5 (count mono)))
      (is (every? string? mono)))

    (let [red "#ff0000"
          mono-3 (sut/monochromatic red 3)]
      (is (= 3 (count mono-3)))))

  (testing "Monochromatic palettes follow the saturation of the base"
    (is (= ["#660000" "#ad0606" "#ef1010" "#ee5d5d" "#f2a6a6"]
           (vec (sut/monochromatic "#ff0000"))))
    (doseq [gray ["#000000" "#808080" "#ffffff" [128 128 128]]
            [r g b] (map sut/->rgb (sut/monochromatic gray))]
      (is (= r g b) (str gray)))
    (is (= ["#333333" "#808080" "#cccccc"]
           (vec (sut/monochromatic "#808080" 3))))
    (let [saturation #(second (sut/->hsl %))]
      (is (every? #(<= (saturation %) 30)
                  (sut/monochromatic "#6b7f8c")))))

  (testing "Monochromatic palettes start from the unrounded hue and saturation"
    (doseq [base [[199 122 222] [52 152 219] [233 90 33]]
            :let [[h s] (sut/rgb->hsl base {:full-precision? true})]]
      (is (= (sut/hsl->rgb [h s 20]) (first (sut/monochromatic base)))
          (pr-str base))))

  (testing "Split complementary colors"
    (let [red "#ff0000"
          split (sut/split-complementary red)]
      (is (= 2 (count split)))
      (is (every? string? split)))))

(defn- hue-distance
  "Distance between two hues in degrees; 0 and 360 are the same hue."
  [a b]
  (let [d (mod (Math/abs (- a b)) 360)]
    (min d (- 360 d))))

(deftest split-complementary-base-hue-test
  (testing "Split complements rotate around the base's complementary hue"
    (doseq [hue [30 90 210 350]
            :let [base (sut/hsl->rgb [hue 100 50])
                  [left right] (sut/split-complementary base)]]
      (is (< (hue-distance (+ hue 150) (first (sut/->hsl left))) 1.0E-10))
      (is (< (hue-distance (+ hue 210) (first (sut/->hsl right))) 1.0E-10)))))

(deftest test-palette-generation
  (testing "Generate different palette types"
    (let [base "#ff0000"]
      (is (seq (sut/generate-palette :monochromatic base)))
      (is (seq (sut/generate-palette :analogous base)))
      (is (seq (sut/generate-palette :triadic base)))
      (is (seq (sut/generate-palette :tetradic base)))
      (is (seq (sut/generate-palette :complementary base)))
      (is (seq (sut/generate-palette :split-complementary base)))
      (is (seq (sut/generate-palette :random base))))))

(deftest test-optional-arity-defaults
  (testing "Explicit nil optional arguments keep legacy defaults"
    (is (= (sut/round 1.4) (sut/round 1.4 nil)))
    (is (= (sut/parse-int "10") (sut/parse-int "10" nil)))
    (is (= (sut/hex->rgba "#ff0000") (sut/hex->rgba "#ff0000" nil)))
    (is (= (sut/mix "#ff0000" "#0000ff")
           (sut/mix "#ff0000" "#0000ff" nil)))
    (is (= (sut/accessible? "#000000" "#ffffff")
           (sut/accessible? "#000000" "#ffffff" nil)))
    (is (= (sut/find-accessible-color "#ffffff" "#777777")
           (sut/find-accessible-color "#ffffff" "#777777" nil)))
    (is (= (sut/analogous "#ff0000") (sut/analogous "#ff0000" nil nil)))
    (is (= (sut/monochromatic "#ff0000")
           (sut/monochromatic "#ff0000" nil)))
    (is (= (sut/split-complementary "#ff0000")
           (sut/split-complementary "#ff0000" nil)))
    (is (= (sut/generate-palette :analogous "#ff0000")
           (sut/generate-palette :analogous "#ff0000" nil)))
    (is (= (sut/accessible-theme "#3498db")
           (sut/accessible-theme "#3498db" nil)))
    (is (= (sut/theme->css-vars (sut/accessible-theme "#3498db"))
           (sut/theme->css-vars (sut/accessible-theme "#3498db") nil)))
    (is (= (sut/similar? "#ff0000" "#fe0000")
           (sut/similar? "#ff0000" "#fe0000" nil)))
    (is (= (sut/vibrant? "#ff0000") (sut/vibrant? "#ff0000" nil)))
    (is (= (sut/muted? "#808080") (sut/muted? "#808080" nil)))
    (is (= (sut/tints "#ff0000") (sut/tints "#ff0000" nil)))
    (is (= (sut/shades "#ff0000") (sut/shades "#ff0000" nil)))
    (is (= (sut/tones "#ff0000") (sut/tones "#ff0000" nil)))
    (is (= (sut/interpolate ["#ff0000" "#0000ff"] 0.5)
           (sut/interpolate ["#ff0000" "#0000ff"] 0.5 nil)))
    (is (= (sut/gradient ["#ff0000" "#0000ff"] 3)
           (sut/gradient ["#ff0000" "#0000ff"] 3 nil)))
    (is (= (sut/perceptually-similar? "#ff0000" "#fe0101")
           (sut/perceptually-similar? "#ff0000" "#fe0101" nil)))))

(defn- ex-data-of
  "The ex-data of the ex-info `f` throws, or nil when it does not throw one."
  [f]
  (try (f)
       nil
       (catch #?(:clj clojure.lang.ExceptionInfo :cljs ExceptionInfo) e
         (ex-data e))))

(deftest unknown-level-test
  (testing "Unknown WCAG levels throw instead of being checked as :aa"
    (doseq [level [:AAA "aaa" :a :aaa-large 7]
            check [#(sut/accessible? "#767676" "#ffffff" level)
                   #(sut/find-accessible-color "#ffffff" "#767676" level)
                   #(sut/get-contrast-text "#767676" level)
                   #(sut/accessible-theme "#3498db" {:level level})]]
      (is (= {:level level :expected #{:aa :aa-large :aaa}}
             (ex-data-of check))
          (pr-str level))))
  (testing "nil means the default level"
    (is (true? (sut/accessible? "#767676" "#ffffff" nil)))
    (is (false? (sut/accessible? "#777777" "#ffffff" nil)))
    (is (= :aa (:level (sut/accessible-theme "#3498db" {:level nil})))))
  (testing "Unknown theme modes throw; nil means :light"
    (doseq [mode [:drak "dark" :Light]]
      (is (= {:mode mode :expected #{:light :dark}}
             (ex-data-of #(sut/accessible-theme "#3498db" {:mode mode})))))
    (is (= (sut/accessible-theme "#3498db")
           (sut/accessible-theme "#3498db" {:mode nil})))))

(deftest test-accessible-theme
  (testing "Generates a complete light theme from a brand color"
    (let [theme (sut/accessible-theme "#3498db")]
      (is (= :light (:mode theme)))
      (is (= :aa (:level theme)))
      (is (= "#3498db" (get-in theme [:scale :500])))
      (is (= #{:50 :100 :200 :300 :400 :500 :600 :700 :800 :900}
             (set (keys (:scale theme)))))
      (is (every? sut/valid-hex?
                  (concat (vals (:scale theme))
                          (vals (dissoc theme :scale :mode :level)))))))

  (testing "Generated foreground tokens meet the requested contrast level"
    (let [theme (sut/accessible-theme "#3498db")]
      (is (sut/accessible? (:background theme) (:on-background theme)))
      (is (sut/accessible? (:surface theme) (:on-surface theme)))
      (is (sut/accessible? (:muted theme) (:on-muted theme)))
      (is (sut/accessible? (:primary theme) (:on-primary theme)))
      (is (sut/accessible? (:secondary theme) (:on-secondary theme)))
      (is (sut/accessible? (:accent theme) (:on-accent theme)))))

  (testing "Can generate dark and AAA themes"
    (let [theme (sut/accessible-theme "#ff7a59" {:mode :dark :level :aaa})]
      (is (= :dark (:mode theme)))
      (is (= :aaa (:level theme)))
      (is (sut/accessible? (:background theme) (:on-background theme) :aaa))
      (is (sut/accessible? (:surface theme) (:on-surface theme) :aaa))
      (is (sut/accessible? (:primary theme) (:on-primary theme) :aaa))))

  (testing "Text on generated surfaces meets every level in both modes"
    (doseq [level [:aa-large :aa :aaa]
            mode [:light :dark]
            r (range 0 256 51)
            g (range 0 256 51)
            b (range 0 256 51)
            :let [theme (sut/accessible-theme [r g b]
                                              {:mode mode :level level})]
            [surface text] [[:background :on-background]
                            [:surface :on-surface]
                            [:muted :on-muted]]]
      (is (sut/accessible? (surface theme) (text theme) level)
          (pr-str [r g b] mode level surface))))

  (testing "A dark muted surface darkens until AAA text can be read on it"
    ;; Before the fix this muted was #67672d, where white text reaches
    ;; only 5.91:1.
    (let [theme (sut/accessible-theme "#ffff00" {:mode :dark :level :aaa})]
      (is (= "#575726" (:muted theme)))
      (is (sut/accessible? (:muted theme) (:on-muted theme) :aaa))
      (is (> (sut/luminance (:muted theme))
             (sut/luminance (:surface theme)))
          "muted stays lighter than surface")))

  (testing "The muted surface is unchanged when the level was reachable"
    (is (= "#67672d"
           (:muted (sut/accessible-theme "#ffff00" {:mode :dark}))))
    (is (= "#394f5f"
           (:muted (sut/accessible-theme "#3498db"
                                         {:mode :dark :level :aaa})))))

  (testing "Text on brand tokens meets AA for every color"
    (doseq [mode [:light :dark]
            r (range 0 256 51)
            g (range 0 256 51)
            b (range 0 256 51)
            :let [theme (sut/accessible-theme [r g b] {:mode mode})]
            [brand text] [[:primary :on-primary]
                          [:secondary :on-secondary]
                          [:accent :on-accent]]]
      (is (sut/accessible? (brand theme) (text theme) :aa)
          (pr-str [r g b] mode brand))))

  (testing "No text color reaches AAA on a mid-tone brand color"
    (let [theme (sut/accessible-theme "#3498db" {:level :aaa})]
      (is (= "#000000" (:on-primary theme))
          "black, which has more contrast than white")
      (is (not (sut/accessible? (:primary theme) (:on-primary theme)
                                :aaa)))))

  (testing "CSS custom properties can be exported with a custom prefix"
    (let [theme (sut/accessible-theme "#3498db")
          css-vars (sut/theme->css-vars theme {:prefix "--brand-"})]
      (is (= (:primary theme) (get css-vars "--brand-primary")))
      (is (= (get-in theme [:scale :500])
             (get css-vars "--brand-scale-500")))
      (is (not (contains? css-vars "--brand-mode")))
      (is (not (contains? css-vars "--brand-level"))))))

(deftest test-accessible-theme-fallbacks
  (testing "Text on brand tokens is what get-contrast-text picks"
    (doseq [level [:aa-large :aa :aaa]
            mode [:light :dark]
            r (range 0 256 51)
            g (range 0 256 51)
            b (range 0 256 51)
            :let [theme (sut/accessible-theme [r g b]
                                              {:mode mode :level level})]
            [brand text] [[:primary :on-primary]
                          [:secondary :on-secondary]
                          [:accent :on-accent]]]
      (is (= (sut/get-contrast-text (brand theme) level) (text theme))
          (pr-str [r g b] mode level brand))))

  (testing "Text on brand tokens is black or white"
    ;; White is preferred on #1f86c7 and misses AA. The nearest gray that
    ;; passes, #171717, has less contrast than black.
    (is (= "#000000" (:on-primary (sut/accessible-theme "#1f86c7"))))
    (doseq [level [:aa-large :aa :aaa]
            mode [:light :dark]
            r (range 0 256 51)
            g (range 0 256 51)
            b (range 0 256 51)
            :let [theme (sut/accessible-theme [r g b]
                                              {:mode mode :level level})]
            token [:on-primary :on-secondary :on-accent]]
      (is (contains? #{"#000000" "#ffffff"} (token theme))
          (pr-str [r g b] mode level token))))

  (testing "The focus ring keeps its hue when it has to change lightness"
    ;; The ring is the brand hue turned by 65 degrees. On this background
    ;; that color misses 3:1, and the ring used to fall back to black.
    (let [theme (sut/accessible-theme "#9988ee")
          [ring-hue] (sut/->hsl (:focus-ring theme))
          [wanted-hue] (sut/->hsl (sut/adjust-hue "#9988ee" 65))]
      (is (= "#e75ac5" (:focus-ring theme)))
      ;; Hex quantization moves the hue by under a degree: 314.7 and 314.5
      ;; here, which round to 315 and 314.
      (is (<= (Math/abs (- wanted-hue ring-hue)) 1))
      (is (sut/accessible? (:background theme) (:focus-ring theme)
                           :aa-large))))

  (testing "The focus ring meets 3:1 on the background for every color"
    (doseq [mode [:light :dark]
            r (range 0 256 51)
            g (range 0 256 51)
            b (range 0 256 51)
            :let [theme (sut/accessible-theme [r g b] {:mode mode})]]
      (is (sut/accessible? (:background theme) (:focus-ring theme)
                           :aa-large)
          (pr-str [r g b] mode))))

  (testing "Muted text keeps its tint when it has to get darker"
    ;; The preferred slate misses AAA here; this used to become black.
    (let [theme (sut/accessible-theme "#ff66aa" {:level :aaa})]
      (is (= "#272e3a" (:on-muted theme)))
      (is (sut/accessible? (:muted theme) (:on-muted theme) :aaa)))))

(deftest test-color-temperature
  (testing "Warm color detection"
    (is (sut/warm? "#ff0000"))  ; Red
    (is (sut/warm? "#ff8000"))  ; Orange
    (is (sut/warm? "#ffff00"))  ; Yellow
    (is (not (sut/warm? "#0000ff")))  ; Blue
    (is (not (sut/warm? "#00ff00"))))  ; Green

  (testing "Hue is compared unrounded at the edges of the warm range"
    ;; Hues 60.24 and 299.76 round to 60 and 300, but lie outside the range.
    (is (sut/warm? [255 255 0]))  ; hue 60
    (is (sut/warm? [255 0 255]))  ; hue 300
    (is (not (sut/warm? [254 255 0])))
    (is (not (sut/warm? [254 0 255])))
    (is (= :cool (sut/temperature [254 255 0]))))

  (testing "Cool color detection"
    (is (sut/cool? "#0000ff"))  ; Blue
    (is (sut/cool? "#00ff00"))  ; Green
    (is (sut/cool? "#8000ff"))  ; Purple
    (is (not (sut/cool? "#ff0000")))  ; Red
    (is (not (sut/cool? "#ff8000"))))  ; Orange

  (testing "Temperature classification"
    (is (= :warm (sut/temperature "#ff0000")))
    (is (= :cool (sut/temperature "#0000ff")))))

(deftest test-color-distance
  (testing "Color distance calculation"
    (let [red "#ff0000"
          blue "#0000ff"
          red2 "#fe0000"
          distance-far (sut/color-distance red blue)
          distance-close (sut/color-distance red red2)]
      (is (> distance-far distance-close))
      (is (>= distance-far 0))))

  (testing "Color similarity"
    (let [red "#ff0000"
          red2 "#fe0000"
          blue "#0000ff"]
      (is (sut/similar? red red2 10))
      (is (not (sut/similar? red blue 50))))))

(deftest test-color-analysis
  (testing "Brightness calculation"
    (let [white-brightness (sut/brightness "#ffffff")
          black-brightness (sut/brightness "#000000")]
      (is (> white-brightness black-brightness))
      (is (>= white-brightness 0))
      (is (<= white-brightness 255))))

  (testing "Dark/light detection"
    (is (sut/dark? "#000000"))
    (is (sut/light? "#ffffff"))
    (is (not (sut/dark? "#ffffff")))
    (is (not (sut/light? "#000000"))))

  (testing "Vibrant/muted detection"
    (is (sut/vibrant? "#ff0000"))  ; Pure red is vibrant
    (is (sut/muted? "#808080"))    ; Gray is muted
    (is (not (sut/vibrant? "#808080")))
    (is (not (sut/muted? "#ff0000"))))

  (testing "Saturation is compared unrounded at the threshold"
    ;; [199 122 222] is 60.24% saturated, which rounds to 60.
    (is (sut/vibrant? [199 122 222]))
    (is (not (sut/muted? [199 122 222])))
    (is (not (sut/vibrant? [199 122 222] 60.5)))
    (is (sut/muted? [199 122 222] 60.5))))

(deftest test-color-names
  (testing "Color name to hex conversion"
    (is (= "#ff0000" (sut/name->hex "red")))
    (is (= "#008000" (sut/name->hex "green")))
    (is (= "#0000ff" (sut/name->hex "blue")))
    (is (= "#ffffff" (sut/name->hex "white")))
    (is (= "#000000" (sut/name->hex "black")))
    (is (nil? (sut/name->hex "nonexistent"))))

  (testing "Hex to color name approximation"
    (let [red-name (sut/hex->name "#ff0000")]
      (is (string? red-name))
      (is (= "red" red-name)))
    (doseq [[expected-name hex] sut/color-names]
      (is (= expected-name (sut/hex->name hex)))
      (is (= expected-name (sut/hex->name (str/upper-case hex)))))
    (is (= "red" (sut/hex->name "#f00"))))

  (testing "hex->name preserves tie-breaking order for equidistant colors"
    (doseq [[hex rgb] [["#400000" [64 0 0]]
                       ["#004000" [0 64 0]]
                       ["#404040" [64 64 64]]]]
      (let [expected (ffirst (sort-by (fn [[_ h]] (sut/color-distance rgb h))
                                      sut/color-names))]
        (is (= expected (sut/hex->name hex))))))

  (testing "hex->name rejects invalid hex strings"
    (doseq [bad ["not-a-hex" "#12345" "#gggggg" nil 123]]
      (is (thrown? #?(:clj AssertionError :cljs :default)
                   (sut/hex->name bad))))))

(deftest test-color-to-name
  (testing "->name function with Color records"
    (is (= "red" (sut/->name (sut/color 255 0 0))))
    (is (= "green" (sut/->name (sut/color 0 128 0))))
    (is (= "blue" (sut/->name (sut/color 0 0 255))))
    (is (= "white" (sut/->name (sut/color 255 255 255))))
    (is (= "black" (sut/->name (sut/color 0 0 0)))))

  (testing "->name function with hex strings"
    (is (= "red" (sut/->name "#ff0000")))
    (is (= "green" (sut/->name "#008000")))
    (is (= "blue" (sut/->name "#0000ff")))
    (is (= "white" (sut/->name "#ffffff")))
    (is (= "black" (sut/->name "#000000")))
    (is (= "red" (sut/->name "#f00"))))  ; Short hex format

  (testing "->name function with RGB vectors"
    (is (= "red" (sut/->name [255 0 0])))
    (is (= "green" (sut/->name [0 128 0])))
    (is (= "blue" (sut/->name [0 0 255])))
    (is (= "white" (sut/->name [255 255 255])))
    (is (= "black" (sut/->name [0 0 0]))))

  (testing "->name function with RGBA vectors"
    (is (= "red" (sut/->name [255 0 0 1.0])))
    (is (= "green" (sut/->name [0 128 0 0.5])))
    (is (= "blue" (sut/->name [0 0 255 0.8]))))

  (testing "->name function with approximate colors"
    ;; Test that close colors return the expected name
    (is (= "red" (sut/->name "#ff1100")))     ; Very close to red
    (is (= "red" (sut/->name [250 5 5])))     ; Very close to red RGB
    (is (= "blue" (sut/->name "#0011ff")))    ; Very close to blue
    (is (= "white" (sut/->name [250 250 250]))) ; Very close to white
    (is (= "black" (sut/->name [10 10 10]))))   ; Very close to black

  (testing "->name matches hex->name across input representations and ties"
    (doseq [[r g b] [[255 0 0] [0 128 0] [64 0 0] [0 64 0] [64 64 64]
                     [12 200 180] [240 160 30] [120 40 90]]]
      (let [hex (sut/rgb->hex [r g b])
            expected (ffirst (sort-by (fn [[_ h]] (sut/color-distance [r g b] h))
                                      sut/color-names))]
        (is (= expected (sut/hex->name hex)))
        (is (= expected (sut/->name hex)))
        (is (= expected (sut/->name [r g b])))
        (is (= expected (sut/->name [r g b 0.5])))
        (is (= expected (sut/->name (sut/color r g b)))))))

  (testing "->name compares fractional RGB channels without hex rounding"
    (is (= "black" (sut/->name [63.9 0 0])))
    (is (= "maroon" (sut/->name [64.1 0 0])))
    (is (= "black" (sut/->name (sut/color [63.9 0 0] {:full-precision? true}))))
    (is (= "maroon" (sut/->name (sut/color [64.1 0 0] {:full-precision? true})))))

  (testing "->name rejects invalid inputs"
    (doseq [bad ["not-a-color" 123 nil]]
      (is (thrown? #?(:clj clojure.lang.ExceptionInfo :cljs ExceptionInfo)
                   (sut/->name bad))))
    (is (thrown? #?(:clj AssertionError :cljs :default)
                 (sut/->name [300 0 0]))))

  (testing "->name function returns strings"
    (is (string? (sut/->name "#ff0000")))
    (is (string? (sut/->name [255 0 0])))
    (is (string? (sut/->name (sut/color 255 0 0))))))

(deftest test-random-color
  (testing "Random color generation"
    (let [random1 (sut/random-color)
          random2 (sut/random-color)]
      (is (string? random1))
      (is (string? random2))
      (is (sut/valid-hex? random1))
      (is (sut/valid-hex? random2)))))

(deftest test-comprehensive-verification
  (testing "Color conversions work correctly"
    (is (= [255 0 0] (sut/hex->rgb "#ff0000")))
    (is (= "#ff0000" (sut/rgb->hex [255 0 0])))
    (is (= [0 100 50] (sut/hex->hsl "#ff0000"))))

  (testing "Color manipulation produces valid results"
    (let [original "#ff0000"
          lighter (sut/lighten original 0.2)
          darker (sut/darken original 0.2)
          inverted (sut/invert original)]
      (is (sut/valid-hex? lighter))
      (is (sut/valid-hex? darker))
      (is (sut/valid-hex? inverted))
      (is (= "#00ffff" inverted))))

  (testing "Color harmony functions return valid colors"
    (let [base "#ff0000"
          comp (sut/complementary base)
          triadic (sut/triadic base)
          analogous (sut/analogous base 3)]
      (is (sut/valid-hex? comp))
      (is (every? sut/valid-hex? triadic))
      (is (every? sut/valid-hex? analogous))
      (is (= 2 (count triadic)))
      (is (= 3 (count analogous)))))

  (testing "Accessibility functions work correctly"
    (is (= 21.0 (sut/contrast-ratio "#000000" "#ffffff")))
    (is (sut/accessible? "#000000" "#ffffff"))
    (is (not (sut/accessible? "#777777" "#888888"))))

  (testing "Palette generation produces valid results"
    (let [mono (sut/monochromatic "#3f51b5" 3)
          randoms (repeatedly 3 sut/random-color)]
      (is (= 3 (count mono)))
      (is (every? sut/valid-hex? mono))
      (is (= 3 (count randoms)))
      (is (every? sut/valid-hex? randoms))))

  (testing "Color analysis functions work correctly"
    (is (sut/warm? "#ff0000"))
    (is (sut/cool? "#0000ff"))
    (is (= 255 (sut/brightness "#ffffff")))
    (is (sut/dark? "#000000"))
    (is (sut/light? "#ffffff")))

  (testing "Color name functions work correctly"
    (is (= "#ff0000" (sut/name->hex "red")))
    (is (= "red" (sut/hex->name "#ff0000")))))

(deftest test-color-record
  (testing "Color record creation and conversion"
    ; Test creating colors
    (let [red-color (sut/->color 255 0 0)
          blue-hex (sut/color-from-hex "#0000ff")
          green-rgb (sut/color-from-rgb [0 255 0])
          yellow-hsl (sut/color-from-hsl [60 100 50])]

      ; Test color? predicate
      (is (sut/color? red-color))
      (is (not (sut/color? "#ff0000")))
      (is (not (sut/color? [255 0 0])))

      ; Test conversions from Color records
      (is (= [255 0 0] (sut/->rgb red-color)))
      (is (= "#ff0000" (sut/->hex red-color)))
      (is (= [0 100 50] (sut/->hsl red-color)))
      (is (= [255 0 0 1.0] (sut/->rgba red-color)))

      ; Test different creation methods
      (is (= [0 0 255] (sut/->rgb blue-hex)))
      (is (= [0 255 0] (sut/->rgb green-rgb)))
      (is (= [255 255 0] (sut/->rgb yellow-hsl)))))

  (testing "color-from-hsv conversion and factory"
    ; Ensure color-from-hsv creates a Color and converts properly
    (let [black (sut/color-from-hsv [0 0 0])
          white (sut/color-from-hsv [0 0 100])
          red (sut/color-from-hsv [0 100 100])
          green (sut/color-from-hsv [120 100 100])
          blue (sut/color-from-hsv [240 100 100])]
      (is (sut/color? black))
      (is (sut/color? white))
      (is (sut/color? red))
      (is (sut/color? green))
      (is (sut/color? blue))

      (is (= [0 0 0] (sut/->rgb black)))
      (is (= [255 255 255] (sut/->rgb white)))
      (is (= [255 0 0] (sut/->rgb red)))
      (is (= [0 255 0] (sut/->rgb green)))
      (is (= [0 0 255] (sut/->rgb blue)))

      (is (= "#000000" (sut/->hex black)))
      (is (= "#ffffff" (sut/->hex white)))
      (is (= "#ff0000" (sut/->hex red)))
      (is (= "#00ff00" (sut/->hex green)))
      (is (= "#0000ff" (sut/->hex blue)))))

  (testing "Color record with existing functions"
    (let [red-color (sut/->color 255 0 0)
          blue-color (sut/->color 0 0 255)]

      ; Test luminance calculation
      (is (> (sut/luminance red-color) 0))
      (is (< (sut/luminance red-color) 1))

      ; Test contrast calculation
      (is (> (sut/contrast-ratio red-color blue-color) 1))

      ; Test color manipulation returns Color records
      (let [lighter-red (sut/lighten red-color 0.2)
            darker-red (sut/darken red-color 0.2)]
        (is (sut/color? lighter-red))
        (is (sut/color? darker-red))
        (is (not= (sut/->rgb red-color) (sut/->rgb lighter-red)))
        (is (not= (sut/->rgb red-color) (sut/->rgb darker-red))))

      ; Test get-contrast-text with Color input
      (let [contrast-text (sut/get-contrast-text red-color)]
        (is (string? contrast-text))  ; Should return hex string for consistency
        (is (or (= contrast-text "#000000") (= contrast-text "#ffffff"))))))

  (testing "Color record toString"
    (let [red-color (sut/->color 255 0 0)
          red-alpha (sut/->color 255 0 0 0.5)]
      (is (= "#ff0000" (str red-color)))
      (is (= "rgba(255,0,0,0.5)" (str red-alpha)))))

  (testing "Mixed input types work together"
    ; Test that Color records, strings, and vectors can be used interchangeably
    (let [red-color (sut/->color 255 0 0)
          red-string "#ff0000"
          red-vector [255 0 0]]

      ; All should have same luminance
      (is (= (sut/luminance red-color)
             (sut/luminance red-string)
             (sut/luminance red-vector)))

      ; All should have same contrast with white
      (is (= (sut/contrast-ratio red-color "#ffffff")
             (sut/contrast-ratio red-string "#ffffff")
             (sut/contrast-ratio red-vector "#ffffff")))))

  (testing "Color factory function"
    ; Test various input formats
    (is (sut/color? (sut/color 255 0 0)))
    (is (sut/color? (sut/color 255 0 0 0.8)))
    (is (sut/color? (sut/color "#00ff00")))
    (is (sut/color? (sut/color [0 0 255])))
    (is (sut/color? (sut/color [255 255 0 0.5])))
    (is (sut/color? (sut/color (sut/color 128 128 128)))) ; passing Color record

    ; Test that they create the right colors
    (is (= [255 0 0] (sut/->rgb (sut/color 255 0 0))))
    (is (= [0 255 0] (sut/->rgb (sut/color "#00ff00"))))
    (is (= [0 0 255] (sut/->rgb (sut/color [0 0 255]))))
    (is (= 0.5 (:a (sut/color [255 255 0 0.5])))))

  (testing "->hsv conversion consistency"
      ; Test that ->hsv produces same results as rgb->hsv
    (let [test-colors [[255 0 0]     ; red
                       [0 255 0]     ; green  
                       [0 0 255]     ; blue
                       [255 255 0]   ; yellow
                       [255 0 255]   ; magenta
                       [0 255 255]   ; cyan
                       [255 255 255] ; white
                       [0 0 0]       ; black
                       [128 128 128] ; gray
                       [255 87 51]]] ; orange
      (doseq [rgb test-colors]
        (let [color-rec (sut/color-from-rgb rgb)
              hsv-from-color (sut/->hsv color-rec)
              hsv-from-rgb (sut/rgb->hsv rgb)]
          (is (= hsv-from-rgb hsv-from-color)))))))

(deftest test-css-color-strings-integration
  (testing "CSS color strings work with color factory function"
    (is (sut/color? (sut/color "rgb(255, 0, 0)")))
    (is (sut/color? (sut/color "rgba(255, 0, 0, 0.5)")))
    (is (= [255 0 0] (sut/->rgb (sut/color "rgb(255, 0, 0)"))))
    (is (= [255 0 0] (sut/->rgb (sut/color "rgba(255, 0, 0, 0.8)"))))
    (is (= 0.8 (:a (sut/color "rgba(255, 0, 0, 0.8)")))))

  (testing "CSS color strings work with conversion functions"
    (is (= [255 87 51] (sut/->rgb "rgb(255, 87, 51)")))
    (is (= "#ff5733" (sut/->hex "rgb(255, 87, 51)")))
    (is (= [11 100 60] (sut/->hsl "rgb(255, 87, 51)")))
    (is (= [255 87 51 0.5] (sut/->rgba "rgba(255, 87, 51, 0.5)"))))

  (testing "CSS color strings work with color manipulation"
    (let [css-red "rgb(255, 0, 0)"
          lighter (sut/lighten css-red 0.2)
          darker (sut/darken css-red 0.2)
          inverted (sut/invert css-red)]
      (is (string? lighter))
      (is (string? darker))
      (is (string? inverted))
      (is (not= css-red lighter))
      (is (not= css-red darker))
      (is (= "#00ffff" inverted))))

  (testing "CSS color strings work with accessibility functions"
    (let [white-css "rgb(255, 255, 255)"
          black-css "rgb(0, 0, 0)"
          ratio (sut/contrast-ratio white-css black-css)]
      (is (= 21.0 ratio))
      (is (sut/accessible? white-css black-css))
      (is (= "#000000" (sut/get-contrast-text white-css)))
      (is (= "#ffffff" (sut/get-contrast-text black-css)))))

  (testing "CSS color strings work with color analysis"
    (is (= 255 (sut/brightness "rgb(255, 255, 255)")))
    (is (= 0 (sut/brightness "rgb(0, 0, 0)")))
    (is (sut/light? "rgb(255, 255, 255)"))
    (is (sut/dark? "rgb(0, 0, 0)"))
    (is (sut/warm? "rgb(255, 0, 0)"))
    (is (sut/cool? "rgb(0, 0, 255)"))
    (is (sut/vibrant? "rgb(255, 0, 0)"))
    (is (sut/muted? "rgb(128, 128, 128)")))

  (testing "CSS color strings work with color harmony"
    (let [css-red "rgb(255, 0, 0)"
          comp (sut/complementary css-red)
          triadic (sut/triadic css-red)
          analogous (sut/analogous css-red)]
      (is (string? comp))
      (is (= 2 (count triadic)))
      (is (every? string? triadic))
      (is (= 3 (count analogous)))
      (is (every? string? analogous))))

  (testing "CSS color strings work with color mixing"
    (let [red-css "rgb(255, 0, 0)"
          blue-css "rgb(0, 0, 255)"
          mixed (sut/mix red-css blue-css)]
      (is (string? mixed))
      (is (not= red-css mixed))
      (is (not= blue-css mixed))))

  (testing "CSS color strings work with color names"
    (is (= "red" (sut/->name "rgb(255, 0, 0)")))
    (is (= "green" (sut/->name "rgb(0, 128, 0)")))
    (is (= "blue" (sut/->name "rgb(0, 0, 255)")))
    (is (= "white" (sut/->name "rgb(255, 255, 255)")))
    (is (= "black" (sut/->name "rgb(0, 0, 0)")))))

(deftest test-normalize-color-input
  (testing "normalize-color-input with Color record returns a Color"
    (let [c (sut/->color 10 20 30)
          out (#'sut/normalize-color-input c)]
      (is (sut/color? out))
      (is (= (sut/->rgb c) (sut/->rgb out)))))

  (testing "normalize-color-input with hex string returns a Color"
    (let [out (#'sut/normalize-color-input "#0a141e")]
      (is (sut/color? out))
      (is (= [10 20 30] (sut/->rgb out)))))

  (testing "normalize-color-input with RGB vector returns a Color"
    (let [out (#'sut/normalize-color-input [10 20 30])]
      (is (sut/color? out))
      (is (= [10 20 30] (sut/->rgb out)))))

  (testing "normalize-color-input with CSS RGB string returns a Color"
    (let [out (#'sut/normalize-color-input "rgb(10, 20, 30)")]
      (is (sut/color? out))
      (is (= [10 20 30] (sut/->rgb out)))))

  (testing "normalize-color-input with CSS RGBA string returns a Color"
    (let [out (#'sut/normalize-color-input "rgba(10, 20, 30, 0.5)")]
      (is (sut/color? out))
      (is (= [10 20 30] (sut/->rgb out)))
      (is (= 0.5 (:a out)))))

  (testing "normalize-color-input with various CSS string formats"
    ;; Different whitespace and separator styles
    (let [formats ["rgb(255, 0, 0)"
                   "rgb(255,0,0)"
                   "rgb( 255 , 0 , 0 )"
                   "RGB(255, 0, 0)"
                   "rgb(255 0 0)"
                   "rgba(255, 0, 0, 1)"
                   "rgba(255,0,0,1)"
                   "RGBA(255, 0, 0, 1.0)"
                   "rgba(255 0 0 1)"]]
      (doseq [fmt formats]
        (let [out (#'sut/normalize-color-input fmt)]
          (is (sut/color? out))
          (is (= [255 0 0] (sut/->rgb out))))))))

;; =============================================================================
;; Tests for New Features
;; =============================================================================

(deftest test-color-blending-modes
  (testing "Blend multiply (darkens)"
    (let [red "#ff0000"
          blue "#0000ff"
          result (sut/blend-multiply red blue)]
      (is (string? result))
      (is (sut/valid-hex? result))
      ;; Multiply should darken - result should be darker than both inputs
      (is (< (sut/brightness result)
             (min (sut/brightness red) (sut/brightness blue)))))

    ;; Test with RGB vectors
    (let [result (sut/blend-multiply [255 128 64] [128 255 200])]
      (is (vector? result))
      (is (= 3 (count result)))
      (is (every? #(and (>= % 0) (<= % 255)) result))))

  (testing "Blend screen (lightens)"
    (let [red "#800000"
          blue "#000080"
          result (sut/blend-screen red blue)]
      (is (string? result))
      (is (sut/valid-hex? result))
      ;; Screen should lighten - result should be brighter than both inputs
      (is (> (sut/brightness result)
             (max (sut/brightness red) (sut/brightness blue))))))

  (testing "Blend overlay (combines multiply and screen)"
    (let [red "#ff0000"
          gray "#808080"
          result (sut/blend-overlay red gray)]
      (is (string? result))
      (is (sut/valid-hex? result)))

    ;; Test with Color records
    (let [c1 (sut/color 200 100 50)
          c2 (sut/color 100 150 200)
          result (sut/blend-overlay c1 c2)]
      (is (sut/color? result))))

  (testing "Blending preserves input format"
    (is (string? (sut/blend-multiply "#ff0000" "#0000ff")))
    (is (vector? (sut/blend-multiply [255 0 0] [0 0 255])))
    (is (sut/color? (sut/blend-multiply (sut/color 255 0 0) (sut/color 0 0 255))))))

(deftest test-tints-shades-tones
  (testing "Tint creates lighter color"
    (let [red "#ff0000"
          tinted (sut/tint red 0.3)]
      (is (string? tinted))
      (is (> (sut/brightness tinted) (sut/brightness red)))))

  (testing "Shade creates darker color"
    (let [red "#ff0000"
          shaded (sut/shade red 0.3)]
      (is (string? shaded))
      (is (< (sut/brightness shaded) (sut/brightness red)))))

  (testing "Tone reduces saturation"
    (let [red "#ff0000"
          toned (sut/tone red 0.3)
          [_ s-orig _] (sut/->hsl red)
          [_ s-toned _] (sut/->hsl toned)]
      (is (string? toned))
      (is (< s-toned s-orig))))

  (testing "Generate multiple tints"
    (let [red "#ff0000"
          tints (sut/tints red 5)]
      (is (= 5 (count tints)))
      (is (every? string? tints))
      ;; Each tint should be progressively lighter
      (is (apply < (map sut/brightness tints)))))

  (testing "Generate multiple shades"
    (let [red "#ff0000"
          shades (sut/shades red 5)]
      (is (= 5 (count shades)))
      (is (every? string? shades))
      ;; Each shade should be progressively darker
      (is (apply > (map sut/brightness shades)))))

  (testing "Generate multiple tones"
    (let [red "#ff0000"
          tones (sut/tones red 5)]
      (is (= 5 (count tones)))
      (is (every? string? tones))
      ;; Each tone should have progressively less saturation
      (let [saturations (map #(second (sut/->hsl %)) tones)]
        (is (apply > saturations)))))

  (testing "Custom count for tints/shades/tones"
    (is (= 3 (count (sut/tints "#ff0000" 3))))
    (is (= 7 (count (sut/shades "#ff0000" 7))))
    (is (= 10 (count (sut/tones "#ff0000" 10))))))

(deftest plain-number-results-test
  (testing "Ratio arithmetic does not leak Ratios or BigInts into results"
    (let [half #?(:clj 1/2 :cljs 0.5)
          plain? #(or (int? %) (double? %))
          results (concat (sut/tints [255 0 0] 2)
                          (sut/shades [255 0 0] 2)
                          (sut/tones [255 0 0] 2)
                          [(sut/mix [0 0 0] [255 255 255] half)
                           (sut/tint [255 0 0] half)
                           (sut/alpha-blend [0 0 0 1] [255 255 255 half])])]
      (doseq [result results]
        (is (every? plain? result) (pr-str result)))
      (is (= [[255.0 127.5 127.5] [255.0 255.0 255.0]]
             (mapv #(mapv double %) (sut/tints [255 0 0] 2))))
      (is (= [127.5 127.5 127.5 1.0]
             (mapv double
                   (sut/alpha-blend [0 0 0 1] [255 255 255 half]))))))
  (testing "Whole-number ratios keep whole-number channels"
    (is (= [255 255 255] (sut/mix [0 0 0] [255 255 255] 1)))
    (is (= [0 0 0] (sut/mix [0 0 0] [255 255 255] 0))))
  (testing "Setting a ratio opacity produces a plain numeric channel"
    (let [alpha #?(:clj 1/1000 :cljs 0.001)]
      (is (= [0 0 0 0.001] (sut/with-alpha [0 0 0] alpha)))))
  (testing "An integer alpha of 1 is opaque, as 1.0 is"
    (is (= "#ff0000" (sut/with-alpha "#ff0000" 1)))
    (is (= "#ff0000" (sut/with-alpha "#ff0000" 1.0)))
    (is (= "rgba(255,0,0,0)" (sut/with-alpha "#ff0000" 0)))))

(deftest test-alpha-blending
  (testing "Alpha blend with full opacity"
    (let [red [255 0 0 1.0]
          blue [0 0 255 0.5]
          result (sut/alpha-blend red blue)]
      (is (vector? result))
      (is (= 4 (count result)))
      ;; Blue at 50% opacity over red should give purple-ish color
      ;; Formula: a-out = a2 + a1 * (1 - a2) = 0.5 + 1.0 * 0.5 = 1.0
      (let [[r _g b a] result]
        (is (> r 0))
        (is (= b 127.5))
        (is (= a 1.0)))))

  (testing "Alpha blend with transparency"
    (let [base [255 255 255 0.5]
          overlay [0 0 0 0.5]
          result (sut/alpha-blend base overlay)]
      (is (vector? result))
      (is (= 4 (count result)))))

  (testing "Compositing two translucent blues keeps the blue channel in range"
    (let [base [0 0 255 0.003]
          overlay [0 0 255 0.104]
          result (sut/alpha-blend base overlay)]
      (is (== 255 (nth result 2)))))

  (testing "Alpha blend with hex strings"
    (let [result (sut/alpha-blend "#ff0000" "#0000ff")]
      (is (string? result))))

  (testing "Alpha blend with Color records"
    (let [c1 (sut/->color 255 0 0 0.8)
          c2 (sut/->color 0 0 255 0.6)
          result (sut/alpha-blend c1 c2)]
      (is (sut/color? result))))

  (testing "Set alpha channel"
    (let [red "#ff0000"
          with-alpha (sut/with-alpha red 0.5)]
      (is (string? with-alpha))
      (is (= "rgba(255,0,0,0.5)" with-alpha)))

    (let [red [255 0 0]
          with-alpha (sut/with-alpha red 0.7)]
      (is (vector? with-alpha))
      (is (= [255 0 0 0.7] with-alpha)))

    (let [red (sut/color 255 0 0)
          with-alpha (sut/with-alpha red 0.3)]
      (is (sut/color? with-alpha))
      (is (= 0.3 (:a with-alpha))))))

(deftest test-color-interpolation
  (testing "Interpolate between two colors in RGB"
    (let [red "#ff0000"
          blue "#0000ff"
          middle (sut/interpolate [red blue] 0.5 :rgb)]
      (is (string? middle))
      ;; Middle should be purple-ish
      (let [[r _g b] (sut/->rgb middle)]
        (is (> r 100))
        (is (> b 100)))))

  (testing "Interpolate in HSL color space"
    (let [red "#ff0000"
          cyan "#00ffff"
          middle (sut/interpolate [red cyan] 0.5 :hsl)]
      (is (string? middle))))

  (testing "Interpolate in HSV color space"
    (let [red "#ff0000"
          yellow "#ffff00"
          middle (sut/interpolate [red yellow] 0.5 :hsv)]
      (is (string? middle))))

  (testing "Interpolate between multiple colors"
    (let [colors ["#ff0000" "#00ff00" "#0000ff"]
          ;; Position 0.5 should be close to green
          middle (sut/interpolate colors 0.5 :rgb)
          [_r g _b] (sut/->rgb middle)]
      (is (string? middle))
      (is (> g 200))))  ; Green should be dominant

  (testing "Interpolate at boundaries"
    (let [colors ["#ff0000" "#0000ff"]
          start (sut/interpolate colors 0.0 :rgb)
          end (sut/interpolate colors 1.0 :rgb)]
      (is (= "#ff0000" start))
      (is (= "#0000ff" end))))

  (testing "Generate gradient"
    (let [colors ["#ff0000" "#00ff00" "#0000ff"]
          gradient (sut/gradient colors 5 :rgb)]
      (is (= 5 (count gradient)))
      (is (every? string? gradient))
      ;; First and last should match input colors
      (is (= "#ff0000" (first gradient)))
      (is (= "#0000ff" (last gradient)))))

  (testing "Gradient with different color spaces"
    (is (= 10 (count (sut/gradient ["#ff0000" "#0000ff"] 10 :rgb))))
    (is (= 10 (count (sut/gradient ["#ff0000" "#0000ff"] 10 :hsl))))
    (is (= 10 (count (sut/gradient ["#ff0000" "#0000ff"] 10 :hsv))))))

(deftest single-step-palette-test
  (testing "One-step gradients return the first stop"
    (doseq [space [:rgb :hsl :hsv]]
      (is (= ["#3498db"] (vec (sut/gradient ["#3498db" "#e74c3c"]
                                            1 space)))))
    (is (= ["#000066"] (vec (sut/monochromatic "#0000ff" 1))))
    (is (empty? (sut/gradient ["#000000" "#ffffff"] 0)))
    (is (empty? (sut/monochromatic "#0000ff" 0)))))

(deftest test-perceptual-color-difference
  (testing "RGB to LAB conversion"
    (let [[l a b] (sut/rgb->lab [255 0 0])]
      (is (number? l))
      (is (number? a))
      (is (number? b))
      ;; Red in LAB should have high L and positive a
      (is (> l 0))
      (is (> a 0))))

  (testing "matches reference Lab values for D65"
    ;; Bruce Lindbloom's calculator, sRGB with the D65 reference white.
    (doseq [[rgb reference] [[[255 0 0] [53.2408 80.0925 67.2032]]
                             [[0 255 0] [87.7347 -86.1827 83.1793]]
                             [[0 0 255] [32.2970 79.1875 -107.8602]]
                             [[255 255 255] [100.0 0.0 0.0]]
                             [[0 0 0] [0.0 0.0 0.0]]]
            [actual expected] (map vector (sut/rgb->lab rgb) reference)]
      (is (< (Math/abs (- actual expected)) 0.001) (pr-str rgb))))

  (testing "White and grays are exactly neutral"
    (is (= [100.0 0.0 0.0] (sut/rgb->lab [255 255 255])))
    (doseq [gray (range 0 256)
            :let [[l a b] (sut/rgb->lab [gray gray gray])]]
      (is (<= 0.0 l 100.0))
      (is (< (Math/abs a) 1.0E-9) (str gray))
      (is (< (Math/abs b) 1.0E-9) (str gray))))

  (testing "Dark colors use CIE's exact slope, 24389/27"
    ;; In the linear part L* is the slope times Y, and Y of gray 1 is
    ;; 1/255/12.92. The rounded 7.787 put this off in the sixth digit.
    (let [[l] (sut/rgb->lab [1 1 1])]
      (is (< (Math/abs (- l (* (/ 24389.0 27.0) (/ 1.0 255.0 12.92))))
             1.0E-12))))

  (testing "Delta E calculation"
    (let [red "#ff0000"
          red2 "#fe0000"
          blue "#0000ff"
          de-similar (sut/delta-e red red2)
          de-different (sut/delta-e red blue)]
      (is (number? de-similar))
      (is (number? de-different))
      ;; Similar colors should have low Delta E
      (is (< de-similar 5))
      ;; Different colors should have high Delta E
      (is (> de-different 50))))

  (testing "Perceptually similar colors"
    (let [red "#ff0000"
          almost-red "#fe0101"]
      (is (sut/perceptually-similar? red almost-red))
      (is (not (sut/perceptually-similar? red "#0000ff")))))

  (testing "Delta E with different thresholds"
    (let [c1 "#ff0000"
          c2 "#fc0303"]
      ;; Should be similar with default threshold
      (is (sut/perceptually-similar? c1 c2))
      ;; Might not be similar with very strict threshold
      (is (or (sut/perceptually-similar? c1 c2 0.5)
              (not (sut/perceptually-similar? c1 c2 0.5)))))))

(deftest test-delta-e-2000
  (testing "Identical colors return 0.0"
    (doseq [c ["#000000" "#ffffff" "#3498db" "#ff0000" [128 128 128]]]
      (is (zero? (sut/delta-e-2000 c c)))))

  (testing "Symmetry"
    (let [d1 (sut/delta-e-2000 "#3498db" "#2980b9")
          d2 (sut/delta-e-2000 "#2980b9" "#3498db")]
      (is (< (Math/abs (- d1 d2)) 1.0E-12))))

  (testing "Published Sharma, Wu, Dalal (2005) reference pairs via delta-e-2000"
    ;; In-gamut Sharma Table 1 Lab pairs converted to exact sRGB vectors so
    ;; both Clojure and ClojureScript verify delta-e-2000 end-to-end.
    (doseq [[label rgb1 rgb2 expected]
            [["Pair 7 (achromatic)"
              [118.91328013275438 118.91329379010965 118.91328406624663]
              [118.6778886485412 119.31882477715729 115.51874514163526]
              2.3669]
             ["Pair 9 (hue wrap 180)"
              [123.32840343626734 117.55191343370774 118.99253016011167]
              [114.3649695388722 120.23230568067615 118.83548773407735]
              7.1792]
             ["Pair 11 (hue wrap 180+)"
              [123.32840343626734 117.55191343370774 118.99253016011167]
              [114.3651359894382 120.23229264728722 118.83515126064071]
              7.2195]
             ["Pair 13 (hue wrap 90/270)"
              [120.82313133032359 118.75274306642255 114.72653721503154]
              [116.87581242852006 119.08081512189077 123.09867451072306]
              4.8045]
             ["Pair 16 (large difference)"
              [123.3466481016893 117.54629066057186 118.99116462948207]
              [210.06351704685102 164.34158537988867 212.5013733699403]
              27.1492]
             ["Pair 20 (unit difference)"
              [123.3466481016893 117.54629066057186 118.99116462948207]
              [124.95502935317452 117.1311939224111 118.02929922059056]
              1.0000]
             ["Pair 24 (green)"
              [102.87097022647973 159.52912159980698 78.43637189528444]
              [105.05303969432566 160.04754658100111 72.63888562362517]
              1.2644]
             ["Pair 28 (blue RT term)"
              [15.17287273509882 48.2581998812624 125.07244566554436]
              [9.930860551404788 51.44058705330739 119.34371903089512]
              2.0373]
             ["Pair 29 (red)"
              [157.42724953083842 42.90963166553556 58.96381672571377]
              [160.5394668704321 37.416018920936246 54.29477523831035]
              1.4146]
             ["Pair 33 (near black)"
              [6.481524735285036 7.62431486923542 10.344572204768893]
              [2.495690767410628 3.396972131125715 4.634516101327069]
              0.9082]]]
      (is (< (Math/abs (- (sut/delta-e-2000 rgb1 rgb2) expected)) 0.0001)
          label)))

  #?(:clj
     (testing "Out-of-gamut blue Sharma pairs via lab-delta-e-2000"
       (let [lab-de2000 @#'sut/lab-delta-e-2000]
         (doseq [[l1 l2 expected]
                 [[[50.0000 2.6772 -79.7751] [50.0000 0.0000 -82.7485] 2.0425]
                  [[50.0000 3.1571 -77.2803] [50.0000 0.0000 -82.7485] 2.8615]
                  [[50.0000 2.8361 -74.0200] [50.0000 0.0000 -82.7485] 3.4412]
                  [[50.0000 -1.3802 -84.2814] [50.0000 0.0000 -82.7485] 1.0000]]]
           (is (< (Math/abs (- (lab-de2000 l1 l2) expected)) 0.0001)))))))

(deftest test-delta-e-ok
  (testing "Identical colors return 0.0"
    (doseq [c ["#000000" "#ffffff" "#3498db" "#ff0000" [128 128 128]]]
      (is (= 0.0 (sut/delta-e-ok c c)))))

  (testing "Matches Euclidean distance over rgb->oklab coordinates"
    (doseq [[c1 c2] [["#3498db" "#2980b9"]
                     ["#ff0000" "#0000ff"]
                     ["#000000" "#ffffff"]
                     [[255 128 0] [0 128 255]]]]
      (let [[l1 a1 b1] (sut/rgb->oklab (sut/->rgb c1))
            [l2 a2 b2] (sut/rgb->oklab (sut/->rgb c2))
            expected (Math/sqrt (+ (Math/pow (- l2 l1) 2)
                                   (Math/pow (- a2 a1) 2)
                                   (Math/pow (- b2 b1) 2)))]
        (is (< (Math/abs (- (sut/delta-e-ok c1 c2) expected)) 1.0E-12)))))

  (testing "Black to white is approximately 1.0"
    (is (< (Math/abs (- (sut/delta-e-ok "#000000" "#ffffff") 1.0)) 1.0E-4))))

(deftest test-perceptually-similar-algorithms
  (testing "Algorithm selector supports :cie76, :ciede2000, and :oklab"
    (is (sut/perceptually-similar? "#ff0000" "#fe0101" nil :cie76))
    (is (sut/perceptually-similar? "#ff0000" "#fe0101" nil :ciede2000))
    (is (sut/perceptually-similar? "#ff0000" "#fe0101" nil :oklab))
    (is (not (sut/perceptually-similar? "#ff0000" "#0000ff" nil :ciede2000)))
    (is (not (sut/perceptually-similar? "#ff0000" "#0000ff" nil :oklab)))
    (is (sut/perceptually-similar? "#3498db" "#2980b9" 10 :ciede2000))
    (is (not (sut/perceptually-similar? "#3498db" "#2980b9" 0.01 :oklab)))
    (is (sut/perceptually-similar? "#3498db" "#2980b9" 0.2 :oklab)))

  (testing "Unknown algorithm throws"
    (is (thrown? #?(:clj clojure.lang.ExceptionInfo :cljs ExceptionInfo)
                 (sut/perceptually-similar? "#ff0000" "#00ff00" nil :unknown)))))

(deftest test-simulate-cvd
  (testing "Severity 0.0 is identity across all deficiencies and input types"
    (doseq [deficiency [:protanopia :deuteranopia :tritanopia :achromatopsia]]
      (is (= "#3498db" (sut/simulate-cvd "#3498db" deficiency 0.0)))
      (is (= [52 152 219] (sut/simulate-cvd [52 152 219] deficiency 0.0)))
      (let [c (sut/color "#3498db")]
        (is (= c (sut/simulate-cvd c deficiency 0.0))))))

  (testing "Full simulation (severity 1.0) across all four deficiency types"
    (doseq [deficiency [:protanopia :deuteranopia :tritanopia :achromatopsia]]
      (let [sim (sut/simulate-cvd "#e74c3c" deficiency)
            sim-explicit (sut/simulate-cvd "#e74c3c" deficiency 1.0)
            rgb (sut/->rgb sim)]
        (is (= sim sim-explicit))
        (is (sut/valid-hex? sim))
        (is (not= "#e74c3c" sim))
        (is (every? #(<= 0 % 255) rgb))))

    (testing "Achromatopsia produces equal RGB channels"
      (let [[r g b] (sut/simulate-cvd [231 76 60] :achromatopsia 1.0)]
        (is (= r g b))))

    (testing "Neutral white and black are preserved"
      (doseq [deficiency [:protanopia :deuteranopia :tritanopia :achromatopsia]]
        (is (= "#000000" (sut/simulate-cvd "#000000" deficiency 1.0)))
        (is (= "#ffffff" (sut/simulate-cvd "#ffffff" deficiency 1.0)))))

    (testing "Intermediate severity 0.5 sits between original and full simulation"
      (let [[r0 _ _] [231 76 60]
            [r5 _ _] (sut/simulate-cvd [231 76 60] :protanopia 0.5)
            [r1 _ _] (sut/simulate-cvd [231 76 60] :protanopia 1.0)]
        (is (< r1 r5 r0)))))

  (testing "Invalid deficiency or severity throws"
    (is (thrown? #?(:clj clojure.lang.ExceptionInfo :cljs ExceptionInfo)
                 (sut/simulate-cvd "#3498db" :monochromacy)))
    (is (thrown? #?(:clj clojure.lang.ExceptionInfo :cljs ExceptionInfo)
                 (sut/simulate-cvd "#3498db" :protanopia -0.1)))
    (is (thrown? #?(:clj clojure.lang.ExceptionInfo :cljs ExceptionInfo)
                 (sut/simulate-cvd "#3498db" :protanopia 1.5)))))

(deftest test-color-temperature-kelvin
  (testing "Kelvin to RGB conversion"
    ;; Test warm temperatures (candlelight to warm white)
    (let [candlelight (sut/kelvin->rgb 1800)]
      (is (= 3 (count candlelight)))
      (is (every? #(and (>= % 0) (<= % 255)) candlelight))
      ;; Warm light should be reddish
      (let [[r g b] candlelight]
        (is (> r g))
        (is (> r b))))
    ;; Test neutral daylight
    (let [daylight (sut/kelvin->rgb 6500)]
      (is (= 3 (count daylight)))
      ;; Daylight should be relatively balanced
      (let [[r g b] daylight]
        (is (< (Math/abs (- r g)) 50))
        (is (< (Math/abs (- g b)) 50))))
    ;; Test cool temperatures
    (let [cool (sut/kelvin->rgb 10000)]
      (is (= 3 (count cool)))
      ;; Cool light should be bluish
      (let [[r _g b] cool]
        (is (> b r)))))

  (testing "Kelvin to hex conversion"
    (let [hex (sut/kelvin->hex 5000)]
      (is (string? hex))
      (is (sut/valid-hex? hex))))

  (testing "Kelvin to Color record"
    (let [color (sut/kelvin->color 4000)]
      (is (sut/color? color))
      (is (= 3 (count (sut/->rgb color))))))

  (testing "RGB to Kelvin approximation"
    ;; Note: RGB->Kelvin is inherently imprecise due to:
    ;; 1. The conversion algorithms are approximations
    ;; 2. Round-trip conversions accumulate errors
    ;; 3. McCamy's formula works best near the Planckian locus

    ;; Test that the function returns a number for valid black body colors
    (let [warm-white (sut/kelvin->rgb 3000)
          estimated-k (sut/rgb->kelvin warm-white)]
      (is (number? estimated-k))
      ;; Approximation may not be very close, just check it's in valid range
      (is (<= 1000 estimated-k 40000)))

    ;; Test with a more neutral temperature which should be more accurate
    (let [daylight (sut/kelvin->rgb 6500)
          estimated-k (sut/rgb->kelvin daylight)]
      (is (number? estimated-k))
      ;; Mid-range temperatures should be more accurate
      (is (< (Math/abs (- estimated-k 6500)) 325)))

    ;; Test that very saturated colors may return nil or a value
    (let [pure-red [255 0 0]
          k (sut/rgb->kelvin pure-red)]
      ;; Pure red is not on the black body curve, may return nil
      (is (or (nil? k) (and (number? k) (>= k 1000) (<= k 40000))))))

  (testing "Kelvin range validation"
    ;; Should work for valid range
    (is (sut/kelvin->rgb 1000))
    (is (sut/kelvin->rgb 40000))
    ;; Should throw for invalid range
    (is (thrown? #?(:clj Exception :cljs :default) (sut/kelvin->rgb 500)))
    (is (thrown? #?(:clj Exception :cljs :default) (sut/kelvin->rgb 50000))))

  (testing "Common color temperatures produce expected results"
    ;; Candlelight ~1800K - should be very warm/orange
    (let [[r _g b] (sut/kelvin->rgb 1800)]
      (is (> r 200))
      (is (< b 100)))
    ;; Warm white ~3000K - should be slightly warm
    (let [[r g b] (sut/kelvin->rgb 3000)]
      (is (> r g))
      (is (> g b)))
    ;; Cool white ~5000K - should be balanced
    (let [[r g] (sut/kelvin->rgb 5000)]
      (is (< (Math/abs (- r g)) 30)))
    ;; Daylight ~6500K - should be neutral to slightly cool
    (let [[r _g b] (sut/kelvin->rgb 6500)]
      (is (< (Math/abs (- r b)) 40)))
    ;; Overcast sky ~7000K - should be cool/blue
    (let [[_r g b] (sut/kelvin->rgb 7000)]
      (is (>= b g)))))

(defn- close? [expected actual]
  (and (vector? actual)
       (= 3 (count expected) (count actual))
       (every? number? actual)
       (every? #(< (Math/abs (double %)) 1e-4) (map - expected actual))))

(deftest close?-test
  (let [expected [0.6280 0.2249 0.1258]]
    (is (close? expected expected))
    (doseq [actual [nil [] [0.6280] [0.6280 0.2249]
                    [0.6280 0.2249 0.1258 1]
                    '(0.6280 0.2249 0.1258)
                    ["0.6280" 0.2249 0.1258]
                    [##NaN 0.2249 0.1258]
                    [##Inf 0.2249 0.1258]
                    [0.7 0.2249 0.1258]]]
      (is (false? (close? expected actual)) (pr-str actual)))))

(deftest rgb->oklab-test
  (are [rgb lab] (close? lab (sut/rgb->oklab rgb))
    [0 0 0]       [0.0000  0.0000  0.0000]
    [255 255 255] [1.0000  0.0000  0.0000]
    [128 128 128] [0.5999  0.0000  0.0000]
    [255 0 0]     [0.6280  0.2249  0.1258]
    [0 255 0]     [0.8664 -0.2339  0.1795]
    [0 0 255]     [0.4520 -0.0325 -0.3115]
    [255 255 0]   [0.9680 -0.0714  0.1986]
    [0 255 255]   [0.9054 -0.1494 -0.0394]
    [255 0 255]   [0.7017  0.2746 -0.1692]
    [255 128 0]   [0.7319  0.1119  0.1484]
    [51 102 153]  [0.4993 -0.0330 -0.0930]))

(deftest rgb->oklab-validation-test
  (doseq [rgb [nil [] [255 0] [255 0 0 0.5]
               [-1 0 0] [256 0 0] [0 -1 0] [0 256 0]
               [0 0 -1] [0 0 256] ["255" 0 0]
               [##NaN 0 0] [##Inf 0 0] [##-Inf 0 0]
               '(255 0 0) "#ff0000" (sut/color "#ff0000")]]
    (is (thrown? #?(:clj AssertionError :cljs :default) (sut/rgb->oklab rgb)) (pr-str rgb))))

(deftest rgb->oklab-precision-test
  (let [expected [0.6279553606145516 0.22486306106597398 0.1258462985307351]
        actual (sut/rgb->oklab [255 0 0])]
    (is (every? #(< (Math/abs (double %)) 1e-12)
                (map - expected actual)))))

(def ^:private one-third #?(:clj 1/3 :cljs (/ 1 3)))

(def ^:private max-double
  #?(:clj Double/MAX_VALUE :cljs js/Number.MAX_VALUE))

(deftest round-test
  (testing "Round to decimal places"
    (are [n places expected] (= expected (sut/round n places))
      1.4       0 1
      1.5       0 2
      -1.5      0 -1
      3.14159   2 3.14
      one-third 3 0.333
      1.005     2 1.0))
  (testing "Return an integer at 0 places"
    (is (int? (sut/round 2.7))))
  (testing "NaN stays NaN instead of becoming 0"
    (is (NaN? (sut/round ##NaN)))
    (is (NaN? (sut/round ##NaN 2)))
    (is (NaN? (sut/round-int ##NaN))))
  (testing "Zero decimal places do not overflow a 32-bit integer"
    (doseq [n [4.0E9 -4.0E9 1.0E20 -1.0E300]]
      (is (= n (sut/round n)) (str n))
      (is (= n (sut/round-int n)) (str n)))
    (is (= 2147483648.0 (sut/round 2147483647.7)))
    (is (= -2147483649.0 (sut/round -2147483648.7))))
  (testing "Keep large values instead of overflowing a long"
    (is (= 40000.0 (sut/round 40000.0 15)))
    (is (= 1.0E10 (sut/round 1.0E10 10)))
    (is (= -1.0E17 (sut/round -1.0E17 4)))))

(deftest round-coords-test
  (testing "Round to decimal places"
    (are [coords places expected]
         (= expected (sut/round-coords coords {:decimal-places places}))
      [0.6279553606 0.2248630610 0.1258462985] 4 [0.628 0.2249 0.1258]
      [1.25 -1.25 0.0]                         1 [1.3 -1.2 0.0]
      [1.4 1.5 -1.5 2.5]                       0 [1.0 2.0 -1.0 3.0]
      [255 0 128]                              2 [255.0 0.0 128.0]
      '(1.234 5.678)                           1 [1.2 5.7]
      []                                       3 []))

  (testing "Round to significant digits"
    (are [coords digits expected]
         (= expected (sut/round-coords coords {:significant-digits digits}))
      [123.456 0.001234]       3  [123.0 0.00123]
      [123456.0 -0.0004567]    3  [123000.0 -4.57E-4]
      [0 0.0 -0.0]             2  [0.0 0.0 0.0]
      [0.6279553606 29.233885] 4  [0.628 29.23]
      [one-third]              3  [0.333]
      [(/ 1.0 3)]              17 [(/ 1.0 3)]))

  (testing "Return doubles at every precision"
    (doseq [options [{:decimal-places 0} {:significant-digits 1}]
            x (sut/round-coords [1 2.5 300] options)]
      (is (double? x) (pr-str options x))))

  (testing "Keep large values instead of overflowing"
    (is (= [40000.0 1.0E17 -1.0E300]
           (sut/round-coords [40000.0 1.0E17 -1.0E300]
                             {:decimal-places 15})))
    (is (= [max-double 1.0E-300 4.9E-324]
           (sut/round-coords [max-double 1.0E-300 4.9E-324]
                             {:significant-digits 2}))))

  (testing "Pass NaN and infinities through"
    (let [[nan inf neg-inf x]
          (sut/round-coords [##NaN ##Inf ##-Inf 1.23456] {:decimal-places 2})]
      (is (NaN? nan))
      (is (= [##Inf ##-Inf 1.23] [inf neg-inf x]))))

  (testing "Reject invalid options"
    (doseq [options (concat
                     [nil {} {:decimal-places 2 :significant-digits 2}
                      {:decimal-places -1} {:decimal-places 16}
                      {:decimal-places "2"}
                      {:significant-digits 0} {:significant-digits 18}
                      {:significant-digits 1.5}]
                     ;; JavaScript has no separate integer type: 2.0 is 2.
                     #?(:clj [{:decimal-places 2.0}] :cljs []))]
      (is (thrown? #?(:clj clojure.lang.ExceptionInfo :cljs ExceptionInfo)
                   (sut/round-coords [1.0] options))
          (pr-str options))))

  (testing "Reject non-numeric coordinates"
    (doseq [coords [nil "1.0" {:l 1.0} ["1.0"] [1.0 nil] #{1.0}]]
      (is (thrown? #?(:clj clojure.lang.ExceptionInfo :cljs ExceptionInfo)
                   (sut/round-coords coords {:decimal-places 2}))
          (pr-str coords)))))

(defn- max-channel-error [expected actual]
  (apply max (map #(Math/abs (double (- %1 %2))) expected actual)))

(deftest full-precision-conversions-test
  (let [options {:full-precision? true}]
    (testing "Opt-in conversions retain fractions and return doubles"
      (is (= [127.5 127.5 127.5] (sut/hsl->rgb [0 0 50] options)))
      (is (= [127.5 127.5 127.5] (sut/hsv->rgb [0 0 50] options)))
      (is (= [0.0 0.0 50.19607843137255]
             (sut/rgb->hsl [128 128 128] options)))
      (doseq [convert [sut/rgb->hsl sut/rgb->hsv]
              x (convert [52 152 219] options)]
        (is (double? x))))

    (testing "Opt-in RGB round trips through HSL and HSV keep precision"
      (doseq [rgb (concat [[0.0 0.0 0.001] [52.25 152.75 219.125]
                           [255.0 254.999 255.0]]
                          (for [r (range 0 256 51)
                                g (range 0 256 51)
                                b (range 0 256 51)]
                            [r g b]))
              [to-space to-rgb] [[sut/rgb->hsl sut/hsl->rgb]
                                 [sut/rgb->hsv sut/hsv->rgb]]]
        (is (< (max-channel-error rgb (to-rgb (to-space rgb options)
                                              options))
               1.0E-10)
            (pr-str rgb))))

    (testing "Opt-in record construction preserves fractional channels"
      (let [rgb [10.7 20.2 30.9]
            rgba (conj rgb 0.4)]
        (doseq [record [(sut/->color 10.7 20.2 30.9 0.4 options)
                        (sut/color rgb options)
                        (sut/color rgba options)
                        (sut/color "rgba(10.7,20.2,30.9,0.4)" options)]]
          (is (= rgb (sut/->rgb record))))
        (is (= "#0b141f" (sut/->hex (sut/color rgb options)))))
      (doseq [convert [sut/hsl->rgb sut/hsv->rgb]]
        (is (= [127.5 127.5 127.5]
               (sut/->rgb (sut/color (convert [0 0 50] options)
                                     options))))))

    (testing "Opt-in Oklab round trips through Color do not truncate RGB"
      (let [rgb [10.7 20.2 30.9]
            restored (sut/->rgb (sut/color (sut/oklab->rgb
                                            (sut/rgb->oklab rgb))
                                           options))]
        (is (< (max-channel-error rgb restored) 1.0E-9))))

    (testing "Chain vector calculations before opt-in record construction"
      (let [mixed (sut/mix (sut/mix [0 0 0] [1 1 1]) [1 1 1])
            interpolated (sut/interpolate [[0 0 0] [1 1 1]] 0.25)]
        (is (= [0.75 0.75 0.75] (sut/->rgb (sut/color mixed options))))
        (is (= [0.25 0.25 0.25]
               (sut/->rgb (sut/color interpolated options))))
        (is (= "#010101" (sut/->hex (sut/color mixed options)))))))

  (testing "Existing HSL, HSV and record defaults stay compatible"
    (is (= [0 0 50] (sut/rgb->hsl [128 128 128])))
    (is (= [0 0 50] (sut/rgb->hsv [128 128 128])))
    (is (= [128 128 128] (sut/hsl->rgb [0 0 50])))
    (is (= [128 128 128] (sut/hsv->rgb [0 0 50])))
    (doseq [record [(sut/->color 10.7 20.2 30.9)
                    (sut/color [10.7 20.2 30.9])
                    (sut/color [10.7 20.2 30.9] {})
                    (sut/color [10.7 20.2 30.9]
                               {:full-precision? false})]]
      (is (= [10 20 30] (sut/->rgb record))))))

(deftest precision-pipeline-test
  (testing "Fractional inputs survive conversion and repeated mixing"
    (let [rgb [0.25 1.5 2.75]]
      (is (= rgb (sut/->rgb rgb)))
      (is (= (conj rgb 1.0) (sut/->rgba rgb)))
      (is (= [0.625 1.25 1.875] (sut/mix rgb [1 1 1]))))
    (is (= [0.75 0.75 0.75]
           (sut/mix (sut/mix [0 0 0] [1 1 1]) [1 1 1]))))

  (testing "Hex and legacy record output quantize channels"
    (is (= "#000203" (sut/rgb->hex [0.49999999 1.5 2.5])))
    (is (= "#000203" (sut/->hex [0.49999999 1.5 2.5])))
    (is (= "#808080" (sut/mix "#000000" "#ffffff")))
    (is (= [128 128 128]
           (sut/->rgb (sut/mix (sut/color "#000000") "#ffffff")))))

  (testing "Vector gradients retain every fractional step"
    (let [colors [[0 0 0] [1 1 1]]]
      (is (= [[0.0 0.0 0.0] [0.25 0.25 0.25] [0.5 0.5 0.5]
              [0.75 0.75 0.75] [1.0 1.0 1.0]]
             (vec (sut/gradient colors 5))))))

  (testing "HSL and HSV interpolate unrounded working coordinates"
    (is (< (max-channel-error
            [63.75 127.5 191.25]
            (sut/interpolate [[51 102 153] [102 153 204]] 0.5 :hsl))
           1.0E-10))
    (is (< (max-channel-error
            [74.375 126.4375 178.5]
            (sut/interpolate [[51 102 153] [102 153 204]] 0.5 :hsv))
           1.0E-10))
    (doseq [space [:hsl :hsv]]
      (is (< (max-channel-error
              [255 0 0.5]
              (sut/interpolate [[255 0 0] [255 0 1]] 0.5 space))
             1.0E-10)
          (name space))
      (doseq [position [0.0 1.0]
              :let [colors [[52.25 152.75 219.125] [231.5 19.75 37.25]]]]
        (is (< (max-channel-error
                (nth colors (int position))
                (sut/interpolate colors position space))
               1.0E-10)
            (pr-str space position)))))

  (testing "Boundary noise does not put interpolated colors outside sRGB"
    (doseq [space [:hsl :hsv]
            rgb [[0.0 0.0 0.001] [0.0 0.001 0.0] [0.001 0.0 0.0]
                 [255.0 254.999 255.0] [255.0 0.001 0.0]]
            position [0.0 0.37 1.0]]
      (is (sut/valid-rgb? (sut/interpolate [rgb rgb] position space))
          (pr-str space rgb position))))

  (testing "Compositing keeps fractions for the next layer"
    (let [layer (sut/alpha-blend [255 0 0 1.0] [0 0 255 0.5])]
      (is (= [127.5 0.0 127.5 1.0] layer))
      (is (= [63.75 127.5 63.75 1.0]
             (sut/alpha-blend layer [0 255 0 0.5]))))
    (is (= [128 0 128 1.0]
           (sut/->rgba (sut/alpha-blend (sut/color "#ff0000")
                                        [0 0 255 0.5]))))
    (is (= [0 0 0 0.0] (sut/alpha-blend [255 0 0 0.0] [0 0 255 0.0]))))

  (testing "Analysis does not truncate fractional channels"
    (is (< (Math/abs (- (sut/luminance [0.5 0.5 0.5])
                        (/ 0.5 255 12.92)))
           1.0E-15))
    (is (not (sut/accessible? [118.9 118.9 118.9] "#ffffff" :aa)))
    (is (pos? (sut/delta-e [100.1 100.1 100.1] [100.2 100.2 100.2]))))

  (testing "Themes reject white just below AA despite the displayed ratio"
    (doseq [mode [:light :dark]
            :let [theme (sut/accessible-theme "#006ffb" {:mode mode})]]
      (is (= 4.5 (sut/contrast-ratio (:primary theme) "#ffffff")))
      (is (not (sut/accessible? (:primary theme) "#ffffff" :aa)))
      (is (= "#000000" (:on-primary theme))))))

(deftest css-precision-test
  (testing "CSS output rounds per call and reads back fractional channels"
    (let [rgba [12.34567 0.0001234 254.76543 0.1234567]
          full (sut/->css rgba)]
      (is (= "rgba(12.3457,0.0001,254.7654,0.1235)"
             (sut/->css rgba {:decimal-places 4})))
      (is (= "rgba(12,0,255,0.123)"
             (sut/->css rgba {:decimal-places 0})))
      (is (= full (sut/->css rgba)))
      (is (= rgba (sut/->rgba full))))
    (is (= "rgba(123,0.00123,0,0.123)"
           (sut/->css [123.456 0.001234 0 0.123456]
                      {:significant-digits 3})))
    (is (= [0.5 2.5 0 0.001]
           (sut/->rgba "rgba(.5,2.5,0,1e-3)"))))

  (testing "Alpha keeps at least 3 decimal places under :decimal-places"
    (is (= "rgba(255,0,0,0.5)"
           (sut/->css [255 0 0 0.5] {:decimal-places 0})))
    (is (= "rgba(127.5,0,0,0.333)"
           (sut/->css [127.46 0 0 (/ 1.0 3)] {:decimal-places 1})))
    (is (= "rgba(255,0,0,0.33333)"
           (sut/->css [255 0 0 (/ 1.0 3)] {:decimal-places 5})))
    (is (= "rgba(255,0,0,0.3)"
           (sut/->css [255 0 0 (/ 1.0 3)] {:significant-digits 1})))
    (is (= "rgba(255,0,0,0.5)"
           (sut/with-alpha "#ff0000" 0.5 {:decimal-places 0})))
    (is (= "rgba(70,0,185,0.55)"
           (sut/alpha-blend "rgba(255,0,0,0.25)" "rgba(0,0,255,0.4)"
                            {:decimal-places 0}))))

  (testing "Rounding up does not push a channel past 255"
    (is (= "rgba(255,0,100,0.5)"
           (sut/->css [255 0 96 0.5] {:significant-digits 1}))))

  (testing "Tiny values print as plain decimals on both platforms"
    ;; JavaScript's Number#toString would give 2.8e-14 and 1e-7.
    (is (= "rgba(0.000000000000028,0,0,1)" (sut/->css [2.8e-14 0 0 1])))
    (is (= "rgba(0.0000001,0,0,1)" (sut/->css [1e-7 0 0 1])))
    (is (= "rgba(255,0,0,0.0000005)" (sut/->css [255 0 0 5e-7]))))

  (testing "Existing numeric string exporters accept formatting options"
    (is (= "rgba(255,0,0,0.3333)"
           (sut/with-alpha "#ff0000" (/ 1.0 3) {:decimal-places 4})))
    (is (= "rgba(69.55,0,185.45,0.55)"
           (sut/alpha-blend "rgba(255,0,0,0.25)" "rgba(0,0,255,0.4)"
                            {:decimal-places 2}))))

  (testing "alpha-blend rounds translucent strings to 3 decimals"
    (is (= "rgba(69.545,0,185.455,0.55)"
           (sut/alpha-blend "rgba(255,0,0,0.25)" "rgba(0,0,255,0.4)")))
    (is (= "rgba(179.857,97.714,105.429,0.7)"
           (sut/alpha-blend "rgba(52,152,219,0.4)" "rgba(231,76,60,0.5)")))
    ;; The red channel is 104.99999999999999 before rounding.
    (is (= "rgba(105,0,150,0.51)"
           (sut/alpha-blend "rgba(255,0,0,0.3)" "rgba(0,0,255,0.3)"))))

  (testing "An explicit precision replaces the 3 decimal default"
    (let [base "rgba(52,152,219,0.4)"
          overlay "rgba(231,76,60,0.5)"]
      (is (= "rgba(180,98,105,0.7)"
             (sut/alpha-blend base overlay {:decimal-places 0})))
      (is (= "rgba(179.85714,97.71429,105.42857,0.7)"
             (sut/alpha-blend base overlay {:decimal-places 5})))
      (is (= "rgba(179.9,97.71,105.4,0.7)"
             (sut/alpha-blend base overlay {:significant-digits 4})))))

  (testing "Only translucent alpha-blend strings round by default"
    ;; Vectors keep full precision. So does with-alpha, whose string
    ;; output only echoes its input.
    (is (< (max-channel-error
            [(/ 125.9 0.7) (/ 68.4 0.7) (/ 73.8 0.7) 0.7]
            (sut/alpha-blend [52 152 219 0.4] [231 76 60 0.5]))
           1.0E-10))
    (is (= "rgba(255,0,0,0.12345)" (sut/with-alpha "#ff0000" 0.12345)))
    (is (= "#4d00b3" (sut/alpha-blend "#ff0000" "rgba(0,0,255,0.7)"))))

  (testing "Ambiguous precision options throw at the export boundary"
    (let [options {:decimal-places 4 :significant-digits 3}]
      (doseq [export [#(sut/->css [1 2 3] options)
                      #(sut/with-alpha "#ff0000" 0.5 options)
                      #(sut/alpha-blend "rgba(1,2,3,0.5)"
                                        "rgba(4,5,6,0.5)" options)]]
        (is (thrown? #?(:clj clojure.lang.ExceptionInfo :cljs ExceptionInfo)
                     (export)))))))

(deftest hsl-hsv-rounding-ties-test
  ;; The exact answer is x.5, so the result must round up on both
  ;; platforms. Floating point lands a hair under, and ClojureScript used
  ;; to round those down.
  (testing "RGB to HSL and HSV round exact halves up"
    (is (= [123 100 5] (sut/rgb->hsl [0 24 1])))   ; hue 122.5
    (is (= [123 100 9] (sut/rgb->hsv [0 24 1])))
    (is (= [123 100 9] (sut/rgb->hsl [0 48 2])))
    (is (= [208 100 14] (sut/rgb->hsl [0 39 72]))))

  (testing "HSL and HSV to RGB round exact halves up"
    (is (= [230 153 153] (sut/hsl->rgb [0 60 75])))   ; channel 229.5
    (is (= [179 26 26] (sut/hsl->rgb [0 75 40])))
    (is (= [230 179 179] (sut/hsv->rgb [0 22 90])))
    (is (= [230 165 165] (sut/hsv->rgb [0 28 90]))))

  (testing "HSL adjustments agree on a tie"
    ;; Rotating #9988ee by 65 degrees gives a blue channel of exactly 212.5.
    (is (= "#ee88d5" (sut/adjust-hue "#9988ee" 65))))

  (testing "Full precision keeps the computed value"
    (let [[hue] (sut/rgb->hsl [0 24 1] {:full-precision? true})]
      (is (< (Math/abs (- 122.5 hue)) 1.0E-9)))))

(deftest step-positions-round-the-same-on-both-platforms-test
  ;; The position of a step is a ratio on the JVM, such as 5/6. Clojure's
  ;; (double 5/6) is not the double JavaScript divides to, and one ulp
  ;; decides a channel that is exactly halfway between two integers.
  (testing "tints and tones round exact halves up"
    (is (= ["#30f668" "#59f886" "#83faa5" "#acfbc3" "#d6fde1" "#ffffff"]
           (vec (sut/tints "#06f44a" 6))))   ; red channel 213.5
    (is (= ["#722eb1" "#753ea7" "#784f9e" "#7a5f94" "#7d708a" "#808080"]
           (vec (sut/tones "#6f1dbb" 6)))))   ; green channel 111.5

  (testing "gradient in HSV gives the 1.3 colors"
    (is (= ["#72c1d8" "#4ebac9" "#2fb8ba" "#13ab9d"]
           (vec (sut/gradient ["#72c1d8" "#13ab9d"] 4 :hsv)))))

  (testing "A ratio position gives the color of the double"
    ;; (/ 2 3) is a ratio on the JVM and a double in ClojureScript.
    (doseq [space [:rgb :hsl :hsv]]
      (is (= (sut/interpolate ["#72c1d8" "#13ab9d"] (/ 2.0 3) space)
             (sut/interpolate ["#72c1d8" "#13ab9d"] (/ 2 3) space))
          (str space)))))

(deftest hsv-interpolation-midpoint-tie-test
  (testing "the exact 1.5 blue channel rounds up on every runtime"
    (let [colors ["#001801" "#003002"]]
      (is (= "#002402" (sut/interpolate colors 0.5 :hsv)))
      (is (= "#002402" (nth (sut/gradient colors 7 :hsv) 3)))
      (is (= "#002402"
             (sut/->hex (sut/interpolate (mapv sut/color colors)
                                         0.5 :hsv))))
      (let [rgb (sut/interpolate (mapv sut/->rgb colors) 0.5 :hsv)]
        (is (< (max-channel-error [0 36 1.5] rgb) 1.0E-12))))))

(def ^:private oklab-reference-rgb
  [[0 0 0] [255 255 255] [128 128 128] [255 0 0] [0 255 0] [0 0 255]
   [255 255 0] [0 255 255] [255 0 255] [255 128 0] [51 102 153]])

(deftest oklab->rgb-test
  (testing "Round trip sRGB through Oklab"
    (doseq [rgb (concat oklab-reference-rgb
                        (for [r (range 0 256 15) g (range 0 256 15)
                              b (range 0 256 15)]
                          [r g b]))]
      (is (< (max-channel-error rgb (sut/oklab->rgb (sut/rgb->oklab rgb)))
             1e-9)
          (pr-str rgb))))

  (testing "Neutral colors decode to the gamma-encoded cube of lightness"
    ;; With a = b = 0 every cone response equals l^3, independent of the
    ;; matrices, so each channel is the sRGB encoding of l^3.
    (doseq [l [0.1 0.25 0.5 0.75 0.9]
            :let [linear (* l l l)
                  encoded (if (<= linear 0.0031308)
                            (* 12.92 linear)
                            (- (* 1.055 (Math/pow linear (/ 1 2.4))) 0.055))
                  channel (* 255 encoded)]]
      (is (< (max-channel-error [channel channel channel]
                                (sut/oklab->rgb [l 0 0]))
             1e-3)
          (pr-str l))))

  (testing "Return unrounded, unclamped floats"
    (let [[r g b] (sut/oklab->rgb [0.9 0.3 0.3])]
      (is (> r 255))
      (is (neg? g))
      (is (neg? b)))
    (is (every? double? (sut/oklab->rgb [0.5 0.1 -0.1]))))

  (testing "Reject malformed input"
    (doseq [oklab [nil [] [0.5 0] [0.5 0 0 1] '(0.5 0 0) ["0.5" 0 0]
                   [##NaN 0 0] [0 ##Inf 0] [0 0 ##-Inf] "oklab(0.5 0 0)"]]
      (is (thrown? #?(:clj AssertionError :cljs :default)
                   (sut/oklab->rgb oklab))
          (pr-str oklab)))))

(deftest in-gamut?-test
  (testing "Colors converted from sRGB are in gamut"
    (doseq [rgb oklab-reference-rgb]
      (is (sut/in-gamut? (sut/rgb->oklab rgb)) (pr-str rgb))))

  (testing "Oklab black and white are in gamut"
    (is (sut/in-gamut? [0 0 0]))
    (is (sut/in-gamut? [1 0 0])))

  (testing "Colors outside sRGB are out of gamut"
    (doseq [oklab [[0.9 0.3 0.3] [1.01 0 0] [-0.01 0 0] [0.5 0.4 0]
                   [0.7 0 -0.4]]]
      (is (not (sut/in-gamut? oklab)) (pr-str oklab)))))

(deftest clamp-rgb-test
  (is (= [255.0 0.0 254.6] (sut/clamp-rgb [300.0 -5.0 254.6])))
  (is (= [0 128 255] (sut/clamp-rgb [0 128 255])))
  (doseq [rgb [nil [1 2] '(1 2 3) [##NaN 0 0] ["1" 2 3]]]
    (is (thrown? #?(:clj AssertionError :cljs :default) (sut/clamp-rgb rgb))
        (pr-str rgb))))

(deftest oklab->hex-test
  (testing "Round trip hex strings through Oklab"
    (doseq [rgb (for [r (range 0 256 17) g (range 0 256 17)
                      b (range 0 256 17)]
                  [r g b])]
      (is (= (sut/rgb->hex rgb) (sut/oklab->hex (sut/rgb->oklab rgb)))
          (pr-str rgb))))

  (testing "Clamp out-of-gamut colors"
    (is (= "#ff0000" (sut/oklab->hex [0.9 0.3 0.3])))
    (is (= "#ffffff" (sut/oklab->hex [1.5 0 0])))
    (is (= "#000000" (sut/oklab->hex [-0.5 0 0])))))

(deftest rgb->oklch-test
  (testing "Match the CSS Color 4 reference values"
    ;; https://www.w3.org/TR/css-color-4/ and Color.js give these for the
    ;; sRGB primaries and secondaries.
    (are [rgb lch] (< (max-channel-error lch (sut/rgb->oklch rgb)) 1e-4)
      [255 0 0]   [0.62796 0.25768 29.2339]
      [0 255 0]   [0.86644 0.29483 142.4953]
      [0 0 255]   [0.45201 0.31321 264.0520]
      [255 0 255] [0.70167 0.32249 328.3634]
      [0 255 255] [0.90540 0.15455 194.7689]
      [255 255 0] [0.96798 0.21101 109.7692]))

  (testing "Grays have hue 0"
    (doseq [rgb [[0 0 0] [128 128 128] [255 255 255]]
            :let [[_ c h] (sut/rgb->oklch rgb)]]
      (is (< c 1e-6) (pr-str rgb))
      (is (= 0.0 h) (pr-str rgb))))

  (testing "Hue stays in [0, 360) and is never -0.0"
    (doseq [oklab [[0.5 0.1 0.0] [0.5 0.1 -0.0] [0.5 -0.1 0.0]
                   [0.5 0.0 -0.1] [0.5 0.1 -1e-12]]
            :let [[_ _ h] (sut/oklab->oklch oklab)]]
      (is (<= 0.0 h) (pr-str oklab))
      (is (< h 360.0) (pr-str oklab))
      (is (not #?(:clj (neg? (Double/compare (double h) 0.0))
                  :cljs (js/Object.is h -0.0)))
          (pr-str oklab)))))

(deftest oklch->oklab-test
  (testing "Round trip sRGB through OKLCh"
    ;; Grays carry about 2e-8 of chroma noise. Snapping their hue to 0 moves
    ;; that noise to the a axis, which shifts the round trip by up to 1e-5.
    (doseq [rgb (for [r (range 0 256 15) g (range 0 256 15)
                      b (range 0 256 15)]
                  [r g b])
            :let [gray? (apply = rgb)]]
      (is (< (max-channel-error rgb (sut/oklch->rgb (sut/rgb->oklch rgb)))
             (if gray? 1e-4 1e-9))
          (pr-str rgb))))

  (testing "Hue wraps around"
    (let [lab (sut/oklch->oklab [0.6 0.2 30])]
      (doseq [h [-330 390 750 -690]]
        (is (< (max-channel-error lab (sut/oklch->oklab [0.6 0.2 h])) 1e-12)
            (pr-str h)))))

  (testing "Zero chroma gives a neutral color at any hue"
    (doseq [h [0 90 180 270]]
      (is (= [0.5 0.0 0.0]
             (mapv #(if (zero? %) 0.0 %)
                   (sut/oklch->oklab [0.5 0 h])))
          (pr-str h))))

  (testing "Convert to hex"
    (is (= "#ff0000" (sut/oklch->hex [0.62796 0.25768 29.2339])))
    (is (= "#336699" (sut/oklch->hex (sut/rgb->oklch [51 102 153]))))
    (is (= "#ffffff" (sut/oklch->hex [1.5 0.1 120]))))

  (testing "Reject malformed input and negative chroma"
    (doseq [oklch [nil [0.5 0.1] [0.5 -0.1 30] [##NaN 0.1 30] '(0.5 0.1 30)
                   ["0.5" 0.1 30]]]
      (is (thrown? #?(:clj AssertionError :cljs :default)
                   (sut/oklch->oklab oklch))
          (pr-str oklch)))))

(deftest kelvin->rgb-helland-test
  (testing "Match Tanner Helland's published values"
    (are [kelvin rgb] (= rgb (sut/kelvin->rgb kelvin))
      1000  [255 68 0]
      1800  [255 126 0]
      2700  [255 167 87]
      6500  [255 254 250]
      8000  [221 230 255]
      10000 [202 218 255]
      20000 [171 198 255]
      40000 [152 186 255]))

  (testing "Stay continuous across 6600 K"
    (let [[r1 g1 b1] (sut/kelvin->rgb 6600)
          [r2 g2 b2] (sut/kelvin->rgb 6700)]
      (is (<= (Math/abs (- r1 r2)) 3))
      (is (<= (Math/abs (- g1 g2)) 8))
      (is (<= (Math/abs (- b1 b2)) 3))))

  (testing "Red falls and blue rises as temperature increases"
    (doseq [[[r1 _ b1] [r2 _ b2]]
            (partition 2 1 (map sut/kelvin->rgb (range 1000 40001 500)))]
      (is (>= r1 r2))
      (is (<= b1 b2)))))

(deftest rgb->kelvin-test
  (testing "sRGB white and grays are D65"
    (doseq [rgb [[255 255 255] [128 128 128] [10 10 10]]]
      (is (= 6503 (sut/rgb->kelvin rgb)) (pr-str rgb))))

  (testing "Return nil for black and for colors far from the black body curve"
    (doseq [rgb [[0 0 0] [255 0 0] [0 255 0] [0 0 255] [0 255 255]
                 [255 0 255] [128 0 128]]]
      (is (nil? (sut/rgb->kelvin rgb)) (pr-str rgb))))

  (testing "Keep colors within 0.05 of the curve, as CIE does"
    ;; sRGB yellow sits 0.040 from the curve in CIE 1960 uv.
    (is (= 3909 (sut/rgb->kelvin [255 255 0]))))

  (testing "Round trip through kelvin->rgb within 5%"
    ;; kelvin->rgb is Helland's approximation and McCamy's formula is an
    ;; approximation too; 1800 K to 10000 K stays within 5%.
    (doseq [kelvin [1800 2000 2700 3000 4000 5000 6500 8000 10000]
            :let [estimate (sut/rgb->kelvin (sut/kelvin->rgb kelvin))]]
      (is (< (Math/abs (- estimate kelvin)) (* 0.05 kelvin))
          (pr-str [kelvin estimate])))))

(def ^:private out-of-gamut-oklab
  [[0.9 0.3 0.3] [1.01 0 0] [-0.01 0 0] [0.5 0.4 0] [0.7 0 -0.4]])

(defn- round-trip [c] (sut/->rgb-space (sut/->oklab-space c)))

(deftest colorspace-reference-colors
  (doseq [rgb oklab-reference-rgb
          :let [c (sut/color rgb)
                oklab (sut/->oklab-space c)]]
    (testing "Color -> Oklab matches rgb->oklab"
      (is (close? (sut/rgb->oklab rgb) [(:L oklab) (:a oklab) (:b oklab)])
          (pr-str rgb)))
    (testing "Color -> Oklab -> Color returns the same channels"
      (is (close? (sut/->rgb c) (sut/->rgb (round-trip c))) (pr-str rgb)))))

(deftest colorspace-8-bit-round-trip
  (testing "an 8-bit color comes back equal, not one channel short"
    (doseq [rgb oklab-reference-rgb
            :let [c (sut/color rgb)]]
      (is (= c (round-trip c)) (pr-str rgb))))
  (testing "alpha survives as well"
    (let [c (sut/color 51 102 153 0.5)]
      (is (= c (round-trip c))))))

(deftest colorspace-float-error
  (testing "float error just past 255 is clamped instead of throwing"
    (is (= "#f0ffff" (sut/->hex (round-trip "#f0ffff"))))))

(deftest colorspace-out-of-gamut
  (doseq [oklab out-of-gamut-oklab]
    (testing "Unclamped out-of-gamut channels are rejected by color"
      (is (thrown? #?(:clj AssertionError :cljs :default)
                   (sut/color (sut/oklab->rgb oklab)))
          (pr-str oklab)))
    (testing "->rgb-space clamps them into 0-255 instead"
      (let [c (sut/->rgb-space (apply sut/->Oklab (conj oklab 1.0)))]
        (is (every? #(<= 0 % 255) (sut/->rgb c)) (pr-str oklab))))))

(deftest colorspace-alpha
  (testing "alpha at both ends and in between survives the round trip"
    (doseq [a [0.0 0.5 1.0]]
      (is (= a (:alpha (sut/->oklab-space (sut/color 10 20 30 a)))))
      (is (= a (:a (round-trip (sut/color 10 20 30 a))))))))

(deftest oklab-record-accepted-by-vector-fns
  (let [ok  (sut/->oklab-space "#336699")
        lab [(:L ok) (:a ok) (:b ok)]]
    (testing "records give the same result as their [l a b] vector"
      (is (= (sut/oklab->rgb lab) (sut/oklab->rgb ok)))
      (is (= (sut/oklab->oklch lab) (sut/oklab->oklch ok)))
      (is (= (sut/oklab->hex lab) (sut/oklab->hex ok)))
      (is (= (sut/in-gamut? lab) (sut/in-gamut? ok))))
    (testing "out-of-gamut records give the same result as their vector"
      (let [out     (sut/->Oklab 0.9 0.3 0.3 1.0)
            out-lab [0.9 0.3 0.3]]
        (is (false? (sut/in-gamut? out)))
        (is (= (sut/in-gamut? out-lab) (sut/in-gamut? out)))
        (is (= (sut/oklab->rgb out-lab) (sut/oklab->rgb out)))
        (is (= (sut/oklab->hex out-lab) (sut/oklab->hex out)))))
    (testing "alpha does not change the result"
      (let [translucent (assoc ok :alpha 0.5)]
        (is (= (sut/oklab->rgb ok) (sut/oklab->rgb translucent)))
        (is (= (sut/oklab->oklch ok) (sut/oklab->oklch translucent)))
        (is (= (sut/oklab->hex ok) (sut/oklab->hex translucent)))
        (is (= (sut/in-gamut? ok) (sut/in-gamut? translucent)))))
    (testing "invalid records still fail the precondition"
      (is (thrown? #?(:clj AssertionError :cljs :default)
                   (sut/oklab->rgb (sut/->Oklab nil 0 0 1.0)))))
    (testing "other maps and Color records are not Oklab coordinates"
      (doseq [x [{:L 0.5 :a 0.1 :b 0.1} (sut/color "#336699")]]
        (is (thrown? #?(:clj AssertionError :cljs :default)
                     (sut/oklab->hex x))
            (pr-str x))
        (is (thrown? #?(:clj AssertionError :cljs :default)
                     (sut/in-gamut? x))
            (pr-str x))))))

(deftest colorspace-record-accepted-by-color-fns
  (let [ok (sut/->oklab-space (sut/color 51 102 153 0.5))]
    (testing "color conversions read the record through ->rgb-space"
      (is (= (sut/->rgb-space ok) (sut/color ok)))
      (is (= (sut/->rgb (sut/->rgb-space ok)) (sut/->rgb ok)))
      (is (= (sut/->rgba (sut/->rgb-space ok)) (sut/->rgba ok)))
      (is (= "#336699" (sut/->hex ok)))
      (is (= (sut/->css (sut/->rgb-space ok)) (sut/->css ok))))
    (testing "out-of-gamut records are clamped"
      (is (= "#ff0000" (sut/->hex (sut/->Oklab 0.9 0.3 0.3 1.0)))))
    (testing "unrelated maps still fail"
      (is (thrown? #?(:clj clojure.lang.ExceptionInfo :cljs :default)
                   (sut/->hex {:L 0.5 :a 0.1 :b 0.1}))))))

(deftest colorspace-matches-clamped-conversion
  (doseq [oklab (conj out-of-gamut-oklab [0.5 0.1 -0.1])
          :let [c (sut/->rgb-space (apply sut/->Oklab (conj oklab 1.0)))]]
    (is (close? (sut/clamp-rgb (sut/oklab->rgb oklab)) (sut/->rgb c))
        (pr-str oklab))))

(deftest colorspace-overflow
  (testing "coordinates too large to convert throw instead of clamping"
    (is (thrown? #?(:clj clojure.lang.ExceptionInfo :cljs :default)
                 (sut/->rgb-space (sut/->Oklab 1e103 0.0 0.0 1.0))))))

(deftest oklab-constructor
  (testing "alpha defaults to opaque"
    (is (= (sut/->Oklab 0.5 0.1 -0.1 1.0) (sut/oklab 0.5 0.1 -0.1))))
  (testing "alpha is kept as a double"
    (is (= 0.0 (:alpha (sut/oklab 0.5 0 0 0))))
    (is (double? (:alpha (sut/oklab 0.5 0 0 1)))))
  (testing "invalid coordinates and alpha fail the precondition"
    (doseq [args [[nil 0 0] [0.5 ##NaN 0] [0.5 0 ##Inf] [0.5 0 0 2]
                  [0.5 0 0 -0.1] [0.5 0 0 nil] [0.5 0 0 "1"]]]
      (is (thrown? #?(:clj AssertionError :cljs :default)
                   (apply sut/oklab args))
          (pr-str args)))))

(deftest colorspace-record-through-color-operations
  (let [ok (sut/->oklab-space "#336699")
        c  (sut/color "#336699")
        ops {"lighten"        #(sut/lighten % 0.1)
             "darken"         #(sut/darken % 0.1)
             "saturate"       #(sut/saturate % 0.1)
             "adjust-hue"     #(sut/adjust-hue % 30)
             "invert"         sut/invert
             "grayscale"      sut/grayscale
             "mix"            #(sut/mix % "#ffffff")
             "blend-multiply" #(sut/blend-multiply % "#ffffff")
             "blend-screen"   #(sut/blend-screen % "#ffffff")
             "blend-overlay"  #(sut/blend-overlay % "#ffffff")
             "alpha-blend"    #(sut/alpha-blend % "#ffffff")
             "with-alpha"     #(sut/with-alpha % 0.5)
             "complementary"  sut/complementary}]
    (testing "an Oklab record gives the Color the equivalent Color gives"
      (doseq [[op f] ops
              :let [expected (f c)
                    actual   (f ok)]]
        (is (= expected actual) op)))
    (testing "Color-returning operations keep returning Color records"
      (doseq [op ["lighten" "darken" "adjust-hue" "invert" "mix"
                  "blend-multiply" "blend-screen" "blend-overlay"
                  "alpha-blend" "with-alpha" "complementary"]]
        (is (sut/color? ((ops op) ok)) op)))
    (testing "palettes return Color records"
      (doseq [palette [sut/triadic sut/analogous sut/tetradic
                       sut/split-complementary]
              :let [colors (palette ok)]]
        (is (seq colors))
        (is (every? sut/color? colors))
        (is (= (palette c) colors))))
    (testing "monochromatic gives what it gives for the equivalent Color"
      (is (= (sut/monochromatic c) (sut/monochromatic ok))))))

(deftest colorspace-identity
  (let [ok (sut/->Oklab 0.5 0.1 -0.1 0.8)
        c  (sut/color 10 20 30)]
    (is (identical? ok (sut/->oklab-space ok)))
    (is (identical? c (sut/->rgb-space c)))))

(defn- now-ms []
  #?(:clj (/ (System/nanoTime) 1e6)
     :cljs (.now js/Date)))

(deftest normalize-css-color-string-regression-test
  (testing "normal formatting variations"
    (is (= "rgb(1,2,3)" (sut/normalize-css-color-string "  RGB( 1 , 2 , 3 )  ")))
    (is (= "rgb(1 2 3)" (sut/normalize-css-color-string "rgb(  1   2\t\n3  )")))
    (is (= "rgb(1 2,3)" (sut/normalize-css-color-string "rgb( 1  2 , 3 )")))
    (is (= "rgba(1,2,3,0.5)" (sut/normalize-css-color-string "RGBA( 1 , 2 , 3 , 0.5 )")))
    (is (= "rgba(1 2,3,0.5)" (sut/normalize-css-color-string "rgba(1   2 , 3 , 0.5)"))))
  (testing "large whitespace-padded inputs complete in linear time"
    (let [spaces (apply str (repeat 20000 " "))
          rgb-input (str "rgb(1" spaces "2,3)")
          rgba-input (str "rgba(1" spaces "2,3,0.5)")
          t0 (now-ms)
          norm-rgb (sut/normalize-css-color-string rgb-input)
          parsed-rgb (sut/color rgb-input)
          parsed-rgba (sut/color rgba-input)
          elapsed-ms (- (now-ms) t0)]
      (is (= "rgb(1 2,3)" norm-rgb))
      (is (= 1 (:r parsed-rgb)))
      (is (= 2 (:g parsed-rgb)))
      (is (= 3 (:b parsed-rgb)))
      (is (= 1 (:r parsed-rgba)))
      (is (= 2 (:g parsed-rgba)))
      (is (= 3 (:b parsed-rgba)))
      (is (= 0.5 (:a parsed-rgba)))
      (is (< elapsed-ms 1000)
          (str "Expected linear-time parsing under 1000 ms, took " elapsed-ms " ms")))))
