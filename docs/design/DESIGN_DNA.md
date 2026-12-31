# Design DNA — Trapdoor

Date: 2026-12-31 · Category: `TOOLS` (+ `PRODUCTIVITY`, KMP network interceptor & response mocking utility)
Audience: Android / Kotlin Multiplatform engineers and QA testers intercepting, inspecting, mocking, patching, and replaying HTTP traffic on phones, simulators, and desktop windows before responses reach the repository layer.
Emotional target: **precise, calm, unmistakable** (it must feel like a calibrated workshop instrument that never blurs into the host app under test).

> Research note: Live search data was gathered on 2026-12-31 for Play Store stats, official font/design-system docs, and secondary design teardowns. Direct visual zoom of Play Store listing screenshots was not performed in a live browser, so screenshot-level claims are labeled **Unverified / Observed (secondary)** rather than **Confirmed**.

## Sample (8 Apps & Design Leaders)

| # | App | Installs | Rating | Why included |
| --- | --- | --- | --- | --- |
| 1 | **Files by Google** | 5B+ | ~4.5 | Play Tools chart leader, official Material 3 reference |
| 2 | **DevCheck** | 10M+ | ~4.7 | Top Android hardware/system diagnostic utility |
| 3 | **Shizuku** | 10M+ | ~4.2 | Core power-user/developer bridge utility on Play |
| 4 | **Termux** | 10M+ | ~4.5 | Leading mobile engineering environment on Play |
| 5 | **LibChecker** | 150K+ | ~4.8–5.0 (repo) | Open-source Android app/library inspector |
| 6 | **Chucker** | OSS dev library | Standard | Dominant in-app Android HTTP debug UI reference |
| 7 | **Linear** | Craft leader | — | Modern developer-tool benchmark (surface ladder, mono metadata) |
| 8 | **Proxyman** | Craft leader | — | Network/debug inspection UX (tabs, diff readability, export) |

## Trait Matrix

| App | Typeface | Color / Accent % | Theme Default | Shape / Radius | Icons | Art | Motion | Signature | Confidence + Source |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| **Files by Google** | Google Sans (display/brand) + Roboto (M3 body) | Dynamic M3 neutral + tonal accent (~10–15%) | Light first + dark | M3 rounded cards (16–24dp), pills | Material Symbols outline/filled | Minimal spot art | M3 standard / springy | Clean tonal categorization | Type: **Confirmed** (design.google, material.io); layout/radius: **Likely** |
| **DevCheck** | System sans + tabular numeric metrics | Neutral surface + single status accent (~10%) | Light/dark toggle | Compact cards (8–12dp) | Outline technical glyphs | Data readouts only | Minimal / instant | Live dashboard metric blocks | Stats: **Confirmed** (Play/AppBrain); visuals: **Unverified / Observed** |
| **Shizuku** | System sans (M3 Material) | Quiet monochrome + single blue/indigo accent (~5–8%) | Light first + dark | M3 cards (12dp) | Simple Material outline | None | Calm fades | Single-purpose status header | Stats: **Confirmed** (Play/AppBrain); visuals: **Unverified / Observed** |
| **Termux** | Monospace primary (developer terminal) | High-contrast monochrome + ANSI semantic hues | Dark first | Sharp 0–4dp | Minimal | None | Instant | Zero-chrome terminal surface | Stats: **Confirmed** (Play); visuals: **Observed (secondary)** |
| **LibChecker** | System sans + monospace for package/ABI IDs | Neutral + semantic ABI/tech tags (~12%) | Light first + dark | Crisp M3 cards (8–12dp) | Clean outline + badges | Technical badges only | Fast | Dense sortable inspection rows | Type/stats: **Likely** (GitHub/Play); visuals: **Unverified** |
| **Chucker** | System sans + monospace JSON/headers | Neutral + HTTP status semantic colors (~8%) | Follows system | Standard Material lists (4–8dp) | Material outline | None | Minimal | One-tap share/copy payload | Visuals: **Likely** (OSS convention / docs) |
| **Linear** | Inter Variable (tight tracking) + Berkeley Mono | `#08090A` canvas, surface ladder, `#5E6AD2` accent (<5%), hairline borders | Dark first | Tight 4–8dp radii | Thin 1.5px outline | None / geometric | Fast (<150ms) | Hairline precision + mono metadata | **Likely** (secondary design teardowns: getdesign.md, open-design.ai) |
| **Proxyman** | System sans + monospace data panes | Neutral panes + muted semantic status colors | Dark/light | Crisp 4–8dp panels | Outline tool icons | None | Instant | Split inspector + quick copy/export | **Likely** (secondary UX comparisons) |

