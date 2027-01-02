# Changelog

All notable changes to **Just Seen** are documented in this file.  
This project uses UTC Calendar Versioning (`YYYY.MM.DD-HHMMZ`).

## [2027.01.02-1922Z]

### Changed
- **Ultra-Minimal Silent Monochrome Dissolve (Plan B)**: Replaced directional scale/slide choreography, staggered card entrances, and home-recess animations across all 7 screens and view toggles with a unified `150ms` enter / `120ms` exit pure monochrome dissolve (`#000000` opaque backing on sub-screen switches), eliminating the root `AnimatedContent` top-left `(0, 0)` clip wipe while keeping 120Hz zero-flash-back predictive back gestures.

### Fixed
- **Original-Country Poster Parity Across Search, Detail & Editor**: Included `include_image_language=<origLang>,en,zh,null` on TMDB `fetchDetail` and `fetchImages` calls so non-Chinese titles (e.g., *The Hateful Eight*) no longer fall back to localized Chinese posters, upgraded all 15 displayed TMDB search rows with original-country artwork before showing thumbnails, reused local library posters for already-watched search matches, and evicted memory cache on in-place poster rematch so updates appear immediately.
- **Smooth Home Filter Tab Indicator Glide**: Fixed an animation snap race in `HomeFilterTabRow` (`visibilityThreshold = 0.5f`, removed `lastAnimatedIdx` early snap) so the white micro-indicator glides smoothly across `全部 / 电影 / 剧集` even on rapid switches without teleporting.
- **Search-to-Detail / Editor Transition Stutter**: Isolated IME insets to a bottom leaf spacer, removed the index-0 loading row shift in favor of inline per-row loading feedback, isolated `DetailScreen` and `EditorScreen` state subscriptions to narrow derived flows, and wired Frame-0 Coil `placeholderMemoryCacheKey` handoff for instant stutter-free transitions.

## [2027.01.02-1834Z]

### Fixed
- **System Edge-Swipe Back Flash-Back & Sub-Screen Transition Polish**: Refined `PredictiveBackHandler` (`shouldEngagePredictiveBack`) so OEM edge-swipe gestures that draw their own back arrow without emitting continuous live drag progress (e.g. ColorOS / Android 17) hand off immediately to the symmetric `AnimatedContent` exit transition, eliminating the 1-frame departing screen flash-back on release and matching the top-left Back button smoothly.
- **Zero Black Frames & Zero Home Bleed-Through on Sub-Screen Pop**: Kept the underlying destination sub-screen 100% opaque during sub-screen to sub-screen transitions (e.g. Editor → Detail, Detail → Search, ReportPicker → Report) and locked gesture-dismissed screens at `alpha = 0` until disposal, removing intermediate black frames and subtle Home bleed-through.

## [2027.01.02-1822Z]

### Changed
- **5-Layer UI Fluidity & Runtime Architecture Overhaul**: Enabled R8 Full Mode with embedded ART Baseline Profile (`androidx.profileinstaller` + `baseline-prof.txt`) and Compose Compiler stability config (`0` unstable core models/composables); upgraded to a singleton hardware-accelerated Coil `ImageLoader` (`allowHardware(true)` + exact-pixel downsampling + direction-aware viewport prefetcher + shared `OkHttpClient`); moved library filtering, sorting, and report aggregation off the main thread into `@Immutable` derived `StateFlow` slices with zero-allocation lookups and off-main poster reconciliation.
- **Zero-Recomposition Scrubber, Report Rail & Layered Root**: Decoupled `FastScrubberOverlay`, `ReportScopeRail`, and `Icons` (`drawWithCache`) from hot recomposition paths, upgraded `SearchScreen` to `LazyColumn`, and isolated `JustSeenRoot` into independent Home / Overlay / Modal layers so navigating, searching, or showing toasts triggers zero Home recompositions.
- **Physics Motion Engine, Predictive Back & Haptics**: Introduced unified `JsMotion` tokens (Apple spring physics + ease-out curves), native Android `PredictiveBackHandler` gesture transitions, zero-flash detail poster handoff via `placeholderMemoryCacheKey`, full `Reduced Motion` accessibility support, and subtle API 30+ `VibrationEffect.Composition` tactile feedback.

## [2027.01.02-0730Z]

