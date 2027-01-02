# Introduction to jon/color-tools

`jon/color-tools` is a color toolkit for Clojure and ClojureScript.

## Library Scope

Convert color formats, generate palettes, check contrast and build theme
tokens from the `jon.color-tools` namespace.

## Design Philosophy

### Color Operations

Transform colors without mutating the input. Random color and palette
generation use runtime randomness; other color calculations are deterministic.

### Cross-Platform
Run the API on Clojure (JVM), ClojureScript (browser or Node.js), or Babashka.

### Format Agnostic
Pass hex strings, CSS RGB/RGBA strings, vectors or colorspace records.
Manipulation functions preserve the input shape where their return type
allows it; see each function's API entry for exceptions.

### Broad API
One namespace covers format conversions, color theory, accessibility, blending,
gradients, and theme tokens.

## Core Concepts

For the list of supported input representations (hex, RGB, RGBA, CSS strings,
HSL, and HSV), see [Color Formats](tutorial.md#color-formats) in the tutorial.
Convert HSL and HSV vectors with `hsl->rgb` and `hsv->rgb` before calling
functions that expect RGB input. For Oklab and OKLCh coordinates and records,
see the [API reference](api-reference.md#rgb-oklab).

### Format-Preserving Operations

Most manipulation functions preserve the input format:

```clojure
(lighten "#ff5733" 0.2)  ; Returns hex string
;=> "#ffab99"

(lighten [255 87 51] 0.2) ; Returns RGB vector  
;=> [255 171 153]
```

### Color Theory Integration

Generate color relationships with these palette functions:

- **Complementary colors**: Colors opposite on the color wheel
- **Triadic harmonies**: Three colors equally spaced on the color wheel
- **Analogous colors**: Colors adjacent on the color wheel
- **Monochromatic palettes**: Variations of a single hue
- **Accessible theme tokens**: UI roles generated from one brand color

### Accessibility Focus

Use WCAG contrast calculations to check text and choose foreground colors:

- Contrast ratio calculations
- Accessibility checking for AA and AAA standards
- Automatic accessible color finding
- Accessible light and dark theme generation
- CSS custom property export for frontend apps

## Common Use Cases

Build theme CSS from a brand color, generate chart palettes, or check text
against a background. The [workflow guide](workflow-guide.md) includes
examples for UI themes, lighting controls and color matching.

## Getting Started

See the [README Quick Start](../README.md#quick-start) for installation and a
short REPL walkthrough, or work through the [Tutorial](tutorial.md) for
step-by-step exercises.

## Performance Considerations

Keep intermediate color coordinates at full precision and round at display
or export. Measure repeated conversions and palette generation with your
own inputs before adding a cache. Cache deterministic calculations when the
same inputs recur; random generators produce new samples on each call.

## Examples and Tutorials

- [README](../README.md): installation and quick start.
- [Tutorial](tutorial.md): formats, conversions, adjustments and contrast checks.
- [Workflow guide](workflow-guide.md): blending, gradients, Delta E, Kelvin and themes.
- [API reference](api-reference.md): input types, return values and precision.
