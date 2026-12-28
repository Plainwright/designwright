# Changelog

Everything added, changed or removed in DesignWright, newest first.
Versions follow major.minor.patch.

## [0.0.5] - 2026-12-28

### Added
- Export has a page of its own: PNG, JPG or PDF, three sizes with their pixels, and without the background. Save or share from there.
- Share a photo to DesignWright from the gallery or from another app, and it becomes a page to work on.

### Permissions
- None, as before.

## [0.0.4] - 2026-12-28

### Fixed
- A template that was only looked at stayed behind in Your designs. It is now kept once something on it changes.
- Places still waiting for a photo no longer show up in exported files.
- On a single line of text, the handles for size and width lay on top of each other.
- With the phone on its side, the page was squeezed into a strip. The tools now stand next to it.

### Changed
- Fonts are shown in their own letters.
- The bar at the bottom of the home screen is in DesignWright's own violet.

## [0.0.3] - 2026-12-27

### Added
- 22 templates for posts, stories, posters, invitations, work, certificates and logos. Everything on them can be changed.
- More page sizes: flyer, business card, logo and phone wallpaper, a size of your own, or a page in the shape of a photo.
- Photos fill the box you pull them to, and can be round, a star or any other shape. Replace swaps the photo and keeps its place.
- Fonts of your own: add a font file from the phone and use its letters.
- Layers: everything on the page in a list, to pick what lies under something else or to change the order.

### Changed
- The home screen has two parts: Create, to start something, and Your designs.

### Permissions
- None, as before.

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