### Changed
- **Eliminated Large Solid-White Blocks (Outlined Dark Focus Controls)**: Replaced large solid-white (`#FFFFFF`) primary CTA bars, segmented scope sliders, dual toggles, filter chips, and active calendar cells with deep black/charcoal fills (`#0A0A0A` / `#171717`), crisp `1.1–1.2dp` pure-white borders, and bold pure-white text/icons (`#FFFFFF`) for comfortable OLED contrast without blinding white slabs. Solid white is now reserved strictly for tiny micro-anchors (tab underline, update dot, `已看过` / `2刷` / `自选` micro-badges, picker indices, and active scrubber thumb).
- **Ring-Free Single-Cut Pure B&W App Icon**: Removed the leftover double outer skull ring from the pure black-and-white A1 "Popcorn Brain" launcher icon, leaving a single clean black curved cut line between the popcorn and skull across all `mipmap-*` adaptive, round, legacy, and Android 13+ monochrome assets.
- **100% Native System Typography Confirmed**: Kept zero bundled custom font files to preserve native Android font consistency and the ultra-lightweight ~1.37 MB APK footprint.

## [2027.01.02-0712Z]

### Changed
- **Extreme Pure Monochrome Overhaul (`#000000` / `#FFFFFF`)**: Removed all crimson (`#D92332`) and warm paper tints across the entire app, adopting an extreme pure black-and-white achromatic palette (`#000000 / #0D0D0D / #171717 / #242424` surfaces, `#FFFFFF / #B3B3B3 / #808080 / #525252` inks) so original-language movie posters remain the sole source of color on screen.
- **High-Contrast Inverted White Focus Controls**: Unified all primary CTAs, active segmented tabs, selected date cells, watched/multi-watch badges, and picker indices into pure-white (`#FFFFFF`) blocks with crisp pure-black (`#000000`) bold typography, and updated Report genre bars & native 9:16 PNG export (`ReportImageExporter`) to a 4-step achromatic grayscale ramp.
- **Pure Black & White "Popcorn Brain" App Icon**: Redrew the flat minimalist A1 Popcorn Brain launcher icon in strict pure black and pure white (with a crisp high-contrast double-cut rim), regenerating all adaptive, round, legacy, and Android 13+ monochrome `mipmap-*` WebP assets.

## [2027.01.01-1753Z]

### Changed
- **Pure Native Kotlin + Jetpack Compose Rewrite**: Completely rewrote Just Seen from Blood / Expo / React Native to pure native Android **Kotlin + Jetpack Compose** (built directly on `compose.foundation` with zero Material3 or JS/RN runtime overhead; Gradle 9.4.1 / AGP 9.2.1 / Kotlin 2.2.10 / Compose BOM 2025.05.00 / OkHttp 4.12 / Coil 2.7 / kotlinx.serialization 1.8).
- **96% Smaller Release APK (~1.4 MB)**: Shrunk the signed `arm64-v8a` Release APK from **36 MB** down to **1.4 MB** via R8 code/resource shrinking and pure native rendering, with fast cold startup and smooth high-refresh scrolling across large libraries.
- **Full 1:1 Aesthetic & Feature Parity**: Preserved the complete "Frameless Black Concrete" design system (`DESIGN.md`) across all 7 screens — symmetric centered Home masthead with 3-column poster wall & timeline views, adaptive auto-hiding right-edge fast scrubber, unified local + TMDB search, original-language HD poster picker & local disk cache, Detail & Editor with in-place TMDB rematch, selectable historical `月度 / 年度 / 全部` watch reports with 4-dimension Bayesian featured posters & native 1080×1920 Canvas PNG export, zero-rate-limit GitHub update check, and JSON `BackupBundle v2` import/export.
- **Broader Android Compatibility**: Lowered `minSdk` from 28 (Android 9) to **26 (Android 8.0)**.

### Added
- **Automatic Lossless In-Place Migration**: Signed with the exact same release certificate so existing users can install directly over previous releases. On first launch, the app automatically detects and migrates legacy `blood-native.json` watch records, per-period featured poster picks, TMDB API key / proxy config, and local `posters/` cache into atomic native JSON storage (`justseen_library.json` / `justseen_config.json`), keeping the legacy file untouched as a read-only backup.

## [2026.12.31-1652Z]

