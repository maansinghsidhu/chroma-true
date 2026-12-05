# ChromaTrue — Complete Button, Feature & Screen Audit Matrix

**App**: ChromaTrue (`io.appfactory.chromatruelab` FOSS / `com.chromatrue` Play)  
**Stack**: Native Kotlin + Jetpack Compose + Material 3 (`foss` & `play` dual flavors)  
**Audit Date**: 2026-12-05

---

## 1. Global Navigation Shell (`AppRoot.kt`, `ChromaDestination.kt`)

| Control / Element | Type | Expected Real Function | Source | Code Status |
|---|---|---|---|---|
| `Studio` tab (`nav_studio`) | `NavigationBarItem` / `NavigationRailItem` | Switches to `StudioScreen` with state save/restore | `AppRoot.kt` | Verified |
| `Inspector` tab (`nav_inspector`) | `NavigationBarItem` / `NavigationRailItem` | Switches to `InspectorScreen` with state save/restore | `AppRoot.kt` | Verified |
| `Boards` tab (`nav_boards`) | `NavigationBarItem` / `NavigationRailItem` | Switches to `BoardsScreen` with state save/restore | `AppRoot.kt` | Verified |
| `Settings` tab (`nav_settings`) | `NavigationBarItem` / `NavigationRailItem` | Switches to `SettingsScreen` with state save/restore | `AppRoot.kt` | Verified |

---

## 2. Studio Screen (`StudioScreen.kt`, `StudioComponents.kt`, `StudioViewModel.kt`)

| Control / Element | Type | Expected Real Function | Source | Code Status |
|---|---|---|---|---|
| Calibration status pill (`AUTO AWB` / `D65 CAL (xxxxK)`) | `Surface` (clickable when calibrated) | Shows live calibration CCT; when calibrated, tap resets calibration to Auto AWB & updates Home Widget | `StudioComponents.kt:123` | Verified |
| Aperture cycle button (`1px` / `9px` / `25px` / `64px`) | `Surface` (clickable) | Cycles `PX_1 → PX_9 → PX_25 → PX_64`, persists to DataStore, re-samples photo if loaded | `StudioComponents.kt:257` | Verified |
| Auto-TTS toggle (`studio_cd_tts_enable` / `studio_cd_tts_disable`) | `IconButton` | Toggles `ttsAutoSpeak` in DataStore; speaks current color aloud when enabled | `StudioComponents.kt:201` | Verified |
| Freeze frame toggle (`studio_cd_freeze_frame` / `studio_cd_resume_sampling`) | `IconButton` | Toggles `isFrozen` to pause/resume live camera YUV frame sampling | `StudioComponents.kt:218` | Verified |
| Torch toggle (`studio_cd_torch_on` / `studio_cd_torch_off`) | `IconButton` | Toggles `torchEnabled`; calls `camera.cameraControl.enableTorch` when flash hardware exists | `StudioComponents.kt:236` | Verified |
| Pick photo (`studio_cd_pick_photo`) | `IconButton` | Launches Android Photo Picker (`PickVisualMedia.ImageOnly`) or shows fallback snackbar | `StudioComponents.kt:246` | Verified |
| Viewport tap (`OpticalViewportStage`) | `pointerInput` / Semantics `onClick` | Samples pixel at tap `(nx, ny)`, updates `ActiveColorSession`, runs Surface AI if active | `StudioScreen.kt:352,448` | Verified |
| `Live Camera` button (`studio_btn_live_camera`) | `FilledTonalButton` | Clears loaded photo bitmap (`CLEAR_PHOTO`) and returns to live camera or optical bench | `StudioScreen.kt:378` | Verified (added icon-text `Spacer` + ellipsis) |
| `Enable Camera` (`studio_btn_enable_camera`) | `Button` | Requests `android.permission.CAMERA` via runtime permission launcher | `StudioScreen.kt:849` | Verified |
| `Inspect Photo` (`studio_btn_inspect_photo`) | `OutlinedButton` | Launches Android Photo Picker from Optical Reference Bench | `StudioComponents.kt:859` | Verified |
| 8 Reference Swatch chips (`RAL 6003 Olive`, `Signal Red`, `Cobalt Blue`, `Swiss Coffee`, `Terracotta`, `Teal Mineral`, `Ochre Yellow`, `White Paper`) | `Surface` (clickable) | Samples calibrated benchmark color, updates HEX/RGB/Lab/OKLCH/matches & `ActiveColorSession` | `StudioComponents.kt:879` | Verified (`id` Teal Mineral translated) |
| Reticle mode chips (`Loupe`, `Surface AI`, `Resistor & Wire`) | `FilterChip` (×3) | Switches reticle overlay & readout mode (`LOUPE`, `SURFACE`, `RESISTOR`) | `StudioComponents.kt:299` | Verified |
| Daltonization chips (`○ OFF`, `◐ PROTAN`, `◑ DEUTAN`, `◒ TRITAN`) | `FilterChip` (×4) | Persists `DaltonizationMode`, applies AGSL shader (API 33+) or `ColorMatrix` filter | `StudioComponents.kt:343` | Verified |
| Vision filter intent chip (`Assist (Daltonize)` / `Simulate CVD`) | `FilterChip` (conditional when CVD != `NONE`) | Toggles `VisionFilterIntent.ASSIST ↔ SIMULATE` and persists to DataStore | `StudioComponents.kt:365` | Verified |
| Speak color aloud (`studio_cd_speak_color`) | `IconButton` | Immediately speaks plain color cue via offline Android `TextToSpeech` | `StudioComponents.kt:469` | Verified |
| `Preview Pro` (`studio_btn_preview_pro`) | `FilledTonalButton` (Surface AI, Free tier) | Opens `ProPreviewBottomSheet` for Semantic Surface AI | `StudioComponents.kt:686` | Verified |
| `Isolate` (`studio_btn_isolate`) | `FilledTonalButton` (Surface AI, Pro tier) | Runs LiteRT/MediaPipe DeepLabV3 + CIELAB K-Means extraction & displays mask + 5-swatch palette | `StudioComponents.kt:799` | Verified |
| `White Cal` (`studio_btn_white_cal`) | `OutlinedButton` | Computes von Kries/Bradford D65 calibration from active `rawArgb`, saves to DataStore, updates pill & widget | `StudioComponents.kt:526` | Verified |
| `Save` (`action_save`) | `FilledTonalButton` | Saves active calibrated swatch to Room `swatches` table & shows snackbar | `StudioComponents.kt:540` | Verified |
| `Inspect` (`studio_btn_inspect`) | `Button` | Navigates to `InspectorScreen` with current active specimen | `StudioComponents.kt:554` | Verified |

