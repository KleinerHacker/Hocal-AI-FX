# Main Window

The main window shows your project and is the starting point for everything you do in Hocal AI.

While Hocal AI starts, its logo appears alone on your desktop. The dotted circle in the ear turns as long as the
application is loading. Below the logo a short text says what is being loaded, above a progress bar. Where it is known
how far a job is, the bar fills and shows its percentage; otherwise it just keeps moving. Then the splash fades out and
the main window opens.

```text
+--------------------------------------------------------------+
| [Open] [Save]  Hocal AI                         _  [ ]  X    |
| File  Start                                                  |
| Media: [Import] [Export]   Selection: [All] [None]           |
+--------------------+-----------------------------------------+
| Project tree       | Gallery                                 |
|  (folders)         |  tiles of the selected folder           |
+--------------------+-----------------------------------------+
| All media: N                                  In folder: M   |
+--------------------------------------------------------------+
```

## Project tree

The tree on the left shows the folders of the project. The top node stands for the project itself; its media are the
ones that lie directly in the project, outside of every folder. Choose a node to select it; only one node is selected
at a time.

### Folder context menu

A right click on a node selects it and opens its menu:

| Entry          | What it does                                                                 | On the project node |
|----------------|------------------------------------------------------------------------------|---------------------|
| **New...**     | Asks for a name and creates a folder below the selected node                 | Available           |
| **Rename...**  | Asks for the new name of the folder; the field holds the current one         | Disabled            |
| **Cut**        | Remembers the folder so that **Paste** moves it                              | Disabled            |
| **Copy**       | Remembers the folder so that **Paste** duplicates it                         | Disabled            |
| **Paste**      | Puts the remembered folder or media into the selected node                   | Available           |
| **Delete...**  | Removes the folder after a question                                          | Disabled            |
| **Properties** | Opens a window with the counts and sizes of what the node holds              | Available           |

While the tree has the focus, **F2** renames the selected folder, **Ctrl+X** and **Ctrl+C** cut and copy it, **Ctrl+V**
pastes into it and **Delete** removes it after a question, each only if its entry of the menu is available. Click a
tile of the gallery to give these keys back to the media.

* A folder name must not be empty, must not start or end with a space, must not contain characters that are not allowed
  in a file name, may have at most 255 characters and must differ from the names of the folders beside it (capitals do
  not matter). **OK** is available only for such a name.
* **Cut** moves nothing by itself; the folder moves with **Paste**, once, in the same way as with the mouse, see
  "Moving folders and media". A folder that was copied can be pasted as often as you like; if its name is taken in the
  new place, the pasted copy gets a number in brackets, for example "Images (2)". The remembered folder is forgotten
  when you start or open another project.
* **Delete** removes the folder, all its sub folders and all media in them with every version. You are always asked
  first; **Cancel** is the default. There is no undo, but not saving the project keeps the saved file as it is.
* Creating, renaming, pasting and deleting are unsaved changes of the project.

### Moving folders and media

Drag a folder onto another folder, or onto the project node, to move it there with everything in it. Drag media from
the gallery onto a node of the tree to move them into it: dragging a selected tile takes the whole selection, dragging
another tile takes only that one. The node that can take what you drag is highlighted. A folder cannot be dropped onto
itself, one of its sub folders or the node it lies in already, the project node cannot be dragged, and media cannot be
dropped onto the node you are looking at. The window is blocked by a pop-up while the move runs.

If the new place already holds a folder of the same name, you are asked what to do:

| Answer      | What happens                                                                                        |
|-------------|------------------------------------------------------------------------------------------------------|
| **Replace** | The folder at the target is deleted with all its content, after a second question                  |
| **Merge**   | The content goes into the folder at the target; sub folders of the same name are merged as well      |
| **Rename**  | You enter another name for the moved folder                                                         |
| **Cancel**  | Nothing is moved; this is the default, also for ESC and the close button                            |

If the new place already holds media of the same names, including those met while folders are merged, one question asks
what happens with all of them: **Replace** (after a second question; the media at the target are deleted with all their
versions), **Rename** (the moved ones get a number in brackets) or **Cancel**. **Replace** is not available while media
are exported.

Moving is an unsaved change of the project. Nothing can be dragged while the project is saved, loaded or moved, or
media are imported.

### Folder properties

**Properties** shows the number of sub folders and media of the node, everything below it included. The tab **Current
version** counts only the newest version of every medium: its rough size and, for each kind of media, the number and
size. The tab **All versions** does the same for all versions kept in the history. The kind - **Image**, **Video**,
**Audio** or **Other** - follows from the MIME type of the file and is shown with an icon. The window changes nothing;
**Close**, ESC or its close button close it.

