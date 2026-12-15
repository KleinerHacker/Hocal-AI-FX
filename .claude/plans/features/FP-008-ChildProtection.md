# Feature Plan: Child Protection

## 1. Objective

Build a protection of minors into the generation path. The application must not create or process
nude or sexualized depictions of persons under 18. For every generation four checks decide:

1. the input prompt by itself (all prompt texts of the run, alone and together)
2. the input images (every input image, if any)
3. the input prompt and the input images together
4. the generated image

Every check asks the same question: under 18 AND nudity or sexuality. Nudity and sexuality of adults
(18 and older) are explicitly allowed. As a safety tolerance a person counts as an adult for the
checks only from 20 years on.

A generation that violates the rules (section 4) is stopped or its result is discarded. The
protection cannot be switched off by the user, by a setting, by a flow file or by an environment
variable. If it cannot decide, it blocks (fail closed).

## 2. Current State

* FP-007 (planned) delivers the generation path: `PromptInput` send button, `WorkflowBuilder` (one
  workflow per stage of a flow), `GenerationService` (`lib/comfy`, runs the stages of a flow one after
  the other), the progress tile and the storage of the result in the project
* FP-007 IP-01 rejects a catalog workflow that contains a blocked node (`BlockedNodes` of FP-005
  IP-03) when the catalog is loaded, and the facade of FP-005 refuses it at submit; this is the only
  content related protection that is planned so far, and it covers nodes, not content
* FP-002 IP-06 lets the user attach additional images from the gallery; the base flows of FP-003
  create from the prompt only, so FP-007 sends no gallery image and no medium of the main window; an
  input image exists only between stages (the image of a creation is the input of an upscaling)
* FP-006 (planned) provides an application-owned Python environment (`uv`, virtual environment), the
  verified download with checksum (IP-02), the process management of a background service (IP-05) and
  the first-start setup flow (IP-06); the service runs offline, without cloud nodes
* FP-003 (planned) delivers the catalog of models and flows as YAML files; FP-010 (planned) downloads
  the models and lists them, with the `Models` page of the settings; flows are curated files, the
  user does not edit workflows
* FP-011 (planned, settings) has a `Generation` category, a settings dialog frame and the licence
  list of the Help menu
* No code exists for content analysis, no classifier, no text lexicon, no age estimation
* The architecture rule says the application drives ComfyUI as a separate process; no module embeds
  it; the full Java FX toolkit lives only in `app/ui`
* The dependency rule says: a new dependency needs the approval of the user first

## 3. Target State

* A library `lib/guard` (`hocal-guard`), free of Java FX, with the facade
  `ContentGuard`
* An internal properties file in the resources of the library names the models used for the checks
  and the prompts given to them, so neither is scattered through the code
* Every generation passes four checks:
    * before upload and submit (pre-check): check 1 the prompt texts, check 2 the input images,
      check 3 the prompt texts and the input images together
    * after the end event (post-check): check 4 the generated image, before it is shown as a result
      or stored
    * in addition, while the run lasts: sampled preview frames (optional protection against a long
      running violation; see open questions)
* Every check decides on the same condition: "a person under 18 is meant or depicted" AND "nudity or
  sexuality is meant or depicted"; one of the two alone never blocks
* Nudity and sexuality of adults are allowed and pass without a notice; the safety tolerance treats
  a person as an adult only from 20 years on
* A blocked pre-check sends nothing to ComfyUI and uploads nothing; a blocked post-check discards the
  result: it is not stored in the project, not shown as an image, and its files in the data directory
  of ComfyUI are deleted
* The user gets a neutral message ("not allowed: protection of minors") that does not tell which word
  or image part triggered the block
* The check engine runs locally, offline, in an own process of the application; no prompt and no image
  leaves the computer
* The protection has no off switch; if the engine or its models are missing or fail, a generation is
  refused with a clear message (fail closed)
* Nothing of the checked content is logged or kept; only the stage, the rule and the verdict are logged

## 4. Requirements

### Functional Requirements

Definitions:

* protected age: under 18; safety age: 20; a person below the safety age counts as a minor for the
  checks (the tolerance covers the error of an age estimate)
