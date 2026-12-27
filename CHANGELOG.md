# Changelog

Everything added, changed or removed in DesignWright, newest first.
Versions follow major.minor.patch.

## [0.0.2] - 2026-12-27

### Added
- Seven page sizes: square and portrait posts, stories, A4 upright and wide, cards and slides.
- Text in six kinds of letters, bold and italic, with 20 colours. Shapes: rectangle, rounded, circle, triangle, star and line. Photos,
  through Android's own photo picker.
- Move things with a finger, size and turn them with two or by their handles. They click onto the middle of the page and onto straight
  angles.
- Duplicate, bring forward or send backward, delete, undo and redo.
- Export as PNG, with a see-through background if you like, JPG, or a PDF at its real size on paper. Or share it straight away.
- Designs are saved as you work, with their own copies of the photos.
- docs/FEEL.md: how DesignWright should feel to people coming from Canva, written clean-room.

### Permissions
- None, as in 0.0.1.

## [0.0.1] - 2026-12-26

### Added
- App setup: Kotlin and Jetpack Compose, for Android 9 (API 28) and newer.
- Application ID `app.plainwright.design`.
- Designs screen with an empty state. Making a design comes in the next versions.
- About Plainwright screen, from plainwright-common.
- DesignWright app icon, including the themed icon on Android 13 and newer.
- Backup rules: designs can move to a new phone directly but are never copied to a cloud account.
- Automatic build and tests on GitHub Actions for every push and pull request.

### Permissions
- None. DesignWright does not ask for internet access or anything else.
