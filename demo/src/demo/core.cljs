(ns demo.core
  (:require
   [clojure.string :as str]
   [jon.color-tools :as color]
   [reagent.core :as r]
   [reagent.dom.client :as rdomc]
   [demo.sitetools :refer [start!]]))

(def default-color "#3498db")
(def default-converter-input "rgb(52, 152, 219)")

;; Theme
(defonce theme (r/atom "light"))

(defn init-theme!
  "Stored choice first, then the OS preference, light by default (as on
  jonramos.dev)."
  []
  (let [stored (js/localStorage.getItem "color-tools-theme")
        os-dark? (.-matches (js/matchMedia "(prefers-color-scheme: dark)"))
        preferred (or stored (if os-dark? "dark" "light"))]
    (reset! theme preferred)
    (.setAttribute js/document.documentElement "data-theme" preferred)))

(defn toggle-theme! []
  (let [next-theme (if (= @theme "dark") "light" "dark")]
    (reset! theme next-theme)
    (js/localStorage.setItem "color-tools-theme" next-theme)
    (.setAttribute js/document.documentElement "data-theme" next-theme)))

(defn theme-toggle []
  (let [dark? (= @theme "dark")]
    [:button.theme-toggle
     {:type "button"
      :class (when-not dark? "theme-toggle--toggled")
      :title "Toggle theme"
      :aria-label "Toggle theme"
      :on-click toggle-theme!}
     [:svg {:xmlns "http://www.w3.org/2000/svg"
            :aria-hidden "true"
            :width "1em" :height "1em"
            :fill "currentColor"
            :stroke-linecap "round"
            :class "theme-toggle__classic"
            :viewBox "0 0 32 32"}
      [:clipPath {:id "theme-toggle__classic__cutout"}
       [:path {:d "M0-5h30a1 1 0 0 0 9 13v24H0Z"}]]
      [:g {:clip-path "url(#theme-toggle__classic__cutout)"}
       [:circle {:cx "16" :cy "16" :r "9.34"}]
       [:g {:stroke "currentColor" :stroke-width "1.5"}
        [:path {:d "M16 5.5v-4"}]
        [:path {:d "M16 30.5v-4"}]
        [:path {:d "M1.5 16h4"}]
        [:path {:d "M26.5 16h4"}]
        [:path {:d "m23.4 8.6 2.8-2.8"}]
        [:path {:d "m5.7 26.3 2.9-2.9"}]
        [:path {:d "m5.8 5.8 2.8 2.8"}]
        [:path {:d "m23.4 23.4 2.9 2.9"}]]]]]))

(defn- palette-hex [c]
  (if (string? c) c (color/->hex c)))

(defn- build-palette [{:keys [base strategy count]}]
  (mapv palette-hex
        (color/generate-palette (keyword strategy) base {:count count :angle 30})))

(defn- with-palette-colors [palette]
  (assoc palette :colors (build-palette palette)))

;; State
(def state
  (r/atom
   {:format "hex"
    :color-picker default-color
    :converter {:input default-converter-input :format "auto"}
    :blend {:base default-color :overlay "#ff0000"}
    :tst {:base default-color}
    :gradient {:start default-color :end "#0000ff" :steps 10 :space "rgb"}
    :alpha {:base "#ffffff" :overlay default-color :alpha-base 100 :alpha-overlay 50}
    :delta {:color1 "#ff0000" :color2 "#fe0101"}
    :kelvin {:temp 6500}
    :theme-generator {:base default-color
                      :mode "light"
                      :level "aa"
                      :export-format "css"
                      :color-format "hex"
                      :prefix "ct"
                      :include-both? false}
    :contrast {:bg default-color :fg "#ffffff"}
    :harmony {:base default-color}
    :palette (with-palette-colors {:base default-color :strategy "analogous" :count 6})}))

(def format-cursor (r/cursor state [:format]))
(def color-picker-cursor (r/cursor state [:color-picker]))
(def converter-cursor (r/cursor state [:converter]))
(def blend-cursor (r/cursor state [:blend]))
(def tst-cursor (r/cursor state [:tst]))
(def gradient-cursor (r/cursor state [:gradient]))
(def alpha-cursor (r/cursor state [:alpha]))
(def delta-cursor (r/cursor state [:delta]))
(def kelvin-cursor (r/cursor state [:kelvin]))
(def theme-generator-cursor (r/cursor state [:theme-generator]))
(def contrast-cursor (r/cursor state [:contrast]))
(def harmony-cursor (r/cursor state [:harmony]))
(def palette-cursor (r/cursor state [:palette]))

;; Components

(defn icon [paths]
  [:svg {:xmlns "http://www.w3.org/2000/svg"
         :width "24" :height "24" :viewBox "0 0 24 24"
         :fill "none" :stroke "currentColor" :stroke-width "2"
         :stroke-linecap "round" :stroke-linejoin "round"
         :aria-hidden "true"}
   paths])

(def icons
  {:palette [icon [:g [:circle {:cx "13.5" :cy "6.5" :r ".5" :fill "currentColor"}]
                   [:circle {:cx "17.5" :cy "10.5" :r ".5" :fill "currentColor"}]
                   [:circle {:cx "8.5" :cy "7.5" :r ".5" :fill "currentColor"}]
                   [:circle {:cx "6.5" :cy "12.5" :r ".5" :fill "currentColor"}]
                   [:path {:d "M12 2C6.5 2 2 6.5 2 12s4.5 10 10 10c.55 0 1-.45 1-1 0-2 2-2 2-2v-2c0-1.1.9-2 2-2h1c2.21 0 4-1.79 4-4 0-4.42-3.58-8-8-8z"}]]]
   :layers [icon [:g [:polygon {:points "12 2 2 7 12 12 22 7 12 2"}]
                  [:polyline {:points "2 17 12 22 22 17"}]
                  [:polyline {:points "2 12 12 17 22 12"}]]]
   :grid [icon [:g [:rect {:x "3" :y "3" :width "7" :height "7"}]
                [:rect {:x "14" :y "3" :width "7" :height "7"}]
                [:rect {:x "14" :y "14" :width "7" :height "7"}]
                [:rect {:x "3" :y "14" :width "7" :height "7"}]]]
   :activity [icon [:polyline {:points "22 12 18 12 15 21 9 3 6 12 2 12"}]]
   :droplet [icon [:path {:d "M12 2.69l5.66 5.66a8 8 0 1 1-11.31 0z"}]]
   :eye [icon [:g [:path {:d "M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"}]
               [:circle {:cx "12" :cy "12" :r "3"}]]]
   :repeat [icon [:g [:path {:d "m17 1 4 4-4 4"}]
                  [:path {:d "M3 11V9a4 4 0 0 1 4-4h14"}]
                  [:path {:d "m7 23-4-4 4-4"}]
                  [:path {:d "M21 13v2a4 4 0 0 1-4 4H3"}]]]
   :thermometer [icon [:path {:d "M14 14.76V3.5a2.5 2.5 0 0 0-5 0v11.26a4.5 4.5 0 1 0 5 0z"}]]
   :contrast [icon [:path {:d "M12 2a10 10 0 1 0 10 10A10 10 0 0 0 12 2zm0 18a8 8 0 1 1 8-8 8 8 0 0 1-8 8z" :fill-rule "evenodd"}]]
   :aperture [icon [:g [:circle {:cx "12" :cy "12" :r "10"}]
                    [:line {:x1 "14.31" :y1 "8" :x2 "20.05" :y2 "17.94"}]
                    [:line {:x1 "9.69" :y1 "8" :x2 "21.17" :y2 "8"}]
                    [:line {:x1 "7.38" :y1 "12" :x2 "13.12" :y2 "2.06"}]
                    [:line {:x1 "9.69" :y1 "16" :x2 "3.95" :y2 "6.06"}]
                    [:line {:x1 "14.31" :y1 "16" :x2 "2.83" :y2 "16"}]
                    [:line {:x1 "16.62" :y1 "12" :x2 "10.88" :y2 "21.94"}]]]
   :target [icon [:g [:circle {:cx "12" :cy "12" :r "10"}]
                  [:circle {:cx "12" :cy "12" :r "6"}]
                  [:circle {:cx "12" :cy "12" :r "2"}]]]
   :clipboard [icon [:g [:path {:d "M16 4h2a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h2"}]
                     [:rect {:x "8" :y "2" :width "8" :height "4" :rx "1" :ry "1"}]]]
   :download [icon [:g [:path {:d "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"}]
                    [:polyline {:points "7 10 12 15 17 10"}]
                    [:line {:x1 "12" :y1 "15" :x2 "12" :y2 "3"}]]]
   :box [icon [:g [:path {:d "M21 16V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16z"}]
               [:polyline {:points "3.27 6.96 12 12.01 20.73 6.96"}]
               [:line {:x1 "12" :y1 "22.08" :x2 "12" :y2 "12"}]]]
   :check [icon [:polyline {:points "20 6 9 17 4 12"}]]
   :x [icon [:g [:line {:x1 "18" :y1 "6" :x2 "6" :y2 "18"}]
             [:line {:x1 "6" :y1 "6" :x2 "18" :y2 "18"}]]]
   :heart [icon [:path {:d "M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"}]]
   :shuffle [icon [:g [:polyline {:points "16 3 21 3 21 8"}]
                   [:line {:x1 "4" :y1 "20" :x2 "21" :y2 "3"}]
                   [:polyline {:points "21 16 21 21 16 21"}]
                   [:line {:x1 "15" :y1 "15" :x2 "21" :y2 "21"}]
                   [:line {:x1 "4" :y1 "4" :x2 "9" :y2 "9"}]]]
   :zap [icon [:g [:polygon {:points "13 2 3 14 12 14 11 22 21 10 12 10 13 2"}]]]})

