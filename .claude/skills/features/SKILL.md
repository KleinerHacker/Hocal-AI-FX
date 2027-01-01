---
name: features
description: Index of the completed Feature Plans - what was built, decisions, known limits. Load before work on the modules, packages or formats of a completed feature, for example the project file (`*.hai`), its encryption or the project models.
---

# Completed Features

* Each Feature Plan describes what was actually built; it is changed only to correct that description
* A Feature Plan gets here through "Feature Completion" in `.claude/commands/feature-plan.md`; plans still in
  progress stay in `.claude/plans/features/`

## Index

* FP-001 Project File Management - `.claude/skills/features/FP-001-ProjectFileManagement.md`
  * `*.hai` file format, encryption (`lib/crypto`), project POJOs (`lib/model`), FX models (`lib/fx-model`)
* FP-002 Main Window And Project Manager - `.claude/skills/features/FP-002-MainWindowAndProjectManager.md`
  * main window, menu and toolbar, project tree, gallery, media preview, status bar (`app/ui`), `ProjectManager`
    (`lib/fx-model`), window title
* FP-003 Project File Operations - `.claude/skills/features/FP-003-ProjectFileOperations.md`
  * open, save and save as (plain or password protected), unsaved changes, real pictures in gallery and preview,
    import, export, delete, selection, background operations (status bar, busy pop-up, close question),
    `ProjectManager` (`lib/fx-model`)
* FP-004 Application Settings - `.claude/skills/features/FP-004-ApplicationSettings.md`
  * `settings.yaml` and `status.yaml`, settings window, "File" page with project templates and recent files and folders
    (`app/ui`), `ProjectManager.reset` with root folders
* FP-005 Image Editor Window - `.claude/skills/features/FP-005-ImageEditorWindow.md`
  * editor window of an image, zoom, side tab bars, tools (crop), filters (negative, GPU and processor, `lib/gpu`),
    history entries and their names, `EditorWindows`, `imageEditorWindow` in `status.yaml`
* FP-006 Project Thumbnails - `.claude/skills/features/FP-006-ProjectThumbnails.md`
  * stored previews of the versions (`lib/thumbnail`), `<uuid>.thumb.<kind>` in the project file, their creation in the
    background, `thumbnailStateProperty`, `EntryThumbnail` in gallery and history
* FP-007 Video Support - `.claude/skills/features/FP-007-VideoSupport.md`
  * downloaded FFmpeg (`lib/external-tools`), `lib/video` (probe, preview, player), import and export of videos, animated
    previews, `VideoView`, video window, `videoEditorWindow` in `status.yaml`
