# Feature Plan: Project Thumbnails

## 1. Objective

Thumbnails become part of the stored project. Every history version of a medium gets a small preview image, stored in
the `.hai` file beside the version itself and created once, so a large project no longer has to render all
thumbnails again at every opening. This feature also builds the missing module `lib/thumbnail` that creates them.

## 2. Current State

* FP-001 (file format) and FP-002 (main window) are completed, FP-003 (file operations) and FP-004 (image editor
  window) are planned and not completed
* The project file is a plain header followed by a ZIP; every medium is a directory `<uuid>` with one file
  `<uuid>.<extension>` per history version; `manifest.yaml` lists folders, media and history entries but no file names
* The media store of `lib/model` (`storage.internal`) holds the content of each version and never writes it to disk in
  the clear; it knows one content per history entry
* `lib/thumbnail` (`hocal-thumbnail`) exists only as a rule in `.claude/rules/architecture.md` (caches in memory and in
  a ZIP file, conversion of images, encryption of that file through `lib/crypto`); there is no module, no code, no
  thumbnail anywhere in the repository
* The gallery tile and the media preview show an icon per medium type (FP-002); FP-003 plans the real image there and
  leaves "scaling, caching or thumbnailing" to a later thumbnail feature; FP-004 plans a history list with
  thumbnails made inside `app/ui`
