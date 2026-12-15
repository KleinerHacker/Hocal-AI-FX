# Feature Plan: Flow-Based Generation

## 1. Objective

Move the application from a model-based system to a flow-based system with exchangeable models. A
**flow** is a configured sequence of steps; the user works with a flow, and the models are only
parts of its steps and can be replaced in the configuration:

* two base flows with a fixed skeleton
    * image flow: image creation (from the prompt only, for now)
    * video flow: video creation (from the prompt only, for now)
    * the prompt optimization (both flows) and the upscaling (image flow) are implicit parts of the
      flow, not written in the YAML file, and can be switched off in the user interface
* the concrete flows and the models are configured in YAML files; every YAML file has a JSON Schema
  file and is mapped by Kotlin data classes
* each flow type gets its own main view in the user interface; the type of the selected medium
  decides which view and which flow are used (for now the first flow found)

This feature is inserted as FP-003, before the other open Feature Plans; the former FP-003 to
FP-011 moved up to FP-004 to FP-012 (see section 6). It builds the concept, the formats, the
catalog and the views; running a flow against ComfyUI is not part of it (see section 9).

The feature is carried out in four steps, in this order: the YAML and JSON files with their Kotlin
data classes (IP-01), the formats of the project file (IP-02), the loading of the resources
(IP-03) and the user interface (IP-04).

## 2. Current State

* `lib/model` holds `Medium` with the plain strings `model` and `flow` (ids), `prompt`, `seed` and
  the `parameters` map; `lib/fx-model` mirrors it; `ProjectFormat` has version 1 (FP-001, done)
* The main window (FP-002, done) has one fixed content area: generation details, media view with
  `PromptInput`, history list; `PromptInput` has the model combo box and the flow `SegmentedButton`
  behind `ModelProvider`, fed by `PlaceholderModelProvider`; `GenerationDetails` shows the ids of
  model and flow
* Previews are image only (`MediaPreviewRegistry`); there is no video handling and no notion of a
  medium kind
* There is no model definition, no flow definition, no YAML, no JSON Schema in the repository;
  `lib/model` and the project file use Jackson 3 with JSON only
* FP-004 to FP-012 are open and unstarted; FP-007 (generation) and FP-010 (catalog) were built around
  models (JSON model files, flows as ComfyUI workflows per model, model combo box, flow toggle bar)
  and were the most affected; both are revised for this feature
* `.claude/rules/architecture.md` lists the libraries `lib/model`, `lib/fx-model`, `lib/crypto` and
  `lib/thumbnail`

## 3. Target State

* A new library `lib/flow` (`hocal-flow`), free of Java FX, holds
    * the Kotlin data classes of the model files and the flow files
    * the JSON Schema files of every YAML format, as resources
    * the YAML files of the demonstration content, as resources
    * the reading, schema validation and semantic validation of the YAML files
    * the read-only `FlowCatalog`
* Resource folders (not packages) with an explicit index file: `catalog/models`, `catalog/flows`,
  `schemas`
* Model file (YAML): name, id, classification `image` or `video` (enum), Hugging Face reference and
  further metadata
* Flow file (YAML): one root key, `image-flow` or `video-flow`, followed by the steps; the only step
  type is `model`, which names a model of the matching classification
* The catalog answers: all models, a model by id, all flows, the first flow of a type
* The project file describes a medium with the data of a flow instead of a single model; the
  format version stays 1, there is no migration and no compatibility with older project files
* The content area of the main window is exchangeable: an image main view and a video main view,
  chosen by the kind of the selected medium; each shows the flow that is used
* The model combo box and the flow toggle button bar of the prompt input part are gone
* The demonstration content (one image flow and one video flow, with their models) is part of the
  resources and validates

## 4. Requirements

### Functional Requirements

* Base flows (fixed skeleton, the same in every concrete flow of the type):
    * image flow: `image-creation` (required)
    * video flow: `video-creation` (required)
    * the prompt optimization (both flows) and the upscaling (image flow) are no stages of the file:
      they are implicit parts of the flow and are switched on and off per send in the user interface
      (FP-007 IP-03); their models are the first model of the type `text` (optimization) and the
      first model of the type `upscale` (upscaling) of the catalog, in the order of the index, like
      the first flow
    * image creation and video creation work from the prompt only; further inputs (images, videos)
      are a later extension