(defonce toast-timeout (atom nil))
(defonce toast (r/atom nil))

(defn show-toast! [msg]
  (when @toast-timeout (js/clearTimeout @toast-timeout))
  (reset! toast msg)
  (reset! toast-timeout (js/setTimeout #(reset! toast nil) 1800)))

(defn copy-to-clipboard
  ([text] (copy-to-clipboard text (str "Copied " text)))
  ([text toast-msg]
   (-> (js/navigator.clipboard.writeText text)
       (.then #(show-toast! toast-msg))
       (.catch (fn [_]
                 ;; fallback for non-HTTPS
                 (let [el (js/document.createElement "textarea")]
                   (set! (.-value el) text)
                   (.appendChild js/document.body el)
                   (.select el)
                   (js/document.execCommand "copy")
                   (.removeChild js/document.body el)
                   (show-toast! toast-msg)))))))

(defn- swatch-button
  [attrs & children]
  (into [:button (merge {:type "button"} attrs)] children))

(defn copyable-color [color-val]
  (let [format @format-cursor
        hex (if (string? color-val) color-val (color/->hex color-val))
        display-text (if (= format "rgba")
                       (let [rgba (color/->rgba hex)]
                         (str "rgba(" (nth rgba 0) ", " (nth rgba 1) ", " (nth rgba 2) ", " (or (nth rgba 3) 1) ")"))
                       (.toUpperCase hex))
        text-color (color/get-contrast-text hex)]
    [:button.copyable-color
     {:style {:background-color hex
              :color text-color}
      :on-click #(copy-to-clipboard display-text)
      :title "Click to copy"}
     display-text
     [:div.copyable-color__icon (:clipboard icons)]]))

(defn- with-control-id [control id]
  (let [[tag maybe-attrs & children] control]
    (if (map? maybe-attrs)
      (into [tag (assoc maybe-attrs :id id)] children)
      (into [tag {:id id} maybe-attrs] children))))

(defn- labeled-field
  "Render a `.input-group` containing a `<label>` linked via `:for` to the
   child control's `:id`, plus any optional trailing readout or widget nodes."
  [{:keys [id label]} control & trailing]
  (into [:div.input-group
         [:label {:for id} label]
         (with-control-id control id)]
        trailing))

(defn- format-oklab
  "Format Oklab coordinates as CSS oklab(), with lightness as a percentage."
  [[l a b]]
  (let [[l%] (color/round-coords [(* 100 l)] {:decimal-places 2})
        [a b] (color/round-coords [a b] {:decimal-places 4})]
    (str "oklab(" l% "% " a " " b ")")))

(defn- format-oklch
  "Format OKLCh coordinates as CSS oklch(), with lightness as a percentage."
  [[l c h]]
  (let [[l% h] (color/round-coords [(* 100 l) h] {:decimal-places 2})
        [c] (color/round-coords [c] {:decimal-places 4})]
    (str "oklch(" l% "% " c " " h ")")))

(defn- format-selector []
  [labeled-field {:id "picker-format" :label "Display Format:"}
   [:select {:value @format-cursor
             :on-change #(swap! state assoc :format (-> % .-target .-value))}
    [:option {:value "hex"} "HEX"]
    [:option {:value "rgba"} "RGBA"]]])

(defn color-picker-section []
  (let [hex @color-picker-cursor
        rgb (color/->rgb hex)
        ;; ->hsl and ->hsv return [h s l] and [h s v] vectors, not maps
        [h s l] (color/round-coords
                 (color/rgb->hsl rgb {:full-precision? true})
                 {:decimal-places 2})
        [hsv-h hsv-s v] (color/round-coords
                         (color/rgb->hsv rgb {:full-precision? true})
                         {:decimal-places 2})
        text-color (color/get-contrast-text hex)]
    [:section.section
     [:h2 (:target icons) "Color Picker & Conversions"]
     [:div.card
      [:div.color-picker-grid
       [:div
        [labeled-field {:id "picker-color" :label "Pick a color:"}
         [:input {:type "color"
                  :value hex
                  :on-change (fn [e]
                               (let [v (-> e .-target .-value)]
                                 (swap! state (fn [m]
                                                (-> m
                                                    (assoc :color-picker v)
                                                    (assoc-in [:blend :base] v)
                                                    (assoc-in [:tst :base] v)
                                                    (assoc-in [:gradient :start] v)
                                                    (assoc-in [:alpha :base] v)
                                                    (assoc-in [:harmony :base] v)
                                                    (assoc-in [:theme-generator :base] v)
                                                    (assoc-in [:contrast :bg] v))))))}]]
        [format-selector]]

       [:div.color-display {:style {:background-color hex :color text-color}}
        [copyable-color hex]]

       [:div.conversions
        [:div.conversion-item
         [:strong "HEX"]
         [:code (.toUpperCase hex)]]
        [:div.conversion-item
         [:strong "RGB"]
         [:code (str "rgb(" (first rgb) ", " (second rgb) ", " (last rgb) ")")]]
        [:div.conversion-item
         [:strong "HSL"]
         [:code (str "hsl(" h "°, " s "%, " l "%)")]]
        [:div.conversion-item
         [:strong "HSV"]
         [:code (str "hsv(" hsv-h "°, " hsv-s "%, " v "%)")]]
        [:div.conversion-item
         [:strong "OKLAB"]
         [:code (format-oklab (color/rgb->oklab rgb))]]
        [:div.conversion-item
         [:strong "OKLCH"]
         [:code (format-oklch (color/rgb->oklch rgb))]]]]]]))

(def converter-format-options
  [{:value "auto" :label "Auto"}
   {:value "hex" :label "HEX"}
   {:value "rgb" :label "RGB"}
   {:value "rgba" :label "RGBA"}
   {:value "hsl" :label "HSL"}
   {:value "hsv" :label "HSV"}
   {:value "oklab" :label "OKLAB"}
   {:value "oklch" :label "OKLCH"}])

(def converter-examples
  [{:label "HEX" :value "#e8a634"}
   {:label "RGB" :value "rgb(52, 152, 219)"}
   {:label "RGBA" :value "rgba(17, 24, 39, 0.72)"}
   {:label "HSL" :value "hsl(204, 70%, 53%)"}
   {:label "HSV" :value "hsv(204, 76%, 86%)"}
   {:label "OKLAB" :value "oklab(62.8% 0.2249 0.1258)"}
   {:label "OKLCH" :value "oklch(65% 0.13 245)"}
   {:label "Outside sRGB" :value "oklch(90% 0.3 30)"}])

(defn- parse-float [s]
  (let [n (js/parseFloat s)]
    (when (and (not (js/isNaN n)) (js/isFinite n))
      n)))

(defn- numeric-tokens [s]
  (mapv parse-float (re-seq #"-?\d+(?:\.\d+)?" s)))

(defn- in-range? [n low high]
  (and (number? n) (<= low n high)))

(defn- rgb-vector? [rgb]
  (and (= 3 (count rgb))
       (every? #(in-range? % 0 255) rgb)))

(defn- hsl-vector? [[h s l :as hsl]]
  (and (= 3 (count hsl))
       (in-range? h 0 360)
       (in-range? s 0 100)
       (in-range? l 0 100)))

(defn- hsv-vector? [[h s v :as hsv]]
  (and (= 3 (count hsv))
       (in-range? h 0 360)
       (in-range? s 0 100)
       (in-range? v 0 100)))

(defn- alpha? [a]
  (in-range? a 0 1))

(defn- converter-result
  ([rgb alpha source] (converter-result rgb alpha source false))
  ([rgb alpha source clamped?]
   (let [hex (color/rgb->hex rgb)
         hsl (color/rgb->hsl rgb {:full-precision? true})
         hsv (color/rgb->hsv rgb {:full-precision? true})]
     {:source source
      :hex hex
      :rgb rgb
      :rgba (conj rgb alpha)
      :hsl hsl
      :hsv hsv
      :oklab (color/rgb->oklab rgb)
      :oklch (color/rgb->oklch rgb)
      :clamped? clamped?
      :contrast (color/get-contrast-text hex)})))

(defn- parse-as-hex [input]
  (when (color/valid-hex? input)
    (converter-result (color/hex->rgb input) 1 "HEX")))

(defn- parse-as-rgb [input]
  (let [rgb (if (color/valid-css-rgb? input)
              (color/parse-css-rgb input)
              (numeric-tokens input))]
    (when (rgb-vector? rgb)
      (converter-result rgb 1 "RGB"))))

(defn- parse-as-rgba [input]
  (let [rgba (if (color/valid-css-rgba? input)
               (color/parse-css-rgba input)
               ;; rgba() is an alias of rgb() in CSS, so alpha is optional.
               (let [tokens (numeric-tokens input)]
                 (when (#{3 4} (count tokens))
                   (conj (vec (take 3 tokens))
                         (nth tokens 3 1)))))
        rgb (vec (take 3 rgba))
        alpha (nth rgba 3 nil)]
    (when (and (rgb-vector? rgb) (alpha? alpha))
      (converter-result rgb alpha "RGBA"))))

(defn- parse-as-hsl [input]
  (let [tokens (numeric-tokens input)
        hsl (vec (take 3 tokens))
        alpha (if (= 4 (count tokens)) (nth tokens 3) 1)]
    (when (and (hsl-vector? hsl) (alpha? alpha))
      (converter-result (color/hsl->rgb hsl {:full-precision? true})
                        alpha "HSL"))))

(defn- parse-as-hsv [input]
  (let [tokens (numeric-tokens input)
        hsv (vec (take 3 tokens))
        alpha (if (= 4 (count tokens)) (nth tokens 3) 1)]
    (when (and (hsv-vector? hsv) (alpha? alpha))
      (converter-result (color/hsv->rgb hsv {:full-precision? true})
                        alpha "HSV"))))

(defn- css-tokens
  "Numbers in a CSS color function, with whether each one is a percentage."
  [s]
  (for [[_ n pct] (re-seq #"(-?\d*\.?\d+)(%?)" s)]
    {:n (parse-float n) :pct? (= "%" pct)}))

(defn- css-value
  "A CSS number, scaling a percentage so that 100% equals `full`."
  [{:keys [n pct?]} full]
  (if pct? (* full (/ n 100)) n))

(defn- oklab-input
  "Parse oklab(L a b / alpha) or oklch(L C H / alpha) tokens. Lightness is
   a number from 0 to 1 or a percentage. For a, b and chroma, 100% is 0.4,
   as in CSS Color 4."
  [input polar?]
  (let [[l x y alpha & more] (css-tokens input)
        l (some-> l (css-value 1))
        x (some-> x (css-value 0.4))
        y (when y (if polar? (:n y) (css-value y 0.4)))
        alpha (if alpha (css-value alpha 1) 1)]
    (when (and (nil? more) (in-range? l 0 1) (number? x) (number? y)
               (alpha? alpha) (or (not polar?) (>= x 0)))
      {:coords [l x y] :alpha alpha})))

(defn- oklab-result [oklab alpha source]
  (let [exact (color/oklab->rgb oklab)
        rgb (color/clamp-rgb exact)
        ;; Ignore floating-point noise at the gamut boundary.
        clamped? (boolean (some #(or (< % -1.0E-7) (> % 255.0000001))
                                exact))]
    (converter-result rgb alpha source clamped?)))

(defn- parse-as-oklab [input]
  (when-let [{:keys [coords alpha]} (oklab-input input false)]
    (oklab-result coords alpha "OKLAB")))

(defn- parse-as-oklch [input]
  (when-let [{:keys [coords alpha]} (oklab-input input true)]
    (oklab-result (color/oklch->oklab coords) alpha "OKLCH")))

(def ^:private prefixed-parsers
  "Parsers for input that starts with a CSS function name. rgba comes before
  rgb so that the longer prefix wins."
  [["rgba" parse-as-rgba]
   ["rgb" parse-as-rgb]
   ["hsl" parse-as-hsl]
   ["hsv" parse-as-hsv]
   ["oklab" parse-as-oklab]
   ["oklch" parse-as-oklch]])

(defn- parse-auto
  "Detect the format of input. Input that starts with a known function name
  gets that parser's result or nil, never the RGB fallback."
  [input]
  (let [lower (str/lower-case input)]
    (if-let [parse-fn (some (fn [[prefix parse-fn]]
                              (when (str/starts-with? lower prefix)
                                parse-fn))
                            prefixed-parsers)]
      (parse-fn input)
      (or (parse-as-hex input)
          (parse-as-rgb input)))))

(defn- parse-color-input [input format]
  (let [trimmed (str/trim input)
        parse-by-format (into {"hex" parse-as-hex} prefixed-parsers)]
    (try
      (if (= "auto" format)
        (parse-auto trimmed)
        (when-let [parse-fn (get parse-by-format format)]
          (parse-fn trimmed)))
      (catch :default _
        nil))))

(defn- trim-decimal [n decimals]
  (-> (.toFixed n decimals)
      (str/replace #"\.?0+$" "")))

(defn- format-rgb [rgb]
  (let [[r g b] (color/round-coords rgb {:decimal-places 4})]
    (str "rgb(" r ", " g ", " b ")")))

(defn- format-rgba [rgba]
  (let [[r g b a] (color/round-coords rgba {:decimal-places 4})]
    (str "rgba(" r ", " g ", " b ", " (trim-decimal a 3) ")")))

(defn- format-hsl [hsl]
  (let [[h s l] (color/round-coords hsl {:decimal-places 2})]
    (str "hsl(" h "°, " s "%, " l "%)")))

(defn- format-hsv [hsv]
  (let [[h s v] (color/round-coords hsv {:decimal-places 2})]
    (str "hsv(" h "°, " s "%, " v "%)")))

(defn- converter-output [label value]
  [:button.converter-output
   {:type "button"
    :on-click #(copy-to-clipboard value)
    :title (str "Copy " label)
    :aria-label (str "Copy " label " value")}
   [:span.converter-output__label label]
   [:code.converter-output__value value]
   [:span.converter-output__icon (:clipboard icons)]])

(defn- converter-bar [label value max-val color-val]
  (let [pct (* 100 (/ value max-val))]
    [:div.converter-channel
     [:div.converter-channel__meta
      [:span label]
      [:strong (trim-decimal value 1)]]
     [:div.converter-channel__track
      [:div.converter-channel__fill
       {:style {:width (str pct "%") :background color-val}}]]]))

(defn converter-section []
  (let [{:keys [input format]} @converter-cursor
        result (parse-color-input input format)
        {:keys [hex rgb rgba hsl hsv oklab oklch clamped? contrast source]} result
        [r g b] rgb
        [h s l] hsl]
    [:section.section.converter-section
     [:h2 (:repeat icons) "Color Format Converter"]
     [:div.card.converter-card
      [:div.converter-layout
       [:div.converter-panel.converter-panel--input
        [:div.converter-field
         [:label {:for "color-converter-input"}
          "Paste a color value"]
         [:textarea#color-converter-input.converter-input
          {:value input
           :rows 3
           :spell-check false
           :placeholder (str "#3498db, rgb(52, 152, 219), hsl(204, 70%, 53%), "
                             "oklch(60% 0.12 245)")
           :on-change #(swap! state assoc-in
                              [:converter :input]
                              (-> % .-target .-value))}]]
        [:div.converter-format-tabs
         (doall
          (for [{:keys [value label]} converter-format-options]
            ^{:key value}
            [:button.converter-format-tab
             {:type "button"
              :class (when (= format value) "is-active")
              :on-click #(swap! state assoc-in [:converter :format] value)}
             label]))]
        [:div.converter-examples
         (doall
          (for [{:keys [label value]} converter-examples]
            ^{:key label}
            [:button.converter-example
             {:type "button"
              :on-click #(swap! state assoc :converter
                                {:input value :format "auto"})}
             label]))]]
       [:div.converter-panel.converter-panel--preview
        (if result
          [:<>
           [:div.converter-preview
            {:style {:background hex :color contrast}}
            [:span.converter-preview__source (str "Detected " source)]
            [:strong (.toUpperCase hex)]
            [:small (format-rgb rgb)]
            (when clamped?
              [:small "Outside sRGB: channels clamped"])]
           [:div.converter-channels
            [converter-bar "R" r 255 "#f87171"]
            [converter-bar "G" g 255 "#34d399"]
            [converter-bar "B" b 255 "#60a5fa"]
            [converter-bar "Hue" h 360 hex]
            [converter-bar "Sat" s 100 hex]
            [converter-bar "Light" l 100 hex]]]
          [:div.converter-error
           [:strong (if (str/blank? input)
                      "Paste a color to convert"
                      "Not a valid color")]
           [:span "Try HEX, RGB, RGBA, HSL, HSV, OKLAB, or OKLCH."]])]]
      (when result
        [:div.converter-output-grid
         [converter-output "HEX" (.toUpperCase hex)]
         [converter-output "RGB" (format-rgb rgb)]
         [converter-output "RGBA" (format-rgba rgba)]
         [converter-output "HSL" (format-hsl hsl)]
         [converter-output "HSV" (format-hsv hsv)]
         [converter-output "OKLAB" (format-oklab oklab)]
         [converter-output "OKLCH" (format-oklch oklch)]
         [converter-output "CSS var"
          (str "--color: " (.toUpperCase hex) ";")]])]]))

(defn blending-section []
  (let [{:keys [base overlay]} @blend-cursor
        multiply (color/blend-multiply base overlay)
        screen (color/blend-screen base overlay)
        overlay-blend (color/blend-overlay base overlay)]
    [:section.section
     [:h2 (:layers icons) "Blending Modes"]
     [:div.card
      [:div.blend-controls
       [labeled-field {:id "blend-base-color" :label "Base Color:"}
        [:input {:type "color" :value base
                 :on-change #(swap! state assoc-in [:blend :base] (-> % .-target .-value))}]]
       [labeled-field {:id "blend-overlay-color" :label "Overlay Color:"}
        [:input {:type "color" :value overlay
                 :on-change #(swap! state assoc-in [:blend :overlay] (-> % .-target .-value))}]]]
      [:div.blend-results
       [:div.blend-item
        [:h4 "Multiply"]
        [:div.blend-swatch {:style {:background multiply}}]
        [copyable-color multiply]]
       [:div.blend-item
        [:h4 "Screen"]
        [:div.blend-swatch {:style {:background screen}}]
        [copyable-color screen]]
       [:div.blend-item
        [:h4 "Overlay"]
        [:div.blend-swatch {:style {:background overlay-blend}}]
        [copyable-color overlay-blend]]]]]))

(defn tst-section []
  (let [base (:base @tst-cursor)
        factors (range 0.1 1.0 0.1)
        tints (map #(color/tint base %) factors)
        shades (map #(color/shade base %) factors)
        tones (map #(color/tone base %) factors)]
    [:section.section
     [:h2 (:grid icons) "Tints, Shades & Tones"]
     [:div.card
      [labeled-field {:id "tst-base-color" :label "Base Color:"}
       [:input {:type "color" :value base
                :on-change #(swap! state assoc-in [:tst :base] (-> % .-target .-value))}]]
      [:div.tst-grid
       (doall
        (for [[title label colors] [["Tints (Lighter)" "tint" tints]
                                    ["Shades (Darker)" "shade" shades]
                                    ["Tones (Less Saturated)" "tone" tones]]]
          ^{:key title}
          [:div.tst-section
           [:h4 title]
           [:div.tst-swatches
            (doall (map-indexed (fn [i c]
                                  (let [pct (str (* (inc i) 10) "%")
                                        hex (.toUpperCase c)]
                                    ^{:key i}
                                    [swatch-button
                                     {:class "tst-swatch"
                                      :style {:background c :color (color/get-contrast-text c)}
                                      :on-click #(copy-to-clipboard hex)
                                      :title (str "Click to copy " hex)
                                      :aria-label (str "Copy " pct " " label " " hex)}
                                     pct]))
                                colors))]]))]]]))

(defn gradient-section []
  (let [{:keys [start end steps space]} @gradient-cursor
        gradient (color/gradient [start end] steps (keyword space))]
    [:section.section
     [:h2 (:activity icons) "Interpolation & Gradients"]
     [:div.card
      [:div.gradient-controls
       [labeled-field {:id "gradient-start-color" :label "Start Color:"}
        [:input {:type "color" :value start
                 :on-change #(swap! state assoc-in [:gradient :start] (-> % .-target .-value))}]]
       [labeled-field {:id "gradient-end-color" :label "End Color:"}
        [:input {:type "color" :value end
                 :on-change #(swap! state assoc-in [:gradient :end] (-> % .-target .-value))}]]
       [labeled-field {:id "gradient-steps" :label "Steps:"}
        [:input {:type "range" :min 3 :max 20 :value steps
                 :aria-valuetext (str steps " steps")
                 :on-change #(swap! state assoc-in [:gradient :steps] (js/parseInt (-> % .-target .-value)))}]
        [:span steps]]
       [labeled-field {:id "gradient-color-space" :label "Color Space:"}
        [:select {:value space
                  :on-change #(swap! state assoc-in [:gradient :space] (-> % .-target .-value))}
         [:option {:value "rgb"} "RGB"]
         [:option {:value "hsl"} "HSL"]
         [:option {:value "hsv"} "HSV"]]]]
      [:div.gradient-display
       (doall (map-indexed (fn [i c]
                             ^{:key i}
                             [:div.gradient-step {:style {:background c :color (color/get-contrast-text c)} :data-color c}])
                           gradient))]]]))

(defn alpha-section []
  (let [{:keys [base overlay alpha-base alpha-overlay]} @alpha-cursor
        a-base (/ alpha-base 100.0)
        a-overlay (/ alpha-overlay 100.0)
        result (color/alpha-blend (color/with-alpha base a-base) (color/with-alpha overlay a-overlay))
        [_r _g _b a] (color/->rgba result)
        res-hex (color/->hex result)
        res-alpha (or a 1.0)]
    [:section.section
     [:h2 (:droplet icons) "Alpha Blending & Compositing"]
     [:div.card
      [:div.alpha-controls
       [labeled-field {:id "alpha-base-color" :label "Base Color:"}
        [:input {:type "color" :value base
                 :on-change #(swap! state assoc-in [:alpha :base] (-> % .-target .-value))}]]
       [labeled-field {:id "alpha-base-opacity" :label "Base Opacity:"}
        [:input {:type "range" :min 0 :max 100 :value alpha-base
                 :aria-valuetext (str alpha-base "% opacity")
                 :on-change #(swap! state assoc-in [:alpha :alpha-base] (js/parseInt (-> % .-target .-value)))}]
        [:span (.toFixed a-base 2)]]
       [labeled-field {:id "alpha-overlay-color" :label "Overlay Color:"}
        [:input {:type "color" :value overlay
                 :on-change #(swap! state assoc-in [:alpha :overlay] (-> % .-target .-value))}]]
       [labeled-field {:id "alpha-overlay-opacity" :label "Overlay Opacity:"}
        [:input {:type "range" :min 0 :max 100 :value alpha-overlay
                 :aria-valuetext (str alpha-overlay "% opacity")
                 :on-change #(swap! state assoc-in [:alpha :alpha-overlay] (js/parseInt (-> % .-target .-value)))}]
        [:span (.toFixed a-overlay 2)]]]
      [:div.alpha-result
       [:div.alpha-preview
        [:h4 "Base Color"]
        [:div.alpha-swatch
         [:div.alpha-swatch-inner {:style {:background base :opacity a-base}}]]
        [copyable-color base]]
       [:div.alpha-preview
        [:h4 "Overlay Color"]
        [:div.alpha-swatch
         [:div.alpha-swatch-inner {:style {:background overlay :opacity a-overlay}}]]
        [copyable-color overlay]]
       [:div.alpha-preview
        [:h4 "Result"]
        [:div.alpha-swatch
         [:div.alpha-swatch-inner {:style {:background res-hex :opacity res-alpha}}]]
        [copyable-color res-hex]]]]]))

(defn delta-section []
  (let [{:keys [color1 color2]} @delta-cursor
        de (color/delta-e color1 color2)
        [interpretation _] (cond
                             (< de 1) ["Not perceptible by human eyes" "excellent"]
                             (< de 2) ["Perceptible through close observation" "good"]
                             (< de 10) ["Perceptible at a glance" "fair"]
                             :else ["Colors are significantly different" "poor"])]
    [:section.section
     [:h2 (:eye icons) "Perceptual Color Difference (Delta E)"]
     [:div.card
      [:div.delta-controls
       [labeled-field {:id "delta-color-1" :label "Color 1:"}
        [:input {:type "color" :value color1
                 :on-change #(swap! state assoc-in [:delta :color1] (-> % .-target .-value))}]]
       [labeled-field {:id "delta-color-2" :label "Color 2:"}
        [:input {:type "color" :value color2
                 :on-change #(swap! state assoc-in [:delta :color2] (-> % .-target .-value))}]]]
      [:div.delta-result
       [:h3 "Delta E (CIE76)"]
       [:div.delta-value (.toFixed de 2)]
       [:div.delta-interpretation interpretation]
       [:div.delta-colors
        [copyable-color color1]
        [copyable-color color2]]]]]))

(def kelvin-presets
  (mapv (fn [{:keys [kelvin] :as preset}]
          (assoc preset :hex (color/kelvin->hex kelvin)))
        [{:name "Candle" :kelvin 1900}
         {:name "Sunrise" :kelvin 2700}
         {:name "Tungsten" :kelvin 3200}
         {:name "Fluorescent" :kelvin 4500}
         {:name "Daylight" :kelvin 6500}
         {:name "Overcast" :kelvin 7000}
         {:name "Blue Sky" :kelvin 10000}]))

(defn kelvin-section []
  (let [temp (:temp @kelvin-cursor)
        hex (color/kelvin->hex temp)
        description (cond
                      (< temp 2000) "Candlelight"
                      (< temp 3000) "Warm/Sunrise"
                      (< temp 4000) "Incandescent"
                      (< temp 5000) "Fluorescent"
                      (< temp 6000) "Daylight"
                      (< temp 7000) "Overcast Sky"
                      :else "Clear Blue Sky")]
    [:section.section
     [:h2 (:thermometer icons) "Color Temperature (Kelvin)"]
     [:div.card
      [labeled-field {:id "kelvin-temperature" :label "Temperature (K):"}
       [:input {:type "range" :min 1000 :max 15000 :step 100 :value temp
                :aria-valuetext (str temp " Kelvin")
                :on-change #(swap! state assoc-in [:kelvin :temp] (js/parseInt (-> % .-target .-value)))}]
       [:span (str temp "K")]]
      [:div.kelvin-display
       [:div.kelvin-swatch-container
        [copyable-color hex]]
       [:div.kelvin-info
        [:div.kelvin-info-item [:strong "Temperature"] (str temp "K")]
        [:div.kelvin-info-item [:strong "Description"] description]]]
      [:div.kelvin-presets
       (doall (map (fn [{:keys [name kelvin hex]}]
                     ^{:key name}
                     [swatch-button
                      {:class "kelvin-preset"
                       :on-click #(swap! state assoc-in [:kelvin :temp] kelvin)}
                      [:span.kelvin-preset-swatch {:style {:background hex}
                                                   :aria-hidden "true"}]
                      [:strong name]
                      [:span.kelvin-preset-value (str kelvin "K")]])
                   kelvin-presets))]]]))

(defn- contrast-row [tokens bg-key fg-key label]
  (let [bg (get tokens bg-key)
        fg (get tokens fg-key)
        ratio (color/contrast-ratio bg fg)]
    [:div.token-contrast-row
     [:div.token-contrast-row__meta
      [:span.token-contrast-row__label label]
      [:span.token-contrast-row__pair
       [:span.token-dot {:style {:background bg}}]
       [:span.token-dot {:style {:background fg}}]]]
     [:strong.token-contrast-row__ratio (str ratio ":1")]]))

(def theme-role-tokens
  [["Background" :background]
   ["On Background" :on-background]
   ["Surface" :surface]
   ["On Surface" :on-surface]
   ["Muted" :muted]
   ["On Muted" :on-muted]
   ["Primary" :primary]
   ["On Primary" :on-primary]
   ["Secondary" :secondary]
   ["On Secondary" :on-secondary]
   ["Accent" :accent]
   ["On Accent" :on-accent]
   ["Border" :border]
   ["Focus Ring" :focus-ring]])

(def theme-scale-steps [:50 :100 :200 :300 :400 :500 :600 :700 :800 :900])

(def theme-export-tabs
  [{:id "css" :label "CSS Variables" :filename "theme.css" :mime "text/css;charset=utf-8"}
   {:id "tailwind" :label "Tailwind v4" :filename "theme.css" :mime "text/css;charset=utf-8"}
   {:id "scss" :label "SCSS" :filename "theme.scss" :mime "text/x-scss;charset=utf-8"}
   {:id "json" :label "JSON" :filename "theme.json" :mime "application/json;charset=utf-8"}])

(def theme-color-formats
  [{:value "hex" :label "HEX"}
   {:value "oklch" :label "OKLCH"}
   {:value "rgb" :label "RGB"}
   {:value "hsl" :label "HSL"}])

(defn- sanitize-prefix
  "Normalize user prefix input to valid CSS/SCSS identifier characters,
   falling back to \"ct\" when empty."
  [raw]
  (let [cleaned (-> (or raw "")
                    str/trim
                    (str/replace #"[^A-Za-z0-9_-]+" "-")
                    (str/replace #"-{2,}" "-")
                    (str/replace #"^-+|-+$" ""))]
    (cond
      (str/blank? cleaned) "ct"
      (re-matches #"^[0-9].*" cleaned) (str "ct-" cleaned)
      :else cleaned)))

(defn- format-theme-color
  "Format a hex color string into valid CSS syntax for the chosen color format."
  [hex color-format]
  (case color-format
    "oklch" (format-oklch (color/rgb->oklch (color/->rgb hex)))
    "rgb" (format-rgb (color/->rgb hex))
    "hsl" (let [[h s l] (color/round-coords
                         (color/rgb->hsl (color/->rgb hex) {:full-precision? true})
                         {:decimal-places 2})]
            (str "hsl(" h ", " s "%, " l "%)"))
    (.toUpperCase (color/->hex hex))))

(defn- ordered-css-var-lines
  "Format CSS custom properties from `color/theme->css-vars` in canonical
   role-token and scale order."
  [theme prefix color-format include-scale?]
  (let [css-prefix (str "--" prefix "-")
        css-vars (color/theme->css-vars theme {:prefix css-prefix})
        role-lines (for [[_ k] theme-role-tokens
                         :let [var-name (str css-prefix (name k))
                               hex (get css-vars var-name)]
                         :when hex]
                     (str "  " var-name ": " (format-theme-color hex color-format) ";"))
        scale-lines (when include-scale?
                      (for [k theme-scale-steps
                            :let [var-name (str css-prefix "scale-" (name k))
                                  hex (get css-vars var-name)]
                            :when hex]
                        (str "  " var-name ": " (format-theme-color hex color-format) ";")))]
    (if (seq scale-lines)
      (str (str/join "\n" role-lines)
           "\n\n  /* Scale */\n"
           (str/join "\n" scale-lines))
      (str/join "\n" role-lines))))

(defn- export-css-vars
  [tokens dark-tokens prefix color-format include-both?]
  (let [base-block (str ":root {\n"
                        (ordered-css-var-lines tokens prefix color-format true)
                        "\n}")]
    (if include-both?
      (str base-block
           "\n\n@media (prefers-color-scheme: dark) {\n  :root {\n"
           (str/join "\n"
                     (map #(str "  " %)
                          (str/split-lines
                           (ordered-css-var-lines dark-tokens prefix color-format false))))
           "\n  }\n}")
      base-block)))

(defn- tailwind-role-lines
  [theme prefix color-format indent]
  (for [[_ k] theme-role-tokens
        :let [hex (get theme k)]
        :when hex]
    (str indent "--color-" prefix "-" (name k) ": " (format-theme-color hex color-format) ";")))

(defn- export-tailwind-v4
  [tokens dark-tokens prefix color-format include-both?]
  (let [scale (:scale tokens)
        role-lines (tailwind-role-lines tokens prefix color-format "  ")
        scale-lines (for [k theme-scale-steps
                          :let [hex (get scale k)]
                          :when hex]
                      (str "  --color-" prefix "-" (name k) ": " (format-theme-color hex color-format) ";"))
        theme-block (str "@theme {\n"
                         (str/join "\n" role-lines)
                         "\n\n  /* Scale */\n"
                         (str/join "\n" scale-lines)
                         "\n}")]
    (if include-both?
      (str theme-block
           "\n\n@media (prefers-color-scheme: dark) {\n  :root {\n"
           (str/join "\n" (tailwind-role-lines dark-tokens prefix color-format "    "))
           "\n  }\n}")
      theme-block)))

(defn- scss-map-block
  [var-name entries]
  (str "$" var-name ": (\n"
       (str/join "\n"
                 (map (fn [[k v]] (str "  \"" k "\": " v ",")) entries))
       "\n);"))

(defn- export-scss
  [tokens dark-tokens prefix color-format include-both?]
  (let [scale (:scale tokens)
        scale-entries (for [k theme-scale-steps
                            :let [hex (get scale k)]
                            :when hex]
                        [(name k) (format-theme-color hex color-format)])]
    (if include-both?
      (let [role-entries (fn [theme]
                           (for [[_ k] theme-role-tokens
                                 :let [hex (get theme k)]
                                 :when hex]
                             [(name k) (format-theme-color hex color-format)]))]
        (str (scss-map-block (str prefix "-light") (role-entries tokens))
             "\n\n"
             (scss-map-block (str prefix "-dark") (role-entries dark-tokens))
             "\n\n"
             (scss-map-block (str prefix "-scale") scale-entries)))
      (let [role-lines (for [[_ k] theme-role-tokens
                             :let [hex (get tokens k)]
                             :when hex]
                         (str "$" prefix "-" (name k) ": " (format-theme-color hex color-format) ";"))
            scale-lines (for [[step val] scale-entries]
                          (str "$" prefix "-scale-" step ": " val ";"))]
        (str (str/join "\n" role-lines)
             "\n\n// Scale\n"
             (str/join "\n" scale-lines))))))

(defn- ordered-js-object
  "Build a JS object preserving insertion order of `[k v]` pairs."
  [entries]
  (let [obj #js {}]
    (doseq [[k v] entries]
      (aset obj k v))
    obj))

(defn- export-json
  [tokens dark-tokens prefix color-format include-both? mode level]
  (let [role-obj (fn [theme]
                   (ordered-js-object
                    (for [[_ k] theme-role-tokens
                          :let [hex (get theme k)]
                          :when hex]
                      [(name k) (format-theme-color hex color-format)])))
        scale-obj (ordered-js-object
                   (for [k theme-scale-steps
                         :let [hex (get (:scale tokens) k)]
                         :when hex]
                     [(name k) (format-theme-color hex color-format)]))
        payload (if include-both?
                  (ordered-js-object
                   [["prefix" prefix]
                    ["mode" "both"]
                    ["level" level]
                    ["format" color-format]
                    ["light" (role-obj tokens)]
                    ["dark" (role-obj dark-tokens)]
                    ["scale" scale-obj]])
                  (ordered-js-object
                   [["prefix" prefix]
                    ["mode" mode]
                    ["level" level]
                    ["format" color-format]
                    ["tokens" (role-obj tokens)]
                    ["scale" scale-obj]]))]
    (js/JSON.stringify payload nil 2)))

(defn- generate-theme-export
  [{:keys [base mode level export-format color-format prefix include-both?]}]
  (let [norm-prefix (sanitize-prefix prefix)
        level-kw (keyword level)
        primary-tokens (if include-both?
                         (color/accessible-theme base {:mode :light :level level-kw})
                         (color/accessible-theme base {:mode (keyword mode) :level level-kw}))
        dark-tokens (when include-both?
                      (color/accessible-theme base {:mode :dark :level level-kw}))]
    (case export-format
      "tailwind" (export-tailwind-v4 primary-tokens dark-tokens norm-prefix color-format include-both?)
      "scss" (export-scss primary-tokens dark-tokens norm-prefix color-format include-both?)
      "json" (export-json primary-tokens dark-tokens norm-prefix color-format include-both? mode level)
      (export-css-vars primary-tokens dark-tokens norm-prefix color-format include-both?))))

(defn- download-file!
  "Trigger a client-side file download via Blob and object URL."
  [content filename mime]
  (let [blob (js/Blob. #js [content] #js {:type mime})
        url (.createObjectURL js/URL blob)
        link (js/document.createElement "a")]
    (set! (.-href link) url)
    (set! (.-download link) filename)
    (set! (.. link -style -display) "none")
    (.appendChild js/document.body link)
    (.click link)
    (.removeChild js/document.body link)
    (js/setTimeout #(.revokeObjectURL js/URL url) 1000)
    (show-toast! (str "Downloaded " filename))))

(defn- token-chip [tokens label k color-format]
  (let [hex (get tokens k)
        formatted (format-theme-color hex color-format)]
    [:button.token-chip
     {:type "button"
      :on-click #(copy-to-clipboard formatted)
      :title (str "Copy " label ": " formatted)
      :aria-label (str "Copy " label " token " formatted)}
     [:span.token-chip__head
      [:span.token-chip__swatch {:style {:background hex}
                                 :aria-hidden "true"}]
      [:span.token-chip__label label]]
     [:code.token-chip__hex formatted]]))

(defn- handle-export-tab-keydown [e active-id]
  (let [tab-ids (mapv :id theme-export-tabs)
        idx (.indexOf tab-ids active-id)
        next-idx (case (.-key e)
                   "ArrowRight" (mod (inc idx) (count tab-ids))
                   "ArrowLeft" (mod (dec idx) (count tab-ids))
                   "Home" 0
                   "End" (dec (count tab-ids))
                   nil)]
    (when (some? next-idx)
      (.preventDefault e)
      (let [next-id (nth tab-ids next-idx)]
        (swap! state assoc-in [:theme-generator :export-format] next-id)
        (when-let [el (js/document.getElementById (str "theme-export-tab-" next-id))]
          (.focus el))))))

(defn theme-generator-section []
  (let [{:keys [base mode level export-format color-format prefix include-both?] :as tg}
        @theme-generator-cursor
        tokens (color/accessible-theme base {:mode (keyword mode)
                                             :level (keyword level)})
        scale (:scale tokens)
        active-tab (or (some #(when (= (:id %) export-format) %) theme-export-tabs)
                       (first theme-export-tabs))
        export-code (generate-theme-export tg)
        preview-style {:background (:background tokens)
                       :color (:on-background tokens)}
        primary-style {:background (:primary tokens)
                       :color (:on-primary tokens)}
        secondary-style {:background (:secondary tokens)
                         :color (:on-secondary tokens)}
        accent-style {:background (:accent tokens)
                      :color (:on-accent tokens)}]
    [:section.section
     [:h2 (:box icons) "Accessible Theme Generator"]
     [:div.card
      [:div.theme-controls
       [labeled-field {:id "theme-brand-color" :label "Brand Color:"}
        [:input {:type "color" :value base
                 :on-change #(swap! state assoc-in
                                    [:theme-generator :base]
                                    (-> % .-target .-value))}]]
       [labeled-field {:id "theme-mode" :label "Mode:"}
        [:select {:value mode
                  :on-change #(swap! state assoc-in
                                     [:theme-generator :mode]
                                     (-> % .-target .-value))}
         [:option {:value "light"} "Light"]
         [:option {:value "dark"} "Dark"]]]
       [labeled-field {:id "theme-contrast" :label "Contrast:"}
        [:select {:value level
                  :on-change #(swap! state assoc-in
                                     [:theme-generator :level]
                                     (-> % .-target .-value))}
         [:option {:value "aa"} "WCAG AA"]
         [:option {:value "aa-large"} "WCAG AA Large"]
         [:option {:value "aaa"} "WCAG AAA"]]]]
      [:div.theme-preview {:style preview-style}
       [:div.theme-preview__panel {:style {:background (:surface tokens)
                                           :color (:on-surface tokens)}}
        [:div.theme-preview__eyebrow "Generated tokens"]
        [:h3 "Production UI theme from one color"]
        [:p
         "Primary, secondary, accent, surfaces, text, borders, focus, "
         "and scale tokens are calculated together."]
        [:div.theme-preview__actions
         [:button.theme-preview__button {:type "button" :style primary-style} "Primary"]
         [:button.theme-preview__button {:type "button" :style secondary-style} "Secondary"]
         [:button.theme-preview__button {:type "button" :style accent-style} "Accent"]]]]
      [:div.token-card.token-card--roles
       [:div.token-card__header
        [:h4 "Role Tokens"]
        [:span "14 semantic tokens · Click to copy"]]
       [:div.token-list
        (doall
         (for [[label k] theme-role-tokens]
           ^{:key k}
           [token-chip tokens label k color-format]))]]
      [:div.theme-export-panel
       [:div.theme-export-tabs
        {:role "tablist"
         :aria-label "Export format"}
        (doall
         (for [{:keys [id label]} theme-export-tabs
               :let [selected? (= id (:id active-tab))]]
           ^{:key id}
           [:button.theme-export-tab
            {:id (str "theme-export-tab-" id)
             :type "button"
             :role "tab"
             :aria-selected (str selected?)
             :aria-controls "theme-export-tabpanel"
             :tab-index (if selected? 0 -1)
             :class (when selected? "is-active")
             :on-click #(swap! state assoc-in [:theme-generator :export-format] id)
             :on-key-down #(handle-export-tab-keydown % (:id active-tab))}
            label]))]
       [:div.theme-export-toolbar
        [:div.theme-export-toolbar__group
         [:div.theme-export-field
          [:label {:for "theme-export-prefix"} "Prefix:"]
          [:input#theme-export-prefix.theme-export-prefix
           {:type "text"
            :value prefix
            :placeholder "ct"
            :spell-check false
            :aria-label "Custom token prefix"
            :on-change #(swap! state assoc-in
                               [:theme-generator :prefix]
                               (-> % .-target .-value))}]]
         [:div.theme-export-field
          [:label {:for "theme-export-color-format"} "Color Format:"]
          [:select#theme-export-color-format.theme-export-select
           {:value color-format
            :on-change #(swap! state assoc-in
                               [:theme-generator :color-format]
                               (-> % .-target .-value))}
           (doall
            (for [{:keys [value label]} theme-color-formats]
              ^{:key value}
              [:option {:value value} label]))]]]
        [:div.theme-export-toggle
         [:span#theme-export-both-label.theme-export-toggle__label "Light + Dark"]
         [:button.theme-export-switch
          {:type "button"
           :role "switch"
           :aria-checked (str (boolean include-both?))
           :aria-labelledby "theme-export-both-label"
           :class (when include-both? "is-checked")
           :on-click #(swap! state update-in [:theme-generator :include-both?] not)}
          [:span.theme-export-switch__knob {:aria-hidden "true"}]]]]
       [:div#theme-export-tabpanel.theme-export-body
        {:role "tabpanel"
         :aria-labelledby (str "theme-export-tab-" (:id active-tab))}
        [:pre.theme-export-preview
         {:tab-index 0
          :aria-label (str (:label active-tab) " code preview")}
         [:code export-code]]
        [:div.theme-export-actions
         [:button.btn.btn-secondary
          {:type "button"
           :on-click #(download-file! export-code (:filename active-tab) (:mime active-tab))}
          (:download icons) "Download File"]
         [:button.btn.btn-primary
          {:type "button"
           :on-click #(copy-to-clipboard export-code (str "Copied " (:label active-tab)))}
          (:clipboard icons) "Copy Code"]]]]
      [:div.token-card.token-card--contrast
       [:div.token-card__header
        [:h4 "Contrast Pairs"]
        [:span (str/upper-case level)]]
       [:div.token-contrast-grid
        [contrast-row tokens :background :on-background "Background"]
        [contrast-row tokens :surface :on-surface "Surface"]
        [contrast-row tokens :muted :on-muted "Muted"]
        [contrast-row tokens :primary :on-primary "Primary"]
        [contrast-row tokens :secondary :on-secondary "Secondary"]
        [contrast-row tokens :accent :on-accent "Accent"]]]
      [:div.token-card.token-card--scale
       [:div.token-card__header
        [:h4 "Color Scale"]
        [:span "50-900"]]
       [:div.theme-scale
        (doall
         (for [k theme-scale-steps
               :let [hex (get scale k)]]
           (when hex
             ^{:key k}
             [:button.theme-scale__swatch
              {:type "button"
               :style {:background hex :color (color/get-contrast-text hex)}
               :on-click #(copy-to-clipboard (format-theme-color hex color-format))}
              [:span.theme-scale__step (name k)]
              [:code.theme-scale__hex (.toUpperCase hex)]])))]]]]))

(defn contrast-section []
  (let [{:keys [bg fg]} @contrast-cursor
        ratio (color/contrast-ratio bg fg)
        pass-aa (color/accessible? bg fg :aa)
        pass-aa-large (color/accessible? bg fg :aa-large)
        pass-aaa (color/accessible? bg fg :aaa)]
    [:section.section
     [:h2 (:contrast icons) "Accessibility & Contrast"]
     [:div.card
      [:div.contrast-controls
       [labeled-field {:id "contrast-background" :label "Background:"}
        [:input {:type "color" :value bg
                 :on-change #(swap! state assoc-in [:contrast :bg] (-> % .-target .-value))}]
        [copyable-color bg]]
       [labeled-field {:id "contrast-foreground" :label "Foreground:"}
        [:input {:type "color" :value fg
                 :on-change #(swap! state assoc-in [:contrast :fg] (-> % .-target .-value))}]
        [copyable-color fg]]]
      [:div.contrast-result
       [:div.contrast-ratio-display
        [:div.contrast-ratio-value (str ratio ":1")]]
       [:div.contrast-wcag
        [:div.wcag-item {:class (if pass-aa "pass" "fail")}
         [:strong "WCAG AA"]
         [:div "Normal Text"]
         [:div.wcag-item__result (if pass-aa [:<> (:check icons) " Pass"] [:<> (:x icons) " Fail"])]]
        [:div.wcag-item {:class (if pass-aa-large "pass" "fail")}
         [:strong "WCAG AA"]
         [:div "Large Text"]
         [:div.wcag-item__result (if pass-aa-large [:<> (:check icons) " Pass"] [:<> (:x icons) " Fail"])]]
        [:div.wcag-item {:class (if pass-aaa "pass" "fail")}
         [:strong "WCAG AAA"]
         [:div "Normal Text"]
         [:div.wcag-item__result (if pass-aaa [:<> (:check icons) " Pass"] [:<> (:x icons) " Fail"])]]]
       [:div.contrast-preview {:style {:background bg :color fg}}
        "Sample text with this color combination"]]]]))

(defn harmony-section []
  (let [base (:base @harmony-cursor)
        comp (color/complementary base)
        analog (color/analogous base)
        triad (color/triadic base)
        tetrad (color/tetradic base)]
    [:section.section
     [:h2 (:aperture icons) "Color Harmony"]
     [:div.card
      [labeled-field {:id "harmony-base-color" :label "Base Color:"}
       [:input {:type "color" :value base
                :on-change #(swap! state assoc-in [:harmony :base] (-> % .-target .-value))}]]
      [:div.harmony-grid
       [:div.harmony-section
        [:h4 "Complementary"]
        [:div.harmony-swatches
         [copyable-color base]
         [copyable-color comp]]]
       [:div.harmony-section
        [:h4 "Analogous"]
        [:div.harmony-swatches
         (doall (map-indexed (fn [i c] ^{:key i} [copyable-color c]) analog))]]
       [:div.harmony-section
        [:h4 "Triadic"]
        [:div.harmony-swatches
         (doall (map-indexed (fn [i c] ^{:key i} [copyable-color c]) triad))]]
       [:div.harmony-section
        [:h4 "Tetradic (Square)"]
        [:div.harmony-swatches
         (doall (map-indexed (fn [i c] ^{:key i} [copyable-color c]) tetrad))]]]]]))

(def palette-strategies
  [["analogous" "Analogous"]
   ["monochromatic" "Monochromatic"]
   ["triadic" "Triadic"]
   ["tetradic" "Tetradic"]
   ["split-complementary" "Split Complementary"]
   ["random" "Random"]])

(defn generate-palette! []
  (swap! state update :palette with-palette-colors))

(defn randomize-palette! []
  (let [new-base (color/random-color)]
    (swap! state update :palette #(with-palette-colors (assoc % :base new-base)))))

(defn palette-section []
  (let [{:keys [base strategy count colors]} @palette-cursor]
    [:section.section
     [:h2 (:palette icons) "Palette Generator"]
     [:div.card
      [:div.palette-controls
       [labeled-field {:id "palette-base-color" :label "Base Color:"}
        [:input {:type "color" :value base
                 :on-change (fn [e]
                              (let [v (-> e .-target .-value)]
                                (swap! state update :palette
                                       #(with-palette-colors (assoc % :base v)))))}]]
       [labeled-field {:id "palette-strategy" :label "Strategy:"}
        [:select {:value strategy
                  :on-change (fn [e]
                               (let [v (-> e .-target .-value)]
                                 (swap! state update :palette
                                        #(with-palette-colors (assoc % :strategy v)))))}
         (doall (for [[v label] palette-strategies]
                  ^{:key v}
                  [:option {:value v} label]))]]
       [labeled-field {:id "palette-count" :label "Count:"}
        [:input {:type "range" :min 3 :max 12 :value count
                 :aria-valuetext (str count " colors")
                 :on-change (fn [e]
                              (let [v (js/parseInt (-> e .-target .-value))]
                                (swap! state update :palette
                                       #(with-palette-colors (assoc % :count v)))))}]
        [:span count]]
       [:div.palette-actions
        [:button.btn.btn-primary {:on-click generate-palette!}
         (:zap icons) "Generate"]
        [:button.btn.btn-secondary {:on-click randomize-palette!}
         (:shuffle icons) "Randomize"]]]
      (when (seq colors)
        [:<>
         [:div.palette-display
          (doall (map-indexed
                  (fn [i hex]
                    (let [upper-hex (.toUpperCase hex)
                          text-color (color/get-contrast-text hex)]
                      ^{:key i}
                      [swatch-button
                       {:class "palette-swatch"
                        :style {:background hex :color text-color}
                        :on-click #(copy-to-clipboard upper-hex)
                        :title (str "Click to copy " upper-hex)
                        :aria-label (str "Copy color " upper-hex)}
                       [:span.palette-swatch__copy {:aria-hidden "true"} (:clipboard icons)]
                       [:span.palette-swatch__label
                        [:span.palette-swatch__hex upper-hex]]]))
                  colors))]
         [:div.palette-export
          [:button.btn.btn-secondary
           {:on-click #(copy-to-clipboard
                        (str/join "\n" (map (fn [c] (.toUpperCase c)) colors)))}
           (:clipboard icons) "Copy All"]]])]]))

(def nav-items
  [{:id "picker"    :icon :target      :label "Picker"}
   {:id "converter" :icon :repeat      :label "Converter"}
   {:id "blending"  :icon :layers      :label "Blending"}
   {:id "tst"       :icon :grid        :label "Tints/Shades"}
   {:id "gradient"  :icon :activity    :label "Gradients"}
   {:id "alpha"     :icon :droplet     :label "Alpha"}
   {:id "delta"     :icon :eye         :label "Delta E"}
   {:id "kelvin"    :icon :thermometer :label "Kelvin"}
   {:id "theme"     :icon :box         :label "Theme"}
   {:id "contrast"  :icon :contrast    :label "Contrast"}
   {:id "harmony"   :icon :aperture    :label "Harmony"}
   {:id "palette"   :icon :palette     :label "Palette"}])

(defn section-nav []
  [:nav.section-nav {:aria-label "Tool sections"}
   (doall
    (for [{:keys [id icon label]} nav-items]
      ^{:key id}
      [:a {:href (str "#" id)}
       (get icons icon)
       label]))])

(defn toast-component []
  (when-let [msg @toast]
    [:div.toast msg]))

(defn app []
  [:<>
   [toast-component]
   [section-nav]
   [:div {:id "picker"}    [color-picker-section]]
   [:div {:id "converter"} [converter-section]]
   [:div {:id "blending"}  [blending-section]]
   [:div {:id "tst"}       [tst-section]]
   [:div {:id "gradient"}  [gradient-section]]
   [:div {:id "alpha"}     [alpha-section]]
   [:div {:id "delta"}     [delta-section]]
   [:div {:id "kelvin"}    [kelvin-section]]
   [:div {:id "theme"}     [theme-generator-section]]
   [:div {:id "contrast"}  [contrast-section]]
   [:div {:id "harmony"}   [harmony-section]]
   [:div {:id "palette"}   [palette-section]]])

(defonce toggle-root
  (when-let [el (js/document.getElementById "theme-toggle-mount")]
    (rdomc/create-root el)))

(defn init []
  (init-theme!)
  (when toggle-root
    (rdomc/render toggle-root [theme-toggle]))
  (start! {:body [#'app]
           :title-prefix "Reagent: "
           :css-infiles ["site/public/css/examples.css"
                         "site/public/css/main.css"]}))
