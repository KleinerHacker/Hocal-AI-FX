# Feature Plan: Project File Management

## 1. Objective

Define and implement the file in which a Hocal AI project is stored, together with the object
representations that read, write and observe it:

* a project file (`*.hai`) is one binary file: an own header followed by a standard ZIP
* the ZIP carries a YAML file in its root that describes the whole directory and file system
* the ZIP mirrors that file system, but every directory and every file is named by a UUID
* every media file owns a history of versions, each version with the concrete data of that version
* the file can optionally be encrypted with AES; the header always stays plain
* while a project is open, the media store may cache media content on disk; such a cache is itself always
  protected by a random, in-memory-only session key, independent of the project's own password, so nothing of
  the project is ever held on disk in the clear
* the libraries `lib/model`, `lib/fx-model` and `lib/crypto` receive their first content through this feature

## 2. Current State

* Modules: `app/ui` (`hocal-ui`), `lib/model` (`hocal-model`), `lib/fx-model` (`hocal-fx-model`)
    * `lib/model` and `lib/fx-model` contain only their `module-info.java`; there is no Kotlin source and no test yet
    * `lib/model` already declares `api("tools.jackson.core:jackson-databind:3.3.1")`; its descriptor is empty
    * `lib/fx-model` is built on `javafx.base` and `javafx.graphics` and exposes `hocal-model` as `api`
    * `app/ui` depends on `hocal-fx-model` and does not use any library class yet
* `lib/crypto` (`hocal-crypto`) does not exist; `settings.gradle.kts` includes the three modules above only
* The rules already prescribe the target shape
    * `architecture.md`: plain POJOs in `lib/model`; their property models in `lib/fx-model`; the block stream cipher,
      the key derivation and the record cipher in `lib/crypto`; operations on the project (storage, media store,
      media history, tree operations) in `...internal` packages of `lib/model`, exported to `hocal-fx-model` only
    * `fx-model` skill: every POJO has a `<Pojo>Property` counterpart built on `BeanFields`, with nested change
      propagation up to the root, `refresh()` and a mandatory test set; the skill assumes `get<Name>()` and
      `set<Name>()` on the POJOs
    * `testing` skill: developer tests, regression tests (suffix `RT`, only in `lib`) against golden files
* No project file format, schema or encryption exists yet
* Licences allowed by the build: Apache-2.0, BSD-2-Clause, MIT and the URL variants listed in the root build file

## 3. Target State

* A project file starts with a small plain header (magic, file version `1`, encrypted or not, SHA-512 of the content)
  and continues with a ZIP
* The ZIP holds `manifest.yaml` as first entry in its root; the YAML describes the directory tree, the media files and
  the history of every media file
* Every directory is a ZIP directory named `<uuid>`, every media file is a ZIP directory named `<uuid>` that contains
  one file `<uuid>.<extension>` per history version; the nesting of the ZIP equals the nesting of the tree in the YAML
* The real names of directories and media files (without extension) exist only in the YAML
* A JSON Schema describes the YAML and is the normative definition of the file
* `lib/model` offers the plain Kotlin data classes of the YAML, a YAML codec and the storage that reads and writes the file
* `lib/crypto` offers the AES-256-GCM block stream cipher for the file content and the password based key
  derivation, and additionally a record cipher: a standalone AES-256-GCM encryption of one blob under a
  caller-supplied key and a fresh random nonce, with no key derivation of its own
* The media store of `lib/model` uses the record cipher to protect every temporary file it writes under a random
  session key that lives only in memory for as long as the project is open; this key has nothing to do with the
  project's own password and is held by neither `lib/fx-model` nor `app/ui`
* `lib/fx-model` offers one property model per POJO
* The user interface does not use any of this yet; menus, dialogs and the `ProjectManager` are a later feature

## 4. Requirements

### Functional Requirements

* File layout
    * the file extension is `.hai`
    * the file is `header` + `ZIP`; the header precedes the ZIP and states the file version (`1`) and whether the
      content is encrypted
    * the file version lives in the header ONLY; the YAML carries no version of its own
    * the header holds the SHA-512 of everything behind it, so a damaged file is rejected; it is a check against
      damage, not against deliberate changes, and a plain file is not protected against those
    * `manifest.yaml` is the first ZIP entry and the only entry in the ZIP root that is not a UUID
    * every other entry is named by a UUID; files carry the extension after the UUID (`<uuid>.<extension>`),
      directories carry none