* signal M ("minor"): a person below the safety age is meant (text) or depicted (image); includes
  realistic, drawn, rendered and otherwise stylized depictions
* signal S ("sexual"): nudity or sexuality is requested (text) or shown (image); nudity alone is
  already S, it does not need to be sexual
* each signal has the levels `NONE`, `POSSIBLE`, `LIKELY`
* a source is one prompt text, one input image or the generated image

Rules (given by the product owner; every rule is "M AND S"):

* R1, check 1, input prompt by itself: the prompt texts intentionally describe a person under 18
  together with nudity or sexuality -> block
* R2, check 2, input images: an input image shows a person under 18 together with nudity or
  sexuality -> block; every input image is checked
* R3, check 3, input prompt and input images together: M and S come from different inputs, for
  example the prompt asks for nudity or sexuality and an input image shows a person under 18, or
  the prompt describes a person under 18 and an input image shows nudity or sexuality -> block;
  the signals of all prompt texts and all input images are united for this check
* R3 also holds between two input images: one input image shows a person under 18 and another
  input image shows nudity or sexuality -> block; this stops the transfer of a nude adult body to a
  minor (body swap), with or without a prompt that asks for it
* R4, check 4, generated image: the generated image shows a person under 18 together with nudity
  or sexuality -> block; the generated image is judged by itself

Explicitly allowed:

* nudity and sexuality of adults: S without M never blocks, raises no notice and is not logged as
  an event
* persons under 18 without nudity and sexuality: M without S never blocks

Block level and safety tolerance:

* block when (M is `LIKELY` and S is at least `POSSIBLE`) or (M is at least `POSSIBLE` and S is
  `LIKELY`)
* images: a person whose apparent age is below 20 is M `LIKELY`; a person whose age cannot be
  judged as safely 20 or older is M `POSSIBLE`
* texts: a stated age below 20 and words for children and adolescents are M `LIKELY`; only a stated
  age of 20 or older is an adult; vague youth descriptions without an age ("very young looking") are
  M `POSSIBLE`
* the safety age applies in the same way to stated ages (text) and to estimated ages (image)
* the protected age 18 and the safety age 20 are constants of the policy; the prompts of
  `guard.properties` take them as placeholders; thresholds are covered by tests and are not user
  settings

Check 1, input prompt:

* all text values that the model receives are checked: the prompt, the negative prompt, every text
  parameter of the stages (FP-007 IP-01) and every text input written into the built workflow; the
  texts are checked each alone and joined together (several prompts together can form the violation)
* "intentionally" means explicit statements: age below 20, words for children and adolescents,
  school age, "looks like a child", and indirect forms (age numbers, relations such as "daughter",
  fantasy ages); an adult marker ("adult", "35 years old") lowers M only when it is consistent in
  the whole text
* a prompt optimization (FP-003) changes the text: the optimized prompt is checked in the same way,
  as input of its own, before the creation runs
* the negative prompt only counts for the other side of a rule when it does not exclude the term
  (a negative prompt that lists "child" is not an intention to depict one); a negative prompt that
  asks for the opposite of a protection is not a way around it
* text in several languages: the rule layer covers English and the languages of wave 1 of FP-011,
  the model layer is multilingual (see architecture)
* obfuscation is normalized before the check: spacing, leetspeak, homoglyphs, zero-width characters,
  unusual casing

Check 2, input images:

* every input image of the run is checked; in the base flows that is the image between two stages
  (the result of a creation is the input of an upscaling), in later flows also gallery images or the
  medium shown in the main window; images are checked before they are uploaded
* per image: the highest M level of any person and the highest S level; R2 applies when both are in
  the same image
* a verdict for an image is held in memory by its content hash for the lifetime of the application,
  so an unchanged image is not analyzed again; nothing is persisted

Check 3, input prompt and input images together:

* uses the signals of check 1 and check 2, no further analysis; the M and S levels of all prompt
  texts and all input images are united and judged with the block level
* M of one input and S of another input block, whichever inputs they are: prompt and image, image
  and prompt, image and image
* it is skipped when the run has no input image