### Confirmed Typeface Facts (Open Licenses Only)
- **JetBrains Mono**: Confirmed open-source monospaced typeface by JetBrains under **SIL Open Font License 1.1**, engineered with increased x-height and clear disambiguation for code and dense data (source: jetbrains.com/lp/mono, fontsource.org).
- **Google Sans**: Confirmed proprietary brand typeface by Google (source: design.google) — do NOT bundle; use open substitutes when matching its geometric clarity.
- **Material 3 baseline**: Confirmed default UI family is Roboto / Roboto Flex (source: material.io).

## Category Conventions (Keep Unless Broken Deliberately)
- **Monospace with tabular figures** for timestamps, state diffs, viewport sizes (`dp`/`px`), insets, and JSON/Markdown exports so columns align cleanly.
- **High information density with clear hierarchy** — devs scan rows quickly; keep metadata crisp and secondary values muted, not hidden behind extra taps.
- **Semantic status colors strictly for meaning** (added/modified/removed state diffs, warning/error events, modified-override badge).
- **Persistent one-tap Copy / Share** on every snapshot, state entry, and full bug report.
- **Instant search & filter chips** above scrollable timelines/overrides.
- **Minimum 48dp touch targets** on mobile/touch controls so one-handed QA tapping never misfires.
- **Zero decorative chrome** — no marketing hero banners, no fake gauges, no mascots cluttering inspection screens.

## Sameness = Differentiation Space
- Almost every modern developer tool copies the exact **near-black + indigo/purple** (`#08090A` + `#5E6AD2`) template. A **warm drafting-paper light default** with a **hardware safety vermilion-amber** accent immediately separates Trapdoor from host apps (especially dark-themed apps) and looks unmistakably engineered.
- **Passive log dumps dominate existing debug overlays**; **one-tap live-to-mock rules, sequential retry/fault states, partial JSON field patching, and cassette export** turn Trapdoor from a read-only viewer into an active mocking workbench.
- Most overlays ignore readability during testing; offering clean scalable monospace JSON/header panes with clear spacing solves a top complaint.

## Review Pain Points (From Developer / Debug-Drawer UX Research)
- **Intrusive floating bubbles** block bottom navigation bars and FABs — solve with shake, multi-finger/corner long-press, keyboard shortcut (`Cmd/Ctrl + Shift + D`), and programmatic triggers (floating handle optional and off or tucked cleanly).
- **Tiny, unscalable text** makes logs and JSON unreadable across phones/tablets — solve with generous line height, `JetBrains Mono`, and respecting system font scaling.
- **Auto-scroll fighting inspection** when reading historical events — solve with explicit pause/resume auto-scroll indicator.
- **Cluttered endless flag lists** — solve with categorized tabs (`Traffic`, `Rules`, `Cassettes`, `Mode`), search/filter bar (`MOCKED`, `PATCHED`, `FAULT`, `4xx/5xx`), and an active-rule count indicator.
- **Friction copying/sharing repro state** — solve with a prominent global **Copy Snapshot (Markdown/JSON)** and **Share** action plus per-row copy.

## Candidate Directions

### A — Warm Drafting Slate *(Recommended)*
- **Type:** `IBM Plex Sans` (UI labels, headings, controls) + `JetBrains Mono` (diffs, timestamps, metrics, JSON/Markdown preview).
- **Color:** Warm technical off-white canvas (`#F6F6F2`), crisp elevated card surface (`#FFFFFF`), deep charcoal ink (`#191C20`), hairline rules (`#DCDED8`), **Signal Vermilion-Amber** accent (`#C24E1A`, ~8% screen usage). Semantic diff tones: muted sage green (`#1F6F4A`) for added/enabled, warm amber (`#9A5B00`) for modified, brick red (`#B42318`) for removed/errors. Matched warm-slate dark mode (`#16181B` canvas, `#1F2227` surface, `#E6E8EC` ink, `#E87B49` accent).
- **Shape:** Crisp `6dp` cards/inputs, `8dp` bottom-sheet/drawer corners, hairline `1dp` borders instead of drop shadows, pill chips strictly for compact filter toggles.
- **Art:** Strict custom vector glyphs + thin-stroke hatch emblem (`1.75dp` stroke, square/slightly rounded caps). No mascots, no emojis, no decorative illustrations in lists.
- **Motion:** Mechanical and crisp (`160–200ms` fast-out-slow-in ease; subtle slide-up sheet; no bouncy celebrations).
- **Why it fits:** Stands apart from the host app and from the sea of dark-indigo dev tools; directly evokes **calibrated, calm, unmistakable** engineering stationery.

