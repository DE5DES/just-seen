# Changelog

All notable changes to **Just Seen** are documented in this file.  
This project uses UTC Calendar Versioning (`YYYY.MM.DD-HHMMZ`).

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