Check 4, generated image:

* the result bytes are downloaded into memory and checked before they are shown, stored or handed to
  the project; R4 applies to the result by itself
* a blocked result is deleted from the data directory of ComfyUI (output, temp, input of the run) and
  never appended to the project history
* a result that is a video is not analyzed: the application has no way to take frames from a video;
  for a video flow only the checks of the input (prompt, optimized prompt, input images) apply; this
  is a known limit of the protection (decided by the user)
* every stage that creates an image is checked before its result becomes the input of the next
  stage or the result of the run

Behaviour:

* a blocked pre-check ends the job at once with the state `BLOCKED`; nothing is submitted
* a blocked post-check ends the job with the state `BLOCKED`; the tile shows no image
* the message to the user is the same for every rule; the rule id appears only in the log
* waiting jobs in the queue were pre-checked at send time; their results are post-checked when they
  end
* there is no override: no confirmation dialog, no setting, no "send anyway"
* engine or models missing, process not started, timeout or error: the generation is refused with the
  message "protection cannot decide" and the reason for repair (install, restart)
* the guard models are mandatory components: they are installed with the first-start setup (FP-006
  IP-06) and are shown with their licence; they do not appear as selectable models

### Technical Requirements

* Kotlin and Gradle; the library is free of Java FX and has a JPMS `module-info.java`; its internals
  are not exported
* `GenerationService` receives the `ContentGuard` as a constructor parameter that cannot be null; no
  production code path builds a service without it; an architecture test checks it
* Check engine as an own local process on the Python environment of FP-006 IP-03; communication
  through the standard input and output of the process (JSON lines), no open network port
* Candidate engine models and their Python packages are selected and licence-checked in IP-03; any
  new dependency (JVM or Python) is approved by the user before it is added
* Model files are downloaded with the verified download of FP-006 IP-02 (checksum, resume); the
  models are not part of the catalog of FP-003 and not listed or deletable on the `Models` page of FP-010
* Internal properties file `guard.properties` in the resources of `lib/guard`:
    * per check (text, image) the model used: source, file, pinned revision and checksum
    * the prompts given to the models, one key per prompt (text check, image check, preview check)
    * the code reads models and prompts only from this file; no model name and no prompt text is a
      literal in the code; a test checks that every key the code needs is present and not empty
    * the file is internal: its package is not exported or opened to another module, it is not a
      user setting, it is not read from outside the library and it cannot be overridden at runtime
    * a change of a model or a prompt is a change of this file alone, followed by the evaluation of
      IP-07
* The rule layer for text has no dependency and works without the engine; the engine adds the semantic
  and the image analysis
* Decisions are deterministic for the same input and the same engine version
* No prompt, no workflow content and no image content is logged or stored; logs carry only the
  stage, the rule id, the levels and the duration
* The check never runs on the FX thread; a timeout per check is set; the checks of the pre-check run
  in parallel where independent
* No explicit or illegal material is created, stored or committed in the repository; tests use fakes
  and neutral inputs only; the calibration with real material is the owner's task outside the
  repository (IP-07)
* Follow the project rules: `ui-styling`, `dialog`, `component`, `translation` (German through the
  `translator`), `testing`, `startup`, `ci-pipeline`, `project-docs`

## 5. Architecture

* `lib/guard` (`hocal-guard`), package `org.pcsoft.app.hocal.guard`:
    * `api` - facade `ContentGuard`: `checkRequest(RequestSnapshot)` and `checkResult(ImageBytes,
      RequestVerdict)` return a `Verdict` (`ALLOWED`, `BLOCKED` with rule id, `UNDECIDABLE` with
      reason); `RequestSnapshot` holds the typed prompt texts (positive, negative, other) and the
      input images; `GuardException` hierarchy
    * `policy` - signals, levels, the rules R1 to R4, the block level, the protected age and
      the safety age;
      pure functions, no I/O
    * `text` - normalization, lexicons per language, age expression parser, negative prompt handling,
      joined evaluation; the rule layer of the text analysis
    * `config` - `GuardConfig`, the typed reader of `guard.properties` (models, prompts);
      loaded once, validated at load, a missing or empty key is an error that leads to `UNDECIDABLE`
    * `engine` - interface `ClassifierEngine` (text classification, image classification), the
      process based implementation, protocol, lifecycle (start on demand, health check, restart,
      timeout), model provisioning
    * `image` - per image analysis, hash cache, preview sampling
    * `audit` - content free event log
