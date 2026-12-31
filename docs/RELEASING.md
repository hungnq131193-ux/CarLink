# Releasing CarLink VN

GitHub Actions tests, builds, signs and publishes every release (`.github/workflows/android.yml`).
Installed copies find new versions through GitHub's "latest release" API and install them only
after checking them (see "What the app checks").

## Release a version

1. Raise `versionName` in `app/build.gradle.kts`.
2. Add a `## [X.Y.Z] - YYYY-MM-DD` section to `CHANGELOG.md`, and update the README if a feature changed.
3. Push to `main` (or merge into it).

| Push | What runs |
|---|---|
| any branch, any pull request | resource check, lint, the unit tests of the app, the core and both engines, and the APKs, which stay in the run's artifacts for 30 days |
| `main`, with a `versionName` that has no release yet | the same, then the release `vX.Y.Z` with the four APKs and their `.sha256` files, once everything passed |
| `main`, with a version that is out already | the same as any branch: a published release is never replaced |
| only `*.md`, `docs/` or `design/` | nothing |

`scripts/package_release.sh` checks every APK before it is published: exactly one signer, the
pinned certificate; the right package, versionName and versionCode; not debuggable; no signing
material inside.

## Versions

- `versionName` in `app/build.gradle.kts` is `major.minor.patch` (for example `1.2.3`). It is the
  only number you change.
- `versionCode` is computed from it: `major * 10000 + minor * 100 + patch` (1.0.0 → 10000,
  1.2.3 → 10203). Minor and patch must stay below 100; the build fails otherwise.
- The Git tag and GitHub release are `vX.Y.Z`; the assets are the universal `CarLink-X.Y.Z.apk`
  (all ABIs) and one APK per ABI, `CarLink-X.Y.Z-arm64-v8a.apk`, `-armeabi-v7a.apk` and
  `-x86.apk`, plus `CarLink-X.Y.Z.apk.sha256`. The app ignores releases with other tags or asset names and
  drafts, and offers pre-releases only to copies set to Beta (see "Beta
  versions"). **The universal `CarLink-X.Y.Z.apk` must always be published:** copies up to 1.0.18
  look for that name only, and newer copies fall back to it. **So must its `.sha256`:** copies up to
  1.1.0 don't update without it (they take the universal APK, as the others have no `.sha256`). Newer
  copies use the SHA-256 GitHub's API gives for every asset (`digest`), so the per-ABI APKs need no file.
- All four APKs have the same versionCode (an ABI split changes only the native libraries), so
  any of them updates any older CarLink, and one can replace another of the same version when
  installed by hand. The in-app updater downloads the APK for the device's primary ABI
  (`Build.SUPPORTED_ABIS[0]`) when that asset has a checksum (`digest` or `.sha256`), else the universal
  one (`ReleaseParser`). It never steps down to a later ABI: an x86_64 unit, which may run the
  universal APK as translated arm64, and an arm64 unit missing its asset keep the universal APK.
- Native libraries are stored compressed (`useLegacyPackaging`), so Android extracts them at
  install: smaller download, slower install, and the installed app takes the extracted libraries'
  space in addition to the APK.
- `CHANGELOG.md` gets a `## [X.Y.Z] - YYYY-MM-DD` section, written for drivers. Its text becomes
  the release notes that the update popup shows.

## The release page

The changelog section, a line that is exactly `<!-- more -->`, then `scripts/release-notes-footer.md`
with `{{TAG}}` and `{{APK}}` filled in. The in-app popup shows only the text above that line.

## The signing key

The key and its passwords are GitHub secrets of this repository, and exist outside it only where the
owner keeps them. The certificate's SHA-256 is
`13:5C:66:D7:AB:E9:80:DD:D2:15:1F:B8:77:E2:FC:3D:78:99:D7:56:F0:BE:A1:CD:55:6E:6C:CC:E6:89:85:FF`,
pinned in `gradle.properties`: the updater accepts no other.

| Secret | Holds |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | the keystore, base64 |
| `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD` | what opens it |
| `CARPLAY_IDENTITY_BASE64` (optional, not set) | a tar.gz with `offline-mfi/identity.pk8` and `offline-mfi/certificate.p7b` ([BUILDING.md](BUILDING.md#carplay-authentication-files-not-in-git)) |

**Back the key up** in two places. GitHub never shows a secret again. Without the key nobody can
update installed copies: Android accepts only the same signer. If it leaks, anyone can sign an "update".

## Take over the original project's updates

The original is the remote `upstream` (`git remote add upstream https://github.com/F-e-n-y-x/CarLink.git`).

```sh
git fetch upstream && git switch -c upstream-update main
git merge upstream/main
```

What differs here on purpose, so conflicts are quick to settle:

- **Identity:** package, repository and certificate are in `gradle.properties`; keep this repository's.
- **Own files:** `connection/StereoCarLink.kt` (the pause), `switcher/SoundAndLight.kt`, `res/values-vi/`, `.github/`.
- **Moved code:** the session's types are in `connection/SessionState.kt` (before: the top of `SessionManager.kt`), the
  screens' models in `ui/UiModels.kt` (before: the top of `CarLinkViewModel.kt`).
- **Default size:** `InterfaceSize.DEFAULT`.
- **New texts:** `python3 scripts/translation_missing.py vi` lists what still needs Vietnamese.

Push the branch: the checks run. Merge it into `main` with a new version when they pass. The engines
in `vendor/` come with it; update them by hand only as [VENDOR_CHANGES.md](VENDOR_CHANGES.md) says.

## What the app checks

The updater lives in `app/src/main/java/com/carlink/app/update/` (logic, no UI) and
`ui/update/UpdateDialog.kt` (the popup).

- Only the release package `vn.carlink.app`, signed with the pinned key, checks for updates.
  Debug builds (`com.carlink.app.hudtest`) and builds signed with any other key never do.
- `GET https://api.github.com/repos/hungnq131193-ux/CarLink/releases/latest` (on
  Beta, `releases?per_page=20`, pre-releases included; choosing it checks at once), at most every 6 hours
  (Home in front, setup finished, "Automatically check for updates" on, and no projection
  session starting, running or asking to switch), or when the driver taps Check for updates.
  GitHub's rate limits (403/429) are handled quietly. Only an answer starts the 6 hours: a check
  without one is tried again after 5 minutes, or as soon as Android
  reports a network if there was none (an hour when rate-limited or still without a network). GitHub cannot push to the
  app: that needs a server and Google services, which many stereos lack.
- A release is offered when its tag `vX.Y.Z` is newer than the installed version and the driver
  has not chosen "Ignore this version" for that tag.
- The APK is downloaded into the app's cache. Before installing, all three must pass, or the file
  is deleted and the popup says why: its SHA-256 equals GitHub's `digest` of the asset (else the `.sha256` asset); PackageManager reads
  it as `vn.carlink.app` with a higher versionCode; its only signer is the pinned certificate.
- It is installed with a PackageInstaller session. When Android does not yet allow CarLink to
  install apps, the popup explains it and opens "Install unknown apps" for CarLink; the install
  continues when CarLink comes back to the front.