### B — Lab Instrument Graphite
- **Type:** `Schibsted Grotesk` (UI) + `JetBrains Mono` (data/diffs).
- **Color:** Neutral slate-graphite canvas (`#14171B`), elevated panel (`#1C2026`), soft off-white ink (`#E8ECEF`), hairline borders (`#2A3038`), restrained **Instrument Teal** accent (`#2B9E8F`, ~6% usage). Paired light mode included (`#F4F6F7`).
- **Shape:** Tight `4dp`–`6dp` panels, strict `1dp` borders, zero drop shadows.
- **Art:** Minimal technical outline vectors (`1.5dp` stroke).
- **Motion:** Ultra-snappy (`120–160ms`).
- **Why it fits:** Feels instantly familiar to desktop IDE/Proxyman/Linear users; slightly closer to category sameness.

### C — Material 3 Workshop
- **Type:** `Hanken Grotesk` (UI) + `JetBrains Mono` (data/diffs).
- **Color:** Light neutral tonal surfaces (`#F8F9FA`) with **Cobalt Steel** accent (`#2B5EA7`, ~12% usage); optional dynamic tonal seed on Android 12+, warm neutral fallback on iOS/Desktop. Paired dark mode (`#121417`).
- **Shape:** Balanced `12dp` cards, `16dp`–`24dp` sheets, pill chips and primary buttons.
- **Art:** Clean outline Material-aligned vectors (`2dp` stroke).
- **Motion:** Subtle springy Material transitions (`220–260ms`).
- **Why it fits:** Feels most native beside Material 3 Android apps, though less visually distinct from host apps.

## Decisions (confirmed by user on 2026-12-31)
- **Direction:** A — Warm Drafting Slate
- **Theme mode:** Light first (`#F6F6F2` canvas, `#FFFFFF` surface, `#191C20` ink, `#DCDED8` hairlines, `#B54414` accent), with matched warm-slate dark mode (`#16181B` canvas, `#1F2227` surface, `#E6E8EC` ink, `#F08C5C` accent).
- **Accent contrast adjustment:** Primary light accent tuned from `#C24E1A` to `#B54414` so small text and button labels achieve ≥ 5.10:1 WCAG AA contrast on both `#F6F6F2` and `#FFFFFF`.
- **Typography:** `IBM Plex Sans` (static Regular/Medium/SemiBold/Bold TTFs bundled offline via `composeResources/font/`, SIL OFL 1.1) + `JetBrains Mono` (static Regular/Medium/SemiBold TTFs, SIL OFL 1.1) for diffs, JSON, headers, HTTP methods, status codes, paths, latency, and snippets, with tabular figures (`tnum`).
- **Shape & Elevation:** Crisp `6dp` cards/inputs, `4dp` instrument badges/chips, `8dp` sheet/window corners, `1dp` hairline borders, zero drop shadows.
- **Motion:** Calm mechanical transitions (`160–200ms`, `FastOutSlowInEasing`), no bounce or celebration animations.
- **Iconography & Art:** Custom `1.75dp` stroke geometric vector icons on a `24dp` grid plus two `120dp` line-art empty-state schematics (`ill_empty_traffic`, `ill_empty_rules`). No emojis, no mascots, no list illustrations.
- **Signature Detail:** One-tap **Live → Mock** action bar on every captured transaction + highlighted status/source tags + inline JSON patch & fault editor.
- **Exclusions:** No gradients, no glassmorphism, no mascots, no emojis, no permanent blocking floating bubble (triggers via shake / `Cmd|Ctrl+Shift+D` / programmatic `Trapdoor.open()` / opt-in slim edge handle), no generic Settings/About/privacy-badge filler screens.
