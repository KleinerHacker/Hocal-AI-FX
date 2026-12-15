# Feature Plan: Model Management

## 1. Objective

Let the user install and remove the model files of the catalog and give Claude a repeatable way to
extend the catalog. The catalog itself (YAML model files and flow files, JSON Schemas, Kotlin data
classes, loading) is delivered by FP-003. This feature adds, on top of it:

* the download of the model files from Hugging Face into the ComfyUI installation, on demand, and
  their removal
* a model list in the main window that shows all models of the catalog with their state, with a
  download button or a delete button per model, and a download indicator
* a skill, an agent and two commands for Claude that guide the integration of a new model and of a
  new flow into the catalog

## 2. Current State

* FP-003 (planned) delivers `lib/flow` with `ModelDefinition` (name, id, type `image` / `video`,
  Hugging Face URL, pinned revision, files with target directory, SHA-256 and size, licence), the
  flows, the `FlowCatalog` and two demonstration flows with their models; there is no download
* FP-006 (planned) installs ComfyUI and delivers the verified download with progress, resume and
  checksum (`lib/comfy-runtime`, IP-02) and the data directory layout (IP-01); it leaves the model
  files to this feature
* FP-007 (planned) runs a flow stage by stage; every model step needs the files of its model; the
  send is blocked while a model of the flow is not installed
* FP-004 (planned) delivers the menu structure and the progress and error dialogs
* `.claude/rules/architecture.md` lists the libraries; there is no model list, no installer, no
  skill, agent or command for the catalog

## 3. Target State

* `ModelInstaller` in `lib/comfy-runtime`: installed check without a running service, download with
  progress, cancel and resume, verification of size and checksum, removal
* A model list in the main window (opened from a menu entry) that shows all models with their type,
  size, licence with link, Hugging Face link and state (not installed, downloading with progress,
  installed); a download button or a delete button per model
* A compact download indicator at the top right of the window (right end of the menu bar)
* Models are downloaded only on demand, after the user has seen the licence; never automatically
  and never all at once
* A flow whose models are not all installed is shown as not usable; the send is blocked and the
  user is pointed to the list
* Skill `ai-model`, agent `ai-model-integrator` and commands `/add-model` and `/add-flow` lead
  through the integration of a new model and of a new flow into the YAML catalog

## 4. Requirements

### Functional Requirements

* Model list in the main window (opened from a menu entry; a flow that cannot be used because of a
  missing model offers it as a hint):
    * one row per model of the catalog: name, type, size, licence with link, Hugging Face link, state
    * state: not installed, downloading with progress, installed
    * a download button for a model that is not installed, a delete button for an installed one
    * nothing is downloaded automatically and not at the start of the application
    * several models can download at the same time; each row shows its own progress and a cancel button
    * a compact download indicator at the top right of the window (right end of the menu bar) shows
      only the total state: a circle with the summed progress in percent inside it, and the number of
      running downloads; a click opens the model list; it does not use the bottom right corner,
      which belongs to the generation tile and the queue
* Download:
    * the files are fetched from the pinned revision on Hugging Face into their target directories of
      the ComfyUI installation, with progress, cancel, resume and verification of the checksums
    * before the download the user sees name, size, licence and its link and agrees
    * an installed model (all files present with the right size) is detected without a running service
    * a failed or cancelled download leaves no partial file in the model directories
* Delete: removes all files of the model after a confirmation; refused while a generation uses the model
* A send with a flow that has a model which is not installed is not possible; the user is pointed
  to the model list
* The Hugging Face URL is shown as a link where models are listed
* Integration tooling for Claude (files under `.claude`):
    * skill `ai-model`: the rules of the model files and flow files of the catalog, the two procedures
      (new model, new flow), loaded before a file under the catalog resources of `lib/flow` is
      created or changed
    * agent `ai-model-integrator`: carries out one of the two procedures after the user named the
      model or the flow and the sources
    * commands `/add-model` and `/add-flow`: entry points that load the skill and start the agent
    * the procedures name the steps in a fixed order: source and licence check, files with checksums,
      model file with its workflow section, flow file, index entry, catalog test, documentation; the
      agent asks the user for every fact it cannot verify and never invents a URL, revision,
      checksum or node binding

### Technical Requirements

* The download lives in `lib/comfy-runtime` (it knows the directories) and reuses the download of
  FP-006 IP-02; `lib/flow` opens no connection
* The installer reads the model files of `lib/flow` (`ModelDefinition`); it does not duplicate them
* Gated models that need a Hugging Face login are not supported; no token is stored
* Tests need no network and no ComfyUI; the download is tested with WireMock
* Skills before work: `ci-pipeline`, `project-docs`, `testing`; for the user interface `component`,
  `dialog`, `ui-styling`, `fx-component-lifecycle`, `translation`
