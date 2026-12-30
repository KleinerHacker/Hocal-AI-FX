---
name: icons
description: Create, name, store and use icons of the Java FX UI. Load before an icon is drawn, moved, renamed or registered, and before referencing an icon file from Kotlin or FXML.
---

# Icons

## Creation

* The `icon-creator` agent MUST be used to draw an icon; it returns the PNG, the caller adds, moves and renames the files
  through git
* `docs/docs/assets/images/file.png` MUST be used as the design reference for color, stroke, shapes, curves, fills, etc.
  * It shows a folder with a glowing plus: dark navy body, silver outline, cyan neon accent and swoosh
  * If it is missing, ask the user for the design reference before the first icon is drawn
* Every icon is a PNG with a transparent background
* The default size is `32` px, scaled down for display so that it stays sharp on HiDPI screens; a further size is drawn
  only if the caller names it
* If the contrast requires it, separate icons MUST be created for dark and light mode (with darker or brighter colors)
* The application icon `app` is the exception: one file per size, derived 1:1 from `docs/docs/assets/images/icon.png`
* A size at which scaling destroys the motive MUST be redrawn simplified (no glow, fewer details)

## Naming

* Every icon file MUST be named `<name>@<size>.png`, a dark mode variant `<name>-dark@<size>.png`
  * `<name>` - lower kebab-case, describing the purpose
  * `<size>` - edge length in pixels of the square image
  * Example: `new@32.png`, `project-settings@32.png`
* FORBIDDEN: any other suffix scheme, e.g. `@2x`, `_16`, `-16`

## Storage And Use

* All icons are stored flat in `app/ui/src/main/resources/icons` - no sub folders
* Every consumer goes through the object class `HocalIcons` (`org.pcsoft.app.hocal.app` of `app/ui`), an FXML file through
  `HocalIcon` (`ui-tooling`)
  * `HocalIcons` alone builds the file name from name and size; the file name MUST NOT appear anywhere else
