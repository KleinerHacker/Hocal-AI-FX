# Feature Plan: Generation Integration

## 1. Objective

Connect the main views to ComfyUI: the user sends the prompt, the application runs the active flow
(FP-003) stage by stage - prompt optimization, creation, upscaling (the first and the last are implicit parts of the flow and can be switched off) -
follows the progress and stores the final image or video in the history of the reference. While a
run lasts, a tile at the bottom right of the window shows the emerging image, the stage, a
percentage and a progress bar.

## 2. Current State

* FP-003 (planned) delivers `lib/flow` with the YAML model files and flow files, the `FlowCatalog`
  (first flow of a type), the image and the video main view with their prompt input, and the
  flow-run data of a `Medium` (flow, prompt, optimized prompt, stages with model and parameters, seed);
  the model file has no binding to a ComfyUI workflow yet
* FP-005 (planned) delivers `ComfyClient` (submit, history, view, upload, queue, interrupt) and
  `ComfyEventHook` (typed events, previews as bytes); workflows are opaque JSON trees there
* FP-006 (planned) installs and runs ComfyUI as a service; `ensureRunning()` starts it on the first
  communication and hands out the port
* FP-010 (planned) installs the model files and tells whether a model is installed
* FP-004 (planned) delivers a progress dialog and error dialogs; no tile or pop-up exists
* There is no workflow, no workflow builder and no run of a flow

## 3. Target State

* The model files of the catalog carry a `workflow` section: the ComfyUI workflow of the model
  (an unchanged API export), the targets of the inputs and the parameters
* A send button sits behind the prompt text box of both main views; sending needs a non-empty prompt,
  a selected reference and a flow whose models are all installed
* A send runs the flow: for every stage the application builds the workflow of the model of that
  stage, submits it, follows its events and passes the result on to the next stage
* A tile at the bottom right of the window shows the emerging preview image, the stage, the percent
  value of the whole run and a progress bar
* When the run ends, the final image or video is appended as the newest medium of the reference, with
  the flow-run data; the history list jumps to it
* Errors and cancellations are shown understandably and leave the project unchanged
* Further sends while a run is active wait in the queue of the application; the queue is shown below
  the tile

## 4. Requirements

### Functional Requirements

* Send button behind the prompt text box, accelerator `Ctrl+Enter`, disabled while the prompt is
  empty, no reference is selected, no project is open or a model of the flow is not installed (the models of the prompt optimization and of the upscaling only while their switches are on)
* Data of a send: the prompt, the flow (the first flow of the type of the main view, FP-003), the
  values of the editable parameters of its stages, the seed (a new random value at each send unless
  the user fixes it), the switches of the prompt optimization and of the upscaling
* Stages of a run, in this order; a stage that the flow does not have, or that is switched off, is skipped:
    * prompt optimization: input is the prompt, result is the optimized prompt (text); its model is
      the first model of the type `text` of the catalog (FP-003)
    * image creation or video creation: input is the prompt (the optimized one if there is one) and
      the seed, result is the image or the video
    * upscaling (image flow only, when switched on): input is the image of the creation, result is the upscaled image; its
      model is the first model of the type `upscale` of the catalog (FP-003)
    * the result of the last stage is the result of the run; results of earlier stages are not stored
* Every stage is one run of one ComfyUI workflow with an own `prompt_id`; images between stages are
  uploaded to ComfyUI by the application
* Queue: every send is captured at send time (prompt, flow, parameters, seed) and waits in the queue
  of the application; one run is active at a time; later changes of the selection do not affect a
  waiting run; the queue is held by the application because the next stage depends on the result of
  the previous one
* Models and flows are real lists: the flow comes from the catalog of FP-003, the state of its models
  from the installed check of FP-010
* A send starts ComfyUI on demand and waits for it; the tile shows "starting" meanwhile
* Parameter area of the prompt input: the editable parameters of the models of the flow, grouped by
  stage, preselected with their defaults; read-only parameters are shown disabled, constants are not
  shown
* Switches "optimize prompt" (both views) and "upscale" (image view) in the prompt input, on by default;
  each is disabled with a hint when the catalog has no model of its type (`text`, `upscale`); off skips
  the stage: the prompt goes unchanged to the creation, the image of the creation is the result