---

## 3. Pro Preview Bottom Sheet (`ProPreviewSheet.kt`)

| Control / Element | Type | Expected Real Function | Source | Code Status |
|---|---|---|---|---|
| `View Pro Plans` (`pro_sheet_view_plans`) | `Button` (`pro_sheet_view_plans_button`) | Dismisses sheet and navigates to `SubscriptionScreen` | `ProPreviewSheet.kt:81` | Verified |
| `Continue with Free Tier` (`pro_sheet_continue_free`) | `OutlinedButton` (`pro_sheet_dismiss_button`) | Dismisses sheet cleanly | `ProPreviewSheet.kt:87` | Verified |

---

## 4. Inspector Screen (`InspectorScreen.kt`, `InspectorViewModel.kt`)

| Control / Element | Type | Expected Real Function | Source | Code Status |
|---|---|---|---|---|
| Catalog filter chips (`All Catalogs`, `RAL Classic`, `CSS / Web`, `Paint Family`) | `FilterChip` (×4) | Filters CIELAB ΔE2000 catalog matches by source in real time | `InspectorScreen.kt:229` | Verified |
| `Preview Pro Multi-Light Cards` (`inspector_btn_preview_multilight`) | `FilledTonalButton` (Free tier) | Opens `ProPreviewBottomSheet` for Multi-Light Comparison | `InspectorScreen.kt:329` | Verified |
| `Lock Light A` (`inspector_btn_lock_a`) | `OutlinedButton` (Pro tier) | Locks active color + CCT as Light A endpoint & computes ΔE shift if B is locked | `InspectorScreen.kt:351` | Verified |
| `Lock Light B` (`inspector_btn_lock_b`) | `OutlinedButton` (Pro tier) | Locks active color + CCT as Light B endpoint & computes ΔE shift if A is locked | `InspectorScreen.kt:354` | Verified |
| Sample name input (`inspector_sample_name_label`) | `OutlinedTextField` (Pro tier, A & B locked) | Sets custom title for saved Multi-Light card | `InspectorScreen.kt:364` | Verified |
| `Save Multi-Light Card` (`inspector_btn_save_multilight`) | `Button` (Pro tier, A & B locked) | Persists `MultiLightComparisonEntity` to Room DB & clears input | `InspectorScreen.kt:371` | Verified |
| Delete comparison (`inspector_cd_delete_comparison`) | `IconButton` (per saved card) | Deletes comparison row from Room DB | `InspectorScreen.kt:465` | Verified |
| `Preview Pro Palette Studio` (`inspector_btn_preview_palette`) | `FilledTonalButton` (Free tier) | Opens `ProPreviewBottomSheet` for Palette Extractor | `InspectorScreen.kt:539` | Verified |
| Extracted surface palette swatch cards | `Surface` (clickable, Pro tier after Surface AI) | Loads selected dominant swatch into `ActiveColorSession` & updates Inspector readout | `InspectorScreen.kt:628` | Verified |

