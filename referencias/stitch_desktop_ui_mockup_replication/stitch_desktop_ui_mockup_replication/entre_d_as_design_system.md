---
name: "Entre días — Editorial Journal"
description: "Warm, botanical, paper-inspired desktop journaling design system with sage olive accents, editorial serif headings, and tactile keepsake cards."
---

## Overview

**Entre días** is a calm, tactile desktop life-journaling application designed to feel like a curated paper diary and keepsake scrapbook. Its aesthetic blends warm linen and cream paper surfaces with muted sage-olive botanical accents, delicate serif typography, and organic photographic memories.

The interface prioritizes serenity, personal reflection, and gentle structure—avoiding harsh borders, sterile white backgrounds, or dense corporate chrome.

## Colors

The palette is anchored in warm, sun-washed paper neutrals (`#FCF9F4` ground and `#ECE9E1` sidebar) paired with a botanical sage-olive primary (`#47533A` / `#5F6B51`) and soft sage-tinted active states (`#DCE2D7`).

- **Primary & Sage Accent:** Used for active states, play controls, checked intentions, and editorial month titles.
- **Warm Paper Surfaces:** Layered cream and oatmeal tones separate the persistent sidebar, main canvas, quick-access tiles, and keepsake cards without heavy drop shadows.
- **Ink & Muted Taupe:** Warm charcoal (`#1C1C19`) and taupe (`#454840`) keep body copy legible and gentle on the eyes.

```yaml
colors:
  sage-accent: "#6B785B"
  sage-soft: "#DCE2D7"
  sidebar-surface: "#ECE9E1"
  tile-surface: "#ECE9E0"
  paper-note: "#F2EDE3"
  tape-warm: "#E3D8C3"
  macos-red: "#FF5F56"
  macos-yellow: "#FFBD2E"
  macos-green: "#27C93F"
  light:
    primary: "#47533A"
    on-primary: "#FFFFFF"
    primary-container: "#5F6B51"
    on-primary-container: "#DEEBCB"
    secondary: "#5B6054"
    on-secondary: "#FFFFFF"
    secondary-container: "#DDE1D2"
    on-secondary-container: "#606458"
    tertiary: "#614756"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#7B5F6E"
    on-tertiary-container: "#FFDDED"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#FCF9F4"
    on-background: "#1C1C19"
    surface: "#FCF9F4"
    surface-dim: "#DCDAD5"
    surface-bright: "#FCF9F4"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#F6F3EE"
    surface-container: "#F0EDE9"
    surface-container-high: "#EBE8E3"
    surface-container-highest: "#E5E2DD"
    on-surface: "#1C1C19"
    surface-variant: "#E2E3D8"
    on-surface-variant: "#454840"
    outline: "#76786F"
    outline-variant: "#C6C7BD"
    inverse-surface: "#31302D"
    inverse-on-surface: "#F3F0EB"
    inverse-primary: "#BECBAC"
  dark:
    primary: "#BECBAC"
    on-primary: "#29341E"
    primary-container: "#5F6B51"
    on-primary-container: "#DEEBCB"
    secondary: "#C4C8B9"
    on-secondary: "#2D3227"
    secondary-container: "#484D41"
    on-secondary-container: "#B9BDAF"
    tertiary: "#E0BDCE"
    on-tertiary: "#402937"
    tertiary-container: "#7B5F6E"
    on-tertiary-container: "#FFDDED"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#131411"
    on-background: "#E5E2DD"
    surface: "#131411"
    surface-dim: "#131411"
    surface-bright: "#3A3936"
    surface-container-lowest: "#0E0E0C"
    surface-container-low: "#1C1C19"
    surface-container: "#20201D"
    surface-container-high: "#2A2A27"
    surface-container-highest: "#353532"
    on-surface: "#E5E2DD"
    surface-variant: "#454840"
    on-surface-variant: "#C6C7BD"
    outline: "#8F9288"
    outline-variant: "#454840"
    inverse-surface: "#E5E2DD"
    inverse-on-surface: "#31302D"
    inverse-primary: "#566249"
```

## Typography

A three-voice editorial hierarchy balances poetic warmth with clean desktop navigation:

- **Cormorant** (serif, often italic) gives month titles, journal reflections, and keepsake quotes a literary, book-like presence.
- **Lato** (humanist sans-serif) handles sidebar navigation, breadcrumbs, playlist metadata, checklists, and quick-access tiles with crisp legibility.
- **Caveat** (handwritten script) adds an intimate, personal touch to the monthly subtitle motto.

```yaml
typography:
  display-lg:
    fontFamily: "Cormorant"
    fontSize: 44px
    fontWeight: 600
    lineHeight: 48px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Cormorant"
    fontSize: 32px
    fontWeight: 600
    lineHeight: 36px
    letterSpacing: -0.25px
  script-lg:
    fontFamily: "Caveat"
    fontSize: 22px
    fontWeight: 500
    lineHeight: 28px
    letterSpacing: 0px
  headline-md:
    fontFamily: "Cormorant"
    fontSize: 22px
    fontWeight: 600
    lineHeight: 28px
    letterSpacing: 0px
  title-md:
    fontFamily: "Lato"
    fontSize: 16px
    fontWeight: 700
    lineHeight: 22px
    letterSpacing: 0px
  title-sm:
    fontFamily: "Lato"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0px
  body-editorial:
    fontFamily: "Cormorant"
    fontSize: 18px
    fontWeight: 500
    lineHeight: 26px
    letterSpacing: 0px
  body-md:
    fontFamily: "Lato"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  body-sm:
    fontFamily: "Lato"
    fontSize: 12px
    fontWeight: 400
    lineHeight: 16px
    letterSpacing: 0.1px
  label-md:
    fontFamily: "Lato"
    fontSize: 13px
    fontWeight: 500
    lineHeight: 18px
    letterSpacing: 0.1px
  label-sm:
    fontFamily: "Lato"
    fontSize: 11px
    fontWeight: 500
    lineHeight: 14px
    letterSpacing: 0.2px
```

## Layout & Spacing

The desktop shell uses a fixed-width persistent left sidebar (`240px`) paired with a fluid main workspace (`min-h-screen`). Within the main workspace, a 12-column-inspired asymmetrical split places the tactile Polaroid stack and monthly intentions in a narrower left column (~30% width) and the music player, torn-paper quote, 6-tile quick-access strip, and monthly reflection gallery in the wider right column (~70% width).

```yaml
spacing:
  xs: 4px
  sm: 8px
  md: 12px
  lg: 16px
  xl: 20px
  2xl: 24px
  3xl: 32px
```

## Elevation & Depth

Hierarchy relies on **tonal layering** and **ultra-soft ambient paper shadows** rather than heavy outlines:

- Cards sit on `surface-container-lowest` (`#FFFFFF`) or `surface-container-low` (`#F6F3EE`) with a hairline `outline-variant` border at low opacity and a diffused warm shadow (`0 4px 20px -4px rgba(45, 42, 34, 0.06)`).
- Physical keepsake elements (the stacked Polaroid photo with masking tape and the torn-edge paper note with pressed wildflowers) use subtle organic rotation and layered paper edges to feel pinned onto the page.

## Shapes

Corners are soft and approachable across all containers—medium-large radii (`12px`–`16px`) for cards, cover banners, and photo thumbnails, and full pill radii for the month switcher and playback button.

```yaml
rounded:
  sm: 6px
  DEFAULT: 10px
  md: 12px
  lg: 16px
  xl: 20px
  full: 9999px
```

## Motion & Micro-interaction

Transitions are unhurried and tactile, matching the calm journaling mood. Interactive hover states on sidebar months, quick-access tiles, and media controls respond smoothly without jarring jumps.

```yaml
motion:
  state-change:
    duration: 150ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 280ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
```

## Voice & Content Strategy

- **Tone:** Intimate, reflective, calm, and warm in Spanish (`Mi diario de vida`, `Un nuevo ciclo, la misma yo, con más calma`).
- **Capitalisation:** Sentence case for headings, intentions, and navigation items (`Intenciones del mes`, `Así se sintió este mes`, `Cambiar portada`).
- **Numbers & Dates:** Tabular numerals for media timestamps (`1:24`, `3:56`) and track counts (`12 canciones • 46 min`).

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Checkbox** → `@components/checkbox.html` — `checkbox-standard`, `checkbox-group`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`
