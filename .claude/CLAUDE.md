# Global Rules

* NEVER EVER save memories!!!
* ONLY the top-level session ("main", never a subagent) MAY start an agent, of any `subagent_type` including
  "fork" and remote/isolated ones; the chain is limited to a DEPTH of one. Resuming a running agent via
  SendMessage is not creation and stays allowed
* Run tasks ALWAYS with the FULL QUALIFIED Gradle task path (`:app:hocal-ui:build`)

## Skills

* The following skills carry binding rules and MUST be loaded in the named situation:
  * `ui-styling` - before ANY change under `app/ui` (Kotlin, FXML, message bundles)
  * `ui-tooling` - before a listener, binding or flag that keeps two states in step is written or changed, and
    before code that has to run on the FX thread
  * `ui-async` - before an operation is moved to a background thread, before an entry is disabled because
    something runs, and before a guard against a second start is written
  * `fx-component-lifecycle` - before a view registers or deregisters anything global (listener,
    subscription, timer) or `showingBinding` is touched
  * `component`, `dialog`, `window` - before a Java FX component, dialog or window is created or changed
  * `window` - also before a demo is created or changed, demos of dialogs included
  * `icons` - before an icon is drawn, moved, renamed, registered or referenced
  * `fx-model` - before a POJO in `lib/model` is added, removed or changed in its fields, and
    before an FX model in `lib/fx-model` is created or changed
  * `startup` - before a startup background process is added or changed
  * `testing` - before a test class is created or changed
  * `project-docs` - after EVERY change, to check README, MkDocs, KDoc and CHANGELOG.md
  * `ci-pipeline` - before a workflow file under `.github` is created or changed
  * `yaml` - before a YAML file format, its data classes or its JSON Schema are created or changed, and before code
    reads or writes YAML
  * `translation` - whenever a message bundle key is added, renamed, removed or its English text
    changes, and before any translation content is written or reviewed
  * `features` - before work on the modules, packages or formats of a completed feature

## Translation

* A translation of a message bundle key MUST NEVER be written inline in the main session
* The `translator` agent MUST be used for EVERY translation, per the `translation` skill

## Concurrency

* Concurrent or long-running processes (e.g. `build`, `test`, `integrationTest`, `koverXmlReport`)
  MUST ALWAYS be executed through an agent (Task tool)
  * NOT through a background command of the shell
  * The agent returns the result; only the result is reported

## Limiting search

* NEVER decompile or reflect on a third-party class
  * If this is required, ask the user first
* NEVER search the local system for third-party dependencies (Gradle/Maven caches, JARs,
  extracted sources, `javap` dumps) to learn their API
  * ALWAYS use the linked documentation instead, see `external-docs.md`
  * If the linked documentation does not cover what is needed, ask the user first

## Language

* Console and CLI output, plans printed on the console included: ALWAYS GERMAN
* Files: ALWAYS ENGLISH
  * Exception: implementation plans in `.claude/plans/implementation` are GERMAN
