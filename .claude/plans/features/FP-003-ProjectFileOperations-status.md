# Feature Status: Project File Operations

Status: IN_PROGRESS

## Implementation Plans

| ID | Implementation Plan | Status |
|----|---------------------|--------|
| IP-01 | Project Manager Load And Save | COMPLETED |
| IP-02 | Password And Encryption Handling | COMPLETED |
| IP-03 | Open Save And Save As Wiring | COMPLETED |
| IP-04 | Modified Flag And Unsaved Changes Confirmation | COMPLETED |
| IP-05 | Real Image In Gallery And Preview | COMPLETED |
| IP-06 | Image Import | COMPLETED |
| IP-07 | Gallery Selection And Export | COMPLETED |
| IP-08 | Asynchronous Save | NOT_STARTED |
| IP-09 | Asynchronous Load | NOT_STARTED |
| IP-10 | Asynchronous Import And Export | NOT_STARTED |

## Overall Progress

70%

## Notes

IP-01 to IP-07 are completed: `ProjectManager` loads and saves `.hai` files, plain or password protected, and
remembers the password of the held file; the main window opens, saves and saves as through the password dialogs and
the error alert; `ProjectManager` knows about unsaved changes and New, Open and closing the window ask before they
discard them. The gallery tile and the media preview show the real stored picture of an image medium, and "Import" adds
image files as new media, which marks the project modified. The gallery selects tiles (click, Ctrl, Shift, menu
"Selection" with Ctrl+A) and "Export" writes one medium into a file or several into a folder, asking once about
files that exist already. The check of the dialogs in the demo by the user is still open. IP-08 may start next.
