# Feature Plan: Application Settings (Completed)

## Objective

The application has persistent settings, a window to change them, and a "File" page that makes use of them: project
templates, recently used files and folders, and the direct actions "Settings" and "Exit".

## Implementation

### Modules and packages

* `app/ui` (`hocal-ui`)
    * `data` - `Settings`, `GeneralSettings`, `AppearanceSettings`, `ImageEditorSettings` (the stored form), `SettingsStore`, `AppSettings`
      (the one observable state), `AppHome.settingsFile`; `ApplicationStatus`, `MainWindowStatus`, `WindowBounds`,
      `MainWindowDividers` and `StatusStore`; both stores share `YamlFile` (reading into data classes, atomic writing);
      `SettingsDocument` and `StatusDocument` are the structures as read, their deserializers take each value on its own
    * resources `settings.schema.json` and `status.schema.json` (JSON Schema 2020-12), the normative descriptions
    * `ui.window` - `SettingsWindow`, `SettingsWindowView`, `SettingsWindowViewModel`; the backstage in
      `MainWindowView`
    * `data` - the project templates: `ProjectTemplate`, `ProjectTemplateFolder` (read and checked directly),
      `ProjectTemplateStore`; resources `project-template.schema.json` and `templates/*.yaml` (the built-in templates)
    * `ui.component` - `EntryButton` (icon, bold title, description; templates and recent entries use one size); the
      gallery gets tile scale and hover zoom as properties
    * `ui` - `HocalIcon` with a selectable file size (`size` before `name` in FXML), `HocalDialog.saveProjectFile` with
      a start folder; `util.recentFolders` (the folders offered to save into)
* `lib/fx-model` (`hocal-fx-model`) - `ProjectManager.reset(rootFolders)` starts a project with these folders
  (`FolderStructure`, nested) in one step, without unsaved changes; invalid or duplicate names are refused before
  anything changes

### Settings and status files

* `.hocal-ai/settings.yaml`

  | Key | Default | Range |
  |-----|---------|-------|
  | `general.openRecent` (opened and saved files, newest first) | empty | up to `maxOpenRecent` |
  | `general.recentlySaved` (saved files, newest first) | empty | up to `maxOpenRecent` |
  | `general.maxOpenRecent` (0 remembers none) | 10 | 0 or more |
  | `appearance.tileScale` | 1.0 | 0.75 to 1.25 |
  | `appearance.hoverZoom` (relative to the size of the tile) | 1.25 | 1.0 to 1.5 |
  | `appearance.galleryVideoPreview` (when the previews of videos play in the gallery) | `hover` | `never`, `hover`, `always` |
  | `appearance.historyVideoPreview` (the same for the history) | `hover` | `never`, `hover`, `always` |
  | `imageEditor.zoomStep` (one step of the zoom in the image editor) | 0.1 | 0.05 to 0.5 |

* `.hocal-ai/templates/*.yaml` and `*.yml` hold one project template of the user each; the main window creates the
  folder
* `.hocal-ai/status.yaml` holds `mainWindow` (`bounds`, `maximized`, `dividers.treeGallery`)
* The stores never throw to their caller: a missing file gives the defaults, an unusable value its default, a value
  outside of its range is limited, both logged; writing is atomic; unknown keys are not kept

### Behaviour

* A successful "Open" puts the file at the front of `openRecent`, a successful "Save" or "Save As" at the front of
  both lists; a listed file moves to the front, a failed or cancelled operation changes nothing
* Settings window: `ChromePane` window, 664 x 478 with its frame (resizable, not below that), modal to the main window; categories "General" (maximum of recent files,
  clearing them), "Appearance" (tile size, hover zoom, interval of the ages, video previews of gallery and history) and "Image Editor" (step of the zoom); "OK" applies everything in one write, "Cancel", Escape and
  the close button discard it
* "File" page: the pages "New", "Open" and "Save" and at the bottom the icon only actions "Settings" and "Exit";
  "New" is selected on every opening; every action closes the page first
    * "New": one entry per template, after the question about unsaved changes; first "Empty project" and "Structured
      by media type" (folders "Images" and "Videos"), then the templates of the user in the order of their file names.
      The files are read again on every opening. A file that cannot be used is left out as a whole and logged
    * "Open": "Browse" and the files of `openRecent`; a recent file is opened by the same flow as a chosen one, a file
      that no longer exists is reported and removed from both lists
    * "Save": "Save", "Browse" ("Save As", Ctrl+Shift+S) and the existing folders of `recentlySaved`, then of
      `openRecent`, without duplicates; a folder starts the "Save As" chooser there
    * Templates, "Browse" of "Open" and recent files follow `replaceBlocked`, "Browse" of "Save" and recent folders
      `changingRunning`, "Save" `saveDisabled`

## Decisions

* The settings live in `app/ui`, not in the model; the components get their values as properties and do not reach for
  `AppSettings`
* `AppSettings` writes nothing before `load(file)` chose a file, so tests and demos never touch the file of the user
* The former `status.properties` is ignored
* The entries of the category list are declared in the FXML; an entry and its content of the settings belong together
  by their order
* The entries of the templates and of the recent files and folders are created by the view, one per entry of the data
* The built-in templates are YAML files like those of the user; their icons are assigned in code, because a template
  file names none: the templates of the user show `template-default`
* The translations of a template stand in its file, not in the message bundles; the language is that of the loaded
  bundle
* The `onAction` of a quick action of PaneliumFX is a Kotlin function, so the view sets it in code; it offers no
  tooltip either, so the view installs one on the icon

## Known limits

* The choosers of the system cannot be operated by a test: "Browse" and the click on a recent folder are covered by
  the rule for the start folder and by the state of the entries only
* The existence of the recent folders is checked when the lists change and when the "File" page is opened
* `EntryButton` shows no icon, without an error, while name and size name no file
* A tile of the largest size with the largest zoom is 1.875 times its base size; the thumbnails of FP-006 are smaller
  than that and are enlarged

## Completion criteria

* [x] `settings.yaml` is written by category, validates against `settings.schema.json` and is read again at the next
  start
* [x] A missing or damaged file or value never prevents the start and gives the defaults
* [x] Opening and saving fill the lists of recent files, limited to the maximum
* [x] Tile size and hover zoom follow the settings without a restart; the zoom is relative to the size of the tile
* [x] The settings window changes the settings with "OK" and leaves them alone with "Cancel" and the close button
* [x] "New" offers the empty project and the one structured by media type
* [x] "Open" and "Save" offer browsing and the recent entries as described
* [x] "Settings" and "Exit" are direct actions at the bottom of the "File" page
* [x] `build` passes with the tests of all affected modules; README, MkDocs, KDoc and CHANGELOG are up to date