* Flow file (YAML):
    * the root key is `image-flow` or `video-flow`, nothing else on the top level
    * below it: `schema-version`, `id` (stable, unique), `name` (plain text), then the stages by
      their fixed names; a stage that is not given is not used
    * a stage is a step; the only step type is `type: model` with `model: <model id>`; further
      step types are an extension of the format
    * a stage of an unknown name, a missing required stage or an unknown step type is an error
* Model file (YAML):
    * `schema-version`, `id` (stable, unique), `name` (plain text), `type` (enum, `image`,
      `video`, `text` or `upscale`; the Kotlin enum is `ModelType`; `text` and `upscale` are used by the
      implicit stages only)
    * `huggingface`: `url` (page of the model), `revision` (pinned) and `files` (each with `id`,
      `path`, `target-dir`, `sha256`, `size-bytes`), carried over from the former FP-010 format
    * `license` (name and URL), optional `description` and a hardware hint
    * the model file holds no information about a concrete flow
* Compatibility rules checked on load: the model of `image-creation` has the type
  `image`, the model of `video-creation` has the type `video`; a catalog without a model of the
  type `text` or `upscale` is valid, the prompt optimization or the upscaling is then not available
* Selection: the kind of the selected medium (image, video) decides the flow type; the used flow is
  the first flow of that type in the catalog order; if none exists the view shows that no flow is
  available
* Main views:
    * the image main view is the current content area (generation details, media view with prompt
      input, history list) without model combo box and flow toggle button bar; it shows which flow
      is used
    * the gallery button and the chips of the prompt input are hidden in both views, with a comment
      that names the reason (no base flow takes images); the code and the gallery dialog stay for
      later flows with image input
    * the video main view has its own layout for video media: a video area, the prompt input of the
      video flow, the history list and the generation details
    * switching the selection to a medium of the other kind switches the view; a project without a
      selection shows the image main view
* Medium data in the project file: the flow, the prompt as entered, the prompt after the optimization
  (if one ran), the model of every stage that ran with its parameters, the seed; the exact field set
  is decided in IP-02
* The model of the prompt optimization is classified `text`, a third value of `ModelType`, used by this stage only (decided by the user)
* The prompt optimization is not written in the YAML files; it is an implicit part of every flow and can be switched off in the user interface (decided by the user)
* The upscaling is an implicit part of the image flow in the same way: not written in the YAML files, can be switched off in the user interface (decided by the user)
* No backward compatibility and no version change: the project file keeps format version 1 and is
  changed in place; files written before this feature are not read correctly and are not handled

### Technical Requirements

* Kotlin and Gradle only; new module `lib/flow` (`hocal-flow`), free of Java FX and of every other
  module except what it needs for reading; the module descriptor exports only the public packages
* Every YAML format has a JSON Schema (draft 2020-12) in the resources; a YAML file is validated
  against its schema first and mapped to the data classes second; errors name the file and the
  path of the field
* The data classes are Kotlin data classes; the YAML keys are written in kebab-case and mapped by a
  naming strategy
* The YAML files carry a comment line with the schema (`# yaml-language-server: $schema=...`), so an
  editor can validate and complete them
* Resources lie in folders that are no packages; an explicit index file lists the files, because a
  directory cannot be listed inside a JAR or a jlink image; the index is a YAML file with a schema
  as well
* The catalog is immutable and thread-safe; it is loaded once and cached
* New dependencies need the approval of the user before they are added (rule `dependencies`):
    * YAML reading, expected to be the YAML data format of the Jackson 3 family already in use
    * JSON Schema validation (a validator library)
    * possibly a Kotlin support module for Jackson, if immutable data classes need it
    * the Gradle licence check applies; a missing licence is reported to the user
* Changes to `Medium` follow the `fx-model` skill; the agents `model-explore` and `model-creator` are
  used for the property model, never inline
* The architecture rule, the README structure section, the MkDocs pages and the CI pipeline are
  updated for the new module (skills `project-docs`, `ci-pipeline`)
* Before work under `app/ui`: skills `ui-styling`, `component`, `fx-component-lifecycle`, `icons`,
  `translation`, `testing`; German texts only through the `translator` agent
* Tests need no network and no ComfyUI

## 5. Architecture

