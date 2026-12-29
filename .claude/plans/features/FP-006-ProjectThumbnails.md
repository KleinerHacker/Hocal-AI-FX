# Feature Plan: Project Thumbnails

## 1. Objective

Thumbnails become part of the stored project. Every history version of a medium gets a small preview image, stored in
the `.hai` file beside the version itself and created once, so a large project no longer has to render all
thumbnails again at every opening. This feature also builds the missing module `lib/thumbnail` that creates them.

## 2. Current State

* FP-001 (file format), FP-002 (main window), FP-003 (file operations) and FP-005 (image editor window) are completed
* The project file is a plain header followed by a ZIP; every medium is a directory `<uuid>` with one file
  `<uuid>.<extension>` per history version; `manifest.yaml` lists folders, media and history entries but no file names
* The media store of `lib/model` (`storage.internal`) holds the content of each version and never writes it to disk in
  the clear; it knows one content per history entry
* `lib/thumbnail` (`hocal-thumbnail`) exists only as a rule in `.claude/rules/architecture.md` (caches in memory and in
  a ZIP file, conversion of images, encryption of that file through `lib/crypto`); there is no module, no code, no
  thumbnail anywhere in the repository
* The gallery tile and the media preview show the real picture of an image medium (FP-003), scaled when shown;
  "scaling, caching or thumbnailing" was left to this feature; the history list of FP-005 shows the icon of the type
