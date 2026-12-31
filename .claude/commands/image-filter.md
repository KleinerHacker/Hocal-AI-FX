---
description: Add a further filter to the image editor - an operation on all pixels, for example like Negative.
---

# Image Filter

Add the filter `$ARGUMENTS` to the image editor. If `$ARGUMENTS` is empty, ask the user which filter is meant before
anything else. All output on the console is GERMAN. The rules of `.claude/rules` apply, the question for a plan included.

## What a filter is

* A filter is an `ImageFilter` (`ui.component.provider.editor` of `app/ui`) that computes a new image from all pixels
* `ImageFilter` extends `ImageOperation`: `id`, `textKey`, `icon`, `group`
* The user chooses it in the filter panel and presses "Apply"

## GPU and processor, both required

* The filter brings a `gpuKernel` AND a `cpuKernel` with the same result; the rules of both are in the `gpu` skill
* The comparison of both runs over every registered filter by itself; check that the settings reach both versions

## Every change creates a history entry

* A filter NEVER changes the image itself: `FilterRuntime.request` computes an `ImageEdit` with a `FilterEntryData` of the
  id of the filter and its settings, which the window stores as the newest version of the medium
* The name of the entry is the localized text of the filter
* No new class in `lib/model` is needed

## Where it goes

* The class: `app/ui/src/main/kotlin/org/pcsoft/app/hocal/app/ui/component/provider/editor/<Name>Filter.kt`
* `NegativeFilter` is the example of a filter without settings
* Settings: `settingsNode` is the control shown below the selected filter and `settings` what the history entry keeps;
  the control is declared in an FXML file
* Registration: add the filter to `ImageFilter.standard()`; this is the only place
* Group: reuse an `ImageOperationGroup` such as `GeneralOperationGroup`; a new one is a `data object` beside it with the
  key `component.imageOperation.group.<id>`

## Duties

* Icon: `<name>@32.png`, drawn by the `icon-creator` agent (skill `icons`)
* Message keys: `component.imageFilterPanel.filter.<id>` and those of the settings in the base bundle; every
  translation by the `translator` agent (skill `translation`), never inline
* Skills before the change: `gpu`, `ui-architecture`, `ui-styling`, `testing`, `project-docs`
* Tests: a developer test of the filter like `NegativeFilterTest`, and its use in the panel and the editor window
  (`ImageFilterPanelIT`, `ImageEditorWindowIT`)
* Demo: none of its own; `ImageEditorWindowDemo` opens the real editor, which offers every registered filter
* Documentation: `docs/docs/image-editor.md`, `CHANGELOG.md`, the screenshot tour