* `lib/flow`, base package `org.pcsoft.app.hocal.flow`
    * `...model`: `ModelDefinition`, `ModelType` (`IMAGE`, `VIDEO`, `TEXT`, `UPSCALE`), `HuggingFaceRef`, `ModelFile`,
      `LicenseRef`, `HardwareHint`
    * `...flow`: `FlowDefinition` (sealed: `ImageFlow`, `VideoFlow`), the stage classes, `FlowStep`
      (sealed, `ModelStep` only for now), `FlowType`
    * `...catalog`: `FlowCatalog` (read-only API), `CatalogLoader`, `CatalogIndex`
    * `...schema`: access to the schema files and the validation of a YAML tree
    * `...error`: `CatalogException` hierarchy (file not found, invalid YAML, schema violation,
      unknown model reference, type mismatch, duplicate id, unknown index entry)
* Resources of the library: `catalog/index.yml`, `catalog/models/<model>.yml`,
  `catalog/flows/<flow>.yml`, `schemas/index.schema.json`, `schemas/model.schema.json`,
  `schemas/image-flow.schema.json`, `schemas/video-flow.schema.json`
* Data flow: resource file -> YAML tree -> schema validation -> data classes -> semantic validation
  (references, types, unique ids) -> `FlowCatalog` -> user interface
* `lib/model`: `Medium` changes, the format version stays 1; `lib/fx-model` follows
* `app/ui`
    * `MediaKind` (image, video) of a medium, derived from its extension through the preview registry
    * `FlowSelector`: kind -> first flow of the catalog
    * an exchangeable content area in the main window with `ImageMainView` and `VideoMainView`, each
      with its own view model and prompt input; the main window view model owns the selection and
      hands the medium and the flow to the active view
    * `ModelProvider`, `PlaceholderModelProvider`, `ModelOption`, `FlowOption` and the model combo box
      and flow bar of the `PromptInput` are removed
* Persistence: the catalog is fixed per application version (resources); only the medium data is
  stored in the project file
* External integration: none in this feature; the application still talks to no service

Example, only to illustrate the shape (not a decision on the final key names):

```yaml
# yaml-language-server: $schema=../../schemas/image-flow.schema.json
image-flow:
  schema-version: 1
  id: standard-image
  name: Standard image
  image-creation:               # required
    type: model
    model: example-image-model
```

```yaml
# yaml-language-server: $schema=../../schemas/model.schema.json
schema-version: 1
id: example-image-model
name: Example Image Model
type: image                     # image | video | text | upscale
huggingface:
  url: https://huggingface.co/<owner>/<repo>
  revision: <commit>
  files:
    - id: checkpoint
      path: <file in the repository>
      target-dir: checkpoints
      sha256: <hash>
      size-bytes: 0
license:
  name: <licence>
  url: <link>
```

## 6. Implementation Plan Overview

| ID    | Implementation Plan                  | Objective                                                                              | Dependencies |
|-------|--------------------------------------|----------------------------------------------------------------------------------------|--------------|
| IP-01 | YAML And JSON Files With Data Classes | Module `lib/flow`, Kotlin data classes, JSON Schemas, schema validation, demonstration content | -            |
| IP-02 | Project File Formats                 | `Medium` and its property model describe a flow run, format version stays 1             | -            |
| IP-03 | Resource Loading                     | Index, loader, semantic validation, `FlowCatalog`, first flow of a type                | IP-01        |
| IP-04 | User Interface                       | Catalog at start, medium kind, flow choice, image and video main view                  | IP-02, IP-03 |

The order of the four steps is the order of the numbers. IP-01 and IP-02 do not depend on each other
and can run in parallel.

### Effect on the following Feature Plans

* FP-004 to FP-012 (the former FP-003 to FP-011) follow this feature; files, status files and cross
  references were renumbered; their derived implementation plans were revised where they touch the
  topics below
* The plans FP-005 to FP-012 were revised for the flow concept; the effects are:
    * FP-004 (file operations), FP-006 (runtime), FP-012 (bundled Java runtime): independent of the
      flow concept; only their position moves
    * FP-005 (ComfyUI connection): independent; the list of blocked nodes is later checked against
      the workflows of the models
    * FP-007 (generation): rewritten around the flows, it adds the `workflow` section of the model file; a flow run executes the steps one after the
      other, every model step builds its workflow; progress, tile and result storage follow the
      stages; the model combo box and the flow bar no longer exist; switches in the prompt input turn the prompt optimization and the upscaling on and off
    * FP-008 (child protection): checks the prompt before and after the optimization step and the
      result of every creation step; its generation wiring follows FP-007; video results are not analyzed
    * FP-009 (content editing): import and export know video media
    * FP-010 (model management, formerly model catalog): its former IP-01 to IP-04 (format, loader,
      catalog, binding) are replaced by this feature; its former IP-05 to IP-07 (download, model
      list, tooling for Claude) are now IP-01 to IP-03 and work on the YAML model files
    * FP-011 (settings): the `Models` and `Generation` categories follow the flows
