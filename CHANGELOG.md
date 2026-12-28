# Changelog

All notable changes to **Just Seen** are documented in this file.  
This project uses UTC Calendar Versioning (`YYYY.MM.DD-HHMMZ`).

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
