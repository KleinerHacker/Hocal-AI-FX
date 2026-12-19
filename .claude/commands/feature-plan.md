# Feature Plan

Create a **Feature Plan** for the requested feature.

A Feature Plan is a high-level planning artifact that describes **what the feature should achieve and how it should be decomposed into multiple implementation plans**.

Unlike a normal implementation plan, do not describe every individual code change in detail. The purpose is to establish the overall feature architecture, identify dependencies, and divide the work into coherent implementation plans that can later be expanded into detailed implementation plans.

## Output Location

All Feature Plans **must be created in**:

```text
.claude/plans/features/
```

A completed Feature Plan is moved to `.claude/rules/feature/` and referenced in
`.claude/rules/features.md`, see Feature Completion.

Before creating a new Feature Plan, inspect both directories and determine the next available sequential number.

Use the following naming convention:

```text
FP-<NUMBER>-<FeatureName>.md
```

For example:

```text
.claude/plans/features/
├── FP-001-UserAuthentication.md
├── FP-002-AuditLogging.md
└── FP-003-UserImport.md
```

The number must:

* be sequential
* use three digits
* be determined from the existing Feature Plans, the completed ones in `.claude/rules/feature/` included
* use the next available number
* never overwrite or reuse the number of an existing Feature Plan

The Feature Plan filename should use a concise, descriptive PascalCase feature name.

## Feature Status

Every Feature Plan must have an associated status.

Prefer storing the status in a separate file:

```text
FP-<NUMBER>-<FeatureName>-status.md
```

For example:

```text
.claude/plans/features/
├── FP-001-UserAuthentication.md
├── FP-001-UserAuthentication-status.md
```

The status file must contain the current implementation status of the feature and its individual implementation plans.

The status file should be updated as implementation plans are completed.

Do not duplicate detailed planning information in the status file.

### Status Format

Use the following structure:

```markdown
# Feature Status: <Feature Name>

Status: NOT_STARTED

## Implementation Plans

| ID | Implementation Plan | Status |
|----|---------------------|--------|
| IP-01 | <name> | NOT_STARTED |
| IP-02 | <name> | NOT_STARTED |
| IP-03 | <name> | NOT_STARTED |

## Overall Progress

0%

## Notes

<optional notes>
```

Use only these statuses:

* `NOT_STARTED`
* `IN_PROGRESS`
* `BLOCKED`
* `COMPLETED`

The overall feature status should be derived from the implementation-plan statuses.

Suggested interpretation:

* `NOT_STARTED`: no implementation plan has started
* `IN_PROGRESS`: at least one plan is being implemented
* `BLOCKED`: progress is blocked by an unresolved dependency or problem
* `COMPLETED`: all implementation plans are completed

Calculate the overall progress based on the number of completed implementation plans.

## Process

### 1. Inspect Existing Feature Plans

Before creating the Feature Plan:

1. Inspect `.claude/plans/features/` and `.claude/rules/feature/`.
2. Determine the next available feature number.
3. Inspect existing Feature Plans if they are relevant to the requested feature.
4. Avoid creating a duplicate feature.
5. Reuse existing architectural decisions where appropriate.

### 2. Analyze the Existing System

Inspect the relevant parts of the repository before creating the plan.

Understand:

* existing architecture
* relevant modules and components
* existing abstractions
* data flow
* APIs and interfaces
* persistence
* configuration
* tests
* build and deployment structure
* existing conventions and patterns

Do not assume that the requested feature should be implemented according to an idealized architecture.

Prefer the architecture and conventions already established by the project unless there is a clear reason to change them.

### 3. Define the Feature

Describe the feature as a whole.

Establish:

* the problem being solved
* intended behavior
* functional requirements
* technical requirements
* architectural consequences
* affected components
* constraints
* assumptions
* open questions

Focus on the **end state**, not individual implementation steps.

### 4. Identify Implementation Boundaries

Divide the feature into logically coherent implementation plans.

Good boundaries may include:

* a new domain capability
* a new API
* persistence changes
* infrastructure changes
* substantial refactoring
* UI/frontend work
* external integrations
* migration work
* testing work where this constitutes a meaningful independent unit