* The assistant command files and skills that name the JSON model format are not touched here; they
  do not exist yet (FP-010 IP-03)

## 7. Implementation Plans

### IP-01: YAML And JSON Files With Data Classes

**Objective**

Define the formats of the model files and flow files: the library, the Kotlin data classes, the JSON
Schemas and the demonstration content.

**Scope**

* module `lib/flow` in `settings.gradle.kts`, build file, `module-info.java`
* approval of the new dependencies by the user before they are added
* Kotlin data classes of the model file and of the image and video flow, `ModelType`, `FlowType`,
  the sealed `FlowStep` with `ModelStep`; reading of one YAML file into them with the kebab-case
  naming strategy; the error hierarchy of the library
* JSON Schema files for the index, the model file, the image flow and the video flow; validation of
  a YAML tree against its schema with errors that name file and path; the stage of
  each base flow is expressed in the schemas
* consistency tests that keep schema and data classes in line: every property of the schema exists
  in its class and the other way round
* the demonstration content as YAML files with the schema comment line: one image flow and one video
  flow with their models, a model each for the prompt optimization and the upscaling, and the index file; the image model is Krea 2 (named earlier by the
  user), the video model, the text model and the upscaling model are named by the user
* tests: valid files pass, every kind of violation fails with a precise message; every demonstration
  file passes its schema and is mapped to its data classes
* update of `.claude/rules/architecture.md`, the README structure section, the MkDocs page that
  describes the formats and links the schemas, and the CI pipeline
* not: the loader, the catalog and the checks between files (IP-03), a download, a run against
  ComfyUI

**Affected Areas**

* `settings.gradle.kts`, `lib/flow` (code, resources, tests), `.claude/rules/architecture.md`,
  README, MkDocs, `.github`

**Dependencies**

None; the approval of the new dependencies is asked when the plan is executed, together with the
video demonstration model (section 9).

**Expected Result**

* the module builds; a file that violates its schema or its data classes is rejected with the
  failing path; every demonstration file is read into its data classes

**Technical Considerations**

* the schemas are written by hand; a generator from the classes would be one more dependency
* the schemas forbid additional properties, so a typo in a key is an error
* immutable data classes with required fields may need the Kotlin support module of Jackson; part of
  the dependency question
* the sealed hierarchy makes a later step type a compile-time visible extension
* Hugging Face URL, revision, file name, size and checksum of the demonstration models have to be
  checked by hand; the planning session could reach neither; nothing is invented, missing facts are
  asked from the user; the checksum is computed from the real file when the entry is written
* a model that is gated and needs a login is not supported (decision of FP-010, kept)
* parallelizable with IP-02

### IP-02: Project File Formats

**Objective**

Let the project file describe a medium by the flow run that created it.

**Scope**

* decide and implement the new field set of `Medium`; proposal: `flow`, `prompt`, `optimized-prompt`,
  the list of the stages that ran (stage name, model id, parameters) and `seed`; the former single
  `model` goes
* the format version stays 1; no check of older files, no migration
* the property model in `lib/fx-model` follows (agents `model-explore` and `model-creator`)
* `app/ui` is only adapted as far as it must compile and keep working: `MediumDetails` and
  `ProjectMediaSource` read the new fields; the look of the generation details is changed in IP-04
* tests of the POJOs, the property models, the storage round trip
* update of the format description in MkDocs and the README
* not: writing media with these fields from a generation (FP-007)

**Affected Areas**

* `lib/model`, `lib/fx-model`, `app/ui` `MediumDetails` and `ProjectMediaSource`, tests, docs

**Dependencies**

None (FP-001 and FP-002 are done).

**Expected Result**

* a project with the new medium data is written and read identically

**Technical Considerations**

* parallelizable with IP-01
* no field refers to the catalog by anything but ids, so a project stays readable when the catalog
  changes; a missing id is shown as it is
* the fields are fixed before FP-007 is revised; that plan adopts them

