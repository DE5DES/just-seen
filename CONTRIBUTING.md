# Contributing to Just Seen

Thank you for your interest in contributing to **Just Seen**!

## Philosophy

Just Seen is intentionally minimalist and offline-first:

- **One status only ("Watched / 看过")**: no star ratings, short reviews, wishlists, or social feeds.
- **Offline-first & private**: all watch history, metadata snapshots, and cached posters live locally on-device. No telemetry, no account system, and no cloud sync.
- **No bundled API keys**: users bring their own TMDB API key.
- **Strict aesthetic discipline**: see [`DESIGN.md`](./DESIGN.md) before changing any UI surface (pure black concrete, micro-rounded square corners, native system fonts, no Material3 bloat).

Before opening a Pull Request that adds new UI surfaces or features, please open an issue first to make sure the change aligns with this philosophy.

## Development Setup

### Prerequisites

- JDK 17
- Android SDK (`compileSdk 36`, `targetSdk 36`, `minSdk 26`)

### Commands

```bash
# Run local JUnit unit tests (no device needed)
./gradlew :app:testDebugUnitTest

# Build arm64-v8a Release APK
./gradlew :app:assembleRelease

# Refresh UTC CalVer in version.properties (optional, requires Node.js 20+)
node scripts/set-utc-version.mjs
```

## Pull Request Guidelines

1. Keep changes focused and small.
2. Run `./gradlew :app:testDebugUnitTest` and make sure all unit tests pass before opening a PR.
3. Never commit personal API keys, `.keystore` files, `keystore.properties`, `local.properties`, or personal watch history JSON files.
4. Keep UI copy concise and consistent with [`DESIGN.md`](./DESIGN.md).