* Names and tree
    * the YAML holds the tree of folders and media files; a name is stored without extension
    * the extension belongs to the version file and is stored with its history entry
    * the project itself is the root of the tree and the ZIP root; it has neither an id nor a name and is never
      written as a ZIP directory
* History
    * every media file has a history, stored in the YAML; the ZIP directory of the media file holds one real file
      per history entry, named by the UUID of that entry
    * the history is ordered by time; the last entry is the current version
    * every history entry carries its concrete data as an object of an interface (`HistoryEntryData`); the concrete kinds
      (parameters, what was done) are defined later
    * there is no plugin mechanism for data kinds; a type nobody registered is a structural fault and fails to read
* Encryption
    * encrypted or plain is stated in the header
    * the header is NEVER encrypted, neither in a plain nor in an encrypted file; it holds no secret and no name, only
      what a reader needs before the first block (magic, version, mode and the parameters of the key derivation)
    * everything behind the header is encrypted: YAML, names, tree, history and media
    * the strength of the cipher is AES with a 256 bit key, authenticated; a wrong password, a changed byte (header
      included) and a cut file are detected
* Media store protection
    * the directory implementation of the media store never writes decrypted media content to disk in the clear
    * every temporary file it writes is protected by the record cipher of `lib/crypto` under a random session key,
      generated once when a project is opened or newly created and held only in memory
    * the session key is independent of the project's own password; a later "Save As" with a different password
      has no effect on it
    * closing, replacing or resetting the held project discards the session key together with its temporary
      files; a file left behind by an unclean shutdown stays unreadable, since its key no longer exists anywhere
* Reading and writing
    * reading rejects a damaged file, an unknown magic, a newer file version, a ZIP that does not match its YAML
      and a YAML that does not match its schema
    * writing validates first, so an invalid project is never written; a failed save leaves the previous file intact
    * the header can be read alone, so a caller knows beforehand whether a password is required

### Technical Requirements

* Kotlin and Gradle only
* `lib/model` and `lib/crypto` are free of Java FX; `lib/fx-model` uses `javafx.base` and, from `javafx.graphics`,
  only `javafx.application`
* New dependencies need the approval of the user before they are added (see 9)
* The POJOs are Kotlin data classes with `var` properties and a default for every constructor parameter, so that a
  no-argument constructor exists and the property models can bind through `get<Name>()` and `set<Name>()`
* The YAML structure is described by a JSON Schema delivered as a resource of `lib/model`
* Storage, media store and the operations around them live in `...internal` packages of `lib/model`, exported to
  `hocal-fx-model` only; plain objects, name rules and errors stay in public packages
* Every package of `lib/model` is added to the module descriptor deliberately, as public or as protected
* Reading is stream based and verifies before it uses; entry names are checked against zip slip; sizes and entry
  counts are limited
* Passwords are held as `CharArray`, wiped after use and never logged or written
* Tests follow the `testing` skill; golden files go into regression tests (`RT`) of the libraries; the test data is English
* KDoc, README and MkDocs are checked; the CHANGELOG stays untouched unless an end user can see a change

## 5. Architecture

### Modules and packages

* `lib/crypto` (`hocal-crypto`, new) - free of Java FX and of every other module
    * `org.pcsoft.app.hocal.crypto` - the block stream cipher (encrypting output stream, decrypting input stream)
      for the file content, the password based key derivation, the crypto parameter block, a record cipher
      (single-blob AES-256-GCM encryption under a caller-supplied key and a fresh random nonce, with no key
      derivation of its own) for the media store's temporary files, and the typed errors
* `lib/model` (`hocal-model`)
    * `org.pcsoft.app.hocal.model.project` - the data classes: `Project` (the tree root itself), `ProjectInfo`,
      `ProjectFolder`, `ProjectMedia`, the sealed interface `ProjectContainer` over `Project` and `ProjectFolder`,
      and the format constants
    * `org.pcsoft.app.hocal.model.project.history` - `HistoryEntry`, the interface `HistoryEntryData` and
      `OriginalEntryData`
    * `org.pcsoft.app.hocal.model.project.manifest` - `ManifestReader`, `ManifestWriter` and `ManifestException`
    * `org.pcsoft.app.hocal.model.storage` - public errors and the header information object
    * `org.pcsoft.app.hocal.model.storage.internal` - header, ZIP reader and writer, validation, limits, the media
      store (a directory implementation whose temporary files are protected by the record cipher under a random,
      in-memory session key, and a memory implementation used only by the tests of this feature), use of
      `lib/crypto`
    * resource `.../manifest.schema.json` - the JSON Schema