* The architecture rule allows `lib/thumbnail` a Java FX exception (`javafx.scene.image`, "to convert images to pixels
  and back"); nothing in the repository uses it yet, and `ImageIO` (`java.desktop`) is already used for images

## 3. Target State

* A new module `lib/thumbnail` creates a thumbnail from the content of an image and keeps created ones in a memory cache
* The project file holds one thumbnail per history version as `<uuid>.thumb.png`, beside `<uuid>.<extension>` in the
  directory of the medium, with the same `<uuid>` as the version; the manifest does not name it
* Saving writes every thumbnail the project holds, loading reads them; an encrypted project encrypts them like every
  other content
* `ProjectManager` hands out the thumbnail of a history entry as readable content and accepts one for an entry
* ONE rule creates thumbnails: every history entry without a thumbnail gets one created, whatever the reason - a file
  written before this feature, imported content or a version that an edit has just added; an entry that has one is
  never created again
* A file written before this feature simply has entries without thumbnails; the file version stays `1`
* Gallery tiles and the history list show the stored thumbnails; the media preview keeps showing the real image
* The architecture rule no longer names the ZIP file cache of `lib/thumbnail`

## 4. Requirements

### Functional Requirements

* Thumbnail file
    * name `<uuid>.thumb.png` with the `<uuid>` of the history entry, in the directory of its medium
    * PNG inside a box of at most 256 pixels wide and 72 pixels high, aspect ratio kept, never enlarged
    * not listed in `manifest.yaml`; the code derives the name from the entry
    * a version without a thumbnail is allowed on reading (old file) and is reported, never an error
* Storage
    * writer stores every thumbnail the media store holds, uncompressed like media; reader and validation accept the
      optional file for every entry and reject a thumbnail file that belongs to no entry
    * a failed read of a thumbnail never fails the load of the project
* Creation
    * `lib/thumbnail` creates the thumbnail of an image from its content (stream) and returns PNG content
    * a medium whose type has no creator gets no thumbnail; the consumer shows the icon of the type as before
    * the `ProjectManager` reports every entry without a thumbnail, whether it comes from an opened file, an import or
      a new history version; the user interface creates the missing ones and hands them over
    * the same creation runs after opening, after an import and after a new version, so there is no separate path per
      reason; an entry that cannot be decoded stays without a thumbnail and shows the icon
* Use
    * gallery tile and history list read the thumbnail through the `ProjectManager`; the memory cache of
      `lib/thumbnail` avoids decoding twice during a run
    * the media preview is unchanged
* Compatibility
    * the file version stays `1`; the project is not in productive use, so no file written by an older program
      needs to be read

### Technical Requirements

* Kotlin, Gradle and MVVM FX only; a new dependency needs the approval of the user (rule `dependencies.md`)
* `lib/thumbnail` (module `org.pcsoft.app.hocal.thumbnail`) is free of Java FX: it creates, scales and encodes
  thumbnails as bytes with `ImageIO` and never maps them to a displayable image; mapping to a Java FX `Image` is the
  job of `app/ui`; the Java FX exception for `lib/thumbnail` is removed from the architecture rule
* `app/ui` creates thumbnails through `lib/thumbnail` and hands the bytes to the `ProjectManager`; whether the
  `ProjectManager` could call the module itself is an open question (section 9)
* Thumbnails are never written to disk in the clear: they live in the media store like all content, under the same
  protection
* Only bytes are stored in the model and the cache of `lib/thumbnail`; a decoded `Image` lives in `app/ui` only
* Time comes from `AppClock`; no wall clock in production code
* Every `ProjectManager` call stays on the FX thread; creation of many thumbnails on opening may run in the
  background, a result is handed over on the FX thread (skill `ui-tooling`)
* Skills to load: `features`, `fx-model`, `ui-styling`, `ui-tooling`, `testing`, `ci-pipeline`, `project-docs`
* Tests follow the `testing` skill; the file format change gets format tests and a regression test (`RT`) with a file
  of the old kind
* The pipeline (`ci-pipeline` skill), the Gradle settings, the architecture rule, README, MkDocs, KDoc and CHANGELOG
  are checked; the description of the file format in FP-001 is corrected at completion

## 5. Architecture

### Modules and packages

* `lib/thumbnail` (`:lib:hocal-thumbnail`, new): `ThumbnailCreator` per media kind (image first), `ThumbnailCache`
  (memory), size limit, PNG conversion; free of every other project module
* `lib/model` (`hocal-model`): `storage.internal` - media store and ZIP reader/writer carry the optional thumbnail per
  history entry; public `storage` types report entries without thumbnail
* `lib/fx-model` (`hocal-fx-model`): `ProjectManager` - `thumbnail(entry)`, `setThumbnail(entry, content)`, the list of
  entries without thumbnail
* `app/ui` (`hocal-ui`): creation at import, at edit and at opening; gallery and history list read thumbnails
* `.claude/rules/architecture.md`, `settings.gradle.kts`, `.github` pipeline files

### Data flow

* Import / edit / open: content enters the project without thumbnail -> the entry is listed as missing a thumbnail
* Save: media store writes `<uuid>.<extension>` and `<uuid>.thumb.png` of each entry into its medium directory
* Creation: `app/ui` watches the list of entries without thumbnail -> `ThumbnailCreator` -> PNG bytes ->
  `setThumbnail`; the entry leaves the list
* Display: tile or list cell asks `ProjectManager.thumbnail(entry)` -> decoded image through `ThumbnailCache` -> shown;
  without thumbnail the icon of the type is shown

## 6. Implementation Plan Overview

| ID    | Implementation Plan                  | Objective                                                                        | Dependencies          |
|-------|--------------------------------------|----------------------------------------------------------------------------------|-----------------------|
| IP-01 | Thumbnail Module                     | Module `lib/thumbnail` (no Java FX) with image creator, size box and memory cache, rule update | FP-002              |
| IP-02 | Thumbnail Storage In Project File    | `<uuid>.thumb.png` in media store, reader, writer, validation, format description | FP-003              |
| IP-03 | Project Manager Thumbnail Access     | Access, setting and observable list of missing thumbnails in `ProjectManager`            | IP-02                 |
| IP-04 | Thumbnail Creation                   | One creation for every entry without thumbnail (open, import, new version)       | IP-01, IP-03, FP-003, FP-004 |
| IP-05 | Thumbnails In Gallery And History    | Gallery tile and history list show stored thumbnails                             | IP-01, IP-03, FP-003, FP-004 |

## 7. Implementation Plans

### IP-01: Thumbnail Module

**Objective**

Build the module that creates and caches thumbnails.

**Scope**

* In: Gradle module `:lib:hocal-thumbnail`, `module-info.java`, `ThumbnailCreator` for image content, size box,
  PNG output, `ThumbnailCache` in memory; entry in `settings.gradle.kts`, pipeline, Kover and Dokka as for the other
  modules; tests
* In: the architecture rule drops the ZIP file cache and its encryption, and drops the Java FX exception of
  `lib/thumbnail`
* Out: any project storage, any UI, audio or video creators

**Affected Areas**

* `lib/thumbnail`, `settings.gradle.kts`, `.github`, `.claude/rules/architecture.md`, README, MkDocs

**Dependencies**

FP-002 (completed).

**Expected Result**

* From the content of any image `ImageIO` can read, PNG bytes within the box of 256 x 72 pixels come back
* A second request for the same entry comes from the cache

**Technical Considerations**

* Uses `java.desktop` only (`ImageIO`, no Java FX); runs headless in tests; the bytes cache holds no `Image` objects
* A creator interface per media kind keeps audio and video open for later features
* Cache size is bounded; entries are removed when their key is released

### IP-02: Thumbnail Storage In Project File

**Objective**

Store the thumbnail of each history version in the project file.

**Scope**

* In: media store keeps an optional thumbnail per entry; writer writes `<uuid>.thumb.png`; reader reads it; validation
  accepts it, rejects an orphan thumbnail file and keeps the limits
* In: public report of entries without thumbnail on a loaded project
* In: encrypted files hold the thumbnails encrypted; round trip tests, a regression test with a file of the old kind
* In: file format description (README of the format, schema notes) and the correction of the description in FP-001
* Out: creation of thumbnails, `ProjectManager`, UI

**Affected Areas**

* `lib/model` (`storage`, `storage.internal`), tests, documentation, FP-001 description at completion

**Dependencies**

FP-003 (media store with write and read path).

**Expected Result**

* A project with thumbnails is written and read back with them; a file without them still loads

**Technical Considerations**

* Skills `features` and `testing` apply; the file version stays `1`; the reader accepts the thumbnail file without a version check
* Thumbnails count against the memory limits like media; they are small and need no extra limit beyond a sane one
* The naming rule lives in one place of the code, so a later thumbnail kind (video) changes one place

### IP-03: Project Manager Thumbnail Access

**Objective**

Give consumers access to the stored thumbnails.

**Scope**

* In: `ProjectManager.thumbnail(entry)` as readable content, `setThumbnail(entry, content)`, the list of entries
  without thumbnail; calls only on the FX thread
* In: the list of entries without thumbnail is observable and holds every entry lacking one, from any source (opened
  file, import, new version); `setThumbnail` removes the entry from it
* In: the unsaved-changes flag is NOT set by `setThumbnail` alone; a thumbnail that belongs to a version just added is
  covered by the flag of that change
* Out: creation, UI

**Affected Areas**

* `lib/fx-model`, tests

**Dependencies**

IP-02.

**Expected Result**

* A thumbnail set for an entry can be read again, saved and loaded; missing ones are listed

**Technical Considerations**

* Skill `fx-model` applies; content is a stream, never a path
* A replaced project drops its thumbnails together with the media store

### IP-04: Thumbnail Creation

**Objective**

Create the missing thumbnails through one mechanism.

**Scope**

* In: one service that creates a thumbnail for every entry of the list of entries without thumbnail, whatever put it
  there: opened old file, image import or a version added by a filter
* In: creation runs off the FX thread and hands each result over on it; a failed entry is logged and left without
  thumbnail and not tried again in the same run
* In: tests that each source (old file, import, new version) ends with a thumbnail; a project of many images opens
  without the user waiting for the creation
* Out: audio and video thumbnails, a progress dialog

**Affected Areas**

* `app/ui` (`ui.window`, services next to the existing flows), tests

**Dependencies**

IP-01, IP-03, FP-003 (import, open), FP-004 (filter apply).

**Expected Result**

* Every entry gets its thumbnail shortly after it appears, from any source; nothing is created twice

**Technical Considerations**

* Skill `ui-tooling` for the hand-over to the FX thread
* Nothing at the call sites of import, edit or open knows about thumbnails; they only add content

### IP-05: Thumbnails In Gallery And History

**Objective**

Show the stored thumbnails.

**Scope**

* In: gallery tile and history list read thumbnails through the `ProjectManager` and the cache; fallback to the type icon
* In: the thumbnail made inside `app/ui` by the history list of FP-004 is removed in favour of the stored one
* In: tests; the media preview stays as it is
* Out: any other component

**Affected Areas**

* `app/ui` (`ui.component`), tests

**Dependencies**

IP-01, IP-03, FP-003 (real image in tile), FP-004 (history list).

**Expected Result**

* Tiles and list cells show thumbnails quickly, also right after opening a large project

**Technical Considerations**

* Components stay bound from outside and hold no project state
* A tile releases its cache entry when it leaves the screen (skill `fx-component-lifecycle`)

## 8. Dependency Graph

```
FP-002 (completed)
└── IP-01 Thumbnail Module ─────────────┐
FP-003                                  │
└── IP-02 Thumbnail Storage In Project File
    └── IP-03 Project Manager Thumbnail Access
        ├── IP-04 Thumbnail Creation        (also needs IP-01, FP-003, FP-004)
        └── IP-05 Thumbnails In Gallery And History (also needs IP-01, FP-003, FP-004)
```

IP-01 and IP-02 run in parallel; IP-04 and IP-05 run in parallel after IP-03.

## 9. Risks and Open Questions

### Open Questions

* Could `ProjectManager` now create the thumbnails itself, since `lib/thumbnail` is free of Java FX and `lib/model` and
  `lib/fx-model` may depend on it? Assumption: no, `app/ui` creates them and hands the bytes over, as planned

### Risks

* FP-003 and FP-004 are not completed; IP-04 and IP-05 depend on their import, open, filter apply and history list
* Creating thumbnails of a large old project takes time; done in the background, not measured yet
* The file grows by the thumbnails; small by design, to be measured
* A video thumbnail later (naming, kind) is only prepared by keeping the name in one place; it is not part of this
  feature

### Assumptions

* PNG is the only thumbnail format now; media of other types (audio, video) are ignored for now, get no stored
  thumbnail and show the icon of their type
* Missing thumbnails are created whenever they are found missing, old files need no new file version

## 10. Feature Completion Criteria

* [ ] Module `lib/thumbnail` exists, is part of build and pipeline, and creates PNG thumbnails of images within the size limit
* [ ] A saved project holds `<uuid>.thumb.png` beside every image version; the manifest does not name it
* [ ] An encrypted project holds its thumbnails encrypted; a damaged or orphan thumbnail file is handled as specified
* [ ] Every entry without a thumbnail gets one created - an old file, an import, a new history version - and it is written with the next save
* [ ] Gallery tiles and the history list show stored thumbnails; the preview shows the real image
* [ ] The architecture rule no longer names the ZIP file cache; the description of the file format is corrected
* [ ] `build` passes with the tests of all modules; README, MkDocs, KDoc, CHANGELOG and the pipeline are up to date
