# Feature Status: Project File Operations

Status: IN_PROGRESS

## Implementation Plans

| ID | Implementation Plan | Status |
|----|---------------------|--------|
| IP-01 | Project Manager Load And Save | COMPLETED |
| IP-02 | Password And Encryption Handling | COMPLETED |
| IP-03 | Open Save And Save As Wiring | COMPLETED |
| IP-04 | Modified Flag And Unsaved Changes Confirmation | NOT_STARTED |
| IP-05 | Real Image In Gallery And Preview | NOT_STARTED |
| IP-06 | Image Import | NOT_STARTED |
| IP-07 | Gallery Selection And Export | NOT_STARTED |
| IP-08 | Asynchronous Save | NOT_STARTED |
| IP-09 | Asynchronous Load | NOT_STARTED |

## Overall Progress

33%

## Notes

IP-01, IP-02 and IP-03 are completed: `ProjectManager` loads and saves `.hai` files, plain or password protected, and
remembers the password of the held file; the main window opens, saves and saves as through the password dialogs and
the error alert. The check of the dialogs in the demo by the user is still open. IP-04, IP-05 and IP-07 may start
next.
