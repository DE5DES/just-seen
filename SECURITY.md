# Security Policy

## Reporting a Vulnerability

Just Seen is a fully offline-first mobile app that stores user data locally on-device and communicates only with TMDB (or a user-configured TMDB proxy) when searching for titles and fetching posters.

If you discover a security or privacy issue (for example, accidental credential exposure, unsafe file handling, or unintended network requests):

- Please **do not** open a public issue with sensitive details.
- Report it privately via GitHub's **Security Advisories** ("Report a vulnerability" under the repository's **Security** tab), or open a minimal issue asking for a private contact channel.

## Release Verification

Official Android APKs are published exclusively on the [GitHub Releases](https://github.com/DE5DES/just-seen/releases) page alongside a `SHA256SUMS.txt` file so you can verify package integrity before installing:

```bash
shasum -a 256 -c SHA256SUMS.txt
```
