---
description: Create a Feature Plan with its status file - a high-level plan that divides a feature into implementation plans.
---

# Feature Plan

Create a **Feature Plan** for the requested feature.

A Feature Plan describes **what the feature should achieve and how it is decomposed into multiple implementation
plans**. It does not describe individual code changes: it establishes the feature architecture, the dependencies
and a division into coherent implementation plans that are expanded later.

## Files

* Feature Plans in progress live in `.claude/plans/features/`; a completed one is moved to
  `.claude/skills/features/`, see Feature Completion
* Naming: `FP-<NUMBER>-<FeatureName>.md`, for example `FP-001-ProjectFileManagement.md`
  * `<NUMBER>`: three digits, sequential, the next free number over BOTH directories; a number is never reused
  * `<FeatureName>`: concise PascalCase
* Every Feature Plan has a status file `FP-<NUMBER>-<FeatureName>-status.md` in the same directory
* Every implementation plan lives in `.claude/plans/implementation/` as
  `FP-<FEATURE_NUMBER>-IP-<PLAN_NUMBER>-<PlanName>.md` (two digits for the plan number, PascalCase name)
  * A plan that belongs to no Feature Plan carries no `FP-` prefix
  * An implementation plan has NO status file; its progress is the ticked-off bullets of its plan file
* Every Feature Plan has exactly one overview file `.claude/plans/implementation/FP-<FEATURE_NUMBER>-Overview.md`
  with the name and path of the Feature Plan, one line per implementation plan (ID, name, file name) and the
  order of implementation with the prerequisites of each
  * It carries no progress information, is updated whenever a plan is added, renamed or removed, and is removed
    together with the last plan of the feature

## Status File

* It is the authoritative source for the status of the feature and of its implementation plans until the feature
  is completed; it holds no detailed planning information
* Statuses: `NOT_STARTED`, `IN_PROGRESS`, `BLOCKED`, `COMPLETED`
  * Overall status: `NOT_STARTED` if no plan has started, `IN_PROGRESS` if at least one is running, `BLOCKED` if an
    unresolved problem stops progress, `COMPLETED` if all plans are completed
  * Overall progress: completed plans of all plans, in percent
* The initial file contains all implementation plans of the Feature Plan:

```markdown
# Feature Status: <Feature Name>

Status: NOT_STARTED

## Implementation Plans

| ID | Implementation Plan | Status |
|----|---------------------|--------|
| IP-01 | <name> | NOT_STARTED |

## Overall Progress

0%

## Notes

Feature Plan created. No implementation plan has been started yet.
```

## Process

1. Inspect `.claude/plans/features/` and `.claude/skills/features/`: determine the next number, avoid a duplicate
   feature, reuse existing architectural decisions
2. Inspect the relevant parts of the repository: architecture, modules, abstractions, data flow, interfaces,
   persistence, configuration, tests, build and conventions
   * Prefer the architecture and conventions of the project; do not plan an idealized architecture
3. Define the feature as a whole - problem, behaviour, requirements, constraints, assumptions, open questions - and
   focus on the end state, not on steps
4. Divide it into implementation plans
   * Each plan is a meaningful unit (a domain capability, an API, persistence, infrastructure, a substantial
     refactoring, UI work, an integration, a migration, an independent test unit), never a collection of trivial
     file changes; do not split artificially
5. Determine the dependency graph: prerequisites, dependents, independence, interfaces other plans need; prefer
   parallelizable plans
6. Create the Feature Plan and its status file; modify no unrelated file

## Required Structure of the Feature Plan

1. **Objective** - the overall goal
2. **Current State** - relevant existing implementation and architecture
3. **Target State** - the desired state after the entire feature
4. **Requirements** - functional and technical, with constraints
5. **Architecture** - components, modules, interfaces, data flows, persistence, external integrations
6. **Implementation Plan Overview** - table with `ID | Implementation Plan | Objective | Dependencies`
7. **Implementation Plans** - per plan `IP-NN: <title>` with Objective, Scope (what belongs in and what does
   not), Affected Areas, Dependencies, Expected Result, Technical Considerations
8. **Dependency Graph** - explicit, as a tree
9. **Risks and Open Questions** - risks, unresolved decisions, assumptions
10. **Feature Completion Criteria** - observable outcomes, not implementation tasks

## Feature Completion

The feature is completed when its last implementation plan is completed. In the SAME change set as the last task
of that plan, in this order:

1. Rewrite the Feature Plan as a compressed description of what was actually built - FIRST, while everything it
   is made from is still in place
2. Remove the status file
3. Remove every file of the feature left in `.claude/plans/implementation/`: plan files and overview file
4. Move the Feature Plan with `git mv` to `.claude/skills/features/`, keeping its file name
5. Add one line for the feature to the index in `.claude/skills/features/SKILL.md`: number, name, path and
   the topics it covers
6. Replace every remaining reference to the old path of the Feature Plan with the new one
7. Search the whole repository for references to implementation plans of this feature (`IP-`) and replace each
   one with the feature number or the thing itself

The compressed Feature Plan contains: the objective in a few lines; the implementation (modules, packages and
formats as built, the behaviour); the decisions that differ from what was planned; the known limits; the completion
criteria as a ticked-off list. It no longer contains the current and target state, the requirements, the plan
overview, the sections of the plans, the dependency graph, and the risks. It names NO implementation plan and no
`IP-` ID anywhere.

The Feature Plan is NEVER removed; afterwards it is only changed to correct the description.

## References To Implementation Plans

Implementation plans are temporary. Their IDs, names and file paths are used ONLY inside the plan files of their
own feature: the Feature Plan in progress, its status file, its overview file and its implementation plans.

* FORBIDDEN in code (comment, KDoc, identifier, test name, resource, build file), in README, MkDocs, CHANGELOG, rules
  and skills
* FORBIDDEN in other features: their Feature Plans, status files, overview files and implementation plans
* From outside, name the feature number (`FP-001`) or the thing itself (class, module, format)

## Important Rules

* Do not implement anything, do not modify production or source code, do not create commits
* Do not create implementation plans unless explicitly requested
* Create exactly one Feature Plan and exactly one status file, both in `.claude/plans/features/`; never overwrite
  an existing Feature Plan
* If the feature is ambiguous, investigate the codebase first and document the unresolved questions; do not
  silently make major architectural decisions the codebase does not support
* Keep the Feature Plan stable; implementation progress belongs in the status file until the feature is completed