### IP-03: Resource Loading

**Objective**

Load the whole catalog from the resources and answer the queries of the application.

**Scope**

* the index file lists the model files and the flow files; the loader reads, validates and maps all
  of them with the means of IP-01
* semantic validation: ids unique, every model of a step exists, the model type fits the stage
  (section 4), unknown index entries and files missing in the index are errors
* `FlowCatalog`: list models, model by id, list flows, flows of a type, first flow of a type, model
  of a step
* the order of the flows is the order of the index; "first flow found" is the first one there
* the catalog is loaded once and cached; the entry point is usable from the application without
  Java FX
* tests with test catalogs: a valid one and every error case; a test that the real catalog of the
  demonstration content loads and passes the validation
* update of the format page in MkDocs by the loading rules
* not: the use in the user interface, a user directory for own files, a download

**Affected Areas**

* `lib/flow` packages `catalog` and `error`, test resources, MkDocs

**Dependencies**

IP-01.

**Expected Result**

* the real catalog loads and answers; an invalid one is rejected with the file and the reason

**Technical Considerations**

* the class loader of the module reads the resources; JPMS opens nothing because the folders are no
  packages; the index is read instead of scanning, so it works inside a JAR and a jlink image
* a catalog with an error is not loaded partly; the application reports it (IP-04)
* a flow type without any flow is a valid catalog; the view reports it
* the loader is kept open for a second source, the directory of the user, which is not part of this
  feature

### IP-04: User Interface

**Objective**

Bring the catalog into the application and give every flow type its own main view.

**Scope**

* the catalog is loaded once at the start of the application; an error is reported to the user
* `MediaKind` of a medium from its extension through the preview registry; `FlowSelector`: kind ->
  first flow of the catalog
* the main window hosts the active main view; the main window view model hands medium, kind and
  flow to it; an empty selection shows the image main view; the prompt text of a view stays when
  the view is left
* `ImageMainView` with the layout of FP-002 (details, media view with prompt input, history list);
  `PromptInput` without model combo box and flow bar, showing the name of the flow used; the gallery
  button and the chips are hidden with a comment that names the reason, their code stays
* removal of `ModelProvider`, `PlaceholderModelProvider`, `ModelOption`, `FlowOption`, their bundle
  keys and tests
* the generation details show the flow and the models of the stages with the names of the catalog
  (ids if the catalog does not know them)
* `VideoMainView` with its own layout: video area, prompt input of the video flow, history list,
  generation details; playback of a selected video where the toolkit supports the format,
  otherwise a placeholder with an explanation
* a `MediaPreview` provider for video so the file list and the history show a video icon (new icon
  through the `icon-creator` agent and the `icons` skill)
* update of README, MkDocs (main window page) and CHANGELOG; German texts through the `translator`
* tests of kind detection, selector, view switching with a selection of each kind, both views and
  the error report
* not: stages shown as controls, sending (the send button keeps its handler without implementation),
  trimming or editing of videos, video import (FP-009)

**Affected Areas**

* `app/ui`: main window, view model, components `PromptInput` and `GenerationDetails`, package
  `prompt`, `ui.preview`, icons, message bundles, tests; `build.gradle.kts` and the module
  descriptor for `hocal-flow` and the media module of the toolkit

**Dependencies**

IP-02, IP-03.

**Expected Result**

* selecting an image medium shows the image main view with the first image flow; selecting a video
  medium shows the video main view with the first video flow; the model choice is gone

**Technical Considerations**

* the plan is large; its detailed plan is built in this order: catalog at start, kind and flow
  choice, switching, image view, video view; the image and the video view are independent of each
  other once the switching exists
* the toolkit plays only some formats (for example H.264 in MP4); a medium it cannot play falls back
  to the placeholder like a broken image
* the media module of the toolkit may not be part of the build yet; adding it is checked at
  implementation (it is part of the toolkit, no new dependency by itself, to be confirmed)
* playback is stopped when the view or the medium is left (skill `fx-component-lifecycle`)
* a medium of an unknown extension counts as image and shows the placeholder as before
* a test video must be created by the project itself
* skills: `ui-styling`, `component`, `fx-component-lifecycle`, `icons`, `translation`, `testing`

## 8. Dependency Graph

```text
IP-01 (YAML and JSON files with data classes)
└── IP-03 (resource loading)
    └── IP-04 (user interface, also IP-02)

IP-02 (project file formats, independent, parallel to IP-01)
└── IP-04
```