---

## 5. Boards Screen (`BoardsScreen.kt`, `BoardsViewModel.kt`)

| Control / Element | Type | Expected Real Function | Source | Code Status |
|---|---|---|---|---|
| Swatch search input (`boards_search_label`) | `OutlinedTextField` | Filters saved swatches via Room SQL query across HEX, name, and RAL code | `BoardsScreen.kt:125` | Verified |
| Cloud backup CTA (`Sign In` / `Sync Now`) | `OutlinedButton` (Play flavor only; hidden in FOSS) | Opens `AuthScreen` when signed out, or runs Firestore sync when signed in | `BoardsScreen.kt:257` | Verified |
| `Preview Pro Export Studio` (`boards_btn_preview_export`) | `FilledTonalButton` (Free tier) | Opens `ProPreviewBottomSheet` for Export Studio | `BoardsScreen.kt:427` | Verified |
| Export buttons (`SVG Board`, `CSS & Color.kt`, `Adobe ASE`, `Printable PDF`) | `OutlinedButton` (×4, Pro tier) | Generates real SVG / CSS+Kotlin / ASE / PDF file via `FileProvider` & opens Android Sharesheet | `BoardsScreen.kt:442` | Verified |
| Board name input (`boards_create_name_label`) | `OutlinedTextField` | Enters new Project Board name (defaults to `Room Palette N` if blank) | `BoardsScreen.kt:305` | Verified |
| `Create` (`action_create`) | `Button` | Creates `ProjectBoardEntity` from unboarded swatches & clears input | `BoardsScreen.kt:312` | Verified (added icon-text `Spacer` + ellipsis) |
| Board `SVG` button (`boards_btn_svg`) | `OutlinedButton` (per board) | Exports board swatches to SVG (or shows Pro sheet on Free tier) | `BoardsScreen.kt:512` | Verified |
| Board `PDF` button (`boards_btn_pdf`) | `FilledTonalButton` (per board) | Exports board swatches to Printable PDF (or shows Pro sheet on Free tier) | `BoardsScreen.kt:519` | Verified |
| Delete board (`boards_cd_delete_board_format`) | `IconButton` (per board) | Deletes `ProjectBoardEntity` from Room DB (`ON DELETE SET NULL` on swatches) | `BoardsScreen.kt:494` | Verified |
| `Open Live Studio` (`boards_btn_open_studio`) | `FilledTonalButton` (empty vault state) | Navigates directly to `Studio` tab | `BoardsScreen.kt:376` | Verified |
| Saved swatch row | `Surface` (clickable, per swatch) | Loads swatch into `ActiveColorSession` and navigates to `Inspector` tab | `BoardsScreen.kt:545` | Verified |
| Pin / Unpin to Home Widget (`boards_cd_pin_widget` / `boards_cd_unpin_widget`) | `IconButton` (per swatch) | Toggles `pinnedOnWidget` (max 4, evicts oldest) & refreshes `ChromaWidget` | `BoardsScreen.kt:578` | Verified |
| Delete swatch (`boards_cd_delete_swatch`) | `IconButton` (per swatch) | Deletes swatch from Room DB & refreshes `ChromaWidget` | `BoardsScreen.kt:594` | Verified |

---

## 6. Settings Screen & Dialogs (`SettingsScreen.kt`, `SettingsDialogs.kt`, `SettingsViewModel.kt`)

