---
name: architecture
---

# Architecture

## Module Structure

* All applications (end user apps) are stored in 'app'
  * the Java FX UI application is stored in 'app/ui' (`hocal-ui`)
* Libraries are stored in 'lib'; 'lib/async', 'lib/crypto', 'lib/external-tools', 'lib/resources' and 'lib/gpu' are
  free of every other module, 'lib/video' uses 'lib/resources' ONLY
  * 'lib/external-tools' (`hocal-external-tools`) - the external software that is not shipped but downloaded (FFmpeg):
    its definition, inspection and installation below `Tools` of the installation directory; a further one is one definition in
    `ExternalTools`, and the pin in `.github/actions/setup-ffmpeg` follows the one of FFmpeg
  * 'lib/video' (`hocal-video`) - the ONLY user of Jaffree and FFmpeg; no type of Jaffree appears in its public API, it
    knows neither the project nor the download and gets the folder of the programs
    * content that must not be on disk in the clear reaches FFmpeg through its server of the local machine only, which
      runs threads of its own; a call that can be interrupted passes the interrupt on to FFmpeg from a thread of its own
    * its player (package `video.player`) decodes with FFmpeg processes it starts itself, NOT through Jaffree: pictures
      and sound come over private pipes, never over a connection another process could take
      * it hands the pictures to a `VideoFrameSink` and plays the sound itself (`javax.sound`); it knows no Java FX,
        the bridge to the screen is the component `VideoView` of 'app/ui'
  * 'lib/async' (`hocal-async`) - the background actions, one at a time by priority, see the `ui-async` skill; the
    application reaches it through `AsyncTasks` of 'lib/fx-model' and MUST NOT create a scheduler of its own
  * 'lib/model' (`hocal-model`) - the plain model POJOs
  * 'lib/fx-model' (`hocal-fx-model`) - their FX models, see the `fx-model` skill; it uses 'lib/video' to check
    imported videos
  * 'lib/crypto' (`hocal-crypto`) - the encryption: block stream cipher of the project file, key derivation, record
    cipher; 'lib/model' uses it and maps its errors, but contains no cipher code itself
  * 'lib/thumbnail' (`hocal-thumbnail`) - the creation of thumbnails, its threads and queue included, and their cache in
    memory; it handles thumbnails as bytes only, their storage belongs to 'lib/model' and their display to 'app/ui'
    * it depends on 'lib/video' ONLY, for the previews of videos and the seekable content a creator reads
    * what is specific to one kind of thumbnail lives there in an implementation of `ThumbnailCreator`; 'lib/model'
      stores a `Thumbnail` as it is and MUST NOT look into its content
    * 'lib/model' uses `Thumbnail` and `ThumbnailType` only, never a creator, the generator or the cache
    * 'lib/fx-model' uses it to create missing thumbnails; what connects them with the project is `ProjectThumbnails`,
      not the `ProjectManager`
  * 'lib/resources' (`hocal-resources`) - what several libraries or the application share and none of them owns; today
    the clock `AppClock`
  * 'lib/gpu' (`hocal-gpu`) - EVERYTHING that uses the GPU goes through it; what a new use of the GPU needs is added
    there, see the `gpu` skill
* Java FX lives ONLY in 'app/ui', with exactly one exception: 'lib/fx-model' uses `javafx.base`, and from
  `javafx.graphics` ONLY the package `javafx.application` (`Platform`, to recognize the FX thread)
* Operations on the project (project storage, media store, media history, tree operations) live in
  `...internal` packages of 'lib/model'
  * the module descriptor exports them to `hocal-fx-model` ONLY (qualified export), so the application
    reaches them through the `ProjectManager` and nowhere else
  * plain objects, name rules and errors stay in public packages the user interface may use
  * a new package of 'lib/model' is NOT exported until it is decided whether it is public or protected
* The application drives ComfyUI as a separate process through its HTTP and WebSocket API; no module
  embeds or links ComfyUI itself
