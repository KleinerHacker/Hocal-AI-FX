---
name: ci-pipeline
description: Required structure of the GitHub Actions pipelines ci.yml and release.yml under .github. Load before creating or changing any workflow file, and after structural project changes (new module, new Gradle task, new artifact) to check the pipeline.
---

# Target Environment

* GitHub MUST be used
* All files around GitHub reside in `.github`
* For deeper structural changes the pipeline MUST be checked and adjusted if necessary

## Pipeline

* There MUST be a pipeline for the regular build in `ci.yml`
    * It contains: [Build] Build -> Developer tests / Integration tests, [Verify] Licences / Build and verify MkDocs
    * `Build` and `Verify` MUST be processed in parallel; everything within `Verify` MUST also run in parallel
    * `ci.yml` runs on Linux (`ubuntu-latest`) ONLY, without any Windows or macOS job; `release.yml` builds and tests
      on Linux and Windows
* There MUST be a pipeline for a tag based release named `release.yml`
    * It contains: [Changelog] Verify against version -> ([Build] Build and package per host -> Developer tests / Integration tests, [Verify] Verify licences, [MkDocs] Build -> Deploy, [Release] Write release with the archives)
    * `Changelog` runs first
    * `Build`, `Verify`, `MkDocs` in parallel afterwards
        * `Verify` internally in parallel as well
    * `Release` at the end
        * Deployment errors MUST be ignored, but shown as a warning

## Screenshots

* The job `screenshots` of `ci.yml` runs after `build`, on `ubuntu-latest`, whenever the code jobs run
    * It runs `:app:hocal-ui:screenshots` (source set `app/ui/src/screenshots`, headless with Monocle) and uploads the
      pictures as the artifact `screenshots` with `retention-days: 1`
    * It checks nothing about the look; it fails only if a picture cannot be taken
    * `release.yml` takes NO screenshots
* EVERY new or additional function MUST be considered in the screenshots, in the SAME change set
    * A new window or dialog, and a new state of one (a menu page, a tab, a mode), gets its own picture in
      `ScreenshotTour.kt`
    * A component or a context menu gets NO picture of its own; it is pictured within the window or dialog that shows it
    * A function inside a view that is already pictured MUST be visible in that picture; the sample data in
      `SampleData.kt` is extended for it if necessary
    * If a function cannot be pictured (a file chooser of the system, a tooltip, behaviour without a view), nothing is
      added

## Change Detection

* The job `changes` of `ci.yml` decides which jobs run; a job runs only when something it needs changed
    * `.github/**` - everything, the pipeline itself changed; except `.github/dependabot.yml`, which builds nothing
    * `docs/**`, `README.md`, `CHANGELOG.md`, `LICENSE` - only the docs build
    * tests (`**/src/test/**`) - only the code jobs, the docs embed no test code
    * everything else - sources, build files and anything unknown - the code jobs and the docs build, because
      the docs embed KDoc and the licence report
    * `.claude/**`, `.gitignore`, `.gitattributes`, `.github/dependabot.yml` - nothing
* Files under `.claude/**` and `.github/dependabot.yml` NEVER start a run: `ci.yml` lists them in `paths-ignore` for
  `push` and `pull_request`
    * a change of ONLY such files reports no check at all, so a branch protection MUST NOT require checks
      for such a change
* A new top-level path MUST be placed in this table when it is added

## Package Token

* PaneliumFX is read from GitHub Packages of another repository; the secret `PANELIUM_PACKAGES_TOKEN` (a token with
  the scope `read:packages` ONLY, with an expiry date) provides the login
* ONLY the steps that run Gradle get it, as `env` of the STEP together with `PANELIUM_PACKAGES_USER`; NEVER as `env`
  of a job or the workflow, because every action of the job would see it
* The workflows run on `pull_request`, never on `pull_request_target`, so a pull request from a fork gets no secret
* The token is never printed, written to a file or passed as an argument; Gradle sends it to the PaneliumFX repository
  only
