---
name: gpu
description: Rules for everything that uses the GPU - lib/gpu, LWJGL and OpenCL with their approved documentation sources, kernels of the image filters, natives in the build. Load before lib/gpu, LWJGL or OpenCL code, a kernel or an image filter is created or changed.
---

# GPU

## Sources

* The user has approved these official sources; no other source may be used without asking
    * API: `https://javadoc.lwjgl.org/`
        * If the host is not reachable, the same javadoc from Maven Central:
          `https://repo1.maven.org/maven2/org/lwjgl/<artifact>/<version>/<artifact>-<version>-javadoc.jar`, downloaded
          into a new empty directory outside the project
    * Examples: `https://github.com/LWJGL/lwjgl3`, ONLY
      `modules/samples/src/test/java/org/lwjgl/demo/opencl`

## Library

* ONLY `lib/gpu` depends on LWJGL and calls OpenCL or any other GPU interface
* Its public API offers objects, `AutoCloseable` where they hold native resources; no LWJGL type and no native handle
  leaves the module
* `GpuDevice.open()` gives the device, `compile(source, function)` a `GpuKernel` that runs over the pixels of a picture;
  every failure of the GPU is a `GpuException`
* Each native OpenCL object is a `ClObject` of `...gpu.internal`, released by `close`
* Linux: the library is asked for as `libOpenCL.so.1`; `libOpenCL.so` exists with the development package only

## Settings Of The Image Filters

* EVERY filter has an immutable settings class of its own, an implementation of `FilterSettings` in `lib/model`
  (package `...model.project.history`)
  * A filter without settings has an empty `data object` (`NegativeFilterSettings`), NEVER `null` and never no class
  * A filter with settings has a `data class` that holds the defaults and rejects values that are not allowed
    (`BlackWhiteFilterSettings`)
* The kernels, the controls of the filter window and the history entry take THIS class, NEVER a `Map`
* Each new settings class needs, in the same change
  * its fields and its branch in `FilterSettingsDocument`, which reads them from the manifest
  * its definition in `manifest.schema.json`
  * a test that writes and reads it (`HistoryDataManifestTest`)
  * its row in `docs/docs/project-file.md`

## Kernels Of The Image Filters

* A new filter is added with the steps of `.claude/commands/image-filter.md`
* The source of a kernel stays with the feature that computes with it (`gpuKernel` of an image filter)
* EVERY filter brings the same computation twice, and both MUST give the same result
    * `gpuKernel` returns the OpenCL C source with a function `filter_image`, whose parameters are described in its KDoc
    * `cpuKernel` computes in Kotlin the rows it is given and is called from several threads at once
    * Both get the pixels as floats from 0 to 1, four per pixel (red, green, blue, alpha), the width, the height and the
      settings class of the filter; its values are written into the source as literals (a float as `0.25f`)
* Only `FilterRuntime` chooses between the two and applies a filter; a filter never does
* `GpuFilterExecutorTest` compares both versions of every filter in `ImageFilter.standard()` with its default settings;
  a filter with settings MUST get a further case there with other values, which the test itself checks
* The pipeline installs PoCL so that the kernels run there, and `HOCAL_OPENCL_REQUIRED` makes a missing OpenCL a
  failure; elsewhere the comparison is skipped without OpenCL

## Build

* The natives of `org.lwjgl:lwjgl` belong to the module `org.lwjgl.natives`, which nothing requires; it is added by
  name in `app/ui/build.gradle.kts` (`applicationDefaultJvmArgs` and `jlink`)
* The version and the platform classifier of LWJGL live in `lib/gpu/build.gradle.kts`