* Progress tile:
    * pop-up at the bottom right of the main window, follows the window, does not take the focus
    * left the preview image (latent preview of the running sampler), next to it the name of the
      stage and the percent value of the whole run, at the lower edge a progress bar
    * before the first preview a placeholder, after the end the final result, then the tile closes by
      itself after a short time; on error it stays until closed
    * a `x` button closes the tile; while the run lasts it is the same as cancelling the run
    * a click on the tile selects the result in all lists: folder in the tree, file in the file
      list, new medium in the history list, and shows the main view of its type
* Queue display, below the tile of the running job, space is scarce:
    * exactly one waiting job: one compact row (flow, start of the prompt, `x`)
    * two or more waiting jobs: collapsed to one summary line "N waiting"; a click expands the list
    * `x` on a row removes the waiting job from the queue; the expanded list can be collapsed again
* Percent value of the whole run: every stage that the flow has counts the same share; inside a
  stage it is derived from the sampler step events and the nodes of the workflow already done
* The result is appended with the flow-run data of FP-003 IP-02; no gallery image is used or
  stored: the base flows create from the prompt only and the gallery button is hidden (FP-003 IP-04)
* Closing or replacing the project while a run is active asks: wait, or discard the result

### Technical Requirements

* Building the workflow and following the run live in a JavaFX-free library (`lib/comfy`); the
  `workflow` section of the model file lives in `lib/flow` (schema, data classes, docs, tests)
* Events arrive on library threads; the UI takes them over with `Platform.runLater` and coalesces
  preview and progress updates
* Changes to the project only through the `ProjectManager`, on the FX thread
* Run data is held by the `ProjectManager`/view model only as long as needed; no workflow content
  and no prompt is logged
* A workflow of the catalog that contains a blocked node (`BlockedNodes` of FP-005, for example
  `GemmaAPITextEncode`) is rejected when the catalog is loaded; `lib/flow` receives the blocked
  types as a parameter and keeps no dependency on `lib/comfy`
* Follow the project rules: `ui-styling`, `component`, `dialog`, `window`, `fx-model`,
  `fx-component-lifecycle`, `icons`, `translation` (German through the `translator`), `testing`
* Tests run with fakes for `ComfyClient` and `ComfyEventHook`, no ComfyUI

## 5. Architecture

* `lib/flow`, extension of the model file (in place, FP-003 formats and schemas change with it):
    * `workflow`: `file` (workflow file in `catalog/workflows`, listed in the index), `inputs`
      (`prompt`, `seed`, `input-image` where the stage needs one, `model-files` with one target per
      file id of the model, each target written `"<node id>.<input name>"`), `output` (node of the
      result and its kind: text, image, video; a text result is the `ui` text of an output node such
      as the core node `PreviewAny`, read from `outputs.<node id>.text` of the history) and `parameters`
    * a parameter has `id`, `name`, `type` (`text`, `integer`, `number`, `enum`, `boolean`), `default`,
      the limits of its type (`min`, `max`, `step`, `values`), `mode` (`editable`, `read-only`,
      `constant`) and `target`
    * a step of a flow may preset parameter values (`parameters` of the step)
* `lib/comfy`, new package `workflow`: `WorkflowBuilder` writes the values of one stage (prompt,
  model files, seed, input image, parameters, constants) into a copy of the workflow of its model
* `lib/comfy`, new package `generation`: `GenerationService`:
    1. `ensureRunning()` of FP-006
    2. for each stage of the flow: upload of the input image (stage 3), build, submit; the
       `prompt_id` identifies the stage
    3. follow the events of this `prompt_id`: queued, running, progress in percent, preview bytes,
       finished, failed, cancelled
    4. on the end event read the history and take the result (text, or download of image or video)
  The run is a `GenerationJob` with an observable state for listeners (stage, percent, preview); no
  JavaFX types; the service holds all jobs (running and waiting) in the order of sending
* `app/ui`: the prompt input of both main views gets the send button and the parameter area; a view
  model hands the data to the service; `GenerationTile` and a tile host (overlay layer of the main
  window) show the jobs
