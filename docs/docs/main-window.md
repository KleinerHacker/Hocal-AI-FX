# Main Window

The main window shows your project and is the starting point for everything you do in Hocal AI.

```text
+--------------------------------------------------------------+
| File  Content                                                |
| [Open] [Save] | [Export] [Import]                            |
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
lie in sub folders are not shown. A node without media shows a short hint instead. For now the preview is an icon
only: one icon for images and one saying that the content cannot be displayed for every other medium.

## Status bar

The status bar at the bottom shows two numbers: on the left all media of the project, on the right the media in the
selected node, sub folders not counted.

## Menus and toolbar

The toolbar below the menu bar repeats the most used entries. Hold the mouse over a button to see its name.

| Menu    | Entry         | Shortcut         | Toolbar | State                     |
|---------|---------------|------------------|---------|---------------------------|
| File    | New           | -                | -       | Available                 |
| File    | Open          | Ctrl+O           | Yes     | Not available yet         |
| File    | Save          | Ctrl+S           | Yes     | Not available yet         |
| File    | Save As       | Ctrl+Shift+S     | -       | Not available yet         |
| File    | Exit          | Alt+F4           | -       | Available                 |
| Content | Export...     | Ctrl+E           | Yes     | Not available yet         |
| Content | Import...     | Ctrl+I           | Yes     | Not available yet         |

* **New** starts an empty project: the tree, the gallery and both numbers show the empty project, and the project
  itself is selected. It does not ask before it discards the current project, because nothing can be changed yet.
* **Exit** closes the application without a question.
* Entries marked "Not available yet" are shown with their icon and shortcut but are disabled until the later
  features that give them a function.