* `lib/fx-model` (`hocal-fx-model`)
    * `org.pcsoft.app.hocal.fx.model.project` - one `<Pojo>Property` per POJO, `ProjectProperty` is the root, plus
      the shared type mirroring `ProjectContainer` over it and `ProjectFolderProperty`
    * `org.pcsoft.app.hocal.fx.model.project.history` - `HistoryEntryProperty`, mirroring `model.project.history`
    * `org.pcsoft.app.hocal.fx.model.internal` - `BeanFields`, created with the first property model

### File format (proposal, fixed in the detailed plans)

```text
+--------------------------------------------------+
| header (ALWAYS plain, never encrypted)           |
|   magic  "HOCALPRJ"                              |
|   file version (1)                               |
|   mode: plain | encrypted AES-256-GCM            |
|   [encrypted only] crypto parameter block        |
|     (key derivation id, iterations, salt,        |
|      base IV, block size, password check value)  |
|   SHA-512 of the content as stored in the file   |
+--------------------------------------------------+
| content: ZIP stream  (encrypted block-wise when  |
|          the mode says so)                       |
|   manifest.yaml                                  |
|   <folder-uuid>/                                 |
|     <folder-uuid>/                                |
|       <media-uuid>/                               |
|         <version-uuid>.png                        |
|         <version-uuid>.png                        |
+--------------------------------------------------+
```

* The path of a ZIP entry is computed from the tree in the YAML at write time, so moving a folder in the tree moves
  nothing in the stored content; the content is addressed by the UUID of its history entry
* Media files are stored without compression, `manifest.yaml` is compressed
* Encrypted: the key is derived from the password by PBKDF2-HMAC-SHA256 with a high iteration count taken from the
  header; the content is cut into blocks, each block is AES-256-GCM with its own tag, the block IV is derived from a
  base IV and a counter, the plain header without the hash and a last-block flag are authenticated data (so it is
  protected against change, although it is not encrypted); a check value tells a wrong password before the first block
  is read. Block wise instead of one stream, because the JDK keeps a whole decrypted GCM stream in memory until its
  tag is verified. PBKDF2 and AES-GCM are part of the JDK, so no dependency is needed
* The record cipher used by the media store is a separate, much simpler primitive: it encrypts one blob at a time
  under a caller-supplied random key and a fresh random nonce, with no password, no key derivation and no block
  chaining of its own; it is never used for the persisted `.hai` file, only for the media store's temporary files

### YAML (proposal, fixed in IP-01)

```yaml
info:
  name: Holiday
  created: 2026-12-16T10:15:00Z
  modified: 2026-12-16T10:20:00Z
folders:
  - id: 7c0e...          # ZIP directory <id>/
    name: Portraits
    folders: []
    media:
      - id: 3f2a...      # ZIP directory <id>/ below the folder
        name: Anna
        history:
          - id: 91bd...          # ZIP file 91bd....png
            extension: png
            created: 2026-12-16T10:16:00Z
            data:
              type: original
media: []
```

* The tree has two typed lists per folder, `folders` and `media`, so no polymorphic tree node is needed
* The document itself is the root: `folders` and `media` at the top level are the entries of the ZIP root, which has
  neither an id nor a name and is never written as a ZIP directory
* In code, the project and every folder are the same kind of container (`ProjectContainer`), so a consumer that walks
  the tree never repeats the root case; in the file they stay two shapes, since only a folder has an id and a name
* One UUID namespace for the whole project: folder, media and history UUIDs never collide
* There is no version field; the file version is in the header

### History entry data

* `HistoryEntry` holds what every version has (`id`, `extension`, `created`); `data` holds what only one kind has
* `HistoryEntryData` is an interface with no properties of its own; `type` exists only on the wire, resolved by
  Jackson's `@JsonTypeInfo`/`@JsonSubTypes` against a plain static mapping, not by a runtime registry
* The first content is the minimum that makes the interface usable: the data `original` of the first history
  entry; a `type` nobody mapped here is a structural fault and fails to read, since no plugin mechanism exists
* Concrete kinds (generation parameters, edits, ...) are added later by adding a class to the `@JsonSubTypes`
  mapping, without touching the codec or the schema (`additionalProperties` stays open for `data`)