* Result path: `GenerationJob` end -> view model on the FX thread -> `ProjectManager` appends the
  medium with the flow-run data -> history list selects it
* Data flow: send -> `GenerationService` -> `ComfyClient` / `ComfyEventHook` -> job state -> tile;
  end -> `ProjectManager`
* Persistence: only the appended medium and its flow-run data in the project file; no job is stored

## 6. Implementation Plan Overview

| ID    | Implementation Plan                | Objective                                                                    | Dependencies                          |
|-------|------------------------------------|------------------------------------------------------------------------------|---------------------------------------|
| IP-01 | Workflow Binding And Builder       | `workflow` section of the model file, blocked-node check, builder per stage  | FP-005 IP-03, FP-003 IP-01, IP-03     |
| IP-02 | Generation Service                 | Run of a flow stage by stage with job state, upload, submit, events, result  | IP-01, FP-005 IP-04, FP-006 IP-05     |
| IP-03 | Send Button And Prompt Submission  | Send button, parameter area, collected data, send lock, errors               | IP-02, FP-003 IP-04, FP-010 IP-01     |
| IP-04 | Progress Tile                      | Pop-up tile with preview, stage, percent and progress bar, tile host, queue  | IP-02, FP-003 IP-04                   |
| IP-05 | Result Storage In Project          | Append the result with flow-run data, selection, project change rules        | IP-02, FP-001 IP-07, FP-003 IP-02, IP-04 |

## 7. Implementation Plans

### IP-01: Workflow Binding And Builder

**Objective**

Bind every model of the catalog to its ComfyUI workflow and fill the workflow with the values of a stage.

**Scope**

* the `workflow` section of the model file and the `parameters` of a flow step: schema, data classes,
  consistency test, docs page of FP-003 (final names are decided here)
* the workflow files in `catalog/workflows`, the index lists them; the demonstration models of FP-003
  get their `workflow` section and their workflow files
* validation on load: every target points to an existing node and input of the workflow, the
  required inputs of the stage kind are present, the default fits the type and the limits, parameter
  ids are unique, the workflow contains no blocked node (the loader receives the blocked types)
* `WorkflowBuilder`: writes the values of one stage into a copy of the workflow of its model
* installed-model check: names of the model files read from `/object_info` through the facade,
  compared with the model
* validation against the server: the targets point to nodes known to the server
* not: running a stage, user interface

**Affected Areas**

* `lib/flow` (schemas, data classes, loader, resources), `lib/comfy` package `workflow`, tests, docs

**Dependencies**

FP-005 IP-03, FP-003 IP-01 and IP-03.

**Expected Result**

* the builder returns a ready workflow JSON for a stage and a set of values; a catalog with a wrong
  target or a blocked node is rejected with the file and the field

**Technical Considerations**

* the builder works on a copy; the workflow of the catalog is never changed
* the workflow is an unchanged export that runs in ComfyUI as it is; no placeholders, no names
* workflows are written by the project itself; they are not copied from ComfyUI examples (licence)
* a workflow that cannot be verified by a run stays marked as unverified until IP-02 runs it
* the used seed and the values of the editable parameters go into the flow-run data (FP-003 IP-02)

### IP-02: Generation Service

**Objective**

Run one flow from send to result and report its state.

**Scope**

* `GenerationService` and `GenerationJob` as described in the architecture
* state: preparing, starting service, waiting (position in the queue), running with stage and percent,
  finished, failed, cancelled
* the stage sequence: optimization (when switched on), creation, upscaling (image flow, when switched on); the result of a
  stage becomes the input of the next one (text, or an image uploaded to ComfyUI)
* several jobs at once; the list of jobs is observable; waiting jobs are removed from the queue of
  the application
* percent: every stage the same share, inside a stage the sampler step progress plus the share of
  finished nodes, cached nodes counted as done
* preview bytes as latest preview of the job; coalescing is up to the UI
* cancel through `interrupt` of the running stage and removal from the queue
* result after the last stage: text is the optimized prompt, image or video is downloaded; typed
  errors from FP-005; the failed stage is named in the error
* not: user interface, storage in the project

**Affected Areas**

* `lib/comfy` package `generation`

**Dependencies**

