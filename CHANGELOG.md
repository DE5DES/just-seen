# Changelog

All notable changes to **Just Seen** are documented in this file.  
This project uses UTC Calendar Versioning (`YYYY.MM.DD-HHMMZ`).

## [2026.12.29-2335Z]

### Changed
- **Raw Monolith ("黑水泥放映档案") Full UI Overhaul**: Replaced rounded pills, translucent glass buttons, gradients, and shadows with a raw, square, zero-decoration architectural black-and-crimson design system — pure OLED `#000000` canvas, solid 1px concrete hairline grids (`#242428`), `0px` square geometry across all buttons, inputs, bars, modals, and tight-seam 3-column poster grids, and high-contrast Blood Red (`#E01A1A`) action slabs and markers.
- **Anti-Template Navigation Architecture**: Replaced the conventional top-right icon toolbar with a buttonless minimal masthead (custom 35mm wordmark + monospace count) paired with a docked 4-cell black concrete bottom rail (`片库 / 墙·轴 | 搜片 | 报告 | 设置`, with safe-area padding and a crisp crimson square update dot).
- **Custom 35mm Cinephile Wordmark (D1)**: Added a bespoke transparent PNG wordmark (`assets/wordmark-d1.png`) combining an authentic 35mm double-frame vertical film strip (4 sprocket perforations per rail) in solid crimson with bold condensed cinema lettering.
- **Architectural Detail Dossier & Matching 9:16 Report PNG**: Rebuilt Detail into a crisp left-poster / right-spec dossier with a 1px metadata ledger and bottom dual action dock (`改记录 | + 再刷`), and synchronized the native 1080×1920 Android Canvas report exporter (`ReportExporterModule.kt`) with the D1 35mm wordmark, 0px square bars, 1px grid tables, and tight 0px 6-poster wall.

### Performance
- **Zero-Effect Virtualized Rendering**: Eliminated gradients, shadows, and translucent overlays app-wide for minimal GPU overdraw and locked 120fps scrolling on 897+ title libraries.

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
