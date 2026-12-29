---
name: project-docs
description: Rules for KDoc, README, MkDocs under docs and CHANGELOG.md. Load after any production change to check and adjust the documentation, and before writing or editing README, MkDocs pages or the changelog. Also holds the documentation sources and the rules of LWJGL OpenCL - load before lib/gpu, LWJGL or OpenCL code, a kernel or an image filter is created or changed.
---

# Documentation

* After EVERY change README, MkDocs, KDoc and CHANGELOG.md MUST be checked and adjusted if required

## Code

* EVERY public member in EVERY source file (except automatically generated source files) is to be documented with KDoc
* Test methods are documented as described in the `testing` skill

## Readme

* There MUST be instructions on how to check out, build and run the project
* EVERY feature must be documented in a bullet point
* There MUST be instructions on how to consume the artifacts
* There MUST be a short outline of the "WHAT" of the project
* There MUST be a reference to the MkDocs documentation (gh-pages), the API documentation and the licence report
* MUST contain the current state of implementation in the form of a list with implemented and planned features with their state

## MkDocs

* MkDocs MUST be integrated under `docs` and contains only user information to interact with the public interface
  of the application
* Structure:
    * `docs/mkdocs.yml` - Root file
    * `docs/docs` - *.MD files
    * `docs/docs/assets` - Further asset files (MUST reside inside `docs_dir` so that MkDocs ships them)
    * `docs/docs/stylesheets` - Additional CSS files

## CHANGELOG.md

* A change file MUST be present and updated with the applied changes after a change
    * ONLY changes an END USER of the application can see or notice belong there
    * FORBIDDEN entries: tests of any kind and their coverage, refactorings, renamings, moved code,
      build and CI changes, changes to the rules under `.claude`, changes to the documentation itself
    * If a change produces no such entry, the changelog MUST stay untouched - an entry MUST NOT be invented
      to have written one
* The prescribed format MUST be kept
    * New entries MUST go under `[Unreleased]`

## OpenCL And LWJGL

### Sources

* The user has approved these official sources; no other source may be used without asking
    * API: `https://javadoc.lwjgl.org/`
        * If the host is not reachable, the same javadoc from Maven Central:
          `https://repo1.maven.org/maven2/org/lwjgl/<artifact>/<version>/<artifact>-<version>-javadoc.jar`, downloaded
          into a new empty directory outside the project
    * Examples: `https://github.com/LWJGL/lwjgl3`, ONLY
      `modules/samples/src/test/java/org/lwjgl/demo/opencl`
* FORBIDDEN: reading the JARs of the Gradle cache or decompiling LWJGL

### Library

* Everything that uses the GPU goes through `lib/gpu`, see `architecture.md`
* `GpuDevice.open()` gives the device, `compile(source, function)` a `GpuKernel` that runs over the pixels of a picture;
  both are `AutoCloseable`, and every failure of the GPU is a `GpuException`
* Each native OpenCL object is a `ClObject` of `...gpu.internal`, released by `close`

### Filters

* An image filter implements `ImageFilter` (`ui.component.provider.editor` of `app/ui`) and is registered in
  `ImageFilter.standard()`; the steps of a new one are in `.claude/commands/image-filter.md`
* It brings the same computation twice, as `cpuKernel` in Kotlin and as `gpuKernel`, which returns the OpenCL C source
  with a function `filter_image`; both get the pixels as floats, four per pixel (red, green, blue, alpha), and give the
  same result
* Settings are written into the source as literals (a float as `0.25f`), so both versions take them
* Only `FilterRuntime` chooses between the two and applies a filter; a filter never does
* `GpuFilterExecutorTest` compares both versions of every registered filter with its default settings; a filter
  needs no test of its own for that comparison
* The pipeline installs PoCL so that the kernels run there, and `HOCAL_OPENCL_REQUIRED` makes a missing OpenCL a
  failure; elsewhere the comparison is skipped without OpenCL
* Linux: the library is asked for as `libOpenCL.so.1`; `libOpenCL.so` exists with the development package only

### Build

* The natives of `org.lwjgl:lwjgl` belong to the module `org.lwjgl.natives`, which nothing requires; it is added by
  name in `app/ui/build.gradle.kts` (`applicationDefaultJvmArgs` and `jlink`)
* The version and the platform classifier of LWJGL live in `lib/gpu/build.gradle.kts`
