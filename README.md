<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/docs/assets/logo-dark.png">
    <img src="docs/docs/assets/logo.png" alt="Hocal AI logo" width="400">
  </picture>
</p>

# Hocal AI (hocal-ai-fx)

Hocal AI is a JavaFX desktop application for generating images and videos with AI models that run
locally. It drives [ComfyUI](https://docs.comfy.org/) as a separate process through its HTTP and
WebSocket API and offers the work as **flows** - ready-made generation pipelines the user picks and
runs without building a ComfyUI graph.

## Documentation

* User documentation (MkDocs, GitHub Pages): <https://kleinerhacker.github.io/Hocal-AI-FX/latest/>
* API documentation (Dokka): part of the user documentation, section "API Docs"
* Licence report of all dependencies: part of the user documentation, section "Licences"

## State of implementation

The application opens the main window with its own frame and a ribbon, the folder tree, the gallery of the media of the
selected folder and a status bar. The "File" page starts projects from templates and offers recently used files and
folders, so projects can be created,
opened and saved as `*.hai` files, with or without a password, and image and video files can be imported as media, selected in the gallery and exported.
The context menu of the folder tree creates, renames, cuts, copies, pastes and deletes folders and shows their
properties. Folders and media are moved by drag and drop, with a question if a name is taken. Media are cut, copied
and pasted with the ribbon, the context menu of the tiles and the usual shortcuts, and they can be renamed. The folder
tree takes the same shortcuts while it has the focus. A double click on an image opens the image editor in a window of
its own, with zoom (ribbon, shortcuts and mouse wheel), a crop tool, the color filters "Negative", "Black and White" and "Grayscale" with a preview window, and the history of the image; every change is a new version.
A double click on a video opens the video editor, which plays it with sound. A range marked on its timeline can be played alone and the video trimmed to it; filtering videos is not possible yet.

| Feature                                                      | State                      |
|--------------------------------------------------------------|----------------------------|
| Project file (`*.hai`) with folders, media and their history | Implemented (library)      |
| Optional AES-256 encryption of the project file              | Implemented (library)      |
| Temporary media files encrypted with a one time password     | Implemented (library)      |
| Observable Java FX models of a project                       | Implemented (library)      |
| Main window with application icon, English and German texts  | Implemented                |
| Splash screen while the application starts                   | Implemented                |
| Download of FFmpeg at the start                              | Implemented                |
| Videos as media of a project: import and export              | Implemented                |
| Animated previews of videos in the gallery and the history   | Implemented                |
| Video editor window: playback with sound and history         | Implemented                |
| Trimming videos to a range marked on the timeline            | Implemented                |
| Filters of videos                                            | Planned                    |
| Ribbon, project tree, gallery and status bar                 | Implemented (no content)   |
| Main window remembers position, size, state and divider      | Implemented                |
| Opening and saving projects in the application               | Implemented                |
| Importing image and video files into a project               | Implemented                |
| Importing media files by dragging them into the window       | Implemented                |
| Dragging media and folders out into the file manager         | Implemented                |
| Copy and paste of files and pictures with other applications | Implemented                |
| Selecting media in the gallery and exporting them            | Implemented                |
| Saving, loading, importing and exporting in the background   | Implemented                |
| Background actions by priority with a queue and cancelling | Implemented                |
| Settings file: recent files, tiles, history refresh interval | Implemented                |
| Step of the zoom in the image editor as a setting            | Implemented                |
| Settings window for these values                             | Implemented                |
| Project templates and recent files and folders               | Implemented                |
| Managing folders through the context menu of the tree        | Implemented                |
| Moving folders and media by drag and drop                    | Implemented                |
| Cutting, copying and pasting media                           | Implemented                |
| Renaming media                                               | Implemented                |
| Own project templates from YAML files                        | Implemented                |
| Image editor window with zoom, tools, filters and history    | Implemented                |
| Thumbnails in the gallery and the history                    | Implemented                |
| Connection to a local ComfyUI process                        | Planned                    |
| Flows read from ComfyUI                                      | Planned                    |
| Running a flow with its inputs and showing the result        | Planned                    |
| Model download and installation                              | Planned                    |

## Project structure

* `app/ui` (`hocal-ui`) - the JavaFX application (Kotlin, MVVM FX)
* `lib/external-tools` (`hocal-external-tools`) - the software that is downloaded at the start, FFmpeg
* `lib/async` (`hocal-async`) - the background actions, one at a time by their priority
* `lib/crypto` (JAR `hocal-crypto`) - the ciphers and the password based key derivation
* `lib/gpu` (JAR `hocal-gpu`) - the access to the GPU through OpenCL
* `lib/resources` (JAR `hocal-resources`) - what several modules share, today the clock of the application
* `lib/thumbnail` (`hocal-thumbnail`) - the creation of small preview images in the background and their cache in memory
* `lib/model` (`hocal-model`) - the JavaFX-free data model and the storage of the project file
* `lib/fx-model` (`hocal-fx-model`) - the Java FX models mirroring the data model
* `lib/video` (`hocal-video`) - the calls to FFmpeg, the local server FFmpeg reads protected content from and the
  player of videos
* `docs` - the MkDocs user documentation

## Prerequisites

* JDK 25 (the Gradle toolchain downloads one if none is installed)
* Git
* A GitHub account with a token of the scope `read:packages`: the window library PaneliumFX is published on GitHub
  Packages, which wants a login even for a public package. Put your user name and the token into
  `~/.gradle/gradle.properties` as `gpr.user=<user>` and `gpr.key=<token>`; never into the project

## Check out

```shell
git clone https://github.com/KleinerHacker/Hocal-AI-FX.git
cd Hocal-AI-FX
```

## Build

```shell
./gradlew build
```

`build` compiles, runs the developer tests and the integration tests (`*IT`) headless, and packs the
distribution archive. On Windows use `gradlew.bat` instead of `./gradlew`.

Image filters run on the GPU through OpenCL, which comes with the graphics driver. Without an OpenCL device they run
on the processor, and the tests that compare both are skipped.

## Run

```shell
./gradlew run
```

This starts the application. A splash screen shows the logo while settings are read, then the main window titled
"Hocal AI" opens with its ribbon, tree, gallery and status bar. "File tab > New" starts a project from a template (built in, or a YAML file of your own in
`~/.hocal-ai/templates`) and the "Exit" icon at the bottom of the "File" tab closes
the application; entries whose features do not exist yet are disabled. The texts follow the language of the system; English and German exist.

### Demos

Every window and every dialog has a demo that opens the real one, exactly as the application builds it, with sample data
instead of the files of the user. A single component has no demo of its own; it is seen in the window it belongs to.
The demos live in the source set `app/ui/src/demo`. Start one by naming it:

```shell
./gradlew :app:hocal-ui:runDemoMainWindow
./gradlew :app:hocal-ui:runDemoImageEditorWindow
./gradlew :app:hocal-ui:runDemoFolderPropertiesWindow
./gradlew :app:hocal-ui:runDemoSettingsWindow
./gradlew :app:hocal-ui:runDemoBusyDialog
./gradlew :app:hocal-ui:runDemoCloseBusyDialog
./gradlew :app:hocal-ui:runDemoCloseEditorsDialog
./gradlew :app:hocal-ui:runDemoDeleteFolderDialog
./gradlew :app:hocal-ui:runDemoDeleteMediaDialog
./gradlew :app:hocal-ui:runDemoErrorDialog
./gradlew :app:hocal-ui:runDemoExportCollisionDialog
./gradlew :app:hocal-ui:runDemoFolderConflictDialog
./gradlew :app:hocal-ui:runDemoFolderNameDialog
./gradlew :app:hocal-ui:runDemoMediaConflictDialog
./gradlew :app:hocal-ui:runDemoPasswordChoiceDialog
./gradlew :app:hocal-ui:runDemoPasswordPromptDialog
./gradlew :app:hocal-ui:runDemoReplaceFolderDialog
./gradlew :app:hocal-ui:runDemoReplaceMediaDialog
./gradlew :app:hocal-ui:runDemoUnsavedChangesDialog
```

Every demo is a task of its own in the group `demo`, so the Gradle tool window of the IDE lists it and starts it with a
double click. `./gradlew :app:hocal-ui:runDemo -Pdemo=<Name>` does the same by name.

### Screenshots

Pictures of the main window, the context menu of the folder tree, the pages of the "File" tab, the settings window,
the folder properties, the dialogs, the zoomable image view and the history list can be taken without a screen, with invented sample data:

```shell
./gradlew :app:hocal-ui:screenshots
```

The PNG files lie in `app/ui/build/screenshots` afterwards. The pipeline takes them on every change of the code: open the
run under "Actions" and download the artifact `screenshots`; it is deleted after one day. The pictures show the content
of the windows only, without title bars and file choosers of an operating system.

## Consume the artifacts

* `./gradlew packageDist` writes the portable archive
  `app/ui/build/distributions/hocal-ui-<version>-<platform>.zip` for the platform of the building
  host. It holds all JARs below `libs`; the start scripts are not part of it yet.
* `./gradlew :app:hocal-ui:jlink` builds a self-contained runtime image under `app/ui/build/image`
  that carries its own Java runtime.
* The release workflow builds the archive on Linux and Windows and attaches them to the
  GitHub release of each tag (macOS is left out for now).

## Licence

Apache License 2.0, see [LICENSE](LICENSE).
