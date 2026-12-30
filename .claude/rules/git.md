---
name: git
---

# GIT

* All changes are made through GIT: `git mv` to rename or move, `git rm` to delete, `git add` after creation
* Plans and plan status files (`.claude/plans`) are NOT excluded: they MUST be added and committed like every other file
* Commits, pushes, pulls or any other actions communicating with the Git server depend on where the
  session runs:
    * Cloud environment - the environment variable `CCR_AGENT_PROXY_ENABLED` is set:
        * commits and pushes to the branch assigned to the session are allowed without asking
        * creating a pull request stays the task of the user
        * every other branch, force pushes and history rewrites still need an explicit order of the user
    * User's own machine - the variable is NOT set, or the environment cannot be determined:
        * they MUST NEVER be invoked, should it be required, the user MUST be asked

## Branches

* ONE branch and ONE pull request per Feature Plan
    * ALL implementation plans of a Feature Plan are delivered through that one branch
    * A new branch is started only for the next Feature Plan, never per implementation plan