* The architecture rule allows `lib/thumbnail` a Java FX exception (`javafx.scene.image`, "to convert images to pixels
  and back"); nothing in the repository uses it yet, and `ImageIO` (`java.desktop`) is already used for images

## 3. Target State

* A new module `lib/thumbnail` creates a thumbnail from the content of an image and keeps created ones in a memory cache
* The project file holds one thumbnail per history version as `<uuid>.thumb.<kind>`, beside `<uuid>.<extension>` in
  the directory of the medium, with the same `<uuid>` as the version; the manifest does not name it
* A thumbnail has a kind, which decides how it is created, checked and shown; a picture is the only kind so far
* Saving writes every thumbnail the project holds, loading reads them; an encrypted project encrypts them like every
  other content
* `ProjectManager` hands out the thumbnail of a history entry as readable content and accepts one for an entry
* ONE rule creates thumbnails: every history entry without a thumbnail gets one created, whatever the reason - a file
  written before this feature, imported content or a version that an edit has just added; an entry that has one is
  never created again
* A file written before this feature simply has entries without thumbnails; the file version stays `1`
* Gallery tiles and the history list of FP-005 show the stored thumbnails; the media preview keeps showing the real
  image
* While the creation of a thumbnail is pending, the tile and the list cell show a progress indicator over the icon of
  the type
* The architecture rule no longer names the ZIP file cache of `lib/thumbnail`

## 4. Requirements

### Functional Requirements

* Thumbnail file
    * name `<uuid>.thumb.<kind>` with the `<uuid>` of the history entry, in the directory of its medium
    * of the kind picture: PNG inside a box of at most 256 pixels wide and 72 pixels high, aspect ratio kept, never
      enlarged
    * not listed in `manifest.yaml`; the code derives the name from the entry
    * a version without a thumbnail is allowed on reading (old file) and is reported, never an error
* Storage
    * writer stores every thumbnail the media store holds, uncompressed like media; reader and validation accept the
      optional file for every entry and reject a thumbnail file that belongs to no entry
    * a failed read of a thumbnail never fails the load of the project
* Creation
    * `lib/thumbnail` creates the thumbnail of an image from its content (stream) and returns PNG content
    * a medium whose type has no creator gets no thumbnail; the consumer shows the icon of the type as before
    * the `ProjectManager` itself notices every entry without a thumbnail, whether it comes from an opened file, an
      import or a new history version, and creates it through `lib/thumbnail`; no caller creates or hands over one
    * the same creation covers every reason, so there is no separate path per reason; an entry that cannot be
      decoded stays without a thumbnail and shows the icon
    * creating a thumbnail never sets the unsaved-changes flag
* Pending state
    * the `ProjectManager` tells for every entry whether its thumbnail is pending, that is waiting for its creation or
      being created right now
    * the state begins when the entry is found missing its thumbnail and ends with success, failure or the replacement
      of the project
    * an entry without a creator for its type and an entry whose creation has failed are never pending, although both
      stay in the list of entries without thumbnail
* Use
    * gallery tile and history list of FP-005 read the thumbnail through the `ProjectManager`; the memory cache of
      `lib/thumbnail` avoids decoding twice during a run
    * both show a progress indicator over the icon of the type while the thumbnail is pending; afterwards the thumbnail
      or, after a failure, the icon alone
    * the indicator at the entry is the only display of the creation: it does not appear in the status bar, and closing
      the application neither asks nor waits because of it; what is missing is created after the next opening
    * the media preview is unchanged
* Compatibility
    * the file version stays `1`; the project is not in productive use, so no file written by an older program
      needs to be read

### Technical Requirements

* Kotlin, Gradle and MVVM FX only; a new dependency needs the approval of the user (rule `dependencies.md`)
* `lib/thumbnail` (module `org.pcsoft.app.hocal.thumbnail`) is free of Java FX: it creates, scales and encodes
  thumbnails as bytes with `ImageIO` and never maps them to a displayable image; mapping to a Java FX `Image` is the
  job of `app/ui`; the Java FX exception for `lib/thumbnail` is removed from the architecture rule
* `lib/fx-model` depends on `lib/thumbnail` (allowed, since the module is free of Java FX) and the `ProjectManager`
  creates the missing thumbnails itself; `lib/model` takes only `Thumbnail` and `ThumbnailType` from it
* The architecture rule names this dependency of `lib/fx-model`
* Thumbnails are never written to disk in the clear: they live in the media store like all content, under the same
  protection
* Only bytes are stored in the model and the cache of `lib/thumbnail`; a decoded `Image` lives in `app/ui` only
* Time comes from `AppClock`; no wall clock in production code
* Every public `ProjectManager` call stays on the FX thread; the creation of thumbnails runs on a background thread
  owned by the `ProjectManager` and hands each result over on the FX thread (`Platform` only, as the rule for
  `lib/fx-model` allows); FP-003 already runs save, load, import and export on background threads that hop to the FX
  thread the same way, and made the media store safe for reading while it is written
* The media store is read from the background thread: it must allow that, or the content is copied on the FX
  thread first (decided in the first plan that needs it, section 9)
* The skill `ui-async` demands a row in the status bar and a question at closing for every running operation; the
  creation of thumbnails is an exception from both, which the skill names
* Skills to load: `features`, `fx-model`, `ui-styling`, `ui-tooling`, `ui-async`, `testing`, `ci-pipeline`,
  `project-docs`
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
* `lib/fx-model` (`hocal-fx-model`): `ProjectManager` - `thumbnail(entry)`, the observable list of entries without
  thumbnail, the creation of the missing ones on a background thread, the pending state per entry; requires
  `hocal-thumbnail`
* `app/ui` (`hocal-ui`): the gallery and the history list read thumbnails and show the pending state
* `.claude/rules/architecture.md`, `.claude/skills/ui-async/SKILL.md`, `settings.gradle.kts`, `.github` pipeline files

### Data flow

* Import / edit / open: content enters the project without thumbnail -> the entry is listed as missing a thumbnail
* Save: media store writes `<uuid>.<extension>` and `<uuid>.thumb.image` of each entry into its medium directory
* Creation: `ProjectManager` watches its list of entries without thumbnail -> background thread reads the content ->
  `ThumbnailCreator` -> PNG bytes -> handed over on the FX thread -> stored in the media store; the entry leaves the list
* Display: tile or list cell asks `ProjectManager.thumbnail(entry)` -> decoded image through `ThumbnailCache` -> shown;
  without thumbnail the icon of the type is shown, with a progress indicator over it while the thumbnail is pending

## 6. Implementation Plan Overview

| ID    | Implementation Plan                  | Objective                                                                        | Dependencies          |
|-------|--------------------------------------|----------------------------------------------------------------------------------|-----------------------|
| IP-01 | Thumbnail Module (COMPLETED)         | Module `lib/thumbnail` (no Java FX) with image creator, size box and memory cache, rule update | FP-002              |
| IP-02 | Thumbnail Storage In Project File (COMPLETED) | `<uuid>.thumb.image` in media store, reader, writer, validation, format description | FP-003              |
| IP-03 | Project Manager Thumbnail Access (COMPLETED) | Access to thumbnails and observable list of missing ones in `ProjectManager`     | IP-02                 |
| IP-04 | Automatic Thumbnail Creation (COMPLETED) | `ProjectManager` creates every missing thumbnail itself on a background thread and tells which are pending | IP-01, IP-03          |
| IP-06 | Thumbnail Types (COMPLETED)          | Every thumbnail has a kind; a new kind needs a creator and a renderer only | IP-04 |
| IP-05 | Thumbnails In Gallery And History    | Gallery tile and history list show the stored thumbnail, and an indicator while it is pending | IP-01, IP-03, IP-04, IP-06, FP-003, FP-005 |

## 7. Implementation Plans

### IP-01: Thumbnail Module (COMPLETED)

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

**As Built**

* `ThumbnailCreator.forExtension` finds the creator of a medium or `null`; `ImageThumbnailCreator` is the only one
* ImageIO caches in memory only, so no content reaches the disk in the clear
* `ThumbnailCache` holds up to 32 MiB; the thumbnail not asked for the longest makes room

### IP-02: Thumbnail Storage In Project File (COMPLETED)

**Objective**

Store the thumbnail of each history version in the project file.

**Scope**

* In: media store keeps an optional thumbnail per entry; writer writes `<uuid>.thumb.image`; reader reads it; validation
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

**As Built**

* A thumbnail belongs to the content in the media store: copied with it, dropped when it is replaced or removed
* Thumbnails have a limit of their own, 1 MiB each, and do not count against the limit of ZIP entries; otherwise a large
  project that can be saved today could not be saved with its thumbnails any more
* Reading ignores a thumbnail that is empty, has a wrong checksum or stands in front of its version; one above the
  limit is refused with the file, like every broken limit. Writing leaves out a thumbnail that is damaged or too large
* `ProjectContainer.missingThumbnails(store)` reports the entries without thumbnail as the public type
  `MissingThumbnails`; the reader still returns the `Project` alone

### IP-03: Project Manager Thumbnail Access (COMPLETED)

**Objective**

Give consumers access to the stored thumbnails and tell which ones are missing.

**Scope**

* In: `ProjectManager.thumbnail(entry)` as readable content; calls only on the FX thread
* In: an observable list of entries without thumbnail that holds every entry lacking one, from any source (opened
  file, import, new version); an entry leaves it when its thumbnail is stored
* In: an internal way to store a thumbnail for an entry, used by IP-04; it does not set the unsaved-changes flag
* Out: creating thumbnails, UI

**Affected Areas**

* `lib/fx-model`, tests

**Dependencies**

IP-02.

**Expected Result**

* A stored thumbnail can be read again, saved and loaded; missing ones are listed and the list follows the project

**Technical Considerations**

* Skill `fx-model` applies; content is a stream, never a path
* A replaced project drops its thumbnails together with the media store

**As Built**

* `entriesWithoutThumbnail` is a `ListBinding` on the project; it is computed only when it is read or watched and
  reports a change only if other entries are in it
* It holds the models of the entries, so it asks the media store itself; `missingThumbnails` of the storage, which
  reports plain entries, has no caller in production code
* Storing finds the entry by its id, so a medium that was moved meanwhile still gets its thumbnail
* A stored thumbnail that is damaged in the temporary media store is an error of `thumbnail(entry)`, not a missing one

### IP-04: Automatic Thumbnail Creation (COMPLETED)

**Objective**

Let the `ProjectManager` create every missing thumbnail itself.

**Scope**

* In: `lib/fx-model` requires `hocal-thumbnail`; the `ProjectManager` works off the list of IP-03 on a background thread
  and stores each result on the FX thread
* In: an entry whose medium type has no creator, or whose content cannot be decoded, is logged, stays without
  thumbnail and is not tried again for the same project in this run
* In: an observable pending state per entry, read-only from outside and changed on the FX thread only; it ends on every
  end of the creation, also after a failure
* In: replacing the project stops the work of the old one; the thread ends with the application
* In: the architecture rule names the dependency of `lib/fx-model` on `lib/thumbnail`
* In: the skill `ui-async` names the creation of thumbnails, its classification and its exception from the status bar
  and from the question at closing
* In: tests that old file, import and new version each end with a thumbnail, that the flag stays unset, that a
  large project opens without waiting for the creation, and that the pending state begins and ends as specified
* Out: audio and video thumbnails, a progress dialog, a row in the status bar, the indicator itself

**Affected Areas**

* `lib/fx-model`, `module-info.java`, `.claude/rules/architecture.md`, `.claude/skills/ui-async/SKILL.md`, tests

**Dependencies**

IP-01, IP-03.

**Expected Result**

* Every entry gets its thumbnail shortly after it appears, from any source; nothing is created twice
* No caller of import, edit or open knows about thumbnails
* A consumer can tell an entry whose thumbnail is still to come from one that will not get any

**Technical Considerations**

* Skills `fx-model`, `ui-tooling` and `ui-async` apply; the thread is owned by the `ProjectManager` and daemon-style
* The list of entries without thumbnail is not enough for an indicator: it also holds entries that never get one
* Reading the media store from the background thread is checked here; if it is not safe, content is copied first
* Results are discarded if the entry or the project is gone when they arrive

**As Built**

* The work is split: `ThumbnailGenerator` of `lib/thumbnail` hides threads, queue and cancelling, the internal
  `ProjectThumbnails` of `lib/fx-model` connects it with project, media store and FX thread, and the `ProjectManager`
  only offers the lists and the reading
* `entriesWithPendingThumbnail` is a list bound to the one of the missing thumbnails; it holds what has content, has a
  creator and has not failed
* One thread by default, a parameter of the generator: a picture is decoded completely, so several at once would need
  several times the memory
* The media store can be read from the background, so no content is copied on the FX thread
* Opening a file decodes every stored thumbnail (`ThumbnailCreator.isThumbnail`, handed to the reader); one that is
  damaged or larger than the box counts as missing and is created again
* A failed version is tried again after the file was opened anew
* Messages go to the `System.Logger` of the JDK; `lib/fx-model` has no logging dependency

### IP-06: Thumbnail Types (COMPLETED)

**Objective**

Prepare the whole thumbnail system for thumbnails that are no pictures and need another renderer.

**Scope**

* In: the kind of a thumbnail in `lib/thumbnail`; a creator states its kind and checks its own thumbnails
* In: `lib/model` stores the `Thumbnail` itself and ends the file name with its kind; it does not look into it
* In: the `ProjectManager` hands out the thumbnail with its kind
* Out: a second kind, any renderer, any user interface

**Affected Areas**

* `lib/thumbnail`, `lib/model`, `lib/fx-model`, tests, format description

**Dependencies**

IP-04.

**Expected Result**

* A new kind needs an implementation of `ThumbnailCreator`, a kind value, an entry in the list of creators and a
  renderer; storage, project manager and file format stay as they are
* Files written so far stay readable; their thumbnails of the old name are created again

**Technical Considerations**

* A version has exactly one thumbnail file; a kind that needs several files would need another layout
* The creator is chosen by the type of the media file, the renderer by the kind of the thumbnail

### IP-05: Thumbnails In Gallery And History

**Objective**

Show the stored thumbnails in the gallery and in the history list.

**Scope**

* In: gallery tile reads the thumbnail through the `ProjectManager` and the cache; fallback to the type icon
* In: the cells of the history list of FP-005 show the thumbnail of their entry instead of the type icon, with the
  same fallback
* In: tile and cell show a `ProgressIndicator` over the type icon while the thumbnail is pending, smaller in the cell
* In: one renderer per kind of thumbnail, so far for pictures only; without one the type icon stays
* In: the screenshots show thumbnails in the gallery and in the history list
* In: tests; the media preview stays as it is and gets no indicator
* Out: any other component

**Affected Areas**

* `app/ui` (`ui.component`), tests

**Dependencies**

IP-01, IP-03, IP-04, IP-06, FP-003 (real image in tile), FP-005 (history list).

**Expected Result**

* Tiles and list cells show thumbnails quickly, also right after opening a large project
* An entry whose thumbnail is still to come is recognizable by its indicator; no indicator runs on forever

**Technical Considerations**

* Components stay bound from outside and hold no project state
* A tile releases its cache entry when it leaves the screen (skill `fx-component-lifecycle`)
* A tile or cell observes the pending state only while it is on screen; a reused cell follows its new entry

## 8. Dependency Graph

```
FP-002 (completed)
└── IP-01 Thumbnail Module (COMPLETED) ─┐
FP-003                                  │
└── IP-02 Thumbnail Storage In Project File (COMPLETED)
    └── IP-03 Project Manager Thumbnail Access (COMPLETED)
        └── IP-04 Automatic Thumbnail Creation (COMPLETED)   (also needs IP-01)
            └── IP-06 Thumbnail Types (COMPLETED)
                └── IP-05 Thumbnails In Gallery And History (also needs IP-01, FP-003, FP-005)
```

IP-01 and IP-02 run in parallel; IP-06 follows IP-04, and IP-05 follows IP-06.

## 9. Risks and Open Questions

### Open Questions

* Is the media store safe to read from the background thread of IP-04? To be checked there; fallback is copying the
  content on the FX thread first
* How is the creation classified in the matrix of the skill `ui-async`? Intended is that it blocks nothing and is
  blocked by nothing; IP-04 checks that a thumbnail stored during a running save does no harm

### Risks

* IP-05 extends the history list of FP-005 and needs it to exist
* The `ProjectManager` gets its first background thread; the FX-thread rule of `lib/fx-model` must stay true
* Creating thumbnails of a large project takes time; done in the background, not measured yet
* Many indicators run at the same time right after opening a large project without thumbnails; the load on the user
  interface is to be measured
* The file grows by the thumbnails; small by design, to be measured
* A video thumbnail later (naming, kind) is only prepared by keeping the name in one place; it is not part of this
  feature

### Assumptions

* A picture in PNG is the only kind of thumbnail now; media of other types (audio, video) are ignored for now, get no stored
  thumbnail and show the icon of their type
* Missing thumbnails are created by the `ProjectManager` whenever they are found missing; old files need no new file version

## 10. Feature Completion Criteria

* [x] Module `lib/thumbnail` exists, is part of build and pipeline, and creates PNG thumbnails of images within the size limit
* [ ] A saved project holds `<uuid>.thumb.image` beside every image version; the manifest does not name it
* [ ] A thumbnail carries its kind; a further kind needs no change of storage or project manager
* [ ] An encrypted project holds its thumbnails encrypted; a damaged or orphan thumbnail file is handled as specified
* [ ] Every entry without a thumbnail gets one created - an old file, an import, a new history version - and it is written with the next save
* [ ] Gallery tiles and the history list show stored thumbnails; the preview shows the real image
* [ ] Tiles and list cells show a progress indicator exactly while the thumbnail is pending; it ends after a failure too
  and never appears for media without a creator
* [ ] The creation shows no row in the status bar and causes no question at closing; the skill `ui-async` says so
* [ ] The architecture rule no longer names the ZIP file cache; the description of the file format is corrected
* [ ] `build` passes with the tests of all modules; README, MkDocs, KDoc, CHANGELOG and the pipeline are up to date