IP-01, FP-005 IP-04, FP-006 IP-05.

**Expected Result**

* a run reports its whole life to listeners; the result bytes and the data of every stage are
  available at its end

**Technical Considerations**

* correlation by `prompt_id`; events can arrive before `submit` has returned, so they are buffered
* previews only arrive when the server is started with a preview method; FP-006 IP-05 starts it
  with `--preview-method auto`; without it the job reports no previews
* a lost WebSocket during a stage: the job queries the history to find out the end
* a restart of the service drops its queue; the jobs are then marked as cancelled
* a text result is read from `outputs.<node id>.text` of the history of the stage; to be confirmed with a real run

### IP-03: Send Button And Prompt Submission

**Objective**

Let the user start a run from the prompt input part of both main views.

**Scope**

* send button behind the prompt text box and the accelerator `Ctrl+Enter`
* enabling rules: non-empty prompt, selected reference, open project, all models of the flow installed
  (installed check of FP-010 IP-01); a send stays possible while runs are active and while the
  service starts; a hint says which model is missing
* parameter area built from the parameters of the stages of the flow: editable ones as input by
  their type with the defaults, read-only ones disabled, constants not shown
* switches for the prompt optimization and the upscaling, on by default, off skips the stage
* collect the data and hand it to the `GenerationService`; text box stays filled, send does not clear
* error dialogs for a failed send (service not available, rejected workflow, no connection)
* not: tile, storage

**Affected Areas**

* `app/ui` prompt input of both main views and its view models, message bundles (German through
  the `translator`), icon for the send button if needed

**Dependencies**

IP-02, FP-003 IP-04, FP-010 IP-01.

**Expected Result**

* a click on send or `Ctrl+Enter` starts a run with all data

**Technical Considerations**

* the send button of FP-002 exists with a handler without implementation; this plan connects it
* the gallery button is hidden by FP-003 IP-04; no image is sent
* skills: `component`, `ui-styling`, `fx-component-lifecycle`, `icons`, `translation`

### IP-04: Progress Tile

**Objective**

Show the progress of a run as a tile at the bottom right.

**Scope**

* `GenerationTile`: preview image left, stage name and percent next to it, progress bar at the lower edge
* tile host: an overlay layer of the main window, bottom right: the tile of the running job and
  below it the queue rows
* queue display: one waiting job as a row, from two waiting jobs one collapsed summary line that
  expands on click; `x` removes a waiting job
* states: starting, running, finished (final result, closes after a delay), failed (stays), cancelled
* `x` button: cancels a running job, otherwise only closes the tile
* click on the tile selects reference and result in the tree, the file list and the history list and
  shows the main view of the result type
* update coalescing so previews do not flood the FX thread
* not: send button, storing the result

**Affected Areas**

* `app/ui`: tile component, host in the main window, view model, message bundles

**Dependencies**

IP-02, FP-003 IP-04 (main window with the exchangeable main views).

**Expected Result**

* a running job shows a live tile; waiting jobs are shown as one row or one collapsed line; a
  finished job closes it by itself after a delay (the delay is a setting of FP-011 IP-07, default 5 s)

**Technical Considerations**

* overlay layer in the window instead of a separate `Popup` window: it follows the window and
  needs no extra focus handling; an own pop-up window is the alternative
* the tile does not take the focus and does not block the window
* the final result of a video run is shown as the video icon, not as playback
* skills: `component`, `ui-styling`, `fx-component-lifecycle`, `translation`

### IP-05: Result Storage In Project

**Objective**

Bring the finished image or video into the project history.

**Scope**

* on the end of a job: append the result as newest medium of the reference through the
  `ProjectManager`, with the flow-run data of FP-003 IP-02 (flow, prompt, optimized prompt, stages
  with model and the values of the editable parameters, seed)
* the history list selects the new medium; the file list preview shows it as latest; the main view
  of the type of the result is shown
* the project is `dirty` afterwards
* project closed, replaced or another one opened while jobs are active or waiting: ask once for all
  of them, then wait or discard
* every result goes to the reference captured at send time
* result for a reference that no longer exists is discarded with a message
* not: intermediate results in the history, deleting media

**Affected Areas**