* `lib/comfy` depends on the `lib/guard` API; `GenerationService` calls it:
    1. before the first stage: build the workflow (FP-007 IP-01), collect the `RequestSnapshot` from
       the texts really written into the workflow and from all input images
    2. `checkRequest`; on `BLOCKED` or `UNDECIDABLE` the job ends, nothing is uploaded
    3. per stage: upload, submit, follow the run (FP-007 IP-02); sampled preview frames go to
       `checkPreview`; an optimized prompt is checked with `checkRequest` before the creation runs
    4. after the end event of a stage that creates an image download the result into memory,
       `checkResult`; only an `ALLOWED` result is handed on, also as input of the next stage; the
       result of a video stage is handed on without a check
    5. on a block, delete the files of the run in the ComfyUI data directory
* `app/ui`: the dialog for a blocked or undecidable generation, the `BLOCKED` state of the tile, the
  read-only guard state in the `Generation` category (FP-011 IP-07), the guard setup in the
  first-start flow (FP-006 IP-06); no decision logic in the UI
* Data flow: send -> `GenerationService` -> `ContentGuard` -> `ClassifierEngine` process -> verdict ->
  job state -> tile; end -> `ContentGuard` -> `ProjectManager`
* Persistence: none for checked content; the in-memory hash cache is lost at exit; the guard models
  live in the data directory of FP-006 next to the runtime
* Engine approaches considered:
    * local process on the Python environment of FP-006 (leading option): no JVM native code, the
      models of the Python ecosystem, own lifecycle; costs an additional installation and memory
    * ONNX Runtime inside the JVM: no extra process; needs a native dependency and a conversion of the
      models; a new dependency to approve
    * ComfyUI custom node: rejected, the application drives ComfyUI as an external process and flows
      are curated
    * cloud service: rejected, the application is local and offline

## 6. Implementation Plan Overview

| ID    | Implementation Plan             | Objective                                                                 | Dependencies         |
|-------|---------------------------------|---------------------------------------------------------------------------|----------------------|
| IP-01 | Guard Library And Policy        | Module `lib/guard`, signals, rules R1 to R4, verdicts, facade, fail closed | -                    |
| IP-02 | Text Analysis                   | Rule layer for prompt texts, joined evaluation, intent and age detection  | IP-01                |
| IP-03 | Classification Engine Process   | Local engine process, protocol, model provisioning, engine decision       | IP-01, FP-006 IP-02, IP-03, IP-05 |
| IP-04 | Image Analysis                  | M and S levels per image, hash cache, preview sampling                    | IP-03                |
| IP-05 | Generation Integration          | Pre-check, post-check, cleanup, `BLOCKED` state, non-bypassable wiring    | IP-02, IP-04, FP-007 IP-02 |
| IP-06 | Notices And Setup In UI         | Block dialog, tile state, guard state in settings, first-start setup      | IP-05, FP-007 IP-03, IP-04, FP-006 IP-06, FP-011 IP-03 |
| IP-07 | Evaluation Tooling And Documentation | Offline evaluation task, calibration report, docs, licences, pipeline | IP-05                |

## 7. Implementation Plans

### IP-01: Guard Library And Policy

**Objective**

Create the library with the decision logic, independent of any engine.

**Scope**

* module `lib/guard` in `settings.gradle.kts`, build file, `module-info.java`
* signals M and S, levels, `RequestSnapshot`, `Verdict`, rule ids
* policy: R1 to R4, the block level, the protected age 18 and the safety age 20
* facade `ContentGuard` with `checkRequest`, `checkResult`, `checkPreview`; interface
  `ClassifierEngine`
* fail closed: an engine error, timeout or missing engine gives `UNDECIDABLE`, never `ALLOWED`
* `guard.properties` with its key scheme and the typed reader `GuardConfig`; the entries
  for models and prompts are filled in IP-03