* The tooling changes only resources and tests of `lib/flow` and documentation, no production code

## 5. Architecture

* `lib/comfy-runtime`, package `models`: `ModelInstaller` - target paths, installed check, download
  with verification through the download of FP-006 IP-02, removal of partial files, deletion of a
  model
* `app/ui`: the model list as a self-contained component (so FP-011 can place it in the settings
  dialog), the download indicator, the confirmation and error dialogs
* `.claude`: skill `ai-model`, agent `ai-model-integrator`, commands `add-model` and `add-flow`
* Data flow: catalog (`ModelDefinition`) -> `ModelInstaller` -> Hugging Face -> model directories of
  ComfyUI; `ModelInstaller` state -> model list, indicator and send lock
* Persistence: none; the state is read from the files

## 6. Implementation Plan Overview

| ID    | Implementation Plan                | Objective                                                                 | Dependencies                                    |
|-------|------------------------------------|---------------------------------------------------------------------------|-------------------------------------------------|
| IP-01 | Model Download And Removal         | Download and verify the model files, installed check, delete, partial cleanup | FP-003 IP-03, FP-006 IP-01, IP-02, IP-04        |
| IP-02 | Model Management List              | List of all models in the main window with download and delete buttons    | IP-01, FP-003 IP-04, FP-004 IP-02, IP-04        |
| IP-03 | Model And Flow Integration Tooling | Skill, agent and commands to add a model or a flow to the catalog         | FP-003 IP-01, IP-03, FP-007 IP-01               |

## 7. Implementation Plans

### IP-01: Model Download And Removal

**Objective**

Fetch the files of a model from Hugging Face into the ComfyUI installation and remove them again.

**Scope**

* `ModelInstaller` in `lib/comfy-runtime`: target paths per file, installed check
* download of every file from the pinned revision with progress, cancel and resume
* several models download at the same time, one download per model; the same model cannot start twice;
  the number of parallel downloads is not limited for now; FP-011 IP-06 adds an optional slot limit
  with the state "waiting", so the download takes a slot count as a parameter
* verification of size and SHA-256 before a file is moved into place
* partial files lie in a temporary area of the data directory, so a resume is possible and the model
  directories never contain a partial file; they are removed after a cancel; free disk space is
  checked first and counts the running downloads
* deletion of an installed model (all its files)
* typed errors: not reachable, not found, gated or refused, checksum mismatch, disk full
* not: user interface, gated models with a token

**Affected Areas**

* `lib/comfy-runtime` package `models`, tests with WireMock

**Dependencies**

FP-003 IP-03 (catalog), FP-006 IP-01, IP-02 and IP-04 (the ComfyUI directory exists).

**Expected Result**

* a model is installed verified or not at all; an installed model is detected without a running service

**Technical Considerations**

* the files are several gigabytes; resume and cancel matter
* the redirect of Hugging Face to its file host is followed by the HTTP client; only `https`
* a model is installed only when all its files are there; a half-installed model counts as not installed
* a model file may be used by several flows; deleting it makes every flow that uses it unusable
* whether ComfyUI sees new files without a restart is to be checked at implementation

### IP-02: Model Management List

**Objective**

Let the user see all models and install or remove them from the main window.

**Scope**

* a model list opened from a menu entry of the main window; a flow that cannot be used because of a
  missing model offers it as a hint at the send button
* one row per model: name, type, size, licence link, Hugging Face link, state
* download button for a model that is not installed, delete button for an installed one
* before the download a dialog with name, size and licence; the user agrees; then progress with cancel
* delete with a confirmation; refused while a generation uses the model
* several downloads at once, each with progress and cancel in its row
* download indicator at the top right of the window: a circle with the summed progress in percent
  inside it and the number of running downloads next to it, nothing more; a click opens the model list
* leaving the application while downloads run asks: cancel them and leave, or wait
* error dialogs with the reason and a retry
* not: gated models, download at the start of the application, download of all models

**Affected Areas**

* `app/ui` dialog or view for the list, main window menu, hint of the prompt input, view models,
  message bundles (German through the `translator`)

**Dependencies**

IP-01, FP-003 IP-04 (main views), FP-004 IP-02 (menu structure), FP-004 IP-04 (progress and error
dialogs).

**Expected Result**

* the user installs the models of a flow on demand with consent, uses the flow and can remove the
  models again

**Technical Considerations**

