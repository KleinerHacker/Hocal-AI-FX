# Feature Plan: Project Thumbnails (Completed)

## Objective

Every history version of a medium gets a small preview, stored in the `.hai` file beside the version and created once,
so that a large project does not render its previews again at every opening.

## Implementation

### Modules and packages

* `lib/thumbnail` (Gradle `:lib:hocal-thumbnail`, JAR `hocal-thumbnail`, module `org.pcsoft.app.hocal.thumbnail`) - free
  of Java FX and of every other module but `lib/video`: `Thumbnail`, `ThumbnailType`, `ThumbnailCreator`,
  `ImageThumbnailCreator`, `VideoThumbnailCreator`, `ThumbnailGenerator` (threads, queue, cancelling), `ThumbnailCache`,
  `ThumbnailException`
* A creator reads its medium from a seekable `ContentSource` of `lib/video`, not as an array
* `lib/model` - media store, ZIP reader and writer carry one optional thumbnail per version
* `lib/fx-model` - `ProjectManager.thumbnail(entry)`, `entriesWithoutThumbnail`, `entriesWithPendingThumbnail`,
  `ThumbnailState`, `HistoryEntryModel.thumbnailStateProperty`; internal `ProjectThumbnails` and `HistoryEntryList`
* `app/ui` - `ui.component.EntryThumbnail` (gallery tile and history row), `ui.component.PictureView`,
  `ui.component.provider.thumbnail` (`ThumbnailRenderer`, `ImageThumbnailRenderer`, `VideoThumbnailRenderer` with `ui.component.VideoPreview`)

### File format

* `<version id>.thumb.<kind>` beside `<version id>.<extension>` in the directory of the medium; `manifest.yaml` does not
  name it and the file version stays `1`
* The kind `image` is a PNG of at most 256 x 72 pixels, ratio kept, never enlarged
* The kind `video` is an animated WebP without sound in the same box: at most 40 full frames at 8 per second, spread
  evenly over the video, looping forever; a preview over 1 MiB is created again in lower quality
* Stored uncompressed and encrypted like the media; at most 1 MiB each, not counted against the limit of ZIP entries
* At most one per version; a second one or one without a version makes the file invalid; an empty or damaged one, or one
  of an unknown kind, is ignored and created again

### Behaviour

* Every version without a usable thumbnail gets one created in the background, whatever the reason: an opened file, an
  import, a new version of an edit; a pasted copy brings its thumbnail along
* Videos get previews only with a usable FFmpeg; stored previews stay valid and are saved without it
* The creation is no operation of the user interface: no entry in the status bar, nothing blocked, no question at
  closing, and it never marks the project as modified
* Gallery tile and history row show the thumbnail, a progress indicator over the type icon while it is pending, and the
  type icon alone if there is none to come
* A further kind of thumbnail needs a `ThumbnailCreator` in `ThumbnailCreator.standard` and `canShow`, a value of
  `ThumbnailType` and a renderer in `ThumbnailRenderer.standard`; storage and project manager stay as they are

## Decisions That Differ From The Plan

* A thumbnail carries a kind instead of being fixed to a PNG; the end of its file name says which
* Threads and queue belong to `lib/thumbnail`, not to the `ProjectManager`
* The state of one version is a property of its model, so a view binds it and does not search the lists
* Tile and row share one component that reads the thumbnail itself; their view models offer no picture
* The cache holds bytes only and belongs to the open project, which empties it; a decoded picture lives in the component
  while it is on screen
* A picture is shown through the component `PictureView`

## Known Limits

* The box of 256 x 72 pixels is smaller than a tile (132 x 142, scaled up to 1.875 times), so a picture in the gallery is
  enlarged and looks soft
* Only pictures and videos get thumbnails; other media show the icon of their type
* The preview of a video is shown in gallery and history, animated as the settings say (`never`, `hover`, `always`)
* Since creating marks nothing as modified, the thumbnails of an opened file are only kept if it is saved for another
  reason; otherwise they are created again at the next opening
* One picture is created at a time; neither the time for a large project nor the growth of the file is measured
* The thumbnail of a deleted version stays in the cache, at most 32 MiB in all, until the project is replaced
* `ProjectContainer.missingThumbnails(store)` of `lib/model` has no caller in production code

## Completion Criteria

* [x] Module `lib/thumbnail` is part of build and pipeline and creates PNG thumbnails of images within the size limit
* [x] A saved project holds `<version id>.thumb.image` beside every picture version whose thumbnail was created; the
  manifest does not name it
* [x] A thumbnail carries its kind; a further kind needs no change of storage or project manager
* [x] An encrypted project holds its thumbnails encrypted; a damaged or orphan thumbnail file is handled as described
* [x] Every version without a thumbnail gets one created, and it is written with the next save
* [x] Gallery tiles and history rows show the stored thumbnails
* [x] They show a progress indicator exactly while the thumbnail is pending, never for media without a creator
* [x] The creation shows no entry in the status bar and causes no question at closing; the skill `ui-async` says so
* [x] The architecture rule names no ZIP cache of thumbnails; the description of the file format is corrected
* [x] `build` passes with the tests of all modules; README, MkDocs, KDoc, CHANGELOG and the pipeline are up to date