Avoid creating plans that are merely collections of trivial file changes.

Each implementation plan must represent a meaningful unit of work that can later be expanded into a normal detailed implementation plan.

### 5. Define Dependencies

Determine the dependency graph between implementation plans.

For every implementation plan identify:

* prerequisites
* dependent plans
* whether it can be implemented independently
* interfaces or architectural changes required by other plans

Prefer parallelizable implementation plans where possible.

### 6. Create the Feature Plan

Create the Feature Plan in:

```text
.claude/plans/features/FP-<NUMBER>-<FeatureName>.md
```

Create the corresponding status file:

```text
.claude/plans/features/FP-<NUMBER>-<FeatureName>-status.md
```

Do not modify unrelated files.

## Required Feature Plan Structure

# Feature Plan: <Feature Name>

## 1. Objective

Describe the overall goal of the feature.

## 2. Current State

Describe the relevant existing implementation and architecture.

## 3. Target State

Describe the desired state after the entire feature has been implemented.

## 4. Requirements

### Functional Requirements

List the functional requirements.

### Technical Requirements

List the technical requirements and constraints.

## 5. Architecture

Describe the architectural changes required by the feature.

Include relevant:

* components
* modules
* interfaces
* data flows
* persistence
* external integrations

## 6. Implementation Plan Overview

Create a table:

| ID    | Implementation Plan | Objective | Dependencies |
| ----- | ------------------- | --------- | ------------ |
| IP-01 | ...                 | ...       | -            |
| IP-02 | ...                 | ...       | IP-01        |
| IP-03 | ...                 | ...       | IP-01        |
| IP-04 | ...                 | ...       | IP-02, IP-03 |

## 7. Implementation Plans

For each implementation plan:

### IP-01: <title>

**Objective**

Explain what this plan accomplishes.

**Scope**

Describe what belongs in this plan and what explicitly does not.

**Affected Areas**

List the relevant modules, components, APIs, etc.

**Dependencies**

List prerequisite implementation plans.

**Expected Result**

Describe the state of the system after this plan has been implemented.

**Technical Considerations**

Describe important design decisions, constraints, compatibility considerations, migration concerns, etc.

Repeat for every implementation plan.

## 8. Dependency Graph

Represent the dependency structure explicitly.

Example:

```text
IP-01
├── IP-02
│   └── IP-04
└── IP-03
    └── IP-04
```

## 9. Risks and Open Questions

List architectural risks, unresolved decisions, assumptions, and questions that must be answered before implementation.

## 10. Feature Completion Criteria

Define criteria that must be fulfilled for the entire feature to be considered complete.

These criteria should describe observable outcomes rather than individual implementation tasks.

## Status File Requirements

Create the status file alongside the Feature Plan.

The initial status file must contain all implementation plans identified in the Feature Plan.

Use:

```markdown
# Feature Status: <Feature Name>

Status: NOT_STARTED

## Implementation Plans

| ID | Implementation Plan | Status |
|----|---------------------|--------|
| IP-01 | <name> | NOT_STARTED |
| IP-02 | <name> | NOT_STARTED |
| IP-03 | <name> | NOT_STARTED |

## Overall Progress

0%

## Notes

Feature Plan created. No implementation plan has been started yet.
```

The status file is the authoritative source for the current implementation status of the feature,
until the feature is completed (see Feature Completion).

When an implementation plan is completed, update its status and recalculate the overall progress.

## Derived Implementation Plans

Every implementation plan derived from a Feature Plan lives in `.claude/plans/implementation/` and
must carry the number of the Feature Plan it came from, followed by the ID of the plan itself:

```text
FP-<FEATURE_NUMBER>-IP-<PLAN_NUMBER>-<PlanName>.md
```

For example, for the Feature Plan `FP-001-PaperWritingSurface.md`:

```text
.claude/plans/implementation/
├── FP-001-Overview.md
├── FP-001-IP-01-FontDiscoveryAndTextMeasuring.md
└── FP-001-IP-02-DesignPageFormat.md
```

The naming rules:

* the feature number comes first, with the same three digits the Feature Plan carries
* the plan ID follows, as `IP-<PLAN_NUMBER>` with two digits, exactly the ID used in the Feature Plan
* the plan name follows last, in PascalCase
* a plan that belongs to no Feature Plan carries no `FP-` prefix