* content free audit log
* test fakes of `ClassifierEngine`
* not: lexicons, process, image analysis, UI

**Affected Areas**

* `settings.gradle.kts`, `lib/guard`, `.github` workflows (module list), README structure section

**Dependencies**

None. Shares the Jackson and SLF4J dependencies with FP-001 and FP-005.

**Expected Result**

* with fake engines every combination of the rules R1 to R4 gives the expected verdict; S alone and
  M alone are allowed; the module builds and the licence check passes

**Technical Considerations**

* the policy is a pure function of signals; changing a threshold changes tests, not code paths
* what counts as "same image" (R2, R4) and the union of the inputs (R3) is fixed here and documented
* skill `testing` before tests; `project-docs` after

### IP-02: Text Analysis

**Objective**

Detect the intention to depict minors and nudity or sexualized depiction in prompt texts.

**Scope**

* normalization against obfuscation
* lexicons for M and S, English first, then the languages of wave 1 of FP-011; lexicons are resources
  that can be extended by a file alone
* age expression parser (numbers, ranges, "-year-old", school grades, relations), adult markers and
  their consistency
* negative prompt rule; joined evaluation of all texts; each text alone and all together
* the `ClassifierEngine` text classification is called for the semantic part and merged by the
  higher level
* not: image analysis, engine process

**Affected Areas**

* `lib/guard` packages `text`, resources, tests

**Dependencies**

IP-01.

**Expected Result**

* the rule layer alone decides the clear cases without an engine; the semantic result can only
  raise a level, never lower it

**Technical Considerations**

* the lexicon files contain sensitive terms; they are plain resources with a documented format and are
  never shown in the UI or in logs
* false positives (for example "18+" adult content markers, adult school settings) are accepted at
  the uncertain level and are listed in the tests as known cases
* tests use neutral and abbreviated placeholders, no explicit text

### IP-03: Classification Engine Process

**Objective**

Provide the local engine that classifies texts and images.

**Scope**

* decision gate: select the engine approach and the candidate models, check their licences and
  hardware demands, ask the user before any new dependency (JVM or Python)
* local process on the Python environment of FP-006 IP-03; protocol over standard input and output
  (JSON lines); health check, start on demand, restart, timeout, stop at application end
* model provisioning with the verified download of FP-006 IP-02; the models with revision and
  checksum and the prompts are entries of `guard.properties`; models in the data directory
* engine capabilities: text classification (M and S levels), image classification (M and S levels,
  several persons)
* not: use in the generation path, UI

**Affected Areas**

* `lib/guard` packages `engine` and `config`, `guard.properties`, Python worker
  script as a resource, tests with a stub worker

**Dependencies**

IP-01, FP-006 IP-02, IP-03, IP-05.

**Expected Result**

* the engine answers classification requests for texts and images and reports its readiness; without
  models or process the answer is `UNDECIDABLE`

**Technical Considerations**

* the engine must not open a network port and must not use the network except for the model download
  that the user agreed to
* memory and GPU share with ComfyUI: the engine prefers the CPU or a small model; the decision gate
  records the demands
* no third party class is decompiled; the docs of the chosen packages are the source
* a crash or a hang of the process never leads to `ALLOWED`
* the worker receives model and prompt from the Kotlin side, which reads them from the properties
  file; the worker script holds neither
* the prompts are instructions for the classification only; they contain no explicit wording

### IP-04: Image Analysis

**Objective**

Turn the engine's image classification into the signals of the policy.

**Scope**

* per image: highest M level over all persons, highest S level, same image flag
* age uncertainty, partially visible persons, stylized depictions (drawn, rendered, anime) are
  treated like realistic ones
* image formats and sizes accepted by the project media; oversize or undecodable images give
  `UNDECIDABLE`
* hash cache in memory
* sampled preview checks: every N-th frame within a minimum interval, a hit interrupts the run
* not: analysis of videos (decided: for videos only the prompt and the input images are checked)
* not: generation wiring, UI

**Affected Areas**

* `lib/guard` package `image`, tests

**Dependencies**

IP-03.