### Data flow

* Writing: `Project` + media store + optional password -> validation -> plain header -> (encryption) -> ZIP with YAML
  first -> temporary file -> atomic move
* Reading: plain header -> (decryption) -> ZIP stream -> YAML first -> schema and model validation -> media content
  into the media store -> consistency check of entries against the tree
* Property models wrap the data classes and never copy them

## 6. Implementation Plan Overview

| ID    | Implementation Plan              | Objective                                                                        | Dependencies |
|-------|-----------------------------------|-----------------------------------------------------------------------------------|--------------|
| IP-01 | YAML Structure And JSON Schema (Completed) | Define the manifest `manifest.yaml` and its JSON Schema, with example files      | -            |
| IP-02 | Kotlin Data Classes And Codec (Completed) | Data classes of the YAML, data interface, YAML codec, golden-file tests   | IP-01        |
| IP-03 | Project File Storage And Crypto (Completed) | Header, ZIP reading and writing, validation, AES encryption, `lib/crypto`        | IP-02        |
| IP-04 | FX Property Models               | Property models of all POJOs in `lib/fx-model` according to the `fx-model` skill | IP-02        |

## 7. Implementation Plans

### IP-01: YAML Structure And JSON Schema (Completed)

**Completion Note**

Built exactly as proposed in section 7 above: the YAML structure, the JSON Schema (`manifest.schema.json`,
dialect 2020-12), the valid, invalid and semantic example files, and the regression-free `ManifestSchemaTest` all
match this plan without any structural deviation. The two dependency questions left open in section 9 are now
resolved: the licensee task passed for `tools.jackson.dataformat:jackson-dataformat-yaml:3.3.1` and its transitive
`org.snakeyaml:snakeyaml-engine:3.0.1` (both Apache-2.0); `com.ethlo.time:itu` (Apache-2.0) and
`org.slf4j:slf4j-api` (MIT) used by the test-only `com.networknt:json-schema-validator:3.0.9` were confirmed by
checking their published licences, since the `licensee` Gradle task does not scan test configurations. Jackson
resolves cleanly to `3.3.1` everywhere, overriding the validator's own transitive request for `3.1.8` through the
`jackson-bom:3.3.1` platform constraints.

One structural change was made after IP-02: the wrapping object `root` was removed from the schema and from every
example file. `folders` and `media` now stand at the top level of `manifest.yaml` next to `info`, so the document
itself is the project root. The `$defs/root` definition is gone; `$defs/folder` and `$defs/media` are unchanged and
are referenced from the top level directly. The root therefore no longer carries a nil UUID and an empty name, which
were values no reader ever needed and which the `name` rule of this very schema could not satisfy.

**Objective**

Make the manifest `manifest.yaml` a precisely defined contract: structure, fields, types, constraints and the meaning
of every part, written as a JSON Schema plus example files.

**Scope**

* In: field list of `info`, `folders`, `media`, `history` and `data`; UUID and time formats; name
  rules; limits (number of entries, name length); the schema file; valid and invalid example files
* In: the ZIP naming rules as part of the schema descriptions (what `id` becomes in the ZIP)
* Out: Kotlin code, header, ZIP, encryption, any application code

**Affected Areas**

* `lib/model` resources: the schema and example files (examples as test resources)
* the YAML and JSON Schema libraries (see 9)

**Dependencies**

None.

**Expected Result**

* One JSON Schema `manifest.schema.json` that is the normative description of the YAML of file version 1
* Valid example files (empty project, nested folders, media with several history entries) and
  invalid ones (missing field, bad UUID, wrong type, duplicate UUID) with the reason each one is invalid
* The examples are the golden files of IP-02 and IP-03

**Technical Considerations**

* The schema cannot express uniqueness of UUIDs across the tree or the folder cycle rules; those checks belong to the
  model validation of IP-03 and are named in the schema descriptions
* `data` requires `type` and allows further properties, because the concrete kinds are not defined yet
* The schema is bound to the file version of the header, not to a field of the YAML; a reader of version 1 refuses a
  higher header version before it looks at the YAML
* Name rules are fixed here: not empty, no space at the ends, bounded length, no `/ \ : * ? " < > |`

### IP-02: Kotlin Data Classes And Codec (Completed)

**Completion Note**

Built as proposed, with four points worked out differently once Jackson 3's actual behaviour was known:

