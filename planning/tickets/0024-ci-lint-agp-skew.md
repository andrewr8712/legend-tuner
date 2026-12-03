# TICKET-0024 — Android CI red since the Compose BOM bump (lint/AGP skew)

**Status:** fixed and merged — PR #4, `main` at `d31d231`; GitHub CI on the PR passed in 6m10s (JDK 17)
**Opened:** 2026-12-01
**Surface:** CI only. No user-visible behaviour changes with this fix.

## What was observed

`Android CI` failed on run 46545042679 (`e966d3d`), annotated simply *"Build and test · failed"*. The
failure is not in the change under test: three lint tasks crash before any rule is evaluated.

```
:app:lintAnalyzeDebugTest FAILED
:app:lintAnalyzeDebugAndroidTest FAILED
:app:lintAnalyzeDebug FAILED
→ java.lang.IncompatibleClassChangeError
```

One detector per task, all Compose's own checks:

| Detector | Throw site |
|---|---|
| `RememberInCompositionDetectorKt.getterOrSuperDeclarationsHaveAnnotation` | `RememberInCompositionDetector.kt:190` |
| `ComposableFlowOperatorDetectorKt.isFlowOperator` | `ComposableFlowOperatorDetector.kt:102` |
| `NonNullableMutableLiveDataDetector$createUastHandler$1.visitCallExpression` | `NonNullableMutableLiveDataDetector.kt:140` |

## Root cause

`IncompatibleClassChangeError` = a class's superclass or interface changed between compile time and
runtime. The detectors are not AGP's — they ship inside the Compose artifact:

```
.rgradle-home/caches/modules-2/files-2.1/androidx.compose.runtime/runtime-android/1.11.4/…aar
  └── lint.jar
        └── androidx/compose/runtime/lint/ComposableFlowOperatorDetector.class
```

`compose-bom:2026.06.01` resolves `androidx.compose.runtime`/`ui` to **1.11.4**, whose bundled lint
checks are compiled against a newer `lint-api` than **AGP 8.7.3** loads. The lint engine therefore
loads detectors whose class hierarchy no longer matches and dies on the first `visitCallExpression`.

## Why it went unnoticed for five pushes

| Commit | CI |
|---|---|
| `4a2d747`, `5d7e1c1` (before the bump) | success |
| `d1f483a` (first red, contains `f93cf27`) | failure |
| `2f6a310`, `2fad5dc`… `e966d3d` | failure ×4 |

`git merge-base --is-ancestor f93cf27 5d7e1c1` → false; `… d1f483a` → true. The BOM bump
("material3 1.4.0 via Compose BOM 2026.06.01", TASKS #4) is the trigger.

Two compounding mistakes:

1. **The local loop was narrower than CI.** Local runs were `:app:assembleDebug
   :app:testDebugUnitTest`; CI's command is
   `:app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease`. Lint had never
   been run locally even once, so every "green, pushed" report was true of the commands run and
   wrong about the build CI gates on.
2. **The red check was not read.** Five pushes landed on a failing pipeline.

## Fix

- AGP **8.7.3 → 8.11.1** — ships the `lint-api` that Compose 1.11's checks were compiled against.
- Gradle wrapper **8.9 → 8.13** — AGP 8.11's floor.
- `compileSdk` stays **35**, `targetSdk` stays **35**: neither is implicated, and CI's
  `platforms;android-35` install step needs no change.
- `WORKFLOW.md` toolchain row and the README's "targetSdk 36 requires AGP 8.10+" note updated, since
  the toolchain no longer blocks a 36 move (that stays a policy decision, not a limitation).

Rejected alternatives:

- **Disabling the three Compose checks** — unblocks CI but loses real checks, and each lint task
  surfaced a *different* detector, so it is whack-a-mole.
- **Downgrading the BOM** — reverts material3 1.4.0, i.e. undoes the expressive work the bump was for.

## Verification

- `:app:lintDebug` **BUILD SUCCESSFUL**; `app/build/reports/lint-results-debug.xml` is produced by
  `lint 8.11.1` with 22 warnings, **0 Error, 0 Fatal** — analyses ran rather than being skipped.
- Full CI command locally: `testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease`
  → **BUILD SUCCESSFUL in 5m 20s**.
- 90 unit tests, 0 failures (parsed from `testDebugUnitTest/*.xml`).
- GitHub CI on PR #4 (`47144915216`): **pass**, 6m10s, on the JDK 17 runner — the local check ran on
  JDK 21, so this was the run that proved it, not the local green.

## Prevention

- `config-tuner-dev-loop` skill build command now includes `:app:lintDebug`, with a pitfall entry for
  this failure shape (Compose BOM ahead of AGP → ICCE in Compose detectors → bump the toolchain, or
  downgrade the BOM at the cost of whatever it delivered).
- A red CI run is now part of the definition of done for a push: the check is read, not assumed.