## 9. Risks and Open Questions

Decided (by the request of the user):

* Flow-based system with exchangeable models; two base flows with fixed stages; the prompt optimization
  and the upscaling are implicit parts of the flow (not in the YAML file, switched off in the user
  interface)
* Concrete flows are YAML files starting with the key `image-flow` or `video-flow`; for now the only
  step type is the model step
* A model YAML file holds name, Hugging Face URL, further metadata and the classification `video`
  or `image` as an enum
* Every YAML file has a JSON Schema file and is mapped by Kotlin data classes
* Each flow type has its own main view; the medium selected decides the flow; for now the first flow
  found is used
* No backward compatibility of the data formats
* The gallery button of the prompt input is hidden for now and kept ready for later extensions
* Four steps in this order: YAML and JSON files with data classes, project file formats, resource
  loading, user interface

Assumptions taken in this plan (change them before IP-01 if wrong):

* The feature stops before running a flow: the execution of the steps against ComfyUI belongs to the
  rewritten FP-007
* A stage is a step (`type: model`, `model: <id>`), not a list of steps; a list is an extension of
  the format
* The YAML keys are kebab-case; the root key is the only top-level key, so the version lies below it
* The model file carries metadata and Hugging Face files only; the binding of a model to a ComfyUI
  workflow (workflow file, input targets, parameter fields) is added with the execution in FP-007 IP-01, by changing the
  formats in place
* The demonstration content belongs to IP-01 (it is the proof that the formats work); IP-03 only
  tests that it loads as a whole
* The catalog comes from the application resources; a directory of the user for own flows and
  models is a later extension, the loader is kept open for it
* The project file format is changed in place and keeps version 1; no older file has to be read
* A catalog error at the start is reported to the user in a dialog; the error dialogs of FP-004 do
  not exist yet, so the existing dialog base is used

Risks:

* The new dependencies (YAML, schema validation, possibly Kotlin support for Jackson) need the user's
  approval and a licence check; the approval is asked when IP-01 is executed
* Schema and data classes are two descriptions of one format; the consistency tests of IP-01 are the
  safeguard
* The demonstration content depends on facts that cannot be checked here (Hugging Face URLs,
  revisions, checksums, licences, gating of Krea 2, the video model)
* The child protection (FP-008) checks only the prompt and the input images; a video result is not
  analyzed (decided limit)
* IP-04 is the largest step; the toolkit plays few video formats and the media module may be missing
  in the build, so the video view may show the placeholder for many real files
* Moving nine Feature Plans behind this one leaves their derived implementation plans stale where
  they touch the flow concept; revising them is a large task
* The field set of `Medium` is fixed before the generation exists; FP-007 may need a correction,
  which is made in place again (no version, no migration)

Open questions:

* Which video model, which text model and which upscaling model serve as demonstration?
* Is `upscale` the right fourth value of `ModelType`, so that an upscaling model is told from a creation model? (assumption of this plan)
* Is the switch of the upscaling on by default like the one of the prompt optimization? (assumption of this plan)
* Should the models of the prompt optimization and the upscaling be selectable (settings of FP-011) instead of being the first model of their type?
* Is the name of the used flow enough in the main views, or does the user want to see the stages?
* Which view is shown for a medium that is neither image nor video (for example later audio)?
* Should the user directory for own flows and models come with this feature or later?

## 10. Feature Completion Criteria

* `lib/flow` builds, has no Java FX and no dependency on another application module
* Every YAML format has a JSON Schema file and a set of Kotlin data classes; both are checked
  against each other by a test
* A model file with the classification `image` or `video`, and a flow file starting with
  `image-flow` or `video-flow`, are read; a file that violates its schema, names an unknown model
  or uses a model of the wrong classification is rejected with the file and the reason
* The real catalog contains an image flow and a video flow with their models and validates
* A medium of the project file describes the flow run; the format version is unchanged
* Selecting an image medium shows the image main view with the first image flow; selecting a video
  medium shows the video main view with the first video flow
* The model combo box and the flow toggle button bar no longer exist
* The Feature Plans FP-004 to FP-012 follow this feature with correct numbers and cross references;
  their revision against the flow concept is a separate task
* The Gradle `build` passes; README, MkDocs, KDoc, the architecture rule and the CI pipeline describe
  the new module and the formats