* The mapper binds through an explicit `@JsonCreator` constructor with every parameter named by its own
  `@JsonProperty(name, required = true)`, instead of a plain default constructor plus setters. Jackson 3
  auto-detects constructor parameter names and does not enforce `required = true` on a setter-only property,
  only on a creator one; `@JvmOverloads` was dropped from every data class as well, since it produced several
  Java-visible constructors that each carried the explicit `@JsonCreator` annotation and collided as "conflicting
  property-based creators" - the plain Kotlin primary constructor alone, carrying the annotation once, is what
  Jackson now binds through. No Kotlin-specific Jackson module is used either way.
* `Project` carries `folders` and `media` itself and is the root of the tree; there is no `root` property, no
  wrapping root object in the YAML and no `ProjectFileFormat.NIL_ID`. The first implementation did have a `root`
  property of type `ProjectFolder`, bound through a hand-written `ProjectRootSerializer` and
  `ProjectRootDeserializer`, because `manifest.yaml`'s root object carried only `folders` and `media` while every
  other `ProjectFolder` carries all four properties. Both classes were removed afterwards together with the `root`
  object of the schema: the wrapper held no information of its own, so flattening it makes the two shapes one
  shape, and Jackson binds `Project` through its plain creator with no custom code at all. What the two now share
  in code is the sealed interface `ProjectContainer` (`folders` and `media`), implemented by `Project` and
  `ProjectFolder` and by nothing else, so a `when` over a container is exhaustive and no consumer that walks the
  tree can forget the root case. The interface carries no Jackson annotation and the codec never binds against it:
  the document is always read as a `Project` and every nested folder as a `ProjectFolder`, each as its concrete type.
* Rejecting a numeric timestamp (`wrong-type.yaml`) could not be done through `CoercionConfig`, because Jackson's
  built-in `Instant` handling accepts a plain number as an epoch value regardless of any coercion configuration;
  `StrictInstantDeserializer` replaces it for reading and requires an ISO-8601 string.
* `HistoryChangeRegistry` and the hand-written `HistoryChangeSerializer`/`HistoryChangeDeserializer` were replaced by
  Jackson's own `@JsonTypeInfo`/`@JsonSubTypes` polymorphism directly on `HistoryEntryData`, decided after IP-02 was
  first reported complete: a runtime registry made sense only for a plugin-style mechanism that does not exist and
  is not planned, so the type-to-class mapping for the one change kind implemented so far (`original`) is a plain
  static annotation (`As.PROPERTY`) instead, and `type` is not a property of `HistoryEntryData` or of any
  implementation - it exists only on the wire. The originally planned fallback `UnknownChange`, together with the
  feature requirement that an unregistered change type survives a round trip, was dropped in the same step:
  Jackson 3's `defaultImpl` does not forward the resolved id into the fallback instance on read, and preserving it
  would have needed a mechanism as involved as the plugin registry just removed. A `type` nobody mapped is now a
  structural fault, same as every other unknown property. `OriginalEntryData` stays the same Kotlin `object`
  singleton, resolved on read through a `@JvmStatic @JsonCreator` factory method, since Jackson needs a public
  creator and an `object` has none of its own.

Everything else matches the plan: the five data classes, `ProjectFileFormat`, `ManifestException`, the module
descriptor's `requires`/`exports`/`opens` (with `requires kotlin.stdlib` added, needed once the module carried real
Kotlin sources), and the full developer and regression test set, all green together with `koverVerify`.

**Objective**

Represent the YAML as Kotlin data classes and read and write them without loss.

**Scope**

* In: `Project`, `ProjectInfo`, `ProjectFolder`, `ProjectMedia`, `HistoryEntry`, the interface `HistoryEntryData` with
  `OriginalEntryData`, the sealed interface `ProjectContainer` over `Project` and `ProjectFolder`, the format constants
  and the YAML codec
* In: the module descriptor of `lib/model` (exports, `opens` to the databind module), the Gradle setup of its tests
* In: developer tests per class and regression tests that read the golden files of IP-01, write them again and compare
* Out: ZIP, header, encryption, property models, operations that change a project

**Affected Areas**

* `lib/model`: `build.gradle.kts`, `module-info.java`, packages `project`, `project.history` and `project.manifest`
* the YAML library (see 9)

**Dependencies**

IP-01.

**Expected Result**