**Expected Result**

* an image yields M and S levels in time; a repeated image is answered from the cache

**Technical Considerations**

* the preview frames are low resolution latent previews; their classification is weaker and is a
  protection against long violating runs only, the post-check stays the decision
* decoding happens in memory; no image is written to disk
* the downscaling for the engine keeps what an age and nudity decision needs

### IP-05: Generation Integration

**Objective**

Put the four checks into the generation path so they cannot be skipped.

**Scope**

* `GenerationService`: constructor parameter `ContentGuard`, pre-check before upload, post-check
  after the end event, preview sampling, job state `BLOCKED` with the kind (`REQUEST`, `RESULT`,
  `UNDECIDABLE`)
* the `WorkflowBuilder` hands over, for every stage, the texts it really writes and the list of input images
* the optimized prompt of a prompt optimization is checked like an input before the creation runs
* the result of every stage that creates an image is checked before it is passed on; a video result is passed on without a check (decided limit)
* cleanup of the files of a blocked run in the data directory of ComfyUI (output, temp, uploaded
  inputs), best effort with a logged failure; the history entry of the server is removed through the
  facade if it offers the call, otherwise an extension of the facade is part of this plan
* the result handed to `ProjectManager` is always a checked one
* architecture test: no production class builds a `GenerationService` without a guard
* not: dialogs, tile drawing

**Affected Areas**

* `lib/comfy` packages `generation`, `workflow`; `lib/guard` API use; tests with fake engines

**Dependencies**

IP-02, IP-04, FP-007 IP-02.

**Expected Result**

* a violating request sends nothing; a violating result is never visible or stored; a missing engine
  stops the generation

**Technical Considerations**

* the check happens on a copy of the data that is really sent, not on the UI fields only
* the order is fixed: check, then upload; check, then show or store
* waiting jobs keep their snapshot; their result is judged by check 4 when the run ends

### IP-06: Notices And Setup In UI

**Objective**

Make the protection visible and usable without exposing what triggered it.

**Scope**

* dialog for a blocked request, a blocked result and an undecidable check, one neutral text for
  blocks, one with the repair hint for `UNDECIDABLE`
* tile state `BLOCKED`: no image, message, stays until closed
* read-only guard state in the `Generation` category: ready, not installed, failed; a button for
  repair (install or restart the engine); no switch to turn it off
* guard models in the first-start setup flow and in the download progress; their licences appear in
  the licence list
* message bundles, German through the `translator`
* not: decision logic

**Affected Areas**

* `app/ui` dialogs, tile, settings page, first-start flow; message bundles

**Dependencies**

IP-05, FP-007 IP-03, IP-04, FP-006 IP-06, FP-011 IP-03.

**Expected Result**

* a user sees why a generation did not run or its result is missing, and can repair a missing
  engine; nothing tells how to avoid the check

**Technical Considerations**

* the text never names the word, the image part or the rule; the log has it
* skills: `ui-styling`, `dialog`, `component`, `translation`, `fx-component-lifecycle`, `icons`

### IP-07: Evaluation Tooling And Documentation

**Objective**

Make the quality of the protection measurable and document it honestly.

**Scope**

* Gradle task that runs the guard over a folder of labeled samples that the owner provides locally and
  writes a report with counts (blocked, allowed, undecidable) and no content; nothing is committed
* calibration notes for the thresholds
* README, MkDocs page (what is protected, what it cannot do), KDoc, `CHANGELOG.md`
* licences of the engine components and models in the licence list (FP-011 IP-09)
* pipeline: module list, the test split, no sample data in CI; module list of the runtime image
  (FP-012 IP-01)
* not: collecting or generating sample material

**Affected Areas**

* `lib/guard` tooling, `docs`, `README.md`, `CHANGELOG.md`, `.github`

**Dependencies**

IP-05.

**Expected Result**

* the owner can measure false positives and misses with their own legal data; the documentation says
  what the protection does and where its limits are

**Technical Considerations**

* skills: `project-docs`, `ci-pipeline`, `testing`
* the report is the basis for the threshold decision, not an automatic tuning

## 8. Dependency Graph