### Added
- **Selectable Historical Month & Year Watch Reports**: Renamed the Report scope tabs from `本月 / 本年 / 全部` to `月度 / 年度 / 全部`, and added a compact single-row period navigator (`< 2026 年 >` / `< 2026 年 12 月 >`) beneath the scope rail. Arrow buttons step directly across recorded periods (skipping empty spans), and tapping the period label expands an in-place micro-rounded selector (4-column year grid for Year; horizontal year strip + 4×3 month grid with empty months dimmed for Month). Pressing Android hardware back collapses the open selector before leaving the screen.
- **Automatic Cross-Year / New-Month Fallback**: When the current calendar year or month has no watch records yet (e.g., right after New Year's), the Report automatically opens on the latest recorded year/month instead of an empty summary.
- **Per-Period Custom Featured Poster Picks**: Custom poster selections on the Report screen are now persisted independently per period key (`YYYY` / `YYYY-MM` / `all`), with backward compatibility for legacy single-slot picks, and stay synchronized across the in-app report, poster picker candidates, silent rating refresh, and 9:16 PNG export.

## [2026.12.30-1448Z]

### Changed
- **Adaptive On-Demand Fast Scrubber Across All Screens**: Upgraded `scripts/patch-blood-native.mjs` to measure real native viewport and content heights dynamically (`K_ON_LAYOUT` on `View.scroll_with` / `~content` and `View.list_with`) and removed hardcoded height estimates and the Home `total_rows > 8` cutoff. Non-scrollable screens (e.g., collapsed Settings, empty Search, short Detail/filtered Home) never mount or trigger a scrubber; screens that dynamically grow past the viewport automatically enable it (and retract it immediately if content shrinks back).
- **Auto-Hide at Rest with Smooth Fade**: The fast scrubber now stays completely hidden (unmounted with zero edge touch interception) while idle, fades in smoothly on scroll or drag, stays active while dragging the thumb, and fades out automatically after ~1.1 s of inactivity.

### Fixed
- **List Shrink Scroll Offset Clamping**: Clamped cached scroll offset `y` inside `View.window` and `Runtime.resized` when list or scroll content shrinks so stale offsets never linger after filtering or collapsing sections.

## [2026.12.30-0107Z]

### Changed
- **Frameless Black Concrete ("无框黑水泥 · 克制黑红") Full UI Overhaul**: Stripped away boxed tables, vertical divider lines, decorative red squares, and the bottom tab dock to return to extreme minimalism — deep concrete `#060608` canvas, restrained cinema crimson (`#D92332`, at most one focal accent per screen), and consistent micro-rounded square corners (`4px` posters / `5px` controls).
- **Centered Symmetric Home Masthead (Full-Bleed Poster Wall)**: Centered pure-text bold `JUST SEEN` flanked symmetrically by frameless line icons (Search & Wall/Timeline on the left, Report & Settings on the right), centered frameless `全部 / 电影 / 剧集` filter tabs, and an uninterrupted 3-column poster wall extending to the bottom edge.
- **Native System Typography with Elevated Bold Weights**: Removed external image wordmarks and forced monospace switches so all text and tabular numbers natively honor the user's Android system font, with globally lifted weights (`Heavy / Bold / Semibold / Medium`) and clearer secondary grays for comfortable OLED reading.
- **De-Duplicated Detail Screen & Ultra-Minimal 5-Row Settings**: Merged duplicate metadata on Detail into a clean single-occurrence layout with one 5px crimson primary action bar (`再刷一次` / `记下一季`) and quiet bottom delete action; collapsed TMDB API Key and custom proxy editors in Settings into a clean 5-row checklist (expand inline on tap, auto-collapse on save).
- **Synchronized 9:16 Report PNG Export**: Rebuilt `ReportExporterModule.kt` to match the frameless concrete layout with default Android bold typography and 12px micro-rounded posters, and removed the deprecated `wordmark-d1.png` asset.

### Fixed
- **Bidirectional Synced Fast Scrubber Across Report & All Scroll Screens**: Patched `blood-native` (`scripts/patch-blood-native.mjs`) with `View.scroll_metrics` and `Cmds.scroll_to_instant` so the right-edge scrubber tracks real native scroll position/content height in real time, seamlessly picks up from the current scroll offset when dragged, hides automatically on single-screen content, and responds instantaneously without `animated: true` scroll-fighting; also removed layout-animation conflict with the Report scope spring rail.

## [2026.12.29-1108Z]

### Changed
- **Obsidian Cinema ("放映室") Full UI Overhaul**: Completely rebuilt all 7 screens and shared overlays to balance extreme simplicity with refined visual depth — subtle obsidian surface elevation (`#070709 / #121216 / #17171D / #1C1C23`), low-opacity optical translucent hairlines, 3-tier concentric radius system, pill buttons replacing harsh rectangular blocks, circular glass top-bar icons, and tactile segmented controls.
- **Immersive Movie Detail Hero Stage**: Added a GPU-composited ambient poster backdrop that softly dissolves into the obsidian canvas beneath a floating glass header bar and shadowed monograph poster, paired with compact metadata pills, watch stamp banner, grouped archive cards, and a timeline watch history.
- **Bento Almanac Report & Matching 9:16 PNG Export**: Redesigned the in-app Watch Report and native Android Canvas 1080×1920 exporter (`ReportExporterModule.kt`) with top-lit Bento KPI cards, plush rounded pill genre bars, paired Director/Decade cards, and framed rounded poster galleries.
- **Clean 1-Decimal TMDB Ratings**: Standardized all TMDB ratings across Search and Detail screens to clean 1-decimal precision (`format_rating_1dp`, e.g. `6.6` instead of `6.552`).

### Performance
- **120fps Virtualized List Guardrail**: Kept all virtualized list items (Home Poster Wall, Timeline Cards, and Report Poster Picker) strictly free of `shadow_blur` and gradient layers so 897+ title libraries stay smooth while scrolling and scrubbing.

## [2026.12.29-1004Z]

### Changed
- **Cinema Archive ("暗房编目") Full UI Redesign**: Replaced generic dark bordered cards and multi-color accents with a bespoke pure-black archival aesthetic — hairlines instead of boxes, restrained palette (pure black, warm archival paper white, neutral grays, and icon-matched crimson), frameless hairline SVG navigation icons, typographic red-underlined tabs, borderless tight-gutter 3-column poster wall, monograph-style Detail screen with centered hero poster, editorial Almanac Report screen with razor-thin 2.5px bars, and tabular monospace typography for dates, years, counts, and scores.
- **Cinephile Brand Wordmark**: Replaced the plain system-font `Just Seen` header title with a sharp vector italic serif wordmark (*Instrument Serif Italic*, SIL OFL 1.1) paired with the crimson dot and tabular count.
- **9:16 Exported Report PNG Redesign**: Synchronized the native Android Canvas 1080×1920 report exporter (`ReportExporterModule.kt`) to the same Cinema Archive hairline monograph layout.

## [2026.12.28-2000Z]

### Added
- **Zero-Clutter In-App Update Check**: Silently checks GitHub Releases at most once every 24 hours via a rate-limit-free `HEAD /releases/latest` redirect (with optional release notes enrichment and zero extra settings toggles). When a newer version is available, a subtle cinema-red dot appears on the Home Settings icon; tapping the version row in Settings opens release details with one-tap browser APK download (`apkUrl` first, falling back to the release page) or version ignore, and tapping the version row anytime triggers a manual check.
- **Obtainium Support**: Documented direct GitHub Releases tracking via Obtainium in `README.md`.

### Fixed
- **Gradle Version Sync**: Updated `scripts/set-utc-version.mjs` to keep `android/app/build.gradle` `versionCode` and `versionName` synchronized with `app.json` and `src/version.blood` during direct Gradle release builds.

## [2026.12.28-1710Z]

### Changed
- **Ultra-Minimalist App Icon & Splash Refresh**: Replaced the app icon suite with the cleaner, playful **"Popcorn Brain"** skull emblem (pure black background, crisp white silhouette, single cinema-red cut rim, zero background clutter).
- **Android Adaptive, Monochrome & Seamless Dark Splash**: Regenerated transparent-background adaptive foreground (`android-icon-foreground.png`), Android 13+ Material You themed monochrome icon (`android-icon-monochrome.png`), and seamless dark splash artwork (`splash-icon-dark.png`) without a dark bounding box.

## [2026.12.28-1656Z]

### Added
- **Customizable Featured Poster Wall**: Pick up to 6 posters in your preferred display order directly from the Report screen (persisted independently per Month / Year / All scope, with local filtering, order preview strip, one-tap reset, and full sync to 9:16 exported PNG reports).
- **4-Dimension Curated Default Poster Wall**: Replaced raw TMDB rating sort with IMDb-style Bayesian weighted credibility (`tmdb_vote_count`), personal rewatch / multi-season love weighting (with quality floor), report taste affinity, and director / primary-genre / movie-TV diversity deduplication.
- **Silent Report Freshness & 404 Self-Healing**: Opening or switching Report scopes silently refreshes stale ratings/vote counts (7-day freshness for recent releases and low-vote titles, 30-day refresh for older entries, with automatic offline 3-failure circuit breaker and zero settings bloat). Exact-match HTTP 404 entries auto-heal to their valid TMDB ID silently.
- **In-Place TMDB Rematch**: Added a subtle **重新匹配 TMDB 资料** action inside the Edit screen so removed/merged TMDB entries or mismatched titles can be rebound (or seamlessly merged into an existing library entry) without losing watch dates or logs.

### Improved
- **Unified Draggable Fast Scrubber App-Wide**: Disabled native Android scrollbars across all vertical scroll screens (Home, Search, Detail, Editor, Report, Poster Picker, Settings) and unified them with the right-edge draggable fast scrubber (with year-month pill on poster walls and percentage pill on scroll views).
- **Tiered Duration Formatting in Reports & 9:16 PNG**: Replaced verbose raw minute subtotals (`约 XXXXX 分钟`) with clean tiered labels (omits trailing minutes past 100h; shows equivalent days past 24h or per-title average below 24h) across both the in-app report and native PNG export.
- **Font Scale & Narrow-Screen Resilience**: Scaled timeline row heights and top-bar action controls smoothly with Android `font_scale`, added single-line clamping and compact spacing on narrow screens (`< 365dp`), and dynamically adjusted scrubber viewport height.

### Fixed
- **Intuitive Search Navigation Stack**: Enforced strict "return to where you came from" navigation across Search, Detail, and Editor (for both top-left Back and Android gesture back). Tapping an already-watched item in either local or TMDB results now opens its local Detail immediately, and returning lands cleanly back on Search with query/results preserved and without popping the keyboard over results.
- **Keyboard Search Submit & Delete Return**: Pressing keyboard Search when local matches already exist now dismisses the keyboard instead of firing an unwanted TMDB request (still searches TMDB immediately when there are 0 local matches or in rematch mode). Deleting a title opened from Search returns cleanly to Search.

## [2026.12.28-1552Z]

### Fixed
- Track `src/**/*.blood` and `blood-native/blood/**/*.blood` as Gradle inputs for `createBundleReleaseJsAndAssets` in `plugins/withJustSeenAndroid.js` so incremental release builds never leave a stale JS `source.hash` (which would cause `blood-native` to fall back from native ARM64 `libbloodapp.so` to JS mode).

## [2026.12.28-1540Z]

### Fixed
- Reset search query, TMDB results, pending requests, and toast notices cleanly when leaving the Search screen back to Home (via top-left Back or Android gesture back) or entering Search fresh from Home.
- Fixed Android `AndroidTextInput` programmatic text-clearing snapback bug in `blood-native` (`F_FIELD_SYNC` + selection reset on clear) so tapping **清空** (or editor quick-fill buttons like **今天** / season chips) always updates the native input without disrupting IME composition during typing.
- Cleared stale TMDB results and cancelled in-flight searches immediately when editing the search query.
- Added request ID guards and duplicate-request prevention for TMDB search and detail fetches, and unified toast lifecycle to prevent stale loading notices from leaking across screens.

### Improved
- Preserved previous search query and results when navigating back from the Editor screen to Search for quick re-picking.
- Added multi-keyword space-separated AND matching to local library search (e.g. `沙丘 2021`).
- Restricted trailing year extraction in TMDB search to realistic release years (`1880..=2035`) so sci-fi titles like `银翼杀手 2049` stay intact.
- Added an inline loading spinner while searching TMDB and distinct empty-result feedback (`TMDB 未找到` + retry).

## [2026.12.28-0547Z]

### Added
- Initial public open-source release of **Just Seen** (`com.de5des.justseen`).
- Minimalist pure-dark 3-column poster wall and timeline views with virtualized scrolling and a right-edge draggable fast scrubber.
- Movie and TV series support via TMDB Multi-Search, with per-season / arc logging for TV shows.
- Original-language high-resolution poster picker with background offline disk caching.
- Unified search screen: instant offline filtering across your local library plus on-demand TMDB search.
- Monthly / yearly / all-time watch reports with native 1080×1920 (9:16) dark PNG export directly to the Android gallery.
- Local JSON one-click backup export and import (no cloud sync, no account required).
- Expo Config Plugin (`plugins/withJustSeenAndroid.js`) and `postinstall` patch script for reproducible builds from source.
- UTC CalVer versioning helper (`npm run version:utc`).
