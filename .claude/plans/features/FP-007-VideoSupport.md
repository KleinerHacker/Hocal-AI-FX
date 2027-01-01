# Feature Plan: Video Support

## 1. Objective

Videos become media of a project like images: they are imported, exported, shown with an animated preview and opened
in a window of their own that plays them. FFmpeg does the decoding; it is not shipped but downloaded at startup by a
mechanism that can later fetch further software. No video content of a project is ever written to disk in the clear.

## 2. Current State

* `MediaCategory` (`lib/fx-model`) knows video extensions; nothing else handles videos
* `ProjectManager.import` accepts only what `ImageIO` reads (`ImportFailureReason.NOT_AN_IMAGE`); the file chooser, drop
  and clipboard filter with `ImageFiles` (`app/ui`)
* Export, drag out and copying to the system clipboard write the stored bytes unchanged, whatever their type
* A media version is held in memory as a whole: the import reads all bytes, `MediaStore` reads and writes arrays, the
  temporary store encrypts every content as one record, the limit is 512 MiB (`StorageLimits`)
* The temporary store never writes content to disk in the clear; the project file is already encrypted block by block
* `lib/thumbnail` creates PNG previews of images only, at most 256 x 72 pixels and 1 MiB; `ThumbnailCreator` works on an
  `InputStream`, the list of creators is fixed and the module depends on no other module
* Gallery tile and history row share `EntryThumbnail`, which shows the type icon for a medium without thumbnail; a
  double click opens images only (`EditorWindows`, `ImageEditorWindow`)
* The start runs `StartupStep`s behind the splash screen; a step that throws ends the start
* `AppHome` is the folder of the user data; nothing knows the installation directory. Releases are built for Linux and
  Windows (`libs` ZIP, optionally a `jlink` image)
* Background actions run as `AsyncTask`s, one at a time (`ui-async` skill)

## 3. Target State

* At every start the splash screen checks FFmpeg below `<installation directory>/Tools/ffmpeg` and downloads it if it is
  missing, outdated or broken
* Every video FFmpeg can read is imported; an export writes the imported file byte by byte
* A video tile and a history row show the first frame and, each depending on its own setting, an endlessly looping
  preview without sound
* A double click opens a video window laid out like the image editor; it plays the video, its editing entries are
  visible but have no function
* Playback uses an own player on FFmpeg; JavaFX Media is not used

## 4. Requirements

### Downloaded software

* Generic: a further piece of software is one further definition, without changes of the download logic
* Location: `<installation directory>/Tools/<name>`
* Every start: installed? pinned version? runs? - otherwise download
* The application pins version, source and SHA-256 per platform (Linux x64, Windows x64); a newer version arrives with
  an update of the application
* A failed check or download never ends the start: the application runs without video functions and the status bar of
  the main window shows a warning
* A download shows a real progress on the splash screen and has network timeouts

### Import and export

* Accepted: every file in which FFmpeg finds a moving picture it can decode; audio without or with a cover picture and
  single pictures are rejected
* A format `ImageIO` reads stays an image (an animated GIF included)
* One list of video extensions feeds the file chooser and the category; the probe decides about the content
* Export, drag out and clipboard deliver the original content; nothing is converted
* The limit of 512 MiB per version holds for videos as for every medium

### Preview

* WebP, animated, without sound, small: a fixed number of frames spread evenly over the whole video, fixed frame rate,
  within the size limit and the box of a thumbnail
* Gallery tiles and history rows animate by the same mechanism
* Two settings, one for the gallery and one for the history, each with three values: never animated, animated while the
  mouse is over the tile or row (default), always animated
* Not animated: the first frame. Animated: endless loop

### Video window

* Opened by a double click, one window per medium, handled like the image editor windows
* Ribbon: one tab "View" without content
* Left: tool bar with one button to trim a sequence, without function
* Right: filters by category and the AI tab as in the image editor, without function
* Right bottom: history of the medium as in the image editor, with the preview setting of the history
* Centre: the picture with play, pause, position, time and volume; the video starts paused and does not loop
* Status bar: resolution, length and size on the left; number of versions, total size and background actions on the
  right; no GPU warning, because no filter runs there