* `app/ui` view models, `ProjectManager` use, `lib/fx-model` if the append needs an addition

**Dependencies**

IP-02, FP-001 IP-07, FP-003 IP-02, FP-003 IP-04.

**Expected Result**

* a finished run shows up as the latest history entry without further action

**Technical Considerations**

* the medium file extension follows the result file of ComfyUI
* the selection jump only happens when the user still looks at the same reference
* an overflow beyond `999` media is a typed error that the user sees

## 8. Dependency Graph

```text
FP-005 IP-03, FP-003 IP-01, IP-03
└── IP-01
    └── IP-02 (also FP-005 IP-04, FP-006 IP-05)
        ├── IP-03 (also FP-003 IP-04, FP-010 IP-01)
        ├── IP-04 (also FP-003 IP-04)
        └── IP-05 (also FP-001 IP-07, FP-003 IP-02, IP-04)
```

## 9. Risks and Open Questions

Risks:

* Latent previews appear only when ComfyUI runs with a preview method; FP-006 IP-05 must start it
  that way, and a preview is a rough picture and sometimes missing
* The percent value of a workflow with several samplers or cached nodes is only an estimate; the
  equal share per stage is a rough estimate as well (an upscaling is much shorter than a creation)
* Workflows depend on installed models and nodes; a missing model gives a node error
* Many preview frames can flood the FX thread; coalescing is required
* A restart of the service drops the queue; the confirmation of FP-006 IP-07 has to name the number
  of running and waiting jobs
* A run lasts minutes; the project may change meanwhile; the rules of IP-05 have to be strict
* The text of a prompt optimization is read from `outputs.<node id>.text` of the history; this was
  checked against the documentation and the source of ComfyUI (output node `PreviewAny`, its `ui`
  result is stored in the history without a frontend), but not with a real run; the core node
  `TextGenerate` is marked deprecated in the source, `TextGenerateLTX2Prompt` exists for LTX video
  prompts; both need a text encoder model, classified `text` (FP-003)
* The workflows of the demonstration models cannot be verified without a real ComfyUI and the model
  files; a wrong workflow fails only at the first real run
* The `workflow` section changes the model file after FP-003 has delivered it; both plans change the
  same schemas, which is made in place

Decided:

* The queue is held by the application; every stage is one run of one workflow
* The input of a creation is the prompt only; the gallery button is hidden for now (FP-003 IP-04) and
  kept ready for later extensions
* A prompt optimization is a model workflow that ends in a text output node of ComfyUI (core node
  `PreviewAny`); the application reads its text from the history; no custom nodes
* Every stage has the same share of the percent value of a run
* The queue is shown below the tile: one waiting job as a row, from two collapsed to one line
* The tile closes after a delay; a click on it selects reference and result in all lists
* The tile is an overlay layer of the main window with a `x` that cancels a running job
* The flow is the first flow of the type of the main view (FP-003); there is no flow choice
* Only the result of the last stage is stored

Open questions:

* The length of the closing delay of the tile; chosen at implementation of IP-04

## 10. Feature Completion Criteria

* Send button and `Ctrl+Enter` run the flow of the main view with the prompt, the seed and the parameters
* The stages of the flow run one after the other; the result of one is the input of the next
* A prompt optimization delivers the optimized prompt as text through its ComfyUI workflow
* The prompt optimization and the upscaling are on by default and can be switched off per send; switched off, their models need not be installed
* A flow whose models are not all installed cannot be sent; the hint says which model is missing
* The tile shows preview, stage, percent and progress bar while the run lasts; `x` cancels the run;
  after the end it closes by itself, a click selects the result in all lists
* The result is the newest medium of the reference with the flow-run data in the project file
* A failed or cancelled run shows an understandable message and leaves the project unchanged
* Several sends form a queue; it is shown collapsed from two waiting jobs and can be expanded;
  waiting jobs can be removed
* A catalog workflow with a blocked node is rejected when the catalog is loaded
* ComfyUI is started on demand by the first send; no function needs a manual start
* Changing the project during a run follows the agreed rules; no result is lost silently
* Tests run with fakes; the Gradle `build` passes; README, KDoc and the CI pipeline are up to date