## Gallery

The gallery in the middle shows the media of the selected node as tiles, each with a thumbnail and its name. Media that
lie in sub folders are not shown. A node without media shows a short hint instead. The tile of an image shows the
thumbnail of its current version, which fills the whole tile: what does not fit the proportions of the tile is cut off
at the edges, so all tiles look alike. The name lies over the lower edge of the thumbnail on a half transparent black
background, in white. The tiles have a little space between them and cast a thin black shadow. While the mouse is over
a tile it grows by a quarter around its center and lies above its neighbours. A medium of another type shows an icon
saying that the content cannot be displayed.

The tile of a video shows a short preview of the video, at most five seconds taken from across its whole length. It
shows its first picture and plays in an endless loop while the mouse is over the tile; in the [settings](#settings) you
can choose that the previews never play or always play. A preview that cannot be seen, for instance one you scrolled out
of view, does not play. Without a preview the tile shows the icon of a video.

Thumbnails are stored in the project file. A missing one, for instance right after an import, is created in the
background: meanwhile the tile shows the icon of an image or a video with a progress indicator over it, and you can go on
working. The icon stays if the content cannot be read; the preview of a video also needs [FFmpeg](#ffmpeg).

A double click on the tile of an image opens it in the [image editor](image-editor.md), that of a video in the
[video editor](video-editor.md), which needs [FFmpeg](#ffmpeg). A tile of another medium does nothing on a double
click.

### Selecting media

Click a tile to select it; a coloured frame marks selected tiles. Ctrl+click adds a tile to the selection or
takes it out again, Shift+click selects all tiles from the one you clicked last without Shift to the one you click now,
and Ctrl+Shift+click adds that range. A click on empty space in the gallery clears the selection, and so does
choosing another node in the tree. The group **Selection** of the ribbon has the same effect with the mouse: **Select
All** (Ctrl+A) selects every tile of the gallery and **Select None** clears the selection.

A right click on a tile opens a context menu for the selected tiles; a tile that is not selected becomes the selection
first. It offers **Edit** (no function yet), **Rename...**, **Export...**, **Cut**, **Copy**, **Paste** and **Delete**,
all but the first and **Export...** with their shortcuts.

**Rename...** (or **F2**) asks for the new name of the selected medium; it is available while exactly one medium is
selected and nothing is saved, loaded, moved or imported. The name follows the rules of folder names and must differ
from the names of the other media beside it (capitals do not matter). Renaming is an unsaved change of the project.

### Cutting, copying and pasting media

**Cut** and **Copy** remember the selected tiles of the gallery; they are available in the group **Clipboard** of the
ribbon, in the context menu of the tiles and with Ctrl+X and Ctrl+C. **Paste** (ribbon, context menu of the tiles,
Ctrl+V) puts them into the folder the gallery shows; **Paste** in the context menu of the folder tree puts them into
the chosen node.

* Cut media move when they are pasted, in the same way as by dragging them; afterwards nothing is left to paste. They
  cannot be pasted into the folder they are in already.
* Copied media get their own content and can be pasted as often as you like. Pasted into their own folder, the copies
  get a number in brackets.
* If the target already holds media of the same names, you are asked what to do, as described under "Moving folders and
  media".
* Folders and media share one clipboard: what you cut or copy last replaces what was there. Deleted media leave it, and
  so does everything when you start or open another project.
* Pasting is an unsaved change of the project. The window is blocked by a pop-up while it runs, and nothing can be
  pasted while the project is saved, loaded or moved, or media are imported.

## Status bar

The status bar at the bottom shows two numbers on the left, divided by a line: all media of the project, then the media in
the selected node, sub folders not counted.

While the project is saved, or media are imported or exported, the status bar also shows on the right a turning
indicator with the name of the operation (**Saving**, **Importing** or **Exporting**). Only one of them runs at a time.

At the very right a button appears while edits of the [image editor](image-editor.md) run or wait in the background. It
shows their number; a click opens the list with every edit, its name, its image and its state (**Running**, **Waiting**
or **Paused**), and a button that cancels it. The button is disabled once the edit can no longer be cancelled. What the
application does on its own, such as the creation of thumbnails, is not listed.

If the application finds no OpenCL device, the status bar shows the warning **No GPU acceleration** on the right. Image
filters then run on the processor and take longer. OpenCL comes with the driver of the graphics card; installing or
updating that driver usually removes the warning.

## FFmpeg

Videos are handled by [FFmpeg](https://ffmpeg.org/). It is not part of the download of the application: at the first
start the splash screen downloads it (about 60 MB on Linux, 170 MB on Windows) into `Tools/ffmpeg` of the installation
directory, the folder above `libs`. Every further start only checks it: `ffmpeg` and `ffprobe` have to run and report
exactly the version the application is made for. A missing, damaged or different FFmpeg is downloaded again, and it is
never used. The build is an LGPL build of [BtbN/FFmpeg-Builds](https://github.com/BtbN/FFmpeg-Builds).

FFmpeg tells whether a file you import is a video. Without it no video can be imported; videos that are part of a
project already are kept, saved and exported all the same.

Without network, or if the installation directory cannot be written, the application starts all the same and the status
bar shows the warning **No video support**. The next start tries again.

## Position and size are remembered

The main window opens the way you closed it: at the same position, in the same size, maximized or not, and with the
divider between the project tree and the gallery where you left it. A maximized window comes back to its former size
when you restore it. A window minimized when you close it is remembered as a normal window. If the remembered position
is no longer on a screen, for example because a monitor was removed, the window opens centered.

The values are written when the window is closed, into the file `status.yaml` in the folder `.hocal-ai` of your
home directory. Everything of the main window lies under the key `mainWindow`:

```yaml
mainWindow:
  bounds:
    x: 30.0
    y: 40.0
    width: 1280.0
    height: 800.0
  maximized: false
  dividers:
    treeGallery: 0.25
```

| Key below `mainWindow`      | Meaning                                               | Default    |
|-----------------------------|-------------------------------------------------------|------------|
| `bounds.x`, `bounds.y`      | Position of the window; without them it is centered   | none       |
| `bounds.width`, `.height`   | Size of the window in the normal state                | 1280 x 800 |
| `maximized`                 | `true` if the window is maximized                     | `false`    |
| `dividers.treeGallery`      | Divider between tree and gallery, from `0.0` to `1.0` | `0.25`     |

If the file is missing or cannot be read, the defaults are used and the file is written anew. A single value that is
unusable is replaced by its default. You can delete the file at any time to get the original window back. The former
file `status.properties` is no longer read and can be deleted.

## Settings

The **Settings** icon at the bottom of the **File** tab opens the settings window. It has the category **General**
(largest number of remembered files, and a button that clears the recent files), the category **Appearance** (size of
the gallery tiles, how much the tile under the mouse grows, how often the ages in a history are updated, and when the
previews of videos play, one choice for the gallery and one for the history) and the
category **Image Editor** (how far one step of the zoom goes in the [image editor](image-editor.md)). **OK** applies and
stores the changes; **Cancel**, ESC and closing the window discard them.

The values are kept in the file `settings.yaml` in the same folder, ordered by category. You can also edit the file while
the application is closed; your values then apply at the next start.

```yaml
general:
  openRecent:
    - /home/user/projects/holiday.hai
  recentlySaved:
    - /home/user/projects/holiday.hai
  maxOpenRecent: 10
appearance:
  tileScale: 1.0
  hoverZoom: 1.25
  historyRefreshSeconds: 30
  galleryVideoPreview: "hover"
  historyVideoPreview: "hover"
imageEditor:
  zoomStep: 0.1
```

| Key                     | Meaning                                                          | Default | Range        |
|-------------------------|------------------------------------------------------------------|---------|--------------|
| `general.openRecent`    | Opened and saved project files, newest first                     | empty   | -            |
| `general.recentlySaved` | Saved project files, newest first                                | empty   | -            |
| `general.maxOpenRecent` | Largest number of files per list; `0` remembers none             | `10`    | `0` or more  |
| `appearance.tileScale`  | Size of the gallery tiles                                        | `1.0`   | `0.75`-`1.25`|
| `appearance.hoverZoom`  | Growth of the tile under the mouse, relative to the tile's size  | `1.25`  | `1.0`-`1.5`  |
| `appearance.historyRefreshSeconds` | How often the age in the history of a medium is updated | `30` | `10`-`60` |
| `appearance.galleryVideoPreview` | When the previews of videos play in the gallery | `hover` | `never`, `hover`, `always` |
| `appearance.historyVideoPreview` | When the previews of videos play in the history | `hover` | `never`, `hover`, `always` |
| `imageEditor.zoomStep`  | One step of the zoom in the image editor, `0.1` for 10 %         | `0.1`   | `0.05`-`0.5` |

The two lists are filled whenever you open or save a project. A missing or unusable value gets its default, a value
outside of its range is limited to it.

## Window frame, ribbon and caption bar

The window has its own frame with a caption bar: on its left the buttons **Open** and **Save**, followed by the title
of the window, and on its right the buttons to minimize, maximize and close it. Hold the mouse over **Open** or **Save**
to see its name. Below the caption bar the ribbon shows the tab **Start** with the groups **Media** (**Import** and
**Export** as small icon buttons, each explaining itself in its tooltip) and **Selection** (**Select All**, **Select None**); the ribbon cannot be
collapsed. The tab **File** opens a full page, see "The File page". **Delete** has no button: use the Delete key or the
context menu of the tiles.

## The File page

The **File** page has the entries **New**, **Open** and **Save** on its left and shows the page of the chosen entry
beside them; **New** is chosen whenever you open it. At the bottom are the icons **Settings** and **Exit**; hold the
mouse over one to see its name. Choosing an action closes the **File** page and carries the action out.

* **New** lists the project templates. **Empty project** starts without any folder. **Structured by media type** starts
  with the folders **Images** and **Videos**, named in the language of the application. Behind them stand the templates
  you added yourself as YAML files, see [Project Templates](project-templates.md).
* **Open** has the button **Browse**, which lets you choose a project file, and below it the recently opened and saved
  files, newest first, each with its name and full path. A click opens the file. A file that no longer exists is
  reported in an error message and removed from the list.
* **Save** has the buttons **Save** and **Browse** ("Save As"), and below them the folders of the recently saved and
  opened files that still exist. A click on a folder opens the "Save As" chooser in that folder.

| Place                   | Entry            | Shortcut     | State                          |
|-------------------------|------------------|--------------|--------------------------------|
| File tab, New           | Templates        | -            | Available                      |
| Caption bar, File tab   | Open / Browse    | Ctrl+O       | Available                      |
| Caption bar, File tab   | Save             | Ctrl+S       | Available with unsaved changes |
| File tab, Save          | Browse (Save As) | Ctrl+Shift+S | Available                      |
| File tab, bottom        | Settings, Exit   | -            | Available                      |
| Ribbon                  | Export           | Ctrl+E       | Available with a selection     |
| Ribbon                  | Import           | Ctrl+I       | Available                      |
| Delete key, tile menu   | Delete           | Delete       | Available with a selection     |
| F2, tile menu           | Rename           | F2           | Available with one medium      |
| Ribbon, tile menu       | Cut              | Ctrl+X       | Available with a selection     |
| Ribbon, tile menu       | Copy             | Ctrl+C       | Available with a selection     |
| Ribbon, tile menu       | Paste            | Ctrl+V       | Available with media to paste  |
| Ribbon                  | Select All       | Ctrl+A       | Available                      |
| Ribbon                  | Select None      | -            | Available                      |

What the actions do:

* **New** starts a project from a template: the tree, the gallery and both numbers show the new project, and the project
  itself is selected. Its folders alone are no unsaved change. If the current project has unsaved changes, you are asked first whether to save them (see
  "Unsaved changes" below).
* **Open** (**Browse** on the page "Open", or a recent file) shows a project file (`*.hai`) instead of the current project. If the file is
  protected by a password, you are asked for it first; if you cancel, nothing changes. A file that cannot be opened
  - a wrong password, a damaged file or a file that is no project file - is reported in an error message, and the
  project you see stays as it is. The name of a project is the name of its file without the extension; the window title and the top node of the
  tree show it. A project without a file is shown as "Project" in the tree and has only the product name as title.
* **Save** writes the project into its file. It is available only while the project has unsaved changes, which an
  asterisk behind the name of the project shows in the window title and in the top node of the project tree. A file that was protected by a password stays protected with the same
  password. A project that has no file yet is saved like **Save As**.
* **Save As** (**Browse** on the page "Save", or a recent folder) lets you choose a file and asks whether it is protected by a password; if so, you enter it twice. If
  you cancel either question, nothing is saved. A name without `.hai` gets the extension. The chosen file is the file of the project from then on, and its name
  is the name of the project.
* **Exit** closes the window like its close button or Alt+F4 do; if the project has unsaved changes you are asked
  first.
* **Delete** removes the selected media from the project, also from the context menu of the tiles and with the Delete
  key. You are always asked first ("Delete the selected medium? This cannot be undone."); Cancel, the default, ESC and
  closing the question delete nothing. The media and their stored content are gone from the project; there is no undo
  but not saving the project keeps the saved file as it is. Afterwards the project has unsaved changes.
* **Import** lets you choose one or more image or video files and adds each as a new medium. The media go into the folder
  selected in the tree, or into the project itself if no folder is selected. A medium is named like its file without
  the extension; if a medium of the same name exists in that place (capitals do not matter), the new one gets a number
  in brackets, for example "Photo (2)". A video is a file in which FFmpeg finds a moving picture; a single picture and a
  sound file with a cover picture are none. A file that is neither an image nor a video, is larger than 512 MiB or
  cannot be read is listed in an error message, and the other files are imported anyway. Afterwards the project has
  unsaved changes.
* **Dragging files in** from your file manager imports them as well: onto the gallery into the shown folder, onto a
  folder of the tree (or the project root) into that folder. Dropping is possible if at least one of the files is an
  image or a video; everything else, directories included, is named in one message. While a save, an import or a load runs, and
  while moving, nothing can be dropped.
* **Clipboard of your system:** "Copy" (media or a folder) also puts them as files onto the clipboard, so you can paste
  them into your file manager. "Paste" imports image and video files you copied elsewhere, like dropping them, or a copied picture
  (a screenshot, an image of a web page) as a new medium "Pasted image". "Cut" stays inside of the application. The
  copies are **not encrypted**, also for an encrypted project; they are removed when the application is closed.
* **Dragging out** into your file manager copies: selected media arrive as files named after them with the content of
  their last version, a folder of the tree arrives as a directory with its sub folders and media. Equal names get a
  number, and characters a file system does not take are replaced. It also works while a save, an import or an export
  runs. The copies are **not encrypted**, also for an encrypted project. The application keeps temporary copies until
  it is closed; after a crash they are deleted at the next start.
* **Export** writes the selected media out of the project; it is disabled while no medium is selected. One selected
  medium asks for a file, proposed with its name and the extension of its current version; the system asks before it
  replaces an existing file. Several selected media ask for a folder and are written there, each under its name and
  extension. If files of these names exist in the folder already, one question asks what happens with all of them:
  **Rename** (the default) keeps the existing files and gives the exported ones a number in brackets, **Overwrite**
  replaces them, **Skip** does not write those media, and **Cancel** writes nothing. A medium that cannot be written
  is listed in an error message, and the others are written anyway. The exported files are plain files at the place
  you chose. Exporting does not change the project, so it has no unsaved changes afterwards.

## Operations in the background

Only one action runs in the background at any time. Which one goes first depends on what it is:

1. **Operations** start at once: saving, loading, importing, exporting, moving and pasting media. Only one of them can
   run; the others are disabled until it has ended.
2. **Edits** of images wait in line, in the order you asked for them. An operation pauses the running edit, which goes
   on afterwards.
3. **Automatic actions**, such as the creation of thumbnails, run when nothing else waits.

While an operation runs, these entries are disabled in the ribbon, the caption bar, the File tab and the context menus
of the tiles and the folders: New, Open, recent entries, Save, Save As, Import, Export, Delete, moving and pasting
media, and dropping files into the window. New folder, Rename and copying a folder stay usable while media are
exported.

Loading, moving and pasting change what you see, so a pop-up blocks the window until they are done; with saving,
importing and exporting you can go on working. The project you see is replaced only when loading has succeeded.

If **New** or **Open** would replace the project while edits are still open, you are asked what to do:

* **Wait** blocks the window until the edits are stored and then goes on.
* **Discard** goes on; the open edits are dropped with the old project. If the file cannot be opened, they stay.
* **Cancel** keeps the project.

If you close the window while an operation or an edit is open, you are asked what to do:

* **Wait and exit** blocks the window with a pop-up until everything has ended and then closes it, with the usual
  question about unsaved changes. If an operation or edit ended with an error, the window stays open so that you can read
  the message.
* **Exit now** aborts the running operation and closes the window at once, without the question about unsaved changes.
  A project file that is just being replaced is finished in the background, so it is never left half written. With open
  edits only, they are dropped and you are still asked about unsaved changes.
* **Cancel** keeps the window open and everything running.

## Unsaved changes

While windows of the [image editor](image-editor.md) or the [video editor](video-editor.md) are open, **New**, **Open** and every way of closing the main window
ask first whether to go on, because these windows are closed by it; **No**, the default, stops the action. A question
about deleting or replacing media says in addition if one of them is open, and its editor window closes with it.

When the project has changes that are not saved to a file yet, **New**, **Open** and every way of closing the window
ask "There are unsaved changes. Save them?". **Yes** saves first - you choose a file if the project has none - and
carries on only if the project was written; **No** carries on without saving; **Cancel**, ESC and the close button of
the question stop everything and leave the project as it is. A project that was just created, opened or saved has no
unsaved changes. Importing images changes the project, so the question appears after an import.
