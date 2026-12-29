---
name: opencl
description: Rules and documentation sources for the image filters that run on the GPU through LWJGL OpenCL. Load before LWJGL or OpenCL code, a kernel or an image filter is created or changed.
---

# OpenCL And LWJGL

## Documentation

* The user has approved these official sources; no other source may be used without asking
    * API: `https://javadoc.lwjgl.org/`
        * If the host is not reachable, the same javadoc from Maven Central:
          `https://repo1.maven.org/maven2/org/lwjgl/<artifact>/<version>/<artifact>-<version>-javadoc.jar`, downloaded
          into a new empty directory outside the project
    * Examples: `https://github.com/LWJGL/lwjgl3`, ONLY
      `modules/samples/src/test/java/org/lwjgl/demo/opencl`
* FORBIDDEN: reading the JARs of the Gradle cache or decompiling LWJGL

## Filters

* An image filter implements `ImageFilter` (`ui.component.provider.editor` of `app/ui`) and is registered in
  `ImageFilter.standard()`
* It brings a `FilterKernel` and the same computation in `compute` for the processor; both get the pixels as floats,
  four per pixel (red, green, blue, alpha), and give the same result
* Only `FilterRuntime` chooses between the two and applies a filter; a filter never does
* `OpenClFilterExecutorTest` compares both versions of every registered filter; a filter with settings that reach the
  kernel needs no test of its own for that comparison, but its `parameters` MUST match the arguments of its kernel
* The pipeline installs PoCL so that the kernels run there, and `HOCAL_OPENCL_REQUIRED` makes a missing OpenCL a
  failure; elsewhere the comparison is skipped without OpenCL
* Linux: the library is asked for as `libOpenCL.so.1`; `libOpenCL.so` exists with the development package only

## Build

* The natives of `org.lwjgl:lwjgl` belong to the module `org.lwjgl.natives`, which nothing requires; it is added by
  name in `app/ui/build.gradle.kts` (`applicationDefaultJvmArgs` and `jlink`)
* The version and the platform classifier live in `app/ui/build.gradle.kts`
