---
name: external-docs
---

# External Documentation

* The API of a third-party library is learned ONLY from the documentation linked here or in a skill
  * If it does not cover what is needed, ask the user first
* FORBIDDEN: searching the local system for third-party dependencies (Gradle/Maven caches, JARs, extracted sources,
  `javap` dumps), cloning or scanning their sources, and decompiling or reflecting on their classes
  * If this is required, ask the user first

## Links

* ComfyUI - `https://docs.comfy.org/`, repository `https://github.com/comfyanonymous/ComfyUI`
  * Contains the server routes (`/prompt`, `/ws`, `/view`, `/history`, `/upload/image`, `/object_info`) the
    application talks to
* MVVM FX - `https://github.com/sialcasa/mvvmFX/wiki`, repository `https://github.com/sialcasa/mvvmFX`
* ControlsFX - `https://controlsfx.github.io/`
  * Contains the controls the application uses beyond standard Java FX, for instance `SegmentedButton`
* Jaffree (FFmpeg wrapper) - repository `https://github.com/kokorin/Jaffree`
* FFmpeg - `https://ffmpeg.org/documentation.html`, builds `https://github.com/BtbN/FFmpeg-Builds`
* TwelveMonkeys ImageIO (WebP reader of the video previews) - repository `https://github.com/haraldk/TwelveMonkeys`,
  plugin `https://github.com/haraldk/TwelveMonkeys/wiki/WebP-Plugin`
* PaneliumFX - `https://kleinerhacker.github.io/panelium-fx/latest/`, repository
  `https://github.com/KleinerHacker/panelium-fx`
* Badass JLink (Gradle plugin `org.beryx.jlink`) - `https://badass-jlink-plugin.beryx.org/releases/latest/`
* LWJGL and OpenCL - see the `gpu` skill
