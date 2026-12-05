# ChromaTrue — 100% Real-Execution Button, Feature & 13-Language Visual QA Audit Report

**App**: ChromaTrue (`io.appfactory.chromatruelab` FOSS / `com.chromatrue` Play)  
**Repository**: https://github.com/maansinghsidhu/chroma-true  
**Branch / PR**: `feat/deep-qa-button-i18n-audit` (PR #3)  
**Final Green GitHub Actions Run**: [`47517908963`](https://github.com/maansinghsidhu/chroma-true/actions/runs/47517908963) (`9b0d152`)  
- **Stage 1 (`Compile, Lint & Unit Tests`)**: **PASSED** (`3m16s`) — `spotlessCheck`, `detekt`, `lintFossDebug`, `testFossDebugUnitTest`, `testPlayDebugUnitTest`
- **Stage 2 (`Dual-Flavor R8 Release & KVM Maestro E2E`)**: **PASSED** (`20m49s`) — `assembleFossRelease`, `assemblePlayRelease`, `assembleFossDebug`, FOSS Binary Purity Check (zero `com/google/firebase|gms|play` strings in dex), KVM API 33 Emulator Maestro E2E (3/3 suites, 0 failures), 13-locale per-app sweep (26/26 screenshots, zero `FATAL EXCEPTION` in logcat)

---

## 1. Root-Cause Defects Found & Fixed During Audit

### 1.1 Production Code & Thread-Safety Fixes
1. **`LocalPreviewEntitlementRepository` `init` race condition** (`app/src/main/java/io/appfactory/chromatruelab/platform/LocalPreviewEntitlementRepository.kt`):
   - `init` launched an asynchronous DataStore read (`refreshEntitlements()`) that could overwrite an immediate `setPreviewTier(AppTier.PRO)` call with stale `AppTier.FREE` state.
   - **Fix**: Synchronized tier transitions with `tierMutex`, added `hasExplicitWrite` guard and `refreshUnlocked()`, ensuring cold-boot Pro toggles in Settings never revert under startup contention.

### 1.2 RTL & 13-Language Localization Fixes
2. **Missing localized strings detected across locales** (`validate_i18n.py chroma-true`):
   - `values-de/strings.xml`: Localized `auth_field_name_optional` (`Name (optional)`), `sub_foss_title` (`100 % Open Source & Ohne Netzwerk`), `settings_account_foss_title` (`100 % Offline & Ohne Netzwerk`), `settings_btn_reset_awb` (`AWB zurücksetzen`).
   - `values-it/strings.xml`: Localized `settings_account_foss_title` (`100% Offline & Isolato`), `settings_btn_reset_awb` (`Ripristina AWB`).
   - `values-in/strings.xml`: Localized `studio_ref_teal_mineral` (`Biru Toska Mineral`), `settings_btn_reset_awb` (`Atur Ulang AWB`).
   - `python ../../scripts/validate_i18n.py chroma-true` re-verified (`[PASS]`).
3. **Arabic (`ar`) RTL BiDi reversal on numeric color readouts** (`StudioComponents.kt`, `InspectorScreen.kt`):
   - Visual inspection of `ar_01_home.png` from run `47514156691` revealed Arabic-Indic digit shaping from `Locale.getDefault()` inside `L*a*b*(...)` and `OKLCH(...)` reversed bracket/tuple order inside RTL containers.
   - **Fix**: Enforced `TextDirection.Ltr` on `hex`, `RGB(...)`, `HSL/CMYK`, `L*a*b*(...)`, and `OKLCH(...)` coordinates and formatted scientific float strings with `Locale.US`. Re-verified visually in run `47517908963` (`i18n/ar_01_home.png`): crisp `L*a*b*(39.8, -19.5, 11.8) · OKLCH(0.47, 0.06, 151°)` in Western numerals with mirrored RTL UI.

### 1.3 Visual Edge-Clipping & Responsive Chip Fixes (Caught via Screenshot Inspection)
4. **Horizontal edge clipping on Reticle, Daltonization, and Catalog filter strips** (`StudioComponents.kt`, `InspectorScreen.kt`):
   - Visual inspection of run `47515938096` screenshots (`24_studio_pro_surface_ai.png`, `25_inspector_ral_filter.png`, `final-screen.png`, `es_01_home.png`, `fr_01_home.png`, `it_01_home.png`, `tr_01_home.png`, `id_01_home.png`) showed:
     - `Assist (Daltonize)` / `Simulate CVD` pushed off-screen right beyond `⊖ TRITAN`.
     - `Resistor & Wire` / `Resistencias y Cables` / `Résistance & Fil` / `Resistore & Cavo` / `Resistor & Kabel` / `⊖ TRİTAN` clipped at the right screen edge.
     - `Paint Family` pushed off-screen right in Inspector.
   - **Fix**: Replaced `Row.horizontalScroll` with `FlowRow` in `ReticleAndVisionControls`, `DaltonizationChipsRow`, and `CatalogMatchesSection`. Re-verified visually across `05_studio_dalton_protan.png`, `06_studio_dalton_simulate.png`, `24_studio_pro_surface_ai.png`, `25_inspector_ral_filter.png`, and `i18n_contact_sheet.png` — zero clipping across all 13 locales.
5. **Two-line wrapping of `◆ PRO ACTIVE` badge in `InspectorScreen`** (`AccessibilityBadges.kt`, `InspectorScreen.kt`):
   - Visual inspection of `27_inspector_palette_harmonies.png` in run `47515938096` showed `◆ PRO ACTIVE` wrapping across two lines next to `"Palette Extractor & Paint Harmonies"`.
   - **Fix**: Added `maxLines = 1, softWrap = false` to `ProInstrumentBadge`, and `Modifier.weight(1f)` + `spacedBy(8.dp)` on the `PaletteCard` title row. Re-verified in run `47517908963` (`27_inspector_palette_harmonies.png`).
6. **Button icon spacing & ellipsis guards** (`StudioScreen.kt`, `BoardsScreen.kt`, `SettingsScreen.kt`):
   - Added explicit `Spacer` + `maxLines = 1, overflow = TextOverflow.Ellipsis` on `Live Camera` (`StudioScreen.kt`), `Create` (`BoardsScreen.kt`), aperture chips, and `Language` `Change` label (`SettingsScreen.kt`).

### 1.4 Unit Test & KVM CI Reliability Fixes (Zero Weakened Assertions)
7. **`AppRootUiTest.studio_resistorAndProSurfaceAi_renderAndExtract`**: Replaced immediate assertion with `composeRule.waitUntil(timeoutMillis = 3_000)` before tapping `Isolate` on Robolectric CI runners.
8. **CI Emulator ANR & Maestro artifact harness** (`.github/workflows/ci.yml`, `.github/scripts/run-maestro.sh`):
   - Added `hide_error_dialogs 1` and `dismiss_system_dialogs()` to dismiss `Pixel Launcher isn't responding` system modal before tests and per-locale launches.
   - Passed `--test-output-dir maestro-artifacts/raw-test-output` and harvested button screenshots (`[0-9][0-9]_*.png`) plus contact sheets via `python3-pil`.
   - Added FOSS Binary Purity Check on `app-foss-release-unsigned.apk` and `~/.m2/repository` Maven cache for Robolectric.

---

## 2. E2E Button & Feature Verification (`buttons_contact_sheet.png`, 30 Screenshots)

All 3 Maestro E2E suites passed (`3/3 SUCCESS`, total `565.205s`) on `io.appfactory.chromatruelab` (real KVM API 33 emulator, `maestro-report.xml`). Every button click was followed by a real UI/state assertion and screenshot capture in `maestro-artifacts/buttons/`:

| Flow | Screenshot Filename | Control(s) Exercised | Observed Functional Result |
|---|---|---|---|
| Flow 1 | `01_studio_initial.png` | Cold launch (`Studio` tab) | Top bar `AUTO AWB`, `25px` aperture, camera loupe, reticles, CVD strip, `Dark Forest Green` / `RAL 6002` readout rendered cleanly |
| Flow 1 | `04_studio_aperture_cycle.png` | Aperture cycle (`25px→64px→1px→9px→25px`), Auto-TTS toggle, Freeze toggle, Torch toggle, Speak color aloud | Each toggle updated accessible state/icon (`Enable↔Disable TTS`, `Freeze↔Resume`, `Torch on↔off`), returned cleanly to `25px` |
| Flow 1 | `05_studio_dalton_protan.png` | `◐ PROTAN` chip | Selected Protanopia mode (`• Protanopia (Red-Weak)` badge in viewport), revealed `Assist (Daltonize)` chip on row 2 |
| Flow 1 | `06_studio_dalton_simulate.png` | `Assist (Daltonize)` toggle | Switched to `Simulate CVD`; viewport color matrix shifted scene to protanopia simulation |
| Flow 1 | `07_studio_resistor_mode.png` | `○ OFF`, `Resistor & Wire` reticle | Cleared CVD mode (`Simulate CVD` removed), rendered 4-band resistor overlay & decoded `8.8 GΩ ±0.05%` (`Wire check: Grey / Grey`) |
| Flow 1 | `08_studio_pro_sheet.png` | `Loupe`, `Surface AI` → `Preview Pro` | Opened `ChromaTrue Pro Studio` bottom sheet listing Surface AI, K-Means, Multi-Light, and Studio Export |
| Flow 1 | `09_plans_from_sheet.png` | `View Pro Plans` → `ChromaTrue Plans` | Navigated to `SubscriptionScreen` (`Free Calibrated Plan`, capability matrix, FOSS badge) & returned via `Back` |
| Flow 1 | `10_studio_white_cal.png` | `White Cal` → `D65 CAL (3724K)` reset → `White Cal` | Computed von Kries/Bradford calibration (`3724K`), updated top pill to blue `D65 CAL (3724K)`, shifted sample to `Medium Grey #76777A`, showed calibration snackbar |
| Flow 1 | `11_inspector_free.png` | `Save` → `Inspect` | Saved swatch (`Saved Medium Grey`), navigated to `InspectorScreen` showing RGB/L* bars, `L*a*b*`/`OKLCH` metrics, and wrapped 4-chip catalog filter + Multi-Light & Palette Free gate cards |
| Flow 2 | `12_settings_free.png` | `nav_tab_settings` | Rendered `SettingsScreen` (`100% Offline & Air-Gapped`, Subscription card, Optical prefs) |
| Flow 2 | `13_plans_free.png` | `Compare Free vs. Pro Studio` | Navigated to `ChromaTrue Plans` comparison matrix |
| Flow 2 | `14_plans_terms_sheet.png` | `Terms of Service` / `Privacy Policy` sheets → `Back` | Opened legal sheets cleanly with `Close` action and returned to Settings |
| Flow 2 | `15_settings_dark_theme.png` | Theme `Dark` chip | Immediately applied dark Material 3 palette across app chrome & cards |
| Flow 2 | `16_settings_light_theme.png` | Theme `Light` → `System` chips + `64px` / `25px` + Haptics/TTS/Material You switches + `Reset AWB` | Immediately switched theme, toggled switches, reset AWB to `AUTO AWB` |
| Flow 2 | `17_settings_language_dialog.png` | `Language` card (`Cancel`) | Opened `Choose App Language` dialog displaying `System Default` + all 13 native-script languages (`العربية` through `English`) |
| Flow 2 | `18_settings_clear_cache_dialog.png` | `Clear Temporary Cache` → `Clear Cache` | Opened confirmation dialog & confirmed cache purge with snackbar feedback |
| Flow 2 | `19_settings_privacy_sheet.png` | `Privacy Policy` row → `Close` | Displayed full offline/air-gapped Privacy Policy modal sheet |
| Flow 2 | `20_settings_licenses_sheet.png` | `Open-Source Licenses` row → `Close` + `Send Feedback` | Displayed Apache 2.0 / SIL OFL / RAL & CSS attribution modal sheet |
| Flow 2 | `21_settings_pro_active.png` | `Developer Preview` → `Enable Pro Studio Preview` | Persisted `AppTier.PRO` (`◆ PRO ACTIVE` badge rendered, button updated to `Manage Plan & Features`) |
| Flow 2 | `22_plans_pro_active.png` | `Manage Plan & Features` → `Back` | Displayed `Pro Studio Active` header with unlocked summary |
| Flow 3 | `23_boards_empty.png` | Pro enabled → `nav_tab_boards` | Displayed `Your Swatch Vault Is Empty` CTA (`Open Live Studio`) with active Pro Export Studio cards |
| Flow 3 | `24_studio_pro_surface_ai.png` | `Open Live Studio` → Save `RAL 6003 Olive` & `Cobalt Blue` → `Surface AI` → `Isolate` | Extracted `Very Dark Navy Blue` (`#1F3057`, `CLOSE ΔE 2.2`) & displayed `On-Device Surface AI · Glare/Shadow Rejected: 0%` card with zero chip clipping |
| Flow 3 | `25_inspector_ral_filter.png` | `Inspect` → `RAL Classic` → `CSS / Web` → `Paint Family` → `All Catalogs` | Filtered ΔE2000 catalog matches live across all 4 `FlowRow` catalog chips (`RAL 5022 Night Blue`, etc.) |
| Flow 3 | `26_inspector_multilight_saved.png` | `Lock Light A` + `Lock Light B` + `"Kitchen Wall"` → `Save Multi-Light Card` | Created persisted `Kitchen Wall` Room Multi-Light shift card (`EXACT ΔE 0.0`) with confirmation snackbar |
| Flow 3 | `27_inspector_palette_harmonies.png` | `Delete comparison` → scroll to Palette Extractor | Removed Multi-Light card cleanly and verified unlocked `Extracted Surface Palette` (`◆ PRO ACTIVE` on single line) |
| Flow 3 | `28_boards_saved_swatches.png` | `nav_tab_boards` | Verified both saved Room swatches (`Very Dark Navy Blue`, `Olive Grey`) rendered cleanly in vault |
| Flow 3 | `29_boards_project_created.png` | Input `"Kitchen Trim"` → `Create` → `Pin to Home Widget` | Created `Project Boards (1)` card (`Kitchen Trim` with SVG/PDF buttons, pinned swatch indicator, snackbar) |
| Flow 3 | `30_boards_search_filtered.png` | Search `"#424632"` → erase | Live-filtered `Saved Swatches (1)` down to `#424632` matching query, restored `(2)` on clear |
| Flow 3 | `31_boards_export_sharesheet.png` | `SVG Board` → `back` | Generated local SVG export file via `FileProvider` & opened real Android Sharesheet chooser (`ChromaTrue`, `Print`, `Drive`, `Maps`) |
| Flow 3 | `32_boards_deleted_empty.png` | `Delete board Kitchen Trim` → `Delete swatch` ×2 | Removed project board and both swatches, cleanly returning to `Your Swatch Vault Is Empty` |

> **Note**: Reference bench buttons (`RAL 6003 Olive`, `Cobalt Blue`) were executed deterministically under `CAMERA: deny` in Flow 3 (`24_studio_pro_surface_ai.png`). Notice in `01_studio_core_flow.yaml`, Maestro's default camera grant shows `LiveCameraViewport` in screenshots `01`–`10`, while Flow 3 + the 13-locale sweep inspect `Optical Reference & Photo Bench`. `AuthScreen` (Play flavor only) is verified in `testPlayDebugUnitTest` (`AuthSyncAndSubscriptionTest`) and kept cleanly excluded from the FOSS binary (`FOSS Binary Purity Check` passed).

---

## 3. 13-Language Visual & RTL Verification (`i18n_contact_sheet.png`, 26 Screenshots)

Executed on real API 33 KVM emulator via `adb shell cmd locale set-app-locales io.appfactory.chromatruelab --locales "<locale>"` with clean force-stop relaunches and per-locale `adb logcat` fatal-exception checks (**0 crashes across all 13 locales**):

| Locale | Android Resource Dir | Screenshots Inspected | Visual / Translation / Overflow / RTL Verdict |
|---|---|---|---|
| `en` | `values` | `en_01_home.png`, `en_02_settings.png` | **PASS** — Crisp typography, all chips/buttons visible, zero overlap |
| `es` | `values-es` | `es_01_home.png`, `es_02_settings.png` | **PASS** — `Resistencias y Cables` wraps cleanly to row 2 via `FlowRow`; zero English leftovers on Home or Settings |
| `pt-BR` | `values-pt-rBR` | `pt-BR_01_home.png`, `pt-BR_02_settings.png` | **PASS** — Full Brazilian Portuguese copy (`Bancada Óptica de Referência e Fotos`, `Ajustes`); zero clipping or overlap |
| `fr` | `values-fr` | `fr_01_home.png`, `fr_02_settings.png` | **PASS** — `Résistance & Fil` wraps cleanly to row 2; full French translation (`Paramètres`, `Comparateur Gratis vs. Pro Studio`) |
| `de` | `values-de` | `de_01_home.png`, `de_02_settings.png` | **PASS** — `Widerstand & Draht` wraps cleanly; fixed German keys (`100 % Open Source & Ohne Netzwerk`, `AWB zurücksetzen`) verified rendered |
| `it` | `values-it` | `it_01_home.png`, `it_02_settings.png` | **PASS** — `Resistore & Cavo` wraps cleanly to row 2; fixed Italian keys (`100% Offline & Isolato`, `Ripristina AWB`) verified rendered |
| `ja` | `values-ja` | `ja_01_home.png`, `ja_02_settings.png` | **PASS** — Crisp Japanese glyph rendering, zero truncation (`抵抗・配線`, `設定`) |
| `ko` | `values-ko` | `ko_01_home.png`, `ko_02_settings.png` | **PASS** — Crisp Hangul rendering, compact spacing, zero overlap (`저항 & 배선`, `설정`) |
| `zh-CN` | `values-zh-rCN` | `zh-CN_01_home.png`, `zh-CN_02_settings.png` | **PASS** — Crisp Simplified Chinese rendering across all chips & cards (`电阻与导线`, `设置`) |
| `hi` | `values-hi` | `hi_01_home.png`, `hi_02_settings.png` | **PASS** — Crisp Devanagari shaping, proper matra line height, zero clipping (`रेसिस्टर व तार`, `सेटिंग्स`) |
| `id` | `values-in` | `id_01_home.png`, `id_02_settings.png` | **PASS** — `Resistor & Kabel` wraps cleanly to row 2; fixed Indonesian key (`Biru Toska Mineral`) verified rendered |
| `tr` | `values-tr` | `tr_01_home.png`, `tr_02_settings.png` | **PASS** — `⊖ TRİTAN` wraps cleanly to row 2 via `FlowRow`; clean Turkish diacritics (`Direnç ve Kablo`, `Ayarlar`) |
| `ar` | `values-ar` | `ar_01_home.png`, `ar_02_settings.png` | **PASS** — Full RTL mirroring (`الإعدادات`, `الاستوديو` on right, Slider reversed, PRO pill left-aligned in card), Western LTR math coordinates (`L*a*b*(39.8, -19.5, 11.8) · OKLCH(0.47, 0.06, 151°)`), zero overlapping controls |
