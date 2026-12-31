---
description: Add a further tool to the image editor - a tool used with the mouse on the image, for example like Crop.
---

# Image Tool

Add the tool `$ARGUMENTS` to the image editor. If `$ARGUMENTS` is empty, ask the user which tool is meant before
anything else. All output on the console is GERMAN. The rules of `.claude/rules` apply, the question for a plan included.

## What a tool is

* A tool is an `ImageTool` (`ui.component.provider.editor` of `app/ui`) that is used with the mouse on the image; exactly
  one tool is active
* `ImageTool` extends `ImageOperation`: `id`, `textKey`, `icon`, `group`
* It gets `press`, `drag` and `release` with points in pixels of the image, and may draw an `overlay` over the image
* A tool keeps the state of a running gesture, so every editor creates tools of its own
* An operation without the mouse that computes all pixels is a filter, see `image-filter`

## Every change creates a history entry

* A tool NEVER changes the image itself. The only way is the `ImageEditRequest(kind, name, steps)` that `release`
  returns; the window queues it, its steps compute the `ImageEdit(name, data, image)` from the newest version of the
  medium, and the window stores that as the next version
* The steps run in the background (`asyncStep(cancellable = true)`, see the `ui-async` skill); what the user set is
  fixed when the request is built, the picture is read by the steps only
* A tool that changes nothing, a selection for instance, returns `null`
* The computation and the steps of the request live in the controller of the tool, `<Name>Controller`
  (`CropController`); the tool keeps overlay and gesture only (`ui-architecture`)
* The name of the entry is the localized text of the tool; the data is a `HistoryEntryData` of `lib/model`

## Where it goes

* The class: `app/ui/src/main/kotlin/org/pcsoft/app/hocal/app/ui/component/provider/editor/<Name>Tool.kt`
* A tool that works on a region the user drags extends `RegionImageTool`; it implements `draw` and `apply` only
  * The form inside the region is a `RegionShape` (`RectangleShape`); a new form is one more implementation
  * A tool that only marks a region sets `keepsRegion`
* The overlay is declared in an FXML file beside the class in the resources, like `CropOverlay.fxml`
* `CropTool` is the example
* Registration: add the tool to `ImageTool.standard()`; this is the only place
* Group: reuse an `ImageOperationGroup` such as `GeneralOperationGroup`; a new one is a `data object` beside it with the
  key `component.imageOperation.group.<id>`

## A new kind of history data

Needed if the tool changes the image and no existing `HistoryEntryData` describes the change.

* A data class `<Name>EntryData` in `lib/model` (`model.project.history`), registered in `JsonSubTypes` of
  `HistoryEntryData`
* Its definition in `manifest.schema.json`, with the tests of the manifest and of the schema keys
* The kind of the entry in `ImageHistoryItemViewModel`, its key `component.imageHistoryItem.kind.<kind>` and its icon
* The skills `fx-model` and `yaml` are loaded before this part is changed

## Duties

* Icon: `<name>@32.png`, drawn by the `icon-creator` agent (skill `icons`)
* Message keys: `component.imageToolPanel.tool.<id>` in the base bundle; every translation by the `translator` agent
  (skill `translation`), never inline
* Skills before the change: `ui-architecture`, `ui-styling`, `ui-tooling`, `testing`, `project-docs`
* Tests: a developer test of the tool like `CropToolTest` and of its controller like `CropControllerTest`, and its use in the panel and the editor window
  (`ImageToolPanelIT`, `ImageEditorWindowIT`)
* Demo: none of its own; `ImageEditorWindowDemo` opens the real editor, which offers every registered tool
* Documentation: `docs/docs/image-editor.md`, `CHANGELOG.md`, the screenshot tour
