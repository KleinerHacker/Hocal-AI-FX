# Image Editor

Double click the tile of an image in the gallery of the [main window](main-window.md) to edit it. The image opens in an
editor window of its own, with an entry of its own in the task bar. A video opens in the
[video editor](video-editor.md); other media do not open.

```text
+--------------------------------------------------------------+
| Sunset - Hocal AI                               _  [ ]  X    |
+--------------------------------------------------------------+
| View                                                         |
| [Zoom In] [Zoom Out] [Reset]                                 |
|            Zoom                                              |
+----+--------------+----------------------+------------+------+
| T  | Tools        |                      | Filters/AI | F    |
| o  |  > General   |        image         +------------+ A    |
| o  |    [Crop]    |                      | History    | H    |
+----+--------------+----------------------+------------+------+
| 1920 × 1080 | ≈ 1.2 MB | 100%   History: 3 | Total: ≈ 3.4 MB   |
+--------------------------------------------------------------+
```

Every image gets one editor window. A double click on an image that is open already brings its window to the front.
Several images can be open at the same time, and you can go on working in the main window.

## The image

The image in the middle is shown at 100 %. You can zoom between 50 % and 200 %:

| Tab **View**, group **Zoom** | Shortcut | Mouse                      | Effect                    |
|------------------------------|----------|----------------------------|---------------------------|
| **Zoom In**                  | Ctrl++   | Ctrl and the wheel forward | One step larger           |
| **Zoom Out**                 | Ctrl+-   | Ctrl and the wheel back    | One step smaller          |
| **Reset**                    | Ctrl+0   | -                          | Back to 100 %             |

The shortcuts work on the number pad as well. A button is disabled while it would change nothing, for instance **Reset**
at 100 %. One step is 10 %; choose another size in the category **Image Editor** of the
[settings](main-window.md#settings). The steps count from 100 %.

An image smaller than the space stays in the middle, a larger one can be scrolled.

## Changing the image

Every change is stored at once as a new version of the image in the project, so there is nothing to confirm when you
close the editor. The original and all earlier versions stay in the project. The change is written to the project file
when you save the project in the main window. A medium holds at most 1000 versions.

Tools and filters are sorted into groups; open a group to see what it holds. An edit is computed in the background:
a turning indicator over the image shows that edits are open. You can apply several filters one after the other; each
works on the result of the one before. The tools that need a region, such as **Crop**, are disabled until the open edits
are stored, because the image they would work on is about to change. While the project is saved or media are imported,
edits wait and are computed afterwards; while a project is loaded, tools and filters are disabled.

Open edits are listed in the [status bar](#status-bar) of the editor and in that of the main window, where you can
cancel them. Closing the editor window does not cancel them.

* **Crop** (tools, group **General**): drag a rectangle over the image. Everything outside of it is darkened while you
  drag; the image is cut when you release the mouse button.
* **Filters** (tab **Filters**, group **Color Filters**): click the button of a filter. Its window shows a preview and
  the settings of the filter; **Apply** changes the image, **Cancel** leaves it. **Negative**, **Black and White** and
  **Grayscale** are described with example images under [Image Filters](filters.md). Filters run on the graphics card
  if there is an OpenCL device, otherwise on the processor.

The tab **AI** beside **Filters** has no functions yet.

## Status bar

The status bar at the bottom of the editor tells you about the image of the window.

| Position | Entry                     | Meaning                                                                      |
|----------|---------------------------|------------------------------------------------------------------------------|
| Left     | Resolution                | Width and height of the image in pixels; `–` if the image cannot be read     |
| Left     | Size                      | File size of the current version                                             |
| Left     | Zoom                      | The current zoom in whole percent                                            |
| Right    | **No GPU acceleration**   | Only without an OpenCL device; filters then run on the processor             |
| Right    | History                   | Number of versions of the image                                              |
| Right    | Total                     | File size of all versions together                                           |
| Right    | Button of the open edits  | Only while edits of this image are open; it opens the list to cancel them    |

The list holds the edits of this image only. Saving, importing and exporting are shown in the main window.

## History

**History** lists the versions of the image, the newest first, each with its thumbnail, its name and its age. While the
thumbnail of a version is being created, the icon of its kind is shown with a progress indicator over it. The preview of
a video version plays while the mouse is over its row; the settings of the main window can stop that or let it play all
the time.
Hold the mouse over the age to see the exact time. How often the ages are brought up to date is set in the settings of
the main window. The editor always shows and edits the newest version.

## When the image or the project goes away

* A medium that you move to another folder keeps its editor window.
* A medium that you delete or replace closes its editor window at once. The question of the main window before that
  says that it is open.
* **New**, **Open** and closing the main window ask first while editor windows are open. If you go on, the editor
  windows close once the project is replaced or the application is left. If opening a file fails, they stay open.

## What is remembered

The editor opens the way you closed it last: position, size, maximized or not, the three dividers, the chosen tab, the
zoom and the open groups. There is one state for all editor windows, so the window closed last wins. The first editor
is 1200 x 800 and centered over the main window.

The values are kept in the file `status.yaml` in the folder `.hocal-ai` of your home directory, under the key
`imageEditorWindow`:

```yaml
imageEditorWindow:
  bounds:
    x: 30.0
    y: 40.0
    width: 1200.0
    height: 800.0
  maximized: false
  dividers:
    toolsImage: 0.13
    imagePanels: 0.85
    filtersHistory: 0.55
  tabs:
    rightTop: filters
  zoom: 1.0
  groups:
    tools: general
    filters: color
```

| Key below `imageEditorWindow` | Meaning                                                    | Default    |
|-------------------------------|------------------------------------------------------------|------------|
| `bounds.x`, `bounds.y`        | Position of the window; without them it is centered        | none       |
| `bounds.width`, `.height`     | Size of the window in the normal state                     | 1200 x 800 |
| `maximized`                   | `true` if the window is maximized                          | `false`    |
| `dividers.toolsImage`         | Divider between tools and image, from `0.0` to `1.0`       | `0.13`     |
| `dividers.imagePanels`        | Divider between image and right side, from `0.0` to `1.0`  | two filter buttons wide |
| `dividers.filtersHistory`     | Divider between upper panel and history, from `0.0` to `1.0` | `0.55`   |
| `tabs.rightTop`               | Chosen tab, `filters` or `ai`                              | `filters`  |
| `zoom`                        | Zoom of the image, from `0.5` to `2.0`                     | `1.0`      |
| `groups.tools`, `.filters`    | Open group; an empty text for all groups closed            | none       |
