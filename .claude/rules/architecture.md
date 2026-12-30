---
name: architecture
---

# Architecture

## Module Structure

* All applications (end user apps) are stored in 'app'
  * the Java FX UI application is stored in 'app/ui' (`hocal-ui`)
* Libraries are stored in 'lib'
  * the plain model POJOs go into 'lib/model' (`hocal-model`)
  * their FX models go into 'lib/fx-model' (`hocal-fx-model`), see the `fx-model` skill
  * the encryption (block stream cipher of the project file, key derivation, record cipher) goes into 'lib/crypto'
    (`hocal-crypto`), free of every other module; 'lib/model' uses it and maps its errors, but contains no cipher
    code itself
  * the creation of thumbnails, its threads and queue included, and their cache in memory go into 'lib/thumbnail'
    (`hocal-thumbnail`), free of every other module and of Java FX; it handles thumbnails as bytes only, their storage
    belongs to 'lib/model' and their display to 'app/ui'
    * what is specific to one kind of thumbnail lives there in an implementation of `ThumbnailCreator`; 'lib/model'
      stores a `Thumbnail` as it is and MUST NOT look into its content
    * 'lib/model' uses `Thumbnail` and `ThumbnailType` only, never a creator, the generator or the cache
    * 'lib/fx-model' uses it to create missing thumbnails; what connects them with the project is `ProjectThumbnails`,
      not the `ProjectManager`
  * what several libraries or the application share and none of them owns goes into 'lib/resources'
    (`hocal-resources`), free of every other module and of Java FX; today the clock `AppClock`
  * EVERYTHING that uses the GPU goes through 'lib/gpu' (`hocal-gpu`), free of every other module and of Java FX;
    what a new use of the GPU needs is added there
    * ONLY 'lib/gpu' depends on LWJGL and calls OpenCL or any other GPU interface
    * its public API offers objects, `AutoCloseable` where they hold native resources; no LWJGL type and no native
      handle leaves the module
    * the source of a kernel stays with the feature that computes with it (`gpuKernel` of an image filter)
* Java FX lives ONLY in 'app/ui', with exactly one exception; every other module is free of it
  * 'lib/fx-model' - on `javafx.base`; from `javafx.graphics` ONLY the package `javafx.application` (`Platform`,
    to recognize the FX thread)
  * no other toolkit module and no other package
* Operations on the project (project storage, media store, media history, tree operations) live in
  `...internal` packages of 'lib/model'
  * the module descriptor exports them to `hocal-fx-model` ONLY (qualified export), so the application
    reaches them through the `ProjectManager` and nowhere else
  * plain objects, name rules and errors stay in public packages the user interface may use
  * a new package of 'lib/model' is NOT exported until it is decided whether it is public or protected
* The application drives ComfyUI as a separate process through its HTTP and WebSocket API; no module
  embeds or links ComfyUI itself