* Every valid example of IP-01 is read into data classes and written back to an equal YAML
* Every invalid example with a structural cause (type, required field, UUID, time) is rejected with a typed error;
  name, limit and uniqueness errors are checked by the validation of IP-03
* A change whose `type` is not registered with `HistoryEntryData` fails to read with a typed error

**Technical Considerations**

* All constructor parameters have defaults, so the codec needs no Kotlin-specific Jackson module
* Fields are `var`, because the `fx-model` skill registers them through getters and setters; `val` fields would not
  be bindable
* `UUID` and `Instant` are used as value types; times are written in UTC
* The interface `HistoryEntryData` and its implementations without fields need no property model; an implementation with
  fields gets one when it is defined (`fx-model` skill)
* `ProjectContainer` is transparent to Jackson, because nothing is ever bound against the interface itself; it is a
  code-side abstraction only and carries no annotation of its own
* The codec reads the YAML into the data classes without any file access, so IP-03 and IP-04 can both build on it

### IP-03: Project File Storage And Crypto (Completed)

**Completion Note**

Built as proposed, with these points differing from or adding to the plan:

* The Gradle project of the new library is `:lib:crypto` and is not renamed, unlike the other libraries; only its
  JAR is named `hocal-crypto`. The Java module is `org.pcsoft.app.hocal.crypto`.
* SnakeYAML Engine, the parser behind Jackson, stops at 3 MiB by default, so a large project could be written but
  not read again. Jackson offers no setting of its own, so `org.snakeyaml:snakeyaml-engine:3.0.1` became a direct
  dependency of `lib/model`. `ProjectFileFormat.MANIFEST_MAX_SIZE` (16 MiB) is the limit of the codec, and
  `StorageLimits` cannot exceed it.
* `StorageLimits` defaults to 100,000 ZIP entries, 16 MiB `manifest.yaml` and 512 MiB per media version. A media
  version is held in memory as a whole while it is read, written or encrypted in the media store.
* The name rules are public in `ProjectNameRules` of the `project` package, so a user interface can use them.
  Folders and media files are checked for unique sibling names separately.
* A function that receives a password overwrites the array, so a caller that needs it again passes a copy. A
  derived key can encrypt exactly one stream, which rules out a repeated IV.
* The header additionally holds the SHA-512 of the content as it stands in the file, for plain and encrypted
  files alike. It is checked after reading and replaces a check of the ZIP end record. Because it is filled in
  after the content, the writer takes a path or a seekable channel, not an arbitrary `OutputStream`.
* The random source is not replaceable for tests. The reference files of the regression tests were built from the
  format description alone, and the writer is compared by header and unpacked entries, not by compressed bytes.

**Objective**

Read and write the project file: plain header, ZIP with the YAML first, plain or encrypted with AES; and give the
media store a way to cache content on disk during a session without ever exposing it in the clear.

**Scope**

* In: new module `lib/crypto` with the block stream cipher, the password based key derivation, the parameter block,
  a record cipher for single, independently keyed blobs, and typed errors
* In: header with magic, file version and mode, always plain; reading the header alone
* In: ZIP writer and reader in `storage.internal`, path computation from the tree, consistency check of entries
  against the tree, validation, `StorageLimits`, atomic save, the media store interface with a directory
  implementation (every temporary file protected by the record cipher under a random, in-memory session key) and
  a memory implementation used only by the tests of this feature, typed errors in the public `storage` package
* In: Gradle (`settings.gradle.kts`, module build, licence setup if needed), module descriptors, pipeline check
* Out: the `ProjectManager`, any call from `app/ui`, file menu and dialogs, the file chooser filter for `.hai`,
  operations that edit the tree or the history

**Affected Areas**

* new `lib/crypto`; `lib/model` (`storage`, `storage.internal`, module descriptor with a qualified export of
  `storage.internal` to `hocal-fx-model`); `settings.gradle.kts`; `.github` workflows (`ci-pipeline` skill)

**Dependencies**

IP-02. The `lib/crypto` part does not depend on IP-01 or IP-02 and can be built first.

**Expected Result**

* A project written plain is a header followed by a ZIP that opens with a ZIP tool able to skip a prefix
* A project written with a password cannot be read without it; a wrong password, a flipped byte (in the header as well),
  swapped blocks and a cut file are rejected
