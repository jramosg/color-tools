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
    :theme-generator {:base default-color :mode "light" :level "aa"}
    :contrast {:bg default-color :fg "#ffffff"}
    :harmony {:base default-color}
    :palette (with-palette-colors {:base default-color :strategy "analogous" :count 6})
    :sync-all? false}))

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
(def sync-all-cursor (r/cursor state [:sync-all?]))

(defonce toolbar-input (r/atom (.toUpperCase default-color)))
(defonce toolbar-error (r/atom nil))
(defonce active-section (r/atom "picker"))
(defonce undo-snapshot (atom nil))
(defonce scroll-spy-paused-until (atom 0))
(defonce scroll-spy-initialized? (atom false))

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

(def valid-section-ids
  (set (map :id nav-items)))

(def ^:private broadcast-keys
  [:blend :tst :gradient :alpha :delta :harmony :theme-generator :contrast :converter :palette])

(defn- apply-color-to-tools [m hex]
  (-> m
      (assoc-in [:blend :base] hex)
      (assoc-in [:tst :base] hex)
      (assoc-in [:gradient :start] hex)
      (assoc-in [:alpha :overlay] hex)
      (assoc-in [:delta :color1] hex)
      (assoc-in [:harmony :base] hex)
      (assoc-in [:theme-generator :base] hex)
      (assoc-in [:contrast :bg] hex)
      (assoc :converter {:input hex :format "auto"})
      (update :palette #(with-palette-colors (assoc % :base hex)))))

(defn- strip-hash [hex]
  (str/replace (str/lower-case (or hex "")) #"^#" ""))

(defn sync-url! [hex section]
  (when (and (exists? js/window)
             (.-history js/window)
             (.-replaceState js/window.history))
    (try
      (let [url (js/URL. js/window.location.href)
            params (.-searchParams url)]
        (when (and hex (color/valid-hex? hex))
          (.set params "color" (strip-hash hex)))
        (when (contains? valid-section-ids section)
          (.set params "section" section))
        (set! (.-hash url) "")
        (.replaceState js/window.history nil "" (str (.-pathname url) (.-search url))))
      (catch :default _ nil))))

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
   :zap [icon [:g [:polygon {:points "13 2 3 14 12 14 11 22 21 10 12 10 13 2"}]]]
   :link [icon [:g [:path {:d "M10 13a5 5 0 0 0 7.54.54l3-3a5 5 0 0 0-7.07-7.07l-1.72 1.71"}]
                [:path {:d "M14 11a5 5 0 0 0-7.54-.54l-3 3a5 5 0 0 0 7.07 7.07l1.71-1.71"}]]]})

(defonce toast-timeout (atom nil))
(defonce toast (r/atom nil))

(defn show-toast!
  ([msg]
   (show-toast! msg nil))
  ([msg {:keys [action-label on-action duration-ms]
         :or {duration-ms 1800}}]
   (when @toast-timeout (js/clearTimeout @toast-timeout))
   (reset! toast {:message msg
                  :action-label action-label
                  :on-action on-action})
   (reset! toast-timeout (js/setTimeout #(reset! toast nil) duration-ms))))

(defn undo-bulk-apply! []
  (when-let [snapshot @undo-snapshot]
    (swap! state merge snapshot)
    (reset! undo-snapshot nil)
    (show-toast! "Restored previous tool colors")))

(defn apply-active-color-to-all! []
  (let [hex @color-picker-cursor
        snapshot (select-keys @state broadcast-keys)]
    (reset! undo-snapshot snapshot)
    (swap! state apply-color-to-tools hex)
    (show-toast! (str "Applied " (.toUpperCase hex) " to all tools")
                 {:action-label "Undo"
                  :on-action undo-bulk-apply!
                  :duration-ms 5000})))

(defn set-active-color!
  ([hex]
   (set-active-color! hex {:sync-input? true}))
  ([hex {:keys [sync-input?] :or {sync-input? true}}]
   (let [normalized (str/lower-case hex)]
     (swap! state (fn [m]
                    (let [m' (assoc m :color-picker normalized)]
                      (if (:sync-all? m')
                        (apply-color-to-tools m' normalized)
                        m'))))
     (when sync-input?
       (reset! toolbar-input (.toUpperCase normalized))
       (reset! toolbar-error nil))
     (sync-url! normalized @active-section))))

(defn toggle-sync-all! []
  (let [next-sync? (not @sync-all-cursor)]
    (swap! state assoc :sync-all? next-sync?)
    (when next-sync?
      (apply-active-color-to-all!))))

(defn copy-to-clipboard [text]
  (-> (js/navigator.clipboard.writeText text)
      (.then #(show-toast! (str "Copied " text)))
      (.catch (fn [_]
                ;; fallback for non-HTTPS
                (let [el (js/document.createElement "textarea")]
                  (set! (.-value el) text)
                  (.appendChild js/document.body el)
                  (.select el)
                  (js/document.execCommand "copy")
                  (.removeChild js/document.body el)
                  (show-toast! (str "Copied " text)))))))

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
        sync-all? @sync-all-cursor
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
                  :on-change #(set-active-color! (-> % .-target .-value))}]]
        [format-selector]
        [:p.picker-sync-hint
         (if sync-all?
           "Sync is on: changes update all compatible tools."
           "Sync is off: changes stay in Picker unless you apply to all.")]]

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
              [:small "Outside sRGB: channels clamped"])
            [:button.converter-use-active
             {:type "button"
              :on-click (fn []
                          (set-active-color! hex)
                          (show-toast! (str "Active color set to " (.toUpperCase hex))))}
             (:target icons) "Use as active color"]]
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

(defn- token-chip [tokens label k]
  (let [hex (get tokens k)]
    [:button.token-chip
     {:type "button"
      :on-click #(copy-to-clipboard (.toUpperCase hex))
      :title (str "Copy " label " token")
      :aria-label (str "Copy " label " token " hex)}
     [:span.token-chip__swatch {:style {:background hex}}]
     [:span.token-chip__label label]
     [:code.token-chip__hex (.toUpperCase hex)]]))

(defn- css-vars-text [tokens]
  (let [css-vars (color/theme->css-vars tokens)]
    (str ":root {\n"
         (str/join "\n"
                   (map (fn [[k v]] (str "  " k ": " v ";"))
                        (sort-by key css-vars)))
         "\n}")))

(def theme-scale-steps [:50 :100 :200 :300 :400 :500 :600 :700 :800 :900])

(defn theme-generator-section []
  (let [{:keys [base mode level]} @theme-generator-cursor
        tokens (color/accessible-theme base {:mode (keyword mode)
                                             :level (keyword level)})
        scale (:scale tokens)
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
         [:button.theme-preview__button {:style primary-style} "Primary"]
         [:button.theme-preview__button {:style secondary-style} "Secondary"]
         [:button.theme-preview__button {:style accent-style} "Accent"]]]]
      [:div.token-grid
       [:div.token-card
        [:div.token-card__header
         [:h4 "Role Tokens"]
         [:span "Click to copy"]]
        [:div.token-list
         (doall
          (for [[label k] [["Background" :background]
                           ["Surface" :surface]
                           ["Primary" :primary]
                           ["Secondary" :secondary]
                           ["Accent" :accent]
                           ["Focus" :focus-ring]]]
            ^{:key label}
            [token-chip tokens label k]))]]
       [:div.token-card
        [:div.token-card__header
         [:h4 "Contrast Pairs"]
         [:span (str/upper-case level)]]
        [contrast-row tokens :background :on-background "Background"]
        [contrast-row tokens :surface :on-surface "Surface"]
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
               :on-click #(copy-to-clipboard (.toUpperCase hex))}
              [:span.theme-scale__step (name k)]
              [:code.theme-scale__hex (.toUpperCase hex)]])))]]
      [:div.palette-export
       [:button.btn.btn-primary
        {:on-click #(copy-to-clipboard (css-vars-text tokens))}
        (:clipboard icons) "Copy CSS Variables"]]]]))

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

(defn- scroll-to-section! [section-id behavior]
  (when-let [el (js/document.getElementById section-id)]
    (reset! scroll-spy-paused-until (+ (js/Date.now) 700))
    (.scrollIntoView el #js {:behavior behavior :block "start"})))

(defn- select-section! [section-id]
  (reset! active-section section-id)
  (sync-url! @color-picker-cursor section-id)
  (scroll-to-section! section-id "smooth"))

(defn- copy-share-link! []
  (sync-url! @color-picker-cursor @active-section)
  (copy-to-clipboard js/window.location.href))

(defn- handle-toolbar-input-change [e]
  (let [raw (-> e .-target .-value)]
    (reset! toolbar-input raw)
    (if (str/blank? raw)
      (reset! toolbar-error "Enter a hex or CSS color")
      (if-let [{:keys [hex]} (parse-color-input raw "auto")]
        (do
          (reset! toolbar-error nil)
          (set-active-color! hex {:sync-input? false}))
        (reset! toolbar-error "Invalid color")))))

(defn- handle-toolbar-input-blur []
  (when-not @toolbar-error
    (reset! toolbar-input (.toUpperCase @color-picker-cursor))))

(defn workspace-toolbar []
  (let [active-hex @color-picker-cursor
        input-val @toolbar-input
        error-msg @toolbar-error
        sync-all? @sync-all-cursor
        current-section @active-section]
    [:div.workspace-toolbar {:role "region" :aria-label "Active color workspace toolbar"}
     [:div.workspace-toolbar__utility
      [:div.workspace-toolbar__controls
       [:div.toolbar-color-group
        [:span.toolbar-swatch
         {:style {:background-color active-hex}
          :aria-hidden "true"}]
        [:label.sr-only {:for "toolbar-color-input"} "Active color value"]
        [:input#toolbar-color-input.toolbar-color-input
         {:type "text"
          :value input-val
          :spell-check false
          :placeholder "#3498DB or rgb(...)"
          :aria-invalid (boolean error-msg)
          :aria-describedby (when error-msg "toolbar-color-error")
          :class (when error-msg "is-invalid")
          :on-change handle-toolbar-input-change
          :on-blur handle-toolbar-input-blur}]
        (when error-msg
          [:span#toolbar-color-error.toolbar-error {:role "alert"} error-msg])]
       [:span.toolbar-divider {:aria-hidden "true"}]
       [:button.toolbar-switch
        {:type "button"
         :role "switch"
         :id "sync-all-toggle"
         :aria-checked (str (boolean sync-all?))
         :class (when sync-all? "is-on")
         :on-click toggle-sync-all!}
        [:span.toolbar-switch__track {:aria-hidden "true"}
         [:span.toolbar-switch__thumb]]
        [:span.toolbar-switch__label "Sync to all tools"]]
       [:button.toolbar-btn
        {:type "button"
         :id "apply-all-btn"
         :on-click apply-active-color-to-all!}
        "Apply to all"]]
      [:button.toolbar-share-btn
       {:type "button"
        :id "copy-share-link-btn"
        :on-click copy-share-link!}
       (:link icons)
       [:span.toolbar-share-btn__label "Copy share link"]]]
     [:nav.section-nav {:aria-label "Tool sections"}
      (doall
       (for [{:keys [id icon label]} nav-items
             :let [active? (= current-section id)]]
         ^{:key id}
         [:a {:href (str "#" id)
              :class (when active? "is-active")
              :aria-current (when active? "location")
              :on-click (fn [e]
                          (.preventDefault e)
                          (select-section! id))}
          (get icons icon)
          [:span label]]))]]))

(defn toast-component []
  (when-let [{:keys [message action-label on-action]} @toast]
    [:div.toast {:role "status" :aria-live "polite"}
     [:span.toast__message message]
     (when (and action-label on-action)
       [:button.toast__action
        {:type "button"
         :on-click on-action}
        action-label])]))

(defn app []
  [:<>
   [toast-component]
   [workspace-toolbar]
   [:div.tool-anchor {:id "picker"}    [color-picker-section]]
   [:div.tool-anchor {:id "converter"} [converter-section]]
   [:div.tool-anchor {:id "blending"}  [blending-section]]
   [:div.tool-anchor {:id "tst"}       [tst-section]]
   [:div.tool-anchor {:id "gradient"}  [gradient-section]]
   [:div.tool-anchor {:id "alpha"}     [alpha-section]]
   [:div.tool-anchor {:id "delta"}     [delta-section]]
   [:div.tool-anchor {:id "kelvin"}    [kelvin-section]]
   [:div.tool-anchor {:id "theme"}     [theme-generator-section]]
   [:div.tool-anchor {:id "contrast"}  [contrast-section]]
   [:div.tool-anchor {:id "harmony"}   [harmony-section]]
   [:div.tool-anchor {:id "palette"}   [palette-section]]])

(defn- parse-url-color [raw]
  (when (and raw (not (str/blank? raw)))
    (let [trimmed (str/trim raw)
          candidate (if (re-matches #"^[0-9a-fA-F]{3}([0-9a-fA-F]{3})?$" trimmed)
                      (str "#" trimmed)
                      trimmed)]
      (:hex (parse-color-input candidate "auto")))))

(defn- hydrate-from-url! []
  (when (exists? js/window)
    (let [params (js/URLSearchParams. js/window.location.search)
          raw-color (.get params "color")
          raw-section (or (.get params "section")
                          (let [h (str/replace (or js/window.location.hash "") #"^#" "")]
                            (when (seq h) h)))
          parsed-hex (parse-url-color raw-color)
          target-section (when (contains? valid-section-ids raw-section)
                           raw-section)]
      (when parsed-hex
        (let [normalized (str/lower-case parsed-hex)]
          (swap! state assoc :color-picker normalized)
          (reset! toolbar-input (.toUpperCase normalized))
          (reset! toolbar-error nil)))
      (when target-section
        (reset! active-section target-section)
        (reset! scroll-spy-paused-until (+ (js/Date.now) 1200)))
      {:section target-section})))

(defn- compute-visible-section []
  (let [offset 140]
    (reduce (fn [current {:keys [id]}]
              (if-let [el (js/document.getElementById id)]
                (let [top (.-top (.getBoundingClientRect el))]
                  (if (<= top offset) id current))
                current))
            "picker"
            nav-items)))

(defn- init-scroll-spy! []
  (when-not @scroll-spy-initialized?
    (reset! scroll-spy-initialized? true)
    (let [ticking? (atom false)]
      (.addEventListener
       js/window
       "scroll"
       (fn []
         (when-not @ticking?
           (reset! ticking? true)
           (js/requestAnimationFrame
            (fn []
              (reset! ticking? false)
              (when (>= (js/Date.now) @scroll-spy-paused-until)
                (let [next-sec (compute-visible-section)]
                  (when (not= next-sec @active-section)
                    (reset! active-section next-sec)
                    (sync-url! @color-picker-cursor next-sec))))))))
       #js {:passive true}))))

(defonce toggle-root
  (when-let [el (js/document.getElementById "theme-toggle-mount")]
    (rdomc/create-root el)))

(defn- scroll-to-section-when-ready!
  ([section-id behavior]
   (scroll-to-section-when-ready! section-id behavior 20))
  ([section-id behavior attempts-left]
   (if-let [el (js/document.getElementById section-id)]
     (do
       (reset! scroll-spy-paused-until (+ (js/Date.now) 800))
       (.scrollIntoView el #js {:behavior behavior :block "start"}))
     (when (pos? attempts-left)
       (js/requestAnimationFrame
        #(scroll-to-section-when-ready! section-id behavior (dec attempts-left)))))))

(defn init []
  (init-theme!)
  (let [{:keys [section]} (hydrate-from-url!)]
    (when toggle-root
      (rdomc/render toggle-root [theme-toggle]))
    (start! {:body [#'app]
             :title-prefix "Reagent: "
             :css-infiles ["site/public/css/examples.css"
                           "site/public/css/main.css"]})
    (js/requestAnimationFrame
     (fn []
       (when section
         (scroll-to-section-when-ready! section "instant"))
       (init-scroll-spy!)))))
