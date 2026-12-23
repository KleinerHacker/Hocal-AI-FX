# Main Window

The main window shows your project and is the starting point for everything you do in Hocal AI.

```text
+--------------------------------------------------------------+
| File  Content                                                |
| [Open] [Save] [Save As] | [Export] [Import]                  |
+--------------------+-----------------------------------------+
| Project tree       | Gallery                                 |
|  (folders)         |  tiles of the selected folder           |
+--------------------+-----------------------------------------+
| All media: N                                  In folder: M   |
+--------------------------------------------------------------+
```

## Project tree

The tree on the left shows the folders of the project. The top node stands for the project itself; its media are the
ones that lie directly in the project, outside of every folder. Choose a node to select it.

## Gallery

The gallery in the middle shows the media of the selected node as tiles, each with a preview and its name. Media that
lie in sub folders are not shown. A node without media shows a short hint instead. An image medium of an opened
project shows its real picture, which fills the whole tile: what does not fit the proportions of the tile is cut off
at the edges, so all tiles look alike. The name lies over the lower edge of the picture on a half transparent black
background, in white. The tiles have a little space between them and cast a thin black shadow. While the mouse is over
a tile it grows by a quarter around its center and lies above its neighbours. A medium of another type, and an image
whose content cannot be read, shows an icon saying that the content cannot be displayed.

## Status bar

The status bar at the bottom shows two numbers: on the left all media of the project, on the right the media in the
selected node, sub folders not counted.

## Position and size are remembered

The main window opens the way you closed it: at the same position, in the same size, maximized or not, and with the
divider between the project tree and the gallery where you left it. A maximized window comes back to its former size
when you restore it. A window minimized when you close it is remembered as a normal window. If the remembered position
is no longer on a screen, for example because a monitor was removed, the window opens centered.

The values are written when the window is closed, into the file `status.properties` in the folder `.hocal-ai` of your
home directory. The application keeps further data in the same folder later on.

| Key                                       | Meaning                                               | Default    |
|-------------------------------------------|-------------------------------------------------------|------------|
| `window.main.bounds.x`, `.y`              | Position of the window; without them it is centered   | none       |
| `window.main.bounds.width`, `.height`     | Size of the window in the normal state                | 1280 x 800 |
| `window.main.state.maximized`             | `true` if the window is maximized                     | `false`    |
| `window.main.split.tree-gallery.position` | Divider between tree and gallery, from `0.0` to `1.0` | `0.25`     |

If the file is missing or cannot be read, the defaults are used and the file is written anew. You can delete it at any
time to get the original window back.

## Menus and toolbar

The toolbar below the menu bar repeats the most used entries. Hold the mouse over a button to see its name.

| Menu    | Entry         | Shortcut         | Toolbar | State                     |
|---------|---------------|------------------|---------|---------------------------|
| File    | New           | -                | -       | Available                 |
| File    | Open          | Ctrl+O           | Yes     | Available                 |
| File    | Save          | Ctrl+S           | Yes     | Available                 |
| File    | Save As       | Ctrl+Shift+S     | Yes     | Available                 |
| File    | Exit          | Alt+F4           | -       | Available                 |
| Content | Export...     | Ctrl+E           | Yes     | Not available yet         |
| Content | Import...     | Ctrl+I           | Yes     | Available                 |

* **New** starts an empty project: the tree, the gallery and both numbers show the empty project, and the project
  itself is selected. If the current project has unsaved changes, you are asked first whether to save them (see
  "Unsaved changes" below).
* **Open** lets you choose a project file (`*.hai`) and shows it instead of the current project. If the file is
  protected by a password, you are asked for it first; if you cancel, nothing changes. A file that cannot be opened
  - a wrong password, a damaged file or a file that is no project file - is reported in an error message, and the
  project you see stays as it is. The name of a project is the name of its file without the extension; the window title and the top node of the
  tree show it. A project without a file is shown as "Project" in the tree and has only the product name as title.
* **Save** writes the project into its file. A file that was protected by a password stays protected with the same
  password. A project that has no file yet is saved like **Save As**.
* **Save As** lets you choose a file and asks whether it is protected by a password; if so, you enter it twice. If
  you cancel either question, nothing is saved. A name without `.hai` gets the extension. The chosen file is the file of the project from then on, and its name
  is the name of the project.
* **Exit** closes the window like its close button or Alt+F4 do; if the project has unsaved changes you are asked
  first.
* **Import** lets you choose one or more image files and adds each as a new medium. The media go into the folder
  selected in the tree, or into the project itself if no folder is selected. A medium is named like its file without
  the extension; if a medium of the same name exists in that place (capitals do not matter), the new one gets a number
  in brackets, for example "Photo (2)". A file that is no image, is too large or cannot be read is listed in an error
  message, and the other files are imported anyway. Afterwards the project has unsaved changes.
* Entries marked "Not available yet" are shown with their icon and shortcut but are disabled until the later
  features that give them a function.

## Unsaved changes

When the project has changes that are not saved to a file yet, **New**, **Open** and every way of closing the window
ask "There are unsaved changes. Save them?". **Yes** saves first - you choose a file if the project has none - and
carries on only if the project was written; **No** carries on without saving; **Cancel**, ESC and the close button of
the question stop everything and leave the project as it is. A project that was just created, opened or saved has no
unsaved changes. Importing images changes the project, so the question appears after an import.
