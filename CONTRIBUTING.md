# Contributing to Just Seen

Thank you for your interest in contributing to **Just Seen**!

## Philosophy

Just Seen is intentionally minimalist and offline-first:

- **One status only ("Watched / 看过")**: no star ratings, short reviews, wishlists, or social feeds.
- **Offline-first & private**: all watch history, metadata snapshots, and cached posters live locally on-device. No telemetry, no account system, and no cloud sync.
- **No bundled API keys**: users bring their own TMDB API key.

Before opening a Pull Request that adds new UI surfaces or features, please open an issue first to make sure the change aligns with this philosophy.

## Development Setup

### Prerequisites

- Node.js 22+ (tested on Node 24)
- [Blood](https://blood-lang.org) compiler (automatically managed by `blood-native`)
- JDK 17
- Android SDK & NDK (`NDK 27.x`), LLVM / LLD (`brew install llvm lld` on macOS)

### Commands

```bash
npm install
npm test          # Run Blood unit tests locally (no device needed)
npm run doctor    # Check local Blood Native & toolchain environment
npx expo prebuild --platform android
cd android && ./gradlew assembleRelease -PreactNativeArchitectures=arm64-v8a
```

## Pull Request Guidelines

1. Keep changes focused and small.
2. Run `npm test` and make sure all Blood tests pass before opening a PR.
3. Never commit personal API keys, `.keystore` files, `keystore.properties`, or personal watch history JSON files.
4. Keep UI copy concise and consistent with the existing dark minimalist style.
