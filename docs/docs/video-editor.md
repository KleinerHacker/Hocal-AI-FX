# Video Editor

Double click the tile of a video in the gallery of the [main window](main-window.md) to watch it. The video opens in a
window of its own, with an entry of its own in the task bar. It needs [FFmpeg](main-window.md#ffmpeg): without it a
message says so and no window opens.

```text
+--------------------------------------------------------------+
| Waterfall - Hocal AI                            _  [ ]  X    |
+--------------------------------------------------------------+
| View                                                         |
+----+--------------+----------------------+------------+------+
| T  | Tools        |                      | Filters/AI | F    |
| o  |  > General   |        video         +------------+ A    |
| o  |    [Trim]    | [>] --|==o==|-- 0:02 / 0:10 (( [>] ---o | H |
+----+--------------+----------------------+------------+------+
| 1920 × 1080 | 25 fps | 0:10 | ≈ 8.4 MB  History: 1 | Total: ≈ 8.4 MB |
+--------------------------------------------------------------+
```

Every video gets one window. A double click on a video that is open already brings its window to the front. Videos and
images can be open at the same time, and you can go on working in the main window.

## Playing the video

The video is shown paused at its start and repeats only if you ask for it. The bar below it plays it:

| Control            | Keyboard | Effect                                                            |
|--------------------|----------|-------------------------------------------------------------------|
| **Play** / **Pause** | Space  | Starts or stops the video; the space key works everywhere in the window |
| Timeline           | -        | Jumps to a place; while you drag it, the jump happens when you let go. Ctrl + click marks a range, see [Marking a range](#marking-a-range) |
| Time               | -        | Where the video is and how long it is                             |
| Volume slider      | -        | How loud the sound is                                             |
| **Endless loop**   | -        | While pressed, the video starts again at its end                  |
| **Marked range only** | -     | While pressed, only the marked range is played                    |

If the video cannot be played, a message stands in its place and the controls are disabled.

## Marking a range

Hold **Ctrl** and click on the timeline to mark where a range starts, then click a second time with **Ctrl** where it
ends. The range between the two marks is highlighted. If the second click lies before the first one, the two change
places.

* A further click with **Ctrl** removes the range and marks a new start.
* A start without an end is no range: it disappears when you move the slider or use another control.
* The marks are not saved. They are gone when the window shows another version or is closed.

With **Marked range only** pressed, **Play** starts at the start of the range if the video stands outside of it, and the
video stops at the end of the range, or starts the range again with **Endless loop**. You can still jump to any place.
Without a marked range the whole video is played.

## Trimming

Mark the part you want to keep and press **Trim Sequence** in the group **General** on the left. The range becomes a new
version of the video, which the window shows then; the former versions stay in the history. The button is disabled
without a marked range, while the video is not ready, while an earlier trim of this video is not done, while a project
is loaded and if the video already has as many versions as a medium can have.

The video is encoded again as MP4 (H.264 with AAC sound), so the cut is exact to the picture. This takes a while for a
long video and goes on if you close the window; the [status bar](#status-bar) shows it, and you can cancel it there.

## Tools, filters and AI

The tools on the left work like those of the [image editor](image-editor.md#changing-the-image): the group **General**
holds **Trim Sequence**, see [Trimming](#trimming). The filters and the tab **AI** are visible, but do nothing yet.

## Status bar

| Position | Entry                    | Meaning                                                       |
|----------|--------------------------|---------------------------------------------------------------|
| Left     | Resolution               | Width and height of the video in pixels                       |
| Left     | Frame rate               | Pictures per second, on average                               |
| Left     | Length                   | How long the video plays                                      |
| Left     | Size                     | File size of the current version                              |
| Right    | History                  | Number of versions of the video                               |
| Right    | Total                    | File size of all versions together                            |
| Right    | Button of the open edits | Only while actions for this video run or wait                 |

## History

**History** lists the versions of the video, the newest first. Selecting one only marks it; the window plays the newest
version. The settings of the main window decide whether the previews in the list never play, play while the mouse is over
their row or play all the time.

## When the video or the project goes away

* A medium that you move to another folder keeps its window, and the video goes on.
* A medium that you delete or replace closes its window at once. The question of the main window before that says that it
  is open.
* **New**, **Open** and closing the main window ask first while editor windows are open. If you go on, they close once the
  project is replaced or the application is left.

## What is remembered

The window opens the way you closed it last: position, size, maximized or not, the three dividers, the chosen tab, the
open groups of the tools and filters, the volume, the endless loop and whether only the marked range is played.
There is one state for all video windows, so the window closed last wins. The
first window is 1200 x 800 and centered over the main window.

The values are kept in the file `status.yaml` in the folder `.hocal-ai` of your home directory, under the key
`videoEditorWindow`:

```yaml
videoEditorWindow:
  bounds:
    x: 30.0
    y: 40.0
    width: 1200.0
    height: 800.0
  maximized: false
  dividers:
    toolsVideo: 0.13
    videoPanels: 0.85
    filtersHistory: 0.55
  tabs:
    rightTop: filters
  groups:
    tools: general
    filters: color
  volume: 1.0
  loop: false
  playRange: false
```

| Key below `videoEditorWindow` | Meaning                                                      | Default    |
|-------------------------------|--------------------------------------------------------------|------------|
| `bounds.x`, `bounds.y`        | Position of the window; without them it is centered          | none       |
| `bounds.width`, `.height`     | Size of the window in the normal state                       | 1200 x 800 |
| `maximized`                   | `true` if the window is maximized                            | `false`    |
| `dividers.toolsVideo`         | Divider between tools and video, from `0.0` to `1.0`         | `0.13`     |
| `dividers.videoPanels`        | Divider between video and right side, from `0.0` to `1.0`    | two filter buttons wide |
| `dividers.filtersHistory`     | Divider between upper panel and history, from `0.0` to `1.0` | `0.55`     |
| `tabs.rightTop`               | Chosen tab, `filters` or `ai`                                | `filters`  |
| `groups.tools`, `.filters`    | Open group; an empty text for all groups closed              | none       |
| `volume`                      | Loudness of the sound, from `0.0` to `1.0`                   | `1.0`      |
| `loop`                        | Whether a video starts again at its end                      | `false`    |
| `playRange`                   | Whether only the marked range of a video is played           | `false`    |