* the licence is only shown, the application does not interpret it
* the indicator is part of the main window layout next to the menu bar; it needs no icon (a progress
  circle and text), and it is hidden while no download runs
* the summed progress is the sum of the downloaded bytes over the sum of the sizes of all running
  downloads; the circle may be a JavaFX `ProgressIndicator`, which shows the percentage inside by
  default (to be checked)
* the progress of a row follows the model state through a view model; updates are coalesced
* the model list is a menu entry first; FP-011 IP-06 moves it into a settings dialog, so the list is
  a self-contained component that can be placed in another window
* the menu entry carries no icon (icons are only planned for the File menu)
* skills: `dialog`, `component`, `ui-styling`, `fx-component-lifecycle`, `translation`

### IP-03: Model And Flow Integration Tooling

**Objective**

Give Claude a repeatable way to add a new model, or a new flow, to the catalog.

**Scope**

* skill `ai-model`: rules for ids and file names of the catalog, both procedures as ordered steps,
  the list of facts that must be verified by hand
* agent `ai-model-integrator`: runs a procedure, writes the files, runs the catalog test, reports
  what is verified and what is not
* commands `/add-model` and `/add-flow` as entry points with arguments
* procedure for a new model: licence and gating check, repository, pinned revision, files with
  target directory, size and checksum, model file with its `workflow` section (workflow file as an
  unchanged ComfyUI export, input targets, parameters), index entry
* procedure for a new flow: flow file with the root key `image-flow` or `video-flow`, the stages
  with models of the matching type, index entry
* the demonstration content of FP-003 IP-01 serves as the worked example
* the procedure for a new model checks that the workflow contains no blocked node and says so in the
  report
* not: changes of production code, download or run of a model, adding gated models

**Affected Areas**

* `.claude/skills/ai-model`, `.claude/agents`, `.claude/commands`, `.claude/CLAUDE.md` (skill list)

**Dependencies**

FP-003 IP-01 and IP-03 (format, rules and checks), FP-007 IP-01 (the `workflow` section of the
model file).

**Expected Result**

* `/add-model` and `/add-flow` lead through the steps; the result loads and validates in the catalog test

**Technical Considerations**

* the skill repeats no rule of the format twice: it points to the KDoc, the schemas and the docs
  page of FP-003 IP-01
* the agent does not touch the network where the project rules forbid it; checksums are computed
  only from files the user provides or downloads, and are otherwise requested from the user
* every new model or flow ends with the catalog test and the documentation check

## 8. Dependency Graph

```text
FP-003 IP-03 (catalog), FP-006 IP-01, IP-02, IP-04
└── IP-01
    └── IP-02 (also FP-003 IP-04, FP-004 IP-02, IP-04)

FP-003 IP-01, IP-03, FP-007 IP-01
└── IP-03 (independent of IP-01 and IP-02)
```

## 9. Risks and Open Questions

Decided:

* The catalog (format, loader, demonstration content) belongs to FP-003; this feature uses it
* The download from Hugging Face happens in the main window, only on demand by the user and never
  automatically; no model is downloaded at the start of the application
* A model list with a download button or a delete button per model
* Several downloads can run at the same time, not limited for now; the progress is shown in the rows of
  the list and in an indicator at the top right of the window (circle with percent inside and the
  number of downloads), never in the bottom right corner (generation tile, queue)
* A skill, an agent and two commands cover the integration of a new model and of a new flow; they
  are the last step of this feature (IP-03)
* The model list is a menu entry first and moves into the settings dialog in FP-011 IP-06

Risks:

* The files are several gigabytes; disk space, bandwidth and interrupted downloads
* The Hugging Face URL, revision and checksums cannot be verified without network; a wrong entry
  fails only at the first download
* A model used by several flows: a deletion has a wide effect; the delete confirmation names the flows
* FP-007 IP-01 changes the model file (the `workflow` section) after FP-003 has delivered it; the
  tooling follows the final format
* Whether ComfyUI sees new files without a restart is not checked yet

Open questions:

* Own models added by the user later (a second source next to the resources); the loader of
  FP-003 is kept open for more sources but this is not part of this feature

## 10. Feature Completion Criteria

* A model of the catalog is downloaded verified by checksum after the user agreed, and can be removed
* Nothing is downloaded without a click of the user; a partial or cancelled download leaves nothing
  in the model directories
* The model list shows all models with their state; a model that is not installed is shown as such
  and a flow that needs it cannot be sent
* Several downloads run in parallel; the rows and the indicator at the top right show their progress
* The skill, the agent and the commands exist; a new model and a new flow can be added with them and
  pass the catalog test
* The Gradle `build` passes; README, KDoc and the CI pipeline are up to date
