# Feature Status: Project File Operations

Status: IN_PROGRESS

## Implementation Plans

| ID | Implementation Plan | Status |
|----|---------------------|--------|
| IP-01 | Project Manager Load And Save | COMPLETED |
| IP-02 | Password And Encryption Handling | COMPLETED |
| IP-03 | Open Save And Save As Wiring | NOT_STARTED |
| IP-04 | Modified Flag And Unsaved Changes Confirmation | NOT_STARTED |
| IP-05 | Real Image In Gallery And Preview | NOT_STARTED |
| IP-06 | Image Import | NOT_STARTED |
| IP-07 | Gallery Selection And Export | NOT_STARTED |
| IP-08 | Asynchronous Save | NOT_STARTED |
| IP-09 | Asynchronous Load | NOT_STARTED |

## Overall Progress

22%

## Notes

IP-01 and IP-02 are completed: `ProjectManager` loads and saves `.hai` files, plain or password protected, tells
whether a file needs a password, and the password prompt, the password choice and the error alert exist. The check of
the dialogs in the demo by the user is still open. IP-03, IP-05 and IP-07 may start next.
