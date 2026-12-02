# Releases

GitHub Actions builds every release; nothing is published from a local build (local builds may contain the
gitignored vendor pictures).

## Publishing a version

1. Raise nothing by hand: `versionName` comes from the tag, `versionCode` from the workflow run number.
2. Tag and push:
   ```
   git tag v0.2.0
   git push origin v0.2.0
   ```
   A hyphen marks a pre-release: `v0.2.0-beta1`.
3. The workflow `Release` (`.github/workflows/release.yml`) runs the unit tests, builds the R8-shrunk APK, signs
   it, checks the signature and creates the GitHub release with:
   - `airctl-<version>.apk` (install on the phone)
   - `airctl-<version>.apk.sha256`
   - `airctl-<version>-mapping.txt` (R8 mapping: makes stack traces from testers readable)
   - release notes from the commits since the last tag

The workflow `CI` builds and tests every push to `main` and every pull request, including an unsigned release build.

## Signing key

- Key store: `%USERPROFILE%\.android-keys\airctl-release.jks` (alias `airctl`, RSA 4096, valid ~27 years),
  passwords in `airctl-release.properties` beside it. Both are outside the repo; `*.jks` is gitignored too.
- **Back up both files** (password manager or an offline drive). Without this key no update can be installed over
  a released version: Android only accepts updates signed with the same key.
- GitHub secrets of the repository: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
  Set again from the files (prints nothing):
  ```
  base64 -w0 ~/.android-keys/airctl-release.jks | gh secret set KEYSTORE_BASE64
  ```
  and the three values from `airctl-release.properties` with `gh secret set <NAME>`.
- A signed release build locally (only for testing; with vendor pictures, do not hand it out):
  `set -a; . ~/.android-keys/airctl-release.properties; set +a; ./gradlew assembleRelease`

## Installing over the debug build

Debug and release builds share the package `app.airctl` but not the key: uninstall the debug build first
(`adb -s RFCY3005MWE uninstall app.airctl`, app data is lost) or keep using debug builds on the test phone.