| Control / Element | Type | Expected Real Function | Source | Code Status |
|---|---|---|---|---|
| `Sign In / Create Account` (`settings_sign_in_cta`) | `FilledTonalButton` (Play flavor when signed out) | Navigates to `AuthScreen` | `SettingsScreen.kt:337` | Verified |
| `Sync Now` (`settings_sync_now_button`) | `FilledTonalButton` (Play flavor when signed in) | Triggers `cloudSyncRepository.syncNow(uid)` | `SettingsScreen.kt:382` | Verified |
| `Log Out` (`settings_logout_button`) | `OutlinedButton` (Play flavor when signed in) | Opens `LogoutConfirmationDialog` → `Sign Out` / `Cancel` | `SettingsScreen.kt:394` | Verified |
| `Delete Account` (`settings_delete_account_button`) | `OutlinedButton` (Play flavor when signed in) | Opens 2-step confirmation (`DeleteAccountStep1Dialog` → `DeleteAccountStep2Dialog` → reauth/delete) | `SettingsScreen.kt:404` | Verified |
| `Compare Free vs. Pro Studio` / `Manage Plan & Features` (`settings_manage_plan_button`) | `OutlinedButton` | Navigates to `SubscriptionScreen` | `SettingsScreen.kt:507` | Verified |
| Theme chips (`System`, `Light`, `Dark`) | `FilterChip` (×3, `theme_chip_*`) | Updates `AppThemeMode` in DataStore and immediately switches theme | `SettingsScreen.kt:545` | Verified |
| Default Sample Aperture chips (`1px`, `9px`, `25px`, `64px`) | `FilterChip` (×4) | Updates `ApertureSize` in DataStore | `SettingsScreen.kt:561` | Verified (added ellipsis) |
| ΔE Shift Alert Threshold slider | `Slider` (`1.5..7.0`) | Updates `deltaEAlertThreshold` in DataStore | `SettingsScreen.kt:590` | Verified |
| Tactile Instrument Haptics switch | `Switch` row (`Role.Switch`) | Toggles `hapticsEnabled` in DataStore | `SettingsScreen.kt:602` | Verified |
| Auto-Speak Color Readouts (TTS) switch | `Switch` row (`Role.Switch`) | Toggles `ttsAutoSpeak` in DataStore | `SettingsScreen.kt:608` | Verified |
| Voice Speech Rate slider | `Slider` (`0.6..1.6`) | Updates `ttsSpeechRate` in DataStore | `SettingsScreen.kt:618` | Verified |
| Material You Chrome switch | `Switch` row (`Role.Switch`) | Toggles `dynamicColorEnabled` in DataStore & updates theme palette | `SettingsScreen.kt:628` | Verified |
| `Reset AWB` (`settings_btn_reset_awb`) | `OutlinedButton` | Resets calibration to Auto AWB, refreshes widget, shows snackbar | `SettingsScreen.kt:650` | Verified (`de`/`it`/`id` translated) |
| `Language` card (`settings_language_card`) | `Surface` (clickable) | Opens `LanguagePickerDialog` (System Default + 13 locales + `Cancel`) | `SettingsScreen.kt:670` | Verified (added `Spacer` + ellipsis) |
| `Export JSON` (`settings_btn_export_json`) | `FilledTonalButton` | Serializes Room swatches to JSON & opens Android Sharesheet | `SettingsScreen.kt:736` | Verified |
| `Restore JSON` (`settings_btn_restore_json`) | `OutlinedButton` | Launches `ActivityResultContracts.OpenDocument` (`application/json`) | `SettingsScreen.kt:745` | Verified |
| `Clear Temporary Cache` (`settings_clear_cache_row`) | Clickable row | Opens `ClearCacheConfirmationDialog` → `Clear Cache` / `Cancel` | `SettingsScreen.kt:755` | Verified |
| `Privacy Policy` (`settings_privacy_row`) | Clickable row | Opens `LegalDocumentSheet(PRIVACY_POLICY)` with `Close` button | `SettingsScreen.kt:763` | Verified |
| `Terms of Service` (`settings_terms_row`) | Clickable row | Opens `LegalDocumentSheet(TERMS_OF_SERVICE)` with `Close` button | `SettingsScreen.kt:773` | Verified |
| `Star on GitHub` / `Rate ChromaTrue` | Clickable row | Opens GitHub repo (FOSS) or Google Play Store (Play) | `SettingsScreen.kt:800` | Verified |
| `Share ChromaTrue` | Clickable row | Launches Android Sharesheet with localized share text | `SettingsScreen.kt:812` | Verified |
| `Send Feedback` | Clickable row | Launches `mailto:` intent or shows no-email-app snackbar | `SettingsScreen.kt:818` | Verified |
| `Open-Source Licenses` (`settings_licenses_row`) | Clickable row | Opens `LegalDocumentSheet(OPEN_SOURCE_LICENSES)` with `Close` button | `SettingsScreen.kt:825` | Verified |
| `Developer Preview` accordion (`settings_developer_preview_toggle`) | Clickable row (DEBUG / FOSS) | Expands/collapses Pro Studio Preview toggle | `SettingsScreen.kt:850` | Verified |
| `Enable Pro Studio Preview` switch (`developer_pro_preview_switch`) | `Switch` row (`Role.Switch`) | Toggles `AppTier.FREE ↔ AppTier.PRO` via `EntitlementRepository` & persists | `SettingsScreen.kt:882` | Verified |

