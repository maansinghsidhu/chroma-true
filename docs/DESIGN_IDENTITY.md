# Design Identity — ChromaTrue

**Package**: `io.appfactory.chromatruelab`  
**Slug**: `chroma-true`  
**Tagline**: Calibrated live-camera color-blindness helper & CIELAB paint/palette matcher

---

## 1. Archetype
**Optical Precision Instrument & High-Contrast Accessibility Studio**  
*(Distinct from Editorial Ink, Organic Calm, and Vivid Expressive — anchored on color-neutral calibration science and tactile optical hardware cues.)*

## 2. Brand Mood & Core Visual Principle
A neutral, distortion-free darkroom optical loupe and spectrophotometer studio.  
Unlike generic apps with tinted purple or bright pastel backgrounds that **chemically bias human color perception** (simultaneous contrast illusion), ChromaTrue surrounds its live viewfinder and swatch cards with **18% middle-grey / neutral carbon surfaces** so red, olive, teal, and cream samples are judged against an unbiased reference frame.

- **Light Mode ("Daylight Proofing Paper")**: Neutral D65 warm-neutral studio paper (`#F7F7F5`) with hairline graphite borders (`#D8D8D4`), never tinted blue or cream.
- **Dark Mode ("18% Calibrated Darkroom")**: True neutral 18% carbon-grey canvas (`#1E1E20`) and deep optical housing (`#141416`), with zero chromatic tint on neutral surfaces.

## 3. Color System (`ui/theme/Color.kt`)
### Signature Brand Palette (Default)
| Token | Light Mode | Dark Mode | Role |
| :--- | :--- | :--- | :--- |
| `background` | `#F7F7F5` | `#141416` | Unbiased optical outer canvas |
| `surface` | `#EFEFED` | `#1E1E20` | Neutral 18% calibrated inspector stage |
| `surfaceContainerLow` | `#FFFFFF` | `#242427` | Swatch specimen cards |
| `surfaceContainerHigh` | `#E4E4E0` | `#2E2E32` | Loupe dials, aperture chips, controls |
| `primary` | `#0F62FE` | `#78A9FF` | Calibrated cobalt-cyan instrument reticle & primary actions |
| `onPrimary` | `#FFFFFF` | `#001D4A` | High-contrast label on primary |
| `primaryContainer` | `#D8E6FF` | `#003B99` | Active instrument mode pill |
| `secondary` | `#475569` | `#B8C0CC` | Neutral slate engineering controls |
| `tertiary` | `#B45309` | `#FBBF24` | Calibration / ΔE Shift / Pro Instrument accent (amber-gold) |
| `error` | `#B91C1C` | `#F87171` | ΔE mismatch > 5.0 / Out-of-gamut / Failure alert |
| `outline` | `#C6C6C1` | `#434349` | Hairline 1dp spectrophotometer rule |
| `onSurface` | `#161618` | `#F4F4F2` | >= 12:1 contrast primary ink |
| `onSurfaceVariant` | `#4D4D52` | `#C2C2C8` | >= 5.2:1 secondary metrics & labels |

### Color-Blindness Accessibility Rule (Shape-Coded Badges — Never Hue Alone)
Every status indicator, ΔE match grade, and channel indicator pairs a **distinct geometric glyph + label** alongside color:
- **Exact Match (ΔE2000 < 1.5)**: Filled Circle (`●`) + `"EXACT"`
- **Close Match (1.5 ≤ ΔE2000 < 3.5)**: Diamond (`◆`) + `"CLOSE"`
- **Noticeable Shift (3.5 ≤ ΔE2000 < 7.0)**: Triangle (`▲`) + `"SHIFT"`
- **Large Difference / Mismatch (ΔE2000 ≥ 7.0)**: Octagon / Cross (`✖`) + `"DISTANT"`
- **Daltonization Active**: Split-eye badge (`◐ PROTAN` / `◑ DEUTAN` / `◒ TRITAN`)
- **White-Balance Calibrated**: Crosshair-sun badge (`◎ D65 CAL`)

### Material You Dynamic Color Strategy
- **Default**: `false` — ships with ChromaTrue's color-neutral calibrated studio palette so UI chrome never introduces warm/cool simultaneous-contrast bias.
- **Settings Toggle**: `"Material You Chrome (Tinted UI)"` available as an explicit opt-in toggle in Settings with an explanatory optical note (`"Uses wallpaper colors for buttons; viewfinder stage stays color-neutral"`).

## 4. Typography Pairing (`res/font/` + `ui/theme/Type.kt`)
- **UI & Accessibility Readability**: **Atkinson Hyperlegible** (`atkinson_hyperlegible_regular.ttf`, `atkinson_hyperlegible_bold.ttf`) — engineered by the Braille Institute for unmistakable glyph differentiation (`I` / `l` / `1`, `0` / `O`) for low-vision and color-deficient users.
- **Display & Studio Headings**: **Space Grotesk** (`space_grotesk_medium.ttf`, `space_grotesk_bold.ttf`) — geometric optical precision for headers, mode titles, and plain-English color callouts.
- **Readouts & Spectrophotometer Numerals**: **JetBrains Mono** (`jetbrains_mono_regular.ttf`, `jetbrains_mono_medium.ttf`) with `fontFeatureSettings = "tnum"` on ALL live HEX, RGB, HSL, OKLCH, CMYK, CIELAB (`L* a* b*`), ΔE2000, Kelvin CCT, and resistor band values so numbers never jitter horizontally during live 30fps camera updates.

