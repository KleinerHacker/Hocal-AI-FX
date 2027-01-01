# Feature Plan: Project File Management (Completed)

## Objective

The file in which a Hocal AI project is stored (`*.hai`), together with the object representations that read, write
and observe it.

## Implementation

### Modules and packages

* `lib/crypto` (Gradle `:lib:crypto`, JAR `hocal-crypto`, module `org.pcsoft.app.hocal.crypto`) - free of Java FX and
  of every other module
    * AES-256-GCM block stream cipher, PBKDF2-HMAC-SHA256 key derivation, parameter block, record cipher for single
      blobs under a caller-supplied key, typed errors
* `lib/model` (`hocal-model`) - free of Java FX
    * `model.project` - `Project`, `ProjectInfo`, `ProjectFolder`, `ProjectMedia`, sealed `ProjectContainer`,
      `ProjectFileFormat`, `ProjectNameRules`
    * `model.project.history` - `HistoryEntry`, `HistoryEntryData`, `OriginalEntryData`
    * `model.project.manifest` - `ManifestReader`, `ManifestWriter`, `ManifestException`
    * `model.storage` - public errors and `ProjectFileHeader`
    * `model.storage.internal` - header, ZIP reader and writer, validation, `StorageLimits`, media store; exported to
      `hocal-fx-model` only
    * resource `manifest.schema.json` (JSON Schema 2020-12), the normative description of the YAML
* `lib/fx-model` (`hocal-fx-model`)
    * `fx.model.project` - `ProjectProperty` (root), `ProjectInfoModel`, `ProjectFolderModel`,
      `ProjectMediaModel`, their base `ProjectPartModel`, sealed `ProjectContainerModel`
    * `fx.model.project.history` - `HistoryEntryModel`
    * `fx.model.internal` - `BeanFields` with its field, list and model list helpers; not exported

### File format

* A small header, ALWAYS plain: magic `HOCALPRJ`, file version `1`, plain or encrypted, for encrypted files the
  parameters of the key derivation, and the SHA-512 of the content
* Behind it a ZIP, encrypted block-wise when the header says so
    * `manifest.yaml` is the first entry, compressed; media files are stored uncompressed
    * every folder is a directory `<uuid>`, every media file a directory `<uuid>` with one file
      `<uuid>.<extension>` per history version
    * a version may be followed by its thumbnail `<uuid>.thumb.<kind>`, optional and not named in the YAML; a second
      one or one without a version makes the file invalid (see FP-006)
    * real names exist only in the YAML
* `manifest.yaml` holds `info`, `folders` and `media`; the document itself is the root of the tree

### Behaviour

* Reading rejects a damaged file, an unknown magic, a newer version, a ZIP that does not match its YAML and a YAML
  that does not match the schema
* Writing validates first and replaces the file atomically
* A wrong password, a changed byte (header included) and a cut file of an encrypted project are detected
* The media store never writes media content to disk in the clear: every temporary file is protected under a random
  session key that lives only in memory
* A model is the fixed wrapper of one POJO and never copies it; only the holder `ProjectProperty` of the root is
  exchanged. A change anywhere in the tree reports up to the root, `refresh()` picks up writes made past the model,
  and every list offers one model per entry; an entry replaced in its list and an exchanged `info` get a new model

## Decisions

* `Project` carries `folders` and `media` itself; there is no wrapping object `root` and no `NIL_ID`
* The data classes bind through an explicit `@JsonCreator` constructor; timestamps are read by an own strict
  deserializer
* History data kinds are a static `@JsonTypeInfo` mapping; no registry, no fallback for unknown kinds
* `org.snakeyaml:snakeyaml-engine` is a direct dependency to raise the document size limit of the parser
* The header holds a SHA-512 of the content, so the writer needs a path or a seekable channel
* `ProjectContainerModel` is an interface on `javafx.beans.Observable`, since the generics rule out an observable
  value of `ProjectContainer`
* Only the holder `ProjectProperty` rebinds, with an `InvalidationListener`; a `ChangeListener` would miss the
  exchange against an equal object. Every other model is bound once to its POJO
* The models of the entries are no `ObservableValue` but `Observable` wrappers, so a user interface can hold one in
  a property without a "property in property"
* `lib/fx-model` requires `java.desktop` for the bean adapters and does not require `javafx.graphics` yet

## Known limits

* The header makes the file a non-standard ZIP; tools that do not tolerate a prefix refuse it
* The hash of a plain file is a check against damage, not against deliberate changes
* A save rewrites the whole file; media versions are streamed between the file and the temporary store, which encrypts
  them block by block (limit 512 MiB per version, `manifest.yaml` 16 MiB, 100,000 ZIP entries)
* A lost password cannot be recovered
* The only history data kind is `original`
* A `ChangeListener` on the holder does not report changes inside the wrapped object; an
  `InvalidationListener` or a binding on a model or the holder does

## Completion criteria

* [x] A written project is a plain header followed by a ZIP with `manifest.yaml` first and UUID names inside
* [x] Real names exist only in the YAML; reading restores tree, names and history
* [x] A media file with several history entries is written and read back with all of them
* [x] An unregistered history data `type` fails with a typed error
* [x] An encrypted file cannot be read without its password; manipulation and cuts are rejected
* [x] Newer versions, damaged ZIPs and invalid YAML are rejected; a failed save keeps the previous file
* [x] The JSON Schema accepts every valid example and rejects every invalid one
* [x] Every POJO of the project tree has a tested model that fires up to the root
* [x] Temporary media files are protected by an in-memory session key
* [x] `build` passes; README, KDoc and the pipeline are up to date