### Protection of the content

* Nothing decrypted is written to disk: neither for playback nor for probing or previews
* FFmpeg never gets key or cipher data; the application decrypts in memory and serves the plain bytes to the FFmpeg
  process over a connection of the local machine only
* Seeking decrypts only the blocks that are asked for

### Constraints

* `lib/video` and `lib/external-tools` are free of Java FX
* FFmpeg is used as a separate process only; no module links native FFmpeg libraries
* FFmpeg comes as an LGPL build
* The Java wrapper is Jaffree; the application sees only the calls of `lib/video`
* Every new dependency is confirmed before it is added

## 5. Architecture

### Modules

* `lib/external-tools` (`hocal-external-tools`, new) - external software: definition (folder name, version, per
  platform URL, SHA-256,
  archive kind, executables, functional check), installation directory, inspection, download, verification, unpacking
  into a staging folder and swap. FFmpeg is the first definition
* `lib/video` (`hocal-video`, new) - the only user of Jaffree and FFmpeg: probing, preview creation, local content
  server and player core. Its calls are meant to be one line each. It gets the FFmpeg directory and a seekable source of
  the content, and knows neither project nor download
* `lib/crypto` - seekable decryption of a block-wise encrypted file
* `lib/model` - temporary store encrypting block by block, content read and written as a stream, seekable access
* `lib/fx-model` - import of videos, seekable content of a history entry
* `lib/thumbnail` - `ThumbnailType.VIDEO` and `VideoThumbnailCreator` on `lib/video`
* `app/ui` - startup steps, import filters, tiles and history rows, settings, video window, bridge between player and
  Java FX

### Decisions about existing rules

* `lib/thumbnail` may depend on `lib/video`; it is no longer free of every other module (architecture rule)
* The content server and the player run threads of their own: playback is no `AsyncTask` (`ui-async` skill)
* Both rule texts change in the same change set as the code that needs them

### Data flow of playback

```
encrypted temporary file
  -> seekable decryption (lib/model, lib/crypto)
  -> content server on the loopback interface, random token (lib/video)
  -> FFmpeg process
  -> raw frames and sound samples
  -> player core (lib/video) -> sound line (javax.sound, clock of the playback)
                             -> frame sink -> bridge (app/ui) -> PixelBuffer -> ImageView
```

### Bridge between player and interface

* `lib/video` declares a frame sink and a listener for state and position in plain Kotlin types: direct buffers in
  BGRA, handed over and given back
* `app/ui` implements them: hands the frames to the FX thread, drops what the screen cannot follow, returns the buffers
* The sound stays in `lib/video`; its position is the clock the pictures follow, a video without sound is paced by
  `AppClock`

### Persistence

* Project file: unchanged format, file version `1`; a video is a version like any other
* Preview: `<version id>.thumb.video` beside the version, encrypted like the media
* `settings.yaml`: `appearance.galleryVideoPreview` and `appearance.historyVideoPreview`, each `never`, `hover`
  (default) or `always`
* `status.yaml`: `videoEditorWindow`, the state of the video window

### External integrations

