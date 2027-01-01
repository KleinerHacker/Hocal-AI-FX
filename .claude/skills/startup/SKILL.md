---
name: startup
description: The background area behind the splash screen that runs every job the application needs before its first window. Load before a startup background process is added or changed.
---

# Startup Area

## What it is

* `SplashWindow` (`ui.window`) floats on the desktop (no frame, transparent, the logo with a drop shadow and a turning
  ring) while `Startup` (package `org.pcsoft.app.hocal.app.startup`) runs a background thread
* Flow, driven by `HocalApplication`, the only caller of `Startup.run`
  1. the splash is shown
  2. every step of `Startup.steps` runs on the background thread, one after another, in the order of the list
  3. not before one second has passed, `Startup.run` calls `onDone` or `onError` on the FX thread
  4. `HocalApplication` hands the results to the main window (`MainWindow.restore`), shows it and fades the splash out
* The templates under `templates/` show this design in a simplified form

## The rule

* EVERY job the application has to do before its first window (loading plugins, warming a cache, checking for
  updates) is a `StartupStep` in the package `org.pcsoft.app.hocal.app.startup.step`, listed in `Startup.steps`
  * The list is the only registration; there is NO classpath scan and NO ordering annotation
* FORBIDDEN: doing such work directly in `HocalApplication.start`, in `main`, or in a view model
* FORBIDDEN: a `StartupStep` implementation outside that package

## Writing a step

* One concrete class per job, placed in `Startup.steps` behind every step it depends on
* A step runs on the startup background thread: file, network and device work belongs here
  * It MUST NOT touch the toolkit or state of the FX thread (`AppSettings`, an FX model); it puts what it read into the
    `StartupContext`, and `HocalApplication` hands it on on the FX thread
* `StartupContext` is an open store that knows no step; a value is named by its type, type arguments included
  * A step hands over with `context.put(value)`, whoever needs it reads `context.get<Settings>()`
  * FORBIDDEN: a property, a constructor parameter or an import of one step's data in `StartupContext`, and keys of any
    kind beside the type
  * There is one value per type, a second one is refused; a step that would hand over a type already used wraps it in a
    data class of its own
* A file a step reads is a constructor parameter of that step with the file of `AppHome` as default; `Startup.steps`
  creates the steps anew each time it is read, so the default is the one of the running start
* A step MUST finish on its own: no endless wait, no blocking on user input; the splash stays on screen until every
  step returned, so keep steps reasonably quick
* What the application can do without (downloaded software) is not a reason to end the start: such a step catches
  everything and hands over the failure (`PrepareExternalToolsStep`, `ExternalToolsState`)
* Whatever a step throws ends the start: the steps after it do not run, an error alert (`window.splash.error`) is shown
  and the application stops

## Status and progress

* EVERY step names its text with `messageKey` (`window.splash.step.<name>`, `translation` skill); `Startup` reports it
  before the step runs, so the splash always says what happens
* A progress is OPTIONAL: ONLY a step that can really measure it calls
  `context.report(fraction, messageKey, arguments...)`; the fraction is that of the step
  * A step that does several things names them with the same call and the fraction `null`, which keeps the bar
    indeterminate
  * FORBIDDEN: a made up progress, for instance one derived from the number of steps
* The reports arrive as `StartupProgress` in `onProgress` on the FX thread, the fraction `null` until the step reports
  one; `HocalApplication` hands them to `SplashWindow.messageProperty` and `progressProperty`, `null` as indeterminate
* The bar stays on screen all the time, so the splash does not jump; without a progress it runs indeterminate and no
  percentage is shown

## Tests

* A new step gets a test in the mirrored package, following the `testing` skill, with files in a temporary folder
* `StartupTest` proves order, threads, minimum duration and failure with steps of its own, and the list of the
  application; a new step is added to that list test
