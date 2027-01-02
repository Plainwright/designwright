![DesignWright: a free, open-source Android app with no ads, no paywalls and no account. In development.](assets/banner.png)

# DesignWright

A free, open-source app for posters and social graphics for Android, part of [Plainwright](https://plainwright.app): everyday apps with no ads, no paywalls and no account.

> **Status: in development, version 0.2.0.** Signed APKs are on the [Releases](https://github.com/Plainwright/designwright/releases) page. 46 templates, designs of several pages in any size with text, shapes, photos and drawings, effects, two-colour fills, bent text, your own colours, logos, styles and fonts, layers, and saving or sharing as PNG, JPG or PDF work. The features below are the plan and may change before release.
> To hear when it's out, join the list at [plainwright.app](https://plainwright.app/#join).

DesignWright makes posters, invitations, certificates and social posts from templates. Every element is free, nothing is watermarked, and it works offline.

It's an alternative to apps like Canva.

## Planned features

- Templates for posters, invitations, menus and social posts
- Text with a full set of fonts
- Shapes, photos and layers
- Drawing with a pen or a marker
- Shadows, outlines, two colours and bent text
- Save your own colours and logo
- Background removal included
- Export PNG with a clear background, JPG, or print-ready PDF

## Permissions

None, and never internet access. Photos you add come through Android's own photo picker, which needs no permission.

## Requirements

Android 9 or newer.

## Build it yourself

You need JDK 17 and the Android SDK (Android Studio includes both).
The shared Plainwright code lives in the `common/` folder as a git submodule, so clone with `--recursive`:

```
git clone --recursive https://github.com/Plainwright/designwright.git
cd designwright
./gradlew assembleDebug
```

On Windows use `gradlew.bat assembleDebug`. The app is written to `app/build/outputs/apk/debug/`.
If you cloned without `--recursive`, run `git submodule update --init` first.

`./gradlew assembleRelease` builds the smaller release version. Without a signing key it makes an unsigned APK in
`app/build/outputs/apk/release/`, which is how F-Droid builds it too. Signed releases use the project's own key, which
is never in this repo: Gradle reads where it is and its passwords from four Gradle properties or environment
variables, `PW_KEYSTORE_PATH` (the full path to the keystore file), `PW_KEYSTORE_PASS`, `PW_KEY_ALIAS` and `PW_KEY_PASS`.

Every push and pull request is also built, tested and linted on GitHub Actions; the debug APK is attached to each run.
Pushing a version tag such as `v0.1.0` drafts a GitHub release with the signed APK and its SHA-256 checksum.

## What changed

See [CHANGELOG.md](CHANGELOG.md). Each version lists what was added, changed and removed.

## Guide

What it is planned to do, step by step: [plainwright.app/guide#designwright](https://plainwright.app/guide#designwright)

## Licence

DesignWright is free software under the [GNU General Public License v3.0](LICENSE).

## Contact

hello@plainwright.app
