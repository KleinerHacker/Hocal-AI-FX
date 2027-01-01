---
description: Add a further filter to the image editor - an operation on all pixels, for example like Negative.
---

# Image Filter

Add the filter `$ARGUMENTS` to the image editor. If `$ARGUMENTS` is empty, ask the user which filter is meant before
anything else. All output on the console is GERMAN. The rules of `.claude/rules` apply, the question for a plan included.

## What a filter is

* A filter is an `ImageFilter` (`ui.component.provider.editor` of `app/ui`) that computes a new image from all pixels
* `ImageFilter` extends `ImageOperation`: `id`, `textKey`, `icon`, `group`
* The user presses its button in the filter panel; the `ImageFilterWindow` shows a small preview and the settings,
  "Apply" changes the image

## GPU and processor, both required

* The filter brings a `gpuKernel` AND a `cpuKernel` with the same result; the rules of both are in the `gpu` skill
* The comparison of both runs over every registered filter by itself; check that the settings reach both versions

## Every change creates a history entry

* A filter NEVER changes the image itself: `FilterRuntime.request` computes an `ImageEdit` with a `FilterEntryData` of the
  id of the filter and its settings, which the window stores as the newest version of the medium
* The preview comes from `FilterRuntime.preview` (processor, small copy of the picture) and creates no entry
* The name of the entry is the localized text of the filter
* EVERY filter brings its settings class in `lib/model`, also a filter without settings (empty `data object`); the
  rules and what belongs to such a class are in the `gpu` skill, "Settings Of The Image Filters"

## Where it goes

* The class: `app/ui/src/main/kotlin/org/pcsoft/app/hocal/app/ui/component/provider/editor/<Name>Filter.kt`
* `NegativeFilter` is the example of a filter without settings, `BlackWhiteFilter` of one with settings
* Controls of the settings: `createSettings()` gives a new `FilterSettingsControls` per window - a component of its own
  (`BlackWhiteSettings`, skill `component`) - whose value is the settings class; `null` for a filter without settings
* `defaultSettings` is the settings class with every value at its default; the id of the filter comes from it
* Registration: add the filter to `ImageFilter.standard()`; this is the only place
* Group: reuse an `ImageOperationGroup` such as `ColorFilterOperationGroup`; a new one is a `data object` beside it
  with the key `component.imageOperation.group.<id>`

## Duties

* Icon: `<name>@32.png`, drawn by the `icon-creator` agent (skill `icons`)
* Message keys: `component.imageFilterPanel.filter.<id>` and those of the settings in the base bundle; every
  translation by the `translator` agent (skill `translation`), never inline
* Skills before the change: `gpu`, `yaml`, `ui-architecture`, `ui-styling`, `testing`, `project-docs`
* Tests: a developer test of the filter like `NegativeFilterTest`, its use in the panel and the window
  (`ImageFilterPanelIT`, `ImageFilterWindowIT`); a filter with settings gets a case in `GpuFilterExecutorTest` with other
  values than the defaults
* Demo: none of its own; `ImageFilterWindowDemo` has a button per registered filter
* Documentation: a section in `docs/docs/filters.md` (what the filter does, its settings, its example picture),
  `docs/docs/image-editor.md`, `CHANGELOG.md`
* Example picture: `:app:hocal-ui:filterExamples` writes `docs/docs/assets/images/filters/<id>.png` from `original.png`
  with the default settings; add it through git. `FilterExamplesTest` fails while it is missing, out of date or not shown
* Screenshot tour: a picture of the window of the filter, and send the new pictures to the user