## 5. Layout Architecture & Key Surfaces
1. **Studio (Live Optical Viewfinder — Landing Screen, Zero Onboarding Wall)**:
   - Full edge-to-edge camera HUD (`preview` + live `ImageAnalysis`) with an uncluttered top telemetry pill: `White-Balance Cal State`, `Aperture Selector (1px / 9px / 25px / 64px)`, `Torch`, `Freeze Frame`, and `Speak Readout (TTS)`.
   - **Reticle Modes** (quick segmented switch):
     - `Standard Loupe`: concentric precision crosshair + outer sampled ring vs inner nearest-RAL/CSS reference ring split-circle comparison.
     - `Surface Isolate (PRO)`: tap anywhere on wall/fabric/object to run on-device surface segmentation + specular/shadow outlier filtering and extract a 5-swatch CIELAB K-Means palette.
     - `Resistor & Wire`: 4-band resistor reticle & twisted-pair wire-code quick-check overlay.
   - **Daltonization Filter Bar**: `Off` / `Protanopia` / `Deuteranopia` / `Tritanopia` + Simulation vs. Assist toggle, rendered via zero-latency AGSL `RuntimeShader` (API 33+) with `ColorMatrix` fallback (API 26–32).
   - **Floating Calibrated Specimen Card** at bottom (respecting `navigationBarsPadding()`): plain-English name (`"Deep Olive Green"`), nearest RAL Classic / Paint / CSS match with shape-coded ΔE2000 badge, tabular HEX / RGB / LAB / OKLCH / CMYK readout, 1-tap `White-Paper Calibrate`, `Save Swatch`, and `Inspect`.
2. **Inspector & Compare Lab**:
   - Full color breakdown (CIELAB `L* a* b*`, OKLCH, CMYK, RGB channels with shape-coded bars, nearest RAL Classic + CSS + Paint Family top-3 matches with ΔE2000).
   - **Multi-Light Comparison Cards (PRO)**: pair Daylight vs. Warm Indoor Bulb captures side-by-side with live ΔE2000 shift severity badge and paint-buying warning.
   - **Harmonies & Palette Extractor (PRO)**: Complementary, Split-Complementary, Triadic, Analogous, and Trim/Accent paint suggestions + 5-swatch K-Means dominant palette from any captured/shared photo.
3. **Boards & Swatches Vault**:
   - Searchable local Room library of saved swatches and multi-swatch Project Boards.
   - **Export Studio (PRO)**: export swatch boards offline to `.svg`, CSS custom properties / Jetpack Compose `Color.kt`, Adobe Swatch Exchange (`.ase`), and printable `.pdf` swatch cards via Android Share Sheet / SAF.
4. **Settings & Tier Preview**:
   - `Free ↔ Pro Preview` 1-tap switcher (`BuildConfig.BILLING_ENABLED = false`) + clear feature matrix showing Free vs. Pro capabilities.
   - Voice TTS readout toggle & speech rate, default aperture, ΔE threshold, Material You toggle, and local JSON backup/restore.

## 6. Signature Micro-Interactions & Tactile Haptics
1. **Dual-Ring Split Optical Loupe (`Canvas`)**: The central crosshair renders the *live calibrated sample* on the left semi-arc and the *nearest RAL/paint match* on the right semi-arc so the user visually sees whether ΔE < 1.5 aligns seamlessly.
2. **Tactile Instrument Haptics**:
   - `HapticFeedbackType.TextHandleMove` crisp micro-tick when switching aperture (`1px → 9px → 25px → 64px`) or cycling Daltonization modes.
   - `HapticFeedbackType.LongPress` confirmation pulse when locking a `White-Paper Calibration` or snapping a `Freeze Frame` / `Surface Segment`.
3. **Tabular Numeric Roll & Smooth Color Morph**: Specimen swatch background smoothly interpolates (`animateColorAsState`, 120ms) while tabular metrics stay rock-steady (`tnum`).

## 7. Native Android Superpowers
1. **Quick Settings Tile (`ColorBlindEyeTileService`)**: `"Color-Blind Eye"` tile launches ChromaTrue straight into Live Daltonization + Spoken Color Namers from any screen or lock state (`TileService`, API 26+).
2. **Jetpack Glance Home-Screen Widget (`ChromaTrueWidget`)**: Resizable Material You / Darkroom Glance widget showing up to 4 pinned project swatches (with HEX + plain name), active Room Calibration CCT badge, and a 1-tap `"Identify Color"` launch action.
3. **Static App Shortcuts (`shortcuts.xml`)**: `"Live Color Loupe"`, `"Color-Blind HUD"`, `"Resistor Quick-Check"`.
4. **Android Share Target (`ACTION_SEND` `image/*`)**: Share any photo or screenshot from Gallery/Browser directly into ChromaTrue's calibrated inspector & Pro 5-swatch surface extractor.

## 8. Non-Negotiable UX & Accessibility Guarantees
- **Edge-to-Edge**: `enableEdgeToEdge()`, explicit `WindowInsets.safeDrawing` / `statusBarsPadding()` / `navigationBarsPadding()` / `imePadding()`.
- **Zero Friction**: Opens directly onto the live calibrated color studio; camera permission prompt is inline, friendly, and offers an immediate `"Inspect Photo / Sample Swatch"` offline fallback even if camera permission is declined or unavailable (e.g., tablets/emulators without camera).
- **Touch Targets & Scaling**: All interactive controls `>= 48.dp`, full `contentDescription` / `semantics` descriptions, `>= 4.5:1` contrast, tested up to `1.5x` font scale and compact/expanded adaptive layouts (`WindowWidthSizeClass` / responsive panes).