---

## 7. Subscription & Plans Screen (`SubscriptionScreen.kt`, `SubscriptionViewModel.kt`)

| Control / Element | Type | Expected Real Function | Source | Code Status |
|---|---|---|---|---|
| Top bar Back (`action_back`) | `IconButton` | Navigates back (`popBackStack`) | `SubscriptionScreen.kt:162` | Verified |
| Billing plan options (`Monthly`, `Yearly`, `Lifetime`) | `Surface` (`Role.RadioButton`, Play flavor) | Selects `BillingPlan` option | `SubscriptionScreen.kt:369` | Verified |
| `Upgrade to Pro` (`subscription_upgrade_button`) | `Button` (Play flavor) | Triggers upgrade flow or shows coming-soon message when billing disabled | `SubscriptionScreen.kt:323` | Verified |
| `Restore Purchases` (`subscription_restore_button`) | `OutlinedButton` (Play flavor) | Calls `entitlementRepository.restorePurchases()` & displays snackbar | `SubscriptionScreen.kt:341` | Verified |
| `Manage Subscription` (`subscription_manage_button`) | `OutlinedButton` (Play flavor) | Opens Google Play subscriptions URL | `SubscriptionScreen.kt:350` | Verified |
| `Terms of Service` (`legal_terms_title`) | `TextButton` | Opens `LegalDocumentSheet(TERMS_OF_SERVICE)` | `SubscriptionScreen.kt:479` | Verified |
| `Privacy Policy` (`legal_privacy_title`) | `TextButton` | Opens `LegalDocumentSheet(PRIVACY_POLICY)` | `SubscriptionScreen.kt:482` | Verified |

---

## 8. Auth Screen (`AuthScreen.kt`, `AuthViewModel.kt` — Play Flavor Only)

| Control / Element | Type | Expected Real Function | Source | Code Status |
|---|---|---|---|---|
| Top bar Back (`action_back`) | `IconButton` | Returns to previous screen offline | `AuthScreen.kt:172` | Verified |
| `Continue with Google` / `Verify with Google` (`auth_google_button`) | `Button` | Credential Manager Google ID sign-in or reauth | `AuthScreen.kt:365` | Verified |
| `Sign In` / `Create Account` mode chips (`auth_mode_sign_in`, `auth_mode_create`) | `FilterChip` (×2) | Switches between Sign-In and Create Account forms | `AuthScreen.kt:419,427` | Verified |
| Name / Email / Password inputs + Show/Hide password toggle | `OutlinedTextField` + `IconButton` | Validates credentials and toggles password visibility | `AuthScreen.kt:455-511` | Verified |
| `Forgot Password?` (`auth_forgot_password`) | `TextButton` | Sends Firebase password reset email & shows confirmation banner | `AuthScreen.kt:522` | Verified |
| Submit (`auth_submit_button`) | `Button` | Signs in, creates account, or reauthenticates & deletes cloud account | `AuthScreen.kt:542` | Verified |
| `Continue Offline (Not Now)` / `Cancel Deletion` (`auth_continue_offline`) | `OutlinedButton` | Dismisses auth flow cleanly without blocking offline usage | `AuthScreen.kt:130` | Verified |

---

## 9. Native Android Superpowers

| Superpower | Component | Expected Real Function | Source | Code Status |
|---|---|---|---|---|
| Home Screen Glance Widget | `ChromaWidget` / `ChromaWidgetReceiver` | Renders up to 4 pinned swatches, D65/AWB calibration tag, 1-tap `MODE_LOUPE` launch | `ChromaWidget.kt` | Verified |
| Quick Settings Tile | `ColorBlindEyeTileService` | Launches `MainActivity` with `MODE_COLOR_BLIND_EYE` (enables Daltonization + Auto-TTS) | `ColorBlindEyeTileService.kt` | Verified |
| App Shortcuts (×3) | `xml/shortcuts.xml` (main & play) | Launches `loupe`, `color_blind_eye`, and `resistor` modes directly | `shortcuts.xml` | Verified |
| Share Sheet Image Target | `MainActivity` (`ACTION_SEND`, `image/*`) | Decodes EXIF-oriented shared image into Studio calibrated viewport | `MainActivity.kt:112` | Verified |
