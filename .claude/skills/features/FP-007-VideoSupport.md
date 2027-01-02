# Feature Plan: Video Support (Completed)

## Objective

Videos are media of a project like images: they are imported, exported, shown with an animated preview and opened in a
window of their own that plays them. FFmpeg does the decoding; it is not shipped but downloaded at the start. No video
content of a project is written to disk in the clear.

## Implementation

### Modules and packages

* `lib/external-tools` (Gradle `:lib:hocal-external-tools`) - the software that is downloaded: definition (folder,
  version, URL and SHA-256 per platform, archive kind, programs, check), inspection, download, verification, unpacking
  into a staging folder and swap; FFmpeg is the first definition in `ExternalTools`
* `lib/video` (Gradle `:lib:hocal-video`) - the only user of Jaffree and FFmpeg: `VideoTools` (probe, preview, player,
  trim), `VideoRange`,
  `ContentSource`, the content server of the local machine, package `video.player` (`VideoPlayer`, `VideoFrameSink`,
  `VideoPlayerListener`, `AudioOutput` on `javax.sound`)
* `lib/crypto` - `SeekableBlockCipher`, block-wise encryption of the temporary files
* `lib/model` - `MediaStore` writes from a stream and opens a `SeekableByteChannel`; import, load and save are streamed
* `lib/fx-model` - import of videos, `ProjectManager.videoTools` and `contentSource(entry)`
* `lib/thumbnail` - `ThumbnailType.VIDEO` and `VideoThumbnailCreator`
* `app/ui` - startup steps that inspect and download, `ui.component.VideoPreview` and `AnimatedPicture`,
  `ui.component.VideoView`, `ui.component.VideoTimeline`, `ui.component.VideoStatusBar`, `VideoAiPanel`, `VideoToolPanel`, `VideoFilterPanel`, `ui.component.provider.videoeditor` (video operations), `ui.window.VideoEditorWindow` (view, view model, controller), `ui.window.EditorWindow` and
  `EditorWindows`, demo `VideoEditorWindowDemo`

### Downloaded software

* FFmpeg is an LGPL build of BtbN/FFmpeg-Builds (`n8.1.4-54-gc9f829d653` of 2026-12-31) in `<installation>/Tools/ffmpeg`,
  checked at every start; only a build whose `ffmpeg` and `ffprobe` report the pinned version is ever run
* A failed download or check never ends the start: the application runs without video functions and the status bar of
  the main window warns
* The system property `org.pcsoft.app.hocal.downloads=false` switches downloads off for tests, demos and screenshots;
  the pipeline gets FFmpeg by the action `.github/actions/setup-ffmpeg`

### Import, export and preview

* A file no image reader of Java recognizes is probed; it is a video if FFmpeg finds a moving picture in it. Export,
  drag out and clipboard deliver the original content; the limit of 512 MiB per version holds
* The preview `<version id>.thumb.video` is an animated WebP of 40 full pictures at 8 per second, spread over the video,
  without sound; `imageio-webp` of TwelveMonkeys decodes it in the application
* Gallery tiles and history rows show the first frame and loop the preview by their own setting
  (`appearance.galleryVideoPreview`, `appearance.historyVideoPreview`: `never`, `hover` (default), `always`); a preview
  out of sight stands still

### Playback

* The player starts one FFmpeg for the pictures and one for the sound and reads them over private pipes; FFmpeg gets the
  content decrypted from the server of the local machine, never keys
* The sound is the clock the pictures follow; a video without sound is paced by `AppClock`
* `VideoView` shows the pictures, asks for at most 1920 x 1920 and releases its player while it is off screen

### Video window

* A double click on a video tile opens it, one window per medium, handled like the image editor windows; without FFmpeg
  a message appears instead
* Ribbon tab "View" without content; tool "Trim Sequence" in the group "General" of `ui.component.VideoToolPanel`; filters of `VideoFilterPanel` and AI tab without function; history of the medium;
  play and pause (space key), timeline, time, volume, endless loop, marked range only; the video starts paused
* Ctrl and two clicks on the timeline mark a range; the player can be limited to it. The marks are not saved
* "Trim Sequence" keeps the marked range as a new version (`TrimEntryData`): encoded again as MP4 with H.264
  (`libopenh264`) and AAC, written from a pipe into the encrypted temporary store (`ProjectManager.stageContent`),
  as a background task of medium priority that can be cancelled
* Status bar of its own: resolution, frame rate, length and size on the left; versions, total size and background actions of the medium on the
  right
* `status.yaml`: `videoEditorWindow` with bounds, dividers, tab, open tool and filter group, volume, loop and
  `playRange`

## Decisions That Differ From The Plan

* Playback does not use Jaffree; the player starts FFmpeg itself
* A preview has a fixed length of five seconds
* The history component of the image editor serves the video window as well and keeps its name; status bar, tool,
  filter and AI panel are components of their own
* A video operation works on many pictures and shares nothing with an image operation: `VideoOperation` with
  `VideoTool` and `VideoFilter`, computed through `VideoEditRequest` into a `VideoEdit` whose content is a
  stream; the trim is the only one so far
* `lib/thumbnail` depends on `lib/video`

## Known Limits

* Filters and AI of videos have no function
* A trim encodes the whole range again, which loses a little quality, and keeps one video and one sound track only
* Playback was verified in the pipeline only, without a sound card and a real screen
* No test measures the offset of picture and sound
* The pinned FFmpeg build is kept by its provider for two years; the pin has to move in time
* With an installation directory that cannot be written to, for instance below `Program Files`, videos are unavailable
* Plain content passes the loopback interface; its address with the token is part of the command line of FFmpeg
* The preview of a 16:9 video is 128 x 72 pixels and is enlarged on a tile
* A single picture in a container that names no number of frames, Matroska for instance, counts as a video
* macOS is not supported, like the releases

## Completion Criteria

* [x] A start without FFmpeg downloads it; a broken or outdated one is replaced; a start without network still opens the
  application and warns in the status bar
* [x] A further piece of software needs only its definition
* [x] Videos are imported by file chooser, drop and clipboard and exported unchanged
* [x] No decrypted video content is written to disk by import, preview or playback
* [x] Video tiles and history rows show the first frame and animate by their own setting; hover is the default of both
* [x] A double click on a video tile opens a window that plays picture and sound and can pause and seek
* [x] Filters and AI of that window are visible and do nothing; history and status bar show the data of the medium
* [x] The build passes with the tests of all modules