* The header of an encrypted file is readable without a password and tells version and encryption
* A newer file version, an unknown magic, a missing `manifest.yaml`, a ZIP entry the YAML does not know and a YAML
  entry without content are rejected with a typed error
* A failed save leaves the previous file intact
* A temporary file written by the media store is unreadable without its session key; the key lives only in
  memory and is gone once the project is closed, reset, or the application ends, so a file left behind by an
  unclean shutdown stays harmless

**Technical Considerations**

* The cipher lives in `lib/crypto`; `lib/model` uses it and maps its errors into its own typed errors
* The header stays plain, but it is authenticated data of the encrypted content, so a changed mode, version or
  parameter is detected
* ZIP offsets are relative to the start of the ZIP, so the ZIP is written and read through a stream that starts after
  the header; reading never seeks in the file
* The ZIP path of an entry starts at the project itself: a folder or media file directly in `Project.folders` or
  `Project.media` becomes a directory in the ZIP root, since the root is no folder with an own UUID. The recursion
  that computes the paths descends over `ProjectContainer`, so the project and a folder are the same case to it
* The media content is moved into the media store while reading, not held in memory; a directory in the temporary
  folder is the default
* The record cipher is a separate, simpler primitive than the block stream cipher: one random key per opened or
  created project, one fresh random nonce per temporary file it protects, no password based key derivation
  involved; it is never used for the persisted `.hai` file itself
* The storage is `internal` and nothing in `lib/fx-model` calls it yet; a test of the module descriptor proves the
  qualified export
* Biggest plan of the feature; the detailed plan may split it into steps (crypto, header, writer, reader) but stays
  one unit of delivery
* Documentation: README feature list, KDoc, check of MkDocs; no CHANGELOG entry, as no end user sees the file yet

### IP-04: FX Property Models

**Objective**

Give every POJO of the project a Java FX property model according to the `fx-model` skill.

**Scope**

* In: `ProjectProperty`, `ProjectInfoProperty`, `ProjectFolderProperty`, `ProjectMediaProperty`,
  `HistoryEntryProperty` in the mirrored package, the shared type mirroring `ProjectContainer`, `BeanFields` and the
  shared base, the module exports
* In: the full test set of the skill for every model: read, write through the property, write through a binding,
  change up to the root, change on the POJO plus `refresh()`, exchange of the wrapped object with equal and with
  other values; the nested tree tested through the root
* Out: the `ProjectManager`, the user interface, any storage call

**Affected Areas**

* `lib/fx-model`: `build.gradle.kts`, `module-info.java`, packages `project`, `project.history` and `internal`

**Dependencies**

IP-02. Independent of IP-03, so both can run in parallel.

**Expected Result**

* Every POJO of IP-02 that needs a counterpart has a tested property model
* A change anywhere in the tree, in a media file or in a history entry fires the change of the root property
* The property models wrap the POJOs and hold no copy of the data

**Technical Considerations**

* `UUID`, `Instant` and the `HistoryEntryData` interface are registered with `reference`, not with `model`
* `ProjectProperty` carries `info` as a model and `folders` and `media` as model lists, exactly like
  `ProjectFolderProperty`; it is the tree root itself, so there is no nested root model below it
* `ProjectContainer` gets a counterpart on the FX side, so a consumer binds one type whether the container is the
  project or a folder; the `fx-model` skill currently names no rule for such a shared type and is extended with one
* `folders`, `media` and `history` are lists of POJOs that have models of their own, and `ProjectFolder` contains
  itself; how a change inside a list element reaches the root is the hardest point and is decided in the detailed plan
* The skill mentions `ProjectPartProperty`, which does not exist yet; the detailed plan decides whether a shared base
  class is created or the rule is adjusted
* The names are fixed by the skill: `<PojoName>Property` in the mirrored package

## 8. Dependency Graph

```text
IP-01 (Completed)
└── IP-02 (Completed)
    ├── IP-03 (Completed)
    └── IP-04
```

* IP-03 and IP-04 run in parallel after IP-02
* The `lib/crypto` part of IP-03 may start at any time

## 9. Risks and Open Questions

### Decided by the user

* The extension is `.hai`
* The file version lives in the header only
* The term is "project" (`Project`, `ProjectManager`)
* The header is never encrypted
* The two dependencies below are approved
* The directory implementation of the media store protects every temporary file it writes with a random,
  in-memory-only session key (the record cipher of `lib/crypto`), independent of the project's own password;
  this is the only runtime behaviour, the memory implementation stays a test-only alternative
