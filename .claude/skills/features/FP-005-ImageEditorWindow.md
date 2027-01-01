# Feature Plan: Image Editor Window

## 1. Objective

An image medium of the gallery opens in a window of its own by a double click. The window shows the image large and
zoomable and offers editing in vertical tab bars on its left and right side. The feature builds the frame and one
demonstrative content per area, not a finished editor.

## 2. Implementation

### Modules and packages

* `lib/model` - `HistoryEntry.name`, the data kinds `filter` (`FilterEntryData`) and `crop` (`CropEntryData`), described
  by `manifest.schema.json`
* `lib/fx-model` - `ProjectManager.addHistoryEntry(medium, name, content, data)`, the only way the content of a medium
  changes
* `lib/resources` (new) - the clock `AppClock`
* `lib/gpu` (new) - everything native behind `AutoCloseable` objects, the only user of LWJGL OpenCL
* `app/ui`
    * `ui.window` - `ImageEditorWindow` with view and view model, `EditorWindows` (the open windows of one main window)
    * `ui.component` - `SideTabBar`, `SideTabButton`, `ZoomImageView` with `ImageInteraction`, `ImageToolPanel`,
      `ImageFilterPanel`, `ImageAiPanel`, `ImageHistoryPanel`, `ImageHistoryItem`; `Gallery.onActivate` with
      `MediaActivateEvent`
    * `ui.component.provider.editor` - `ImageOperation`, `ImageTool`, `RegionImageTool`, `RegionShape`, `CropTool`,
      `ImageFilter`, `NegativeFilter`, `FilterRuntime`, `ImageEdit`
    * `data` - `ImageEditorWindowStatus`, the entry `imageEditorWindow` of the status file
* `.claude/commands` - `image-tool.md`, `image-filter.md`

### Behaviour

* A double click on a tile of an image opens its window: no owner, not modal, title `<medium name> - Hocal AI`,
  1200 x 800 (at least 900 x 600), centered over the main window
* One window per medium; a second double click restores and focuses it
* A medium that leaves the project closes its window at once; a moved medium keeps it
* "New", "Open" and closing the main window ask first while editor windows are open ("Yes" / "No"); the windows close
  once the project is replaced or the main window closes; questions about deleting and replacing media say if one is
  open
* Zoom with `Ctrl` + wheel, the ribbon (tab "View", group "Zoom": in, out, reset; no "File" tab) and `Ctrl` with plus,
  minus and 0, from 50 to 200 %; a smaller image stays centred
    * The setting `imageEditor.zoomStep` (10 % by default) is the step of all three; the steps count from 100 %
* Tools and filters sit in groups of an accordion; exactly one tool is always active; a filter opens its tool window
  (`ImageFilterWindow`, changed after the feature) with preview, settings, "Apply" and "Cancel"
* Every change is stored at once as a new history entry; `ImageEdit` is the only result an operation can report
* A filter has a kernel for the GPU and a version for the processor with the same result; without an OpenCL device the
  status bar of the main window warns
* The history lists the versions, newest first, with thumbnail or type icon, name and age (setting
  `appearance.historyRefreshSeconds`)
* The window state (bounds, maximized, three dividers, tab, zoom, open groups) is saved once for all editor windows;
  the one closed last wins

## 3. Decisions That Differ From The Plan

* All three tab bars are vertical; the one of the history sits at the bottom of the right edge
* The registry of the windows is a class of the view side, because view models hold no windows
* The warning about open editor windows is a plain alert, not a dialog class
* A removed or replaced medium closes its window, a moved one is handed to it again as its new model
* The project file stays readable: `name` is optional, the file version stays `1`
* `FilterEntryData` and `CropEntryData` have no FX models of their own
* The settings of a filter are a class of its own (`FilterSettings` of `lib/model`, empty for the negative), which the
  kernels compute with and the history entry keeps (changed after the feature)
* Only the first entry of a history is `original`

## 4. Known Limits

* No undo; selecting a history entry only marks it
* The crop makes pixels outside of the region transparent; another shape needs an extension of the file format
* A filter runs on the FX thread, without progress
* The tab "AI" is empty
* The entry "Edit" of the context menu of a gallery tile has no function
* The pipeline does not run `jlink`, so the OpenCL natives in the runtime image are unverified

## 5. Feature Completion Criteria

* [x] A double click on an image tile opens a separate non-modal editor window that shows in the task bar; other media
  types do nothing
* [x] A medium that is already open is not opened again; its window comes to the front
* [x] "New" and "Open" warn while editor windows are open and, if the user goes on, close all of them
* [x] Closing the main window warns while editor windows are open and, if the user confirms, closes them all
* [x] The image is shown in a `ScrollPane`; `Ctrl` + wheel zooms between 50 % and 200 %; a smaller image stays centred
* [x] Left and right show vertical icon tab bars; one tab per bar is always selected
* [x] Each side is resizable by a splitter; between the top and the bottom area of the right column is a splitter
* [x] The crop tool in group "General" darkens the outside while dragging and cuts the image on release, adding a
  history entry
* [x] The negative filter in group "General" shows an Apply button and adds a history entry when applied; no operation
  changes the image without an entry
* [x] Tools and filters are shown in an accordion of groups; the tab "AI" is empty
* [x] The history list shows the icon of the type and the stored name per entry and can be selected
* [x] Window state, divider positions, selected tabs and zoom are saved once for the window type; the last closed window
  wins
* [x] The commands `image-tool` and `image-filter` exist and describe how to add a tool and a filter
* [x] Every text exists in English and German; every icon is reachable only through `HocalIcons`
* [x] `build` passes with the tests of all modules; README, MkDocs, KDoc, CHANGELOG and the skills `window` and
  `features` are up to date