* FFmpeg and ffprobe: LGPL builds of [BtbN/FFmpeg-Builds](https://github.com/BtbN/FFmpeg-Builds), downloaded, not
  shipped
* [Jaffree](https://github.com/kokorin/Jaffree), Apache-2.0: starts FFmpeg with `ProcessBuilder`, declares no native
  dependency
* An animated WebP decoder for the previews; candidate: `imageio-webp` of
  [TwelveMonkeys](https://github.com/haraldk/TwelveMonkeys), BSD-3-Clause

## 6. Implementation Plan Overview

| ID | Implementation Plan | Objective | Dependencies |
|----|---------------------|-----------|--------------|
| IP-01 | Software Download And FFmpeg Wrapper (COMPLETED) | FFmpeg is there after the start and callable | - |
| IP-02 | Video Import And Export (COMPLETED) | Videos are part of a project, tiles show a placeholder | IP-01 |
| IP-03 | Video Preview Generator (COMPLETED) | Every video version gets an animated WebP | IP-02 |
| IP-04 | Animated Video Previews (COMPLETED) | Tiles and history rows animate the preview by their settings | IP-03 |
| IP-05 | Video Player Core (COMPLETED) | Playback with picture and sound, free of Java FX | IP-02 |
| IP-06 | Video Editor Window | The window plays a video | IP-04, IP-05 |
| IP-07 | Open The Video Window | A double click on a video tile opens the window | IP-06 |

## 7. Implementation Plans

### IP-01: Software Download And FFmpeg Wrapper (COMPLETED)

* **Objective** - after the start a working FFmpeg lies below `Tools/ffmpeg` and `lib/video` can call it
* **Scope** - `lib/external-tools` with the FFmpeg definition; startup steps that inspect and download; installation
  directory
  with an override for development and tests; warning in the status bar of the main window; `lib/video` with Jaffree and
  probing; check of Jaffree's whole source and of its dependencies' licences before it is added. Not: any video function
  of the user interface
* **Affected Areas** - new modules, `app/ui` startup and status bar, settings of the build, pipeline, licence list,
  architecture rule, links of the external documentation
* **Dependencies** - none
* **Expected Result** - a first start downloads with progress, a second one only checks; without network the application
  starts and the status bar warns that videos are unavailable
* **Technical Considerations** - the archive for Linux is `tar.xz`, which the JDK cannot unpack: use `tar` of the system
  or add a dependency; verify that the chosen LGPL build encodes WebP; tests never download from the internet;
  `jlink` with Jaffree
* **Built**
  * FFmpeg is the build `n8.1.4-54-gc9f829d653` of 2026-12-31, the Java wrapper Jaffree 2024.08.29; `tar.xz` is
    unpacked with `tar` of the system
  * `com.grack:nanojson:1.9` is allowed as a single dependency, because its POM names no licence
  * `VideoTools` gets the folder of the programs, `Tools/ffmpeg/bin`, and offers `probe` only
  * An installation is usable only if `ffmpeg` and `ffprobe` report the pinned version on `-version`; another one is
    never used
  * `ExternalToolsState` hands the results of the start to the application; `StartupContext.report` also takes no
    fraction
  * The system property `org.pcsoft.app.hocal.downloads=false` switches downloads off for tests, demos and screenshots
  * The pipeline gets FFmpeg by the action `.github/actions/setup-ffmpeg` and builds the `jlink` image as well

### IP-02: Video Import And Export (COMPLETED)

* **Objective** - videos are imported, stored, saved, loaded and exported without being held in memory as a whole
* **Scope** - seekable, block-wise temporary store; content server of `lib/video` on that source; streamed import, load
  and save; import by probing; file chooser, drop and clipboard; tile with a placeholder. Not: previews, playback
* **Affected Areas** - `lib/crypto`, `lib/model`, `lib/video`, `lib/fx-model`, `app/ui` (main window, gallery)
* **Dependencies** - IP-01
* **Expected Result** - a large video survives import, save, opening and export unchanged, with and without password
* **Technical Considerations** - the change of the store must keep the behaviour for images; the failure reason
  `NOT_AN_IMAGE` no longer fits; an import without FFmpeg rejects videos with a reason of its own; the limit of
  512 MiB stays
* **Built**
  * `SeekableBlockCipher` of `lib/crypto` encrypts the temporary files block by block; `MediaStore` writes from a stream
    and opens a `SeekableByteChannel`
  * `VideoTools.probe` takes a `ContentSource` as well and tells FFprobe to use no proxy (`-http_proxy none`), so the
    decrypted content never leaves the machine
  * A file no image reader of Java recognizes is probed, whatever its extension; `ImportFailureReason` has
    `NOT_SUPPORTED` and `VIDEO_UNAVAILABLE`
  * The icon `media-video` existed already and is reused
  * A single picture in a container that names no number of frames, Matroska for instance, counts as a video

### IP-03: Video Preview Generator (COMPLETED)

* **Objective** - the background creation of thumbnails produces an animated WebP for every video version
* **Scope** - preview call of `lib/video`, `VideoThumbnailCreator`, `ThumbnailType.VIDEO`, registration of the creator
  with the FFmpeg location. Not: display, the tile keeps its placeholder
* **Affected Areas** - `lib/video`, `lib/thumbnail`, `lib/fx-model`, architecture rule
* **Dependencies** - IP-02
* **Expected Result** - a saved project holds `<version id>.thumb.video`: silent, looping, within the size limit
* **Technical Considerations** - the creator needs a seekable source instead of an array; the result is taken from the
  process without a plain file; check that an animated WebP written into a stream is valid; without FFmpeg no creator
  is offered, and stored previews stay
* **Built**
  * `VideoTools.preview` gets the box and the size limit; the preview is 40 pictures at 8 per second, a fixed length of
    five seconds, and every picture of a shorter video
  * The pictures are taken as PNG, one seek each, and encoded with `libwebp`, the encoder of single pictures: every frame
    is a full one and equal ones are not merged; the size in the RIFF header is filled in afterwards
  * A video of one picture shows it twice; one picture in a container that names its number of frames, MP4 for instance,
    is a still picture as at the import and gets no preview
  * `ThumbnailCreator` reads a `ContentSource` of `lib/video`; the video creator takes every extension that is no image
  * The task of a preview is not pausable and carries its medium as tag
  * A stored preview is checked by its structure only, because there is no decoder in `lib/thumbnail`

### IP-04: Animated Video Previews (COMPLETED)

* **Objective** - gallery tiles and history rows show the preview and animate it as set
* **Scope** - WebP decoder library, renderer of the video thumbnail, the three modes, both settings in `settings.yaml`
  and in the settings window, tile and history row. Not: video window
* **Affected Areas** - `app/ui` (`EntryThumbnail`, gallery, history row, settings), translations, documentation
* **Dependencies** - IP-03
* **Expected Result** - first frame at rest, endless loop on hover or always, separately for gallery and history; a
  changed setting applies at once
* **Technical Considerations** - one mechanism in the shared component, the setting is handed in by its user; the
  decoder reads from memory (`MemoryCacheImageInputStream`), never from a file cache; it gives no frame durations, so
  the fixed rate of the generator is used; verify first that it reads all frames of the generated files; only visible
  previews animate. A video history is only on screen once IP-06 exists
* **Built**
  * The decoder is `imageio-webp` of TwelveMonkeys (BSD-3-Clause), at runtime only; the merged module of the image
    requires `java.desktop` for it
  * The decoder serves the previews only: WebP files are still no images, neither at the import nor for thumbnails
  * Component `VideoPreview` with `AnimatedPicture`, shown by `VideoThumbnailRenderer`; it decodes only the first
    frame at rest and releases the others when it stops
  * A preview stands still while it is hidden, removed, clipped or scrolled away (`Node.isInView`)
  * Settings `appearance.galleryVideoPreview` and `appearance.historyVideoPreview`: `never`, `hover` (default), `always`

### IP-05: Video Player Core (COMPLETED)

* **Objective** - a player plays a video from a seekable source with picture and sound
* **Scope** - decoding processes, play, pause, seek, loop, volume, synchronisation, sound output, frame sink, the Java
  FX bridge component. Not: window
* **Affected Areas** - `lib/video`, `app/ui` (component), `ui-async` skill
* **Dependencies** - IP-02 (seekable source, content server)
* **Expected Result** - tests show that a 1080p video with 30 frames per second is decoded at its rate from an encrypted
  source, picture and sound stay together and seeking works
* **Technical Considerations** - the FIRST step is a prototype that measures this; proposed limits: no frame lost in
  steady playback, offset of picture and sound below 50 ms, seek below one second. If it fails, the player is decided
  anew before IP-06. Frames are scaled down by FFmpeg to the shown size (1080p raw is about 250 MB/s, 720p about
  110 MB/s); tests run without sound card
* **Built**
  * The prototype met the limits with 1080p30 from an encrypted source: no picture late in 900, picture and sound at
    most 7 ms apart (simulated sound clock), a seek 130 ms to 470 ms
  * Playback does not use Jaffree: the player starts one FFmpeg for the pictures and one for the sound itself and reads
    them over private pipes; the filter `showinfo` gives the time and size of every picture
  * Package `video.player`: `VideoPlayer`, made by `VideoTools.player`, with `VideoFrameSink`, `VideoPlayerListener`
    and a replaceable `AudioOutput` on `javax.sound`; `lib/video` now uses `lib/resources`
  * The component `VideoView` asks for pictures of at most 1920 x 1920 and releases its player while it is off screen
  * The load test is part of `VideoViewIT`: at least 85 of 90 pictures and a seek within one second; no test measures
    the offset of picture and sound

### IP-06: Video Editor Window

* **Objective** - the video window of the requirements plays a video
* **Scope** - window, view, view model, controller, tool, filter, AI and history areas, transport controls, status bar,
  window state, demo. Not: any editing function, opening from the gallery
* **Affected Areas** - `app/ui` (window, components, icons, translations, status file)
* **Dependencies** - IP-04 (animated history rows), IP-05
* **Expected Result** - the demo shows the window playing; tools, filters and AI react to nothing; the history animates
  by its setting
* **Technical Considerations** - reuse `SideTabBar`, filter, AI, history panel and status bar of the image editor where
  they are not bound to images; ask for the window properties before it is built (proposal: like the image editor)

### IP-07: Open The Video Window

* **Objective** - the gallery opens the video window
* **Scope** - double click on a video tile, `EditorWindows` for both kinds of window, the questions about open windows,
  follow-up of removed, moved and replaced media. Not: changes of the window itself
* **Affected Areas** - `app/ui` (gallery, main window, `EditorWindows`), documentation
* **Dependencies** - IP-06
* **Expected Result** - videos behave like images: one window per medium, closed with the medium or the project
* **Technical Considerations** - a closed window stops its processes and closes the server; without FFmpeg the window
  does not open and says why

## 8. Dependency Graph

```
IP-01 Software download and FFmpeg wrapper (COMPLETED)
└── IP-02 Video import and export (COMPLETED)
    ├── IP-03 Video preview generator (COMPLETED)
    │   └── IP-04 Animated video previews (COMPLETED)
    └── IP-05 Video player core (COMPLETED)
        └── IP-06 Video editor window (needs IP-04 as well)
            └── IP-07 Open the video window
```

IP-03 with IP-04 and IP-05 are independent of each other; both are needed by IP-06.

## 9. Risks and Open Questions

### Risks

* Own player: synchronisation, seeking and the amount of raw data are unproven until the prototype of IP-05
* Plain content is in the memory of both processes and passes the loopback interface; the address with its token is part
  of the command line of FFmpeg, which other users of a shared machine may be able to read
* BtbN keeps the last build of a month for two years only: a pinned address expires. The owner of the repository moves
  the pin in time; the archives are not mirrored
* The installation directory may not be writable (for example below `Program Files`); then videos are unavailable
* The first start downloads a large archive
* macOS is not supported, like the releases
* Accepted for now: the box of 256 x 72 pixels makes the preview of a 16:9 video 128 x 72, which a tile enlarges

### Open questions

* Documentation of the WebP decoder has to be linked in the rules before its API is used

### Assumptions

* The installation directory is the folder above `libs`

## 10. Feature Completion Criteria

* A start without FFmpeg downloads it into `Tools/ffmpeg`; a broken or outdated one is replaced; a start without network
  still opens the application and warns in the status bar
* A further piece of software needs only its definition
* Videos of common containers are imported by file chooser, drop and clipboard and exported unchanged
* No decrypted video content is written to disk by import, preview or playback
* Video tiles and history rows show the first frame and animate by their own setting; hover is the default of both
* A double click on a video tile opens a window that plays picture and sound, can pause and seek
* Tools, filters and AI of that window are visible and do nothing; history and status bar show the data of the medium
* `build` passes with the tests of all modules; README, MkDocs, KDoc, CHANGELOG, rules, skills and pipeline are up to
  date