The prefix makes the plans of a feature stay together in the directory and tells two plans carrying
the same ID in different features apart.

An implementation plan has NO status file of its own. Its progress is the ticked-off bullets of its
plan file. The status of all implementation plans of a feature is kept only in the status file of
the Feature Plan.

### Overview File

Every Feature Plan must have exactly one overview file in `.claude/plans/implementation/`, carrying
the number of the Feature Plan:

```text
FP-<FEATURE_NUMBER>-Overview.md
```

The overview file must contain:

* the name of the Feature Plan and the path to it
* one line per implementation plan: ID, name and the file name of the plan
* the order in which the plans are implemented, with the prerequisites of each

The overview file is created together with the implementation plans and is updated whenever a plan
is added, renamed or removed. It is not a status file and carries no progress information; the
status of the feature stays in the status file of the Feature Plan.

The overview file stays in place until the last implementation plan of the feature is finished, and
is removed together with it.

## Feature Completion

The feature is completed when its last implementation plan is completed. In the SAME change set as
the last task of that plan, in this order:

1. Rewrite the Feature Plan as a compressed description of what was actually built. Do this FIRST,
   while everything it is made from is still in place.
2. Remove the status file of the Feature Plan.
3. Remove every file of the feature that is left in `.claude/plans/implementation/`: the plan files
   and the overview file.
4. Move the Feature Plan with `git mv` to `.claude/rules/feature/`, keeping its file name.
5. Add one line for the feature to the section "Completed Features" of `.claude/rules/features.md`:
   number, name and the path to the moved Feature Plan. The line replaces the `none yet` entry, if
   that is still there.
6. Replace every remaining reference to the old path of the Feature Plan with the new one.
7. Search the whole repository for references to implementation plans of this feature (`IP-`) and
   replace each one with the feature number or the thing itself, see "References To Implementation
   Plans".

The Feature Plan itself is NEVER removed. It stays as the description of the feature.

The compressed Feature Plan contains:

* the objective, in a few lines
* the implementation: modules, packages and formats as built, and the behaviour the feature offers
* the decisions that differ from what was planned
* the known limits
* the completion criteria as a ticked-off list

It no longer contains the current state, the target state, individual requirements, the implementation
plan overview, the sections of the single implementation plans, the dependency graph, and the risks and
open questions. It names NO implementation plan and no `IP-` ID anywhere, neither in a table nor in a
sentence.

After the completion the Feature Plan is only changed to correct the description of what was built.

## References To Implementation Plans

Implementation plans are temporary. Their IDs, names and file paths are used ONLY inside the plan files
of their own feature: the Feature Plan in progress, its status file, its overview file and its
implementation plans.

* Code never refers to them: no comment, KDoc, identifier, test name, resource or build file; the same
  holds for README, MkDocs, CHANGELOG, rules and skills
* Other features never refer to them, neither in their Feature Plan nor in their implementation plans
* From outside, name the feature number or the thing itself (class, module, format)

## Important Rules

* Do not implement anything.
* Do not modify production or source code.
* Do not create commits.
* Do not create normal implementation plans unless explicitly requested.
* Create exactly one Feature Plan for the requested feature.
* Create exactly one corresponding status file.
* Always create both files in `.claude/plans/features/`.
* Never overwrite an existing Feature Plan.
* Always determine the next sequential three-digit number from the existing files, those in `.claude/rules/feature/` included.
* The Feature Plan describes the **feature as a whole**.
* Implementation Plans describe the **major units required to implement the feature**.
* Do not artificially split the feature into many small plans.
* Explicitly identify dependencies.
* Prefer parallelizable plans where possible.
* Reuse existing project architecture and conventions.
* If the feature is ambiguous, investigate the codebase first and document unresolved questions.
* Do not silently make major architectural decisions that are not supported by the existing codebase.
* Keep the Feature Plan stable; implementation progress belongs in the status file until the feature is completed, see Feature Completion.
* Every derived implementation plan carries the feature number, then its own ID, then its name, and has no status file.
* Every Feature Plan has exactly one overview file carrying the same feature number.
