# color-tools demo (ClojureScript)

Try color conversions, palettes and contrast checks in a Reagent UI. The
demo calls `jon.color-tools` in the browser.

## Prerequisites

- Node.js and npm
- Java

## Setup

From the repository root:

```bash
cd demo
npm install
```

## Development

Start the development server with live reloading:

```bash
npx shadow-cljs watch app
```

Open `http://localhost:8080` after compilation.

## Building for production

Build the minified application in `public/`:

```bash
npx shadow-cljs release app
```

## Project structure

- `src/demo/core.cljs`: Main application logic using Reagent and `jon.color-tools`
- `public/index.html`: Entry point HTML
- `public/css/`: Application styles
- `deps.edn`: Clojure dependencies (includes local `color-tools` reference)
- `shadow-cljs.edn`: Build configuration

## Features demonstrated

- Convert between HEX, RGB, HSL, and HSV in real time.
- Preview Multiply, Screen, and Overlay blending modes.
- Generate tints, shades, and tones from a base color.
- Interpolate gradients across RGB, HSL, and HSV color spaces.
- Composite transparent colors with Porter-Duff alpha blending.
- Calculate perceptual color difference with CIE76 Delta E.
- Convert Kelvin color temperatures to RGB colors.
- Check WCAG contrast ratios for foreground and background pairs.
- Generate complementary, analogous, triadic, and tetradic harmonies.
