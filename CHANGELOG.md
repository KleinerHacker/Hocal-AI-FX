# hocal-ai-fx Changelog

## [Unreleased]

* A double click on a video opens it in a window of its own, which plays it with sound: play and pause (also with the
  space key), a position slider, the time, a volume slider and a button for an endless loop; it shows the history of the video and its resolution,
  frame rate, length and size. Filtering videos is not possible yet
* Video window: mark a range on the timeline with Ctrl + click, play only this range, and trim the video to it; the
  result is a new version in the history of the video
* Videos show a short animated preview in the gallery and the history instead of the icon; it plays while the mouse is
  over it. In the settings ("Appearance") you choose for the gallery and the history separately whether the previews
  never play, play on mouse over or always play
* Videos can be part of a project: they are imported like images by file chooser, drag and drop or clipboard, show the
  icon of a video in the gallery and are saved and exported unchanged; without FFmpeg they are rejected with that reason
* Large media are no longer held in memory as a whole while they are imported, saved, opened and exported
* Preparation for videos: at the start the application downloads FFmpeg into the folder "Tools" of its installation and
  checks it at every further start; without it the application starts as before and its status bar warns "No video
  support"
* Image editor: the new filter "Black and White" turns an image into two colours by an adjustable threshold, optionally
  inverted, with a light and a dark colour of your choice
* Image editor: the new filter "Grayscale" turns an image into shades of grey; you set how much red, green and blue
  count
* Image editor: the filters are in the group "Color Filters", which replaces their group "General"
* Image editor: each filter is a button with icon and name, two next to each other by default; it opens a window with
  a preview and the settings of the filter. Changes show in the preview only until you press "Apply"; "Cancel" leaves the image as it is
* The settings window can be resized, but not below its previous size; it cannot be maximized or minimized, and the
  folder properties cannot be minimized
* A window that was maximized no longer remembers the size of the screen as its normal size
* The image editor has a status bar: resolution, file size and zoom of the image on the left; on the right the warning
  "No GPU acceleration", the number of versions, their total size and the open edits of this image, which can be
  cancelled there
* Only one action runs in the background at a time: saving, loading, importing, exporting, moving and pasting start at
  once and disable each other (export included); edits of images wait in line and pause meanwhile; thumbnails are
  created when nothing else waits
* Filters and "Crop" of the image editor run in the background, also while the project is saved; several filters can be
  applied one after the other, and an indicator over the image shows open edits
* A new button at the right of the status bar lists the edits that run or wait; edits can be
  cancelled there
* While edits are open, "New", "Open" and closing the application ask whether to wait or to discard them
* While the application starts, a splash screen without a window frame shows the logo with a shadow and a turning
  dotted circle in its ear; below it a text says what is loading, above a progress bar that shows a percentage where one is known; the main
window opens when settings, window state and project templates are read
* The tiles of the gallery and the versions in the history of the image editor show thumbnails. They are stored in the
  project file; missing ones are created in the background, shown by a progress indicator on the tile or version
* Image editor: a double click on an image in the gallery opens it in a window of its own, one per image, with zoom
  (ribbon tab "View", Ctrl++, Ctrl+-, Ctrl+0, or Ctrl and mouse wheel, 50 to 200 %), the tool "Crop", the filter "Negative" and the history of the image; every change
  is stored at once as a new version. The window remembers its position, size, state, dividers, tab, zoom and open
  groups
* While editor windows are open, "New", "Open" and closing the application ask first, and the question before media are
  deleted or replaced says if one of them is open; its window then closes
* The settings window has the new section "History" in the category "Appearance": you choose how often, from 10 to 60
  seconds (30 by default), the age of the versions in the history of the image editor is updated; the settings of the
  gallery tiles stand under the heading "Gallery"
* The settings window has the new category "Image Editor": you choose how far one step of the zoom goes, from 5 to 50 %
  (10 % by default)
* The status bar warns "No GPU acceleration" if no OpenCL device is found; the image filters of the image editor then
  run on the processor
* Copy also puts media and folders as files onto the clipboard, and Paste imports image files or a picture copied in
  another application; what leaves the application is not encrypted, also for an encrypted project
* Media and folders can be dragged out of the window into the file manager: media as files named after them with their
  last version, folders as directories
* Image files are imported by dragging them from outside onto the gallery (into the shown folder) or onto a folder of
  the tree; files that are no image are named in one message
* Media are renamed with "Rename..." of the context menu of the tiles or F2; the folder tree takes F2, Ctrl+X, Ctrl+C,
  Ctrl+V and Delete for the selected folder while it has the focus
* Selected media are cut, copied and pasted: with three buttons in the new ribbon group "Clipboard", the context menu
  of the tiles and Ctrl+X, Ctrl+C and Ctrl+V; "Paste" of the folder tree puts them into any folder; taken names are
  asked about like when dragging, and copies get their own content
