# Using color-tools from a coding agent

Copy this instruction into a task that uses the library:

> Use `jon.color-tools` for color calculations. Look up the function in the
> API reference for the installed version, run it on the actual inputs, and
> verify the value in the format the application consumes. For UI text,
> check the resolved foreground and background in every supported theme and state.

## Choose an operation

Require `[jon.color-tools :as color]` in Clojure, ClojureScript or Babashka.
Start with the task below, then check the accepted formats, units and return
type in the [API reference](api-reference.md). The [workflow guide](workflow-guide.md)
has longer examples that combine operations.

| Task | Where to start | What to verify |
| --- | --- | --- |
| Validate or convert input | `valid-hex?`, `valid-rgba?`, `->rgb`, `->rgba`, `->css` | Validate the expected input format. Use RGBA when opacity must survive conversion. |
| Work in a color space | `color-from-hsl`, `color-from-hsv`, `->oklab-space`, `oklab->oklch` | Specify the space of a coordinate vector. Check `in-gamut?` before converting Oklab to sRGB if clipping matters. |
| Adjust or combine colors | `lighten`, `adjust-hue`, `mix`, `blend-multiply`, `alpha-blend` | For an overlay, pass the base first and the overlay second. Keep fractional vectors through intermediate calculations. |
| Generate a palette or gradient | `generate-palette`, `tints`, `gradient` | Check the requested count and gradient endpoints. Choose the interpolation space explicitly when it matters. |
| Compare colors | `color-distance`, `delta-e`, `perceptually-similar?` | Use the metric the task specifies. CIE76 Delta E measures perceptual difference. WCAG contrast measures text readability. |
| Identify a color or model lighting | `name->hex`, `->name`, `kelvin->rgb`, `rgb->kelvin` | Check the name lookup result and treat reverse temperature conversion as an estimate. |
| Build a theme | `accessible-theme`, `theme->css-vars` | Inspect the emitted tokens, then test each foreground against the surface where the app uses it. |

For example, to export a three-color ramp between two stops, keep the
fractional result through interpolation and convert once at the CSS boundary:

```clojure
(require '[jon.color-tools :as color])
(def ramp (color/gradient [[0 0 0] [255 255 255]] 3 :rgb))
(mapv color/->hex ramp)
;=> ["#000000" "#808080" "#ffffff"]
```

From the CLI, use `help COMMAND` for accepted inputs and flags. The
[CLI reference](cli.md#library-coverage) maps library functions to commands.

## Verify a chip label

Read the computed CSS color of the label and its background after theme
variables and state styles resolve. Work from the opaque surface up. For a
translucent chip fill, use `alpha-blend` on the surface and fill, then
composite any translucent text over that result.

Keep the chip fill fixed and try label colors in brand order. For ordinary
text, AA requires 4.5:1. The 3:1 large-text threshold applies at 18 pt
(24 CSS px), or 14 pt (about 18.67 CSS px) when bold.
See [WCAG contrast minimum](https://www.w3.org/WAI/WCAG22/Understanding/contrast-minimum.html).

```clojure
(def fill "#84cf96")
(def label (or (first (filter #(color/accessible? % fill :aa)
                              ["#175a31" "#0b3820"]))
               (color/get-contrast-text fill)))
(color/accessible? label fill :aa)
;=> true
```

The first green reaches 4.46:1. The second reaches 7.09:1.
Use `most-readable` to automate the palette search. From a CLI checkout,
run the selection and check the same two pairs independently:

```sh
bin/color-tools most-readable '#175a31' '#0b3820' --on '#84cf96' --prefer first
bin/color-tools contrast '#175a31' '#84cf96' --level aa --json
# exit 1, pass is false
bin/color-tools contrast '#0b3820' '#84cf96' --level aa --json
# exit 0, pass is true
```

Use the exit status or JSON `pass` field for the decision. The printed ratio
is rounded. If the palette has no passing candidate, `text-color` supplies
the CLI's black-or-white fallback. Apply the chosen foreground, then check
the final rendered pair again for each supported theme and state.