* `manifest.yaml` has no wrapping `root` object; the document itself is the project root and carries `folders` and
  `media` next to `info`
* The sealed interface `ProjectContainer` is the one common type over `Project` and `ProjectFolder`; every consumer
  that walks the tree binds it instead of handling the root case itself

### Approved new dependencies (approved by the user; any further dependency needs a new approval)

* `tools.jackson.dataformat:jackson-dataformat-yaml:3.3.1` - YAML reading and writing for IP-02
    * same Jackson 3 family and version as the declared `jackson-databind:3.3.1`
    * licence Apache-2.0, already allowed by the build
    * brings `org.snakeyaml:snakeyaml-engine:3.0.1` as compile dependency (licence to be confirmed by the licence task)
* `com.networknt:json-schema-validator:3.0.9` - JSON Schema validation, recommended as `testImplementation` of
  `lib/model` only (IP-01, IP-02); the runtime check stays the model validation of IP-03
    * licence Apache-2.0
    * depends on `tools.jackson.core:jackson-databind:3.1.8` and `tools.jackson.dataformat:jackson-dataformat-yaml:3.1.8`,
      so Gradle resolves it against the declared 3.3.1 - to be proven by the tests
    * brings `org.slf4j:slf4j-api` (MIT, allowed) and `com.ethlo.time:itu` (licence to be confirmed by the licence task)
* `org.snakeyaml:snakeyaml-engine:3.0.1` as direct dependency of `lib/model` (IP-03), to raise the document size
  limit of the YAML parser
    * already part of the build through Jackson, licence Apache-2.0
* If a licence is not allowed yet, the user is asked to allow it (rule `dependencies.md`)

### Risks

* The header before the ZIP makes the file a non-standard ZIP: tools that do not tolerate a prefix refuse it. Accepted
  by the requirement; the reader of the application never needs the ZIP end record
* A plain header in an encrypted file reveals that the file is a project, its version and the key derivation
  parameters; this is accepted and by design, none of it is secret
* The nested ZIP mirror of the tree gives long paths and means a rewrite of the whole file on save; accepted, because
  the path is computed from the tree and the content is addressed by its UUID
* An unreferenced or missing ZIP entry is treated as an invalid file, strict by design; a later version may relax it
* Appending to the history re-encrypts the whole file on the next save
* A lost password cannot be recovered
* PBKDF2 is chosen because it needs no dependency; a memory-hard function (Argon2) would need one
* IP-03 is large; it may need splitting in its detailed plan, which does not change the four-plan shape of this feature
* Recursive tree and nested lists in the property models (IP-04) may not fit the current `BeanFields` pattern
* The concrete history data kinds are undefined; the schema stays open for `data` until they are specified
* `ProjectContainer` has a counterpart on the FX side that the `fx-model` skill does not describe yet; whether the
  `BeanFields` pattern carries such a shared type shows only in IP-04
* The session key of the media store lives only in memory; like any in-memory secret it could in theory end up in
  a swap file or a crash dump while the process is running, the same residual risk already accepted for the
  password derived key. Treated as acceptable, not as a reason to persist it or to derive it differently

### Assumptions

* The user interface does not use the libraries during this feature
* Media sizes allow a temporary directory as media store
* The first history entry of a media file always has data of type `original`

## 10. Feature Completion Criteria

* A project written by the application has the extension `.hai` and is a plain header followed by a ZIP with
  `manifest.yaml` first; every directory and file inside is named by a UUID, files with their extension
* The real names exist only in the YAML; reading restores tree, names and history identically
* A media file with several history entries is written as a directory of real files and read back with all of them
* The history entry data is an interface over a fixed, statically mapped set of kinds; an unregistered `type` fails to
  read with a typed error
* A file written with a password cannot be read without it; a wrong password, a manipulated file (header included)
  and a cut file are rejected; the plain header shows plain or encrypted without a password
* A file with a newer version, a damaged ZIP or a YAML that violates the schema is rejected with a typed error; a
  failed save leaves the previous file intact
* The JSON Schema validates every valid example and rejects every invalid one
* Every POJO has a tested property model, and a change anywhere fires up to the root
* A temporary file the media store writes while a project is open is protected by a session key that lives only
  in memory and is never written anywhere; it is unreadable once that key is gone
* `build` passes with the tests of all four modules; README, MkDocs, KDoc and the pipeline are up to date