* Folders are moved by drag and drop within the folder tree, and selected media by dragging them from the gallery onto
  a folder; if a name is taken, you choose to replace (asked twice), merge (folders), rename or cancel; cut and paste
  of a folder behaves the same
* The folder tree has a context menu (right click) with "New...", "Rename...", "Cut", "Copy", "Paste", "Delete..." and
  "Properties": folders are created and renamed through a dialog that accepts only usable, free names; cut and copied
  folders are pasted below another folder with a number in brackets if the name is taken; deleting removes the folder
  with everything in it after you confirmed a question; "Properties" shows the number of sub folders and media and
  their rough size by kind (image, video, audio, other), for the current versions and for all versions
* Every window of the application, the settings window included, has the same window frame as the main window
* Main window with its own frame (caption bar with "Open", "Save" and the title, ribbon with the tab "Start" and the
  "File" page), the folder tree of the project on the left, the
  media of the selected folder as tiles in the middle and a status bar with the number of all media and of the media
  in the selected folder; "New" starts an empty project and "Exit" closes the application
* The "File" page has the pages "New", "Open" and "Save": "New" starts a project from a template, empty or with the
  folders "Images" and "Videos"; "Open" offers "Browse" and the recently opened and saved project files; "Save" offers
  "Save", "Browse" ("Save As") and the recently used folders; a recent file that no longer exists is reported and
  forgotten
* Your own project templates: YAML files in `.hocal-ai/templates` of the home directory, with nested folders and
  optional translations, are offered on the page "New" behind the built-in templates
* Tooltips explain what the entries of the "File" page and the buttons of the ribbon do
* "Import" and "Export" of the ribbon are small buttons that show their icon only
* The icons "Settings" and "Exit" at the bottom of the "File" page open the settings window and close the application;
  in the settings window you change the number of remembered files, clear the recent files and set the tile size and
  hover zoom of the gallery
* "Open", "Save" and "Save As" work on project files (`*.hai`): "Open" asks for the password of an encrypted file,
  "Save As" asks whether the file is protected by a password and which one, and "Save" writes into the file of the
  project again, encrypted with the same password if it was; a file that cannot be opened or saved is reported in an
  error message and the shown project stays as it is; the name of a project is the name of its file, which the window title and the top node of the project tree show;
  the project file no longer holds a name of its own
* The gallery tiles and the media preview show the real picture of an image medium of an opened project, scaled to the
  space with its proportions kept; content that cannot be read as an image shows the "content cannot be displayed" icon
* "Import..." adds image files as new media: you choose one or more files, and each becomes a medium named like its
  file, in the folder selected in the tree or in the project; a name that is taken gets a number in brackets; files
  that are no readable image are listed in an error message while the others are imported; the project then counts as
  changed, so "New", "Open" and closing the window ask before they discard it
* The gallery tiles look alike whatever the size or the proportions of the picture: the picture fills the tile and is
  cut at the edges, the name lies in white on a half transparent black background over its lower edge, the tiles have
  a thin shadow and some space between them, and the tile under the mouse grows by a quarter
* The gallery tiles can be selected: click, Ctrl+click and Shift+click select, a click on empty space clears the
  selection, and a coloured frame marks the selected tiles; the ribbon group "Selection" has "Select All" (Ctrl+A) and
  "Select None" as large buttons
* "Export..." writes the selected media out of the project: one medium into a file you choose, several into a folder
  you choose, each under its name and extension; if files of these names exist already, you decide whether the new files
  are renamed, overwrite them or are skipped; media that cannot be written are listed in an error message
* A project with unsaved changes shows an asterisk behind its name in the window title and in the project tree, and "Save"
  is available only while there are unsaved changes
* Selected gallery tiles have a context menu (right click) with "Edit" (no function yet), "Export..." and "Delete"; the
  Delete key deletes the selection too. Deleting removes the selected media from the project
  after you confirmed a question, and the project then counts as changed
* Saving, opening, importing and exporting run in the background, so the window stays usable: the status bar shows a
  turning indicator with the name of each running operation, names one and counts the others (for example "Saving +1")
  when several run, and a click on it lists them all; entries that would collide with a running operation (for instance
  "Open" while a file is saved) are disabled; opening a file blocks the window with a pop-up until it is loaded; closing the
  window while an operation runs asks whether to wait and exit, to exit now or to cancel
* The main window remembers its position, size, maximized state and the position of the divider between the folder
  tree and the gallery, and opens the next time the way it was closed; the values are kept in the file
  `.hocal-ai/status.yaml` in the home directory of the user
* The settings are kept in the file `.hocal-ai/settings.yaml` in the home directory of the user: the recently opened and
  saved project files, the size of the gallery tiles (0.75 to 1.25) and how much the tile under the mouse grows (1.0 to
  1.5); values changed by hand apply at the next start