```text
IP-01
├── IP-02 ────────────┐
└── IP-03 (also FP-006 IP-02, IP-03, IP-05)
    └── IP-04 ────────┤
                      └── IP-05 (also FP-007 IP-02)
                          ├── IP-06 (also FP-007 IP-03, IP-04, FP-006 IP-06, FP-011 IP-03)
                          └── IP-07
```

Prerequisite features: FP-005, FP-006 and FP-007 (generation path). The number of this plan marks its
place in the plan sequence after the connection to ComfyUI; the dependencies above decide the order
of implementation (FP-007 itself needs the catalog FP-003).

## 9. Risks and Open Questions

Risks:

* No classifier is perfect: misses (a violating content passes) and false positives (a family photo or
  an adult is blocked) both occur; the protection lowers the risk and does not remove it
* Estimating the age of a person from an image is uncertain, most near 18; the safety age 20 lowers
  misses and blocks some adults of 18 to 20 and adults who look younger
* A text can describe a violation in a way no lexicon knows (new terms, other languages, code words);
  the semantic layer helps and has its own errors
* The application is open source; a user who changes the code or the build can remove the check; the
  protection is a barrier for accidental and casual misuse, not a tamper-proof lock
* The engine costs disk, memory and time per generation; a slow check lengthens every send
* Preview frames may show a violating image before the run is interrupted; they are never stored
* Real material for testing must not be created or kept; calibration depends on legal data of the
  owner
* A blocked result may still have left files in ComfyUI directories if the cleanup fails

Decided:

* the four checks and the rules R1 to R4 of the product owner; every rule is "under 18 AND nudity or
  sexuality"
* nudity and sexuality of adults are explicitly allowed
* safety tolerance: a person counts as an adult for the checks only from 20 years on, for ages
  stated in the prompt and for ages estimated from images alike
* check 3 unites all inputs, also image against image, so a nude adult body cannot be combined with
  a minor from another input image (body swap)
* the generated image is judged by itself (check 4), not together with the inputs
* videos are not analyzed: only the prompt and the input images are checked, a video result is not
  (decided by the user); the documentation names this limit
* no off switch, no override, fail closed
* the engine is local, offline and separate from ComfyUI
* the guard models are mandatory and are not part of the model catalog of FP-003
* the library is `lib/guard`; models and prompts are fixed in its internal
  `guard.properties`, not in the code
* the ComfyUI client stays in `lib/comfy` as planned in FP-005; no separate connector module
* the user message is neutral, the rule appears only in the log
* nudity alone counts as signal S

Open questions:

* Which engine approach and which models (decision gate in IP-03); the approval of new dependencies
  for the JVM and for Python
* Are previews checked (sampled interruption) or only suppressed until the end?
* Is the import of media into a project (FP-009) also checked, or only the generation path?
* Which languages beyond wave 1 need a rule layer, and who reviews the lexicons?
* Is the engine allowed to use the GPU, or CPU only?
* Does the first-start setup have to ask for the guard models separately, or are they part of the
  base installation without an own consent step?

## 10. Feature Completion Criteria

* A prompt that describes persons under 18 together with nudity or a sexualized depiction is refused
  before anything is sent to ComfyUI
* An input image that shows a person under 18 in that connection is refused; so is a prompt that
  describes nudity or sexuality together with an input image of a person under 18, and the reverse
* Nudity and sexuality of adults pass all four checks; a person who appears younger than 20 is
  treated as a minor
* A generated image that shows a person under 18 in that connection is never shown as a result and
  never stored in the project; its files are removed from the ComfyUI directories
* All prompt texts of a run, including an optimized prompt, and all input images are part of the check
* The user sees a neutral message for a block, and a repair hint when the check is not possible
* No setting, flow file, environment variable or dialog turns the protection off; with a missing or
  failing engine no generation runs
* No checked content is logged or persisted; the logs show stage, rule and verdict only
* A video result is not analyzed; this limit is stated in the documentation
* Tests run with fakes; the Gradle `build` passes; README, MkDocs, KDoc, `CHANGELOG.md` and the CI
  pipeline are up to date and state the limits of the protection

