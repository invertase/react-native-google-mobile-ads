---
type: Reference
title: Validation checklist
description: Validation command sequence.
tags: [testing, validation, jest, lint]
timestamp: 2026-08-22T00:00:00Z
---

# Validation checklist

Coverage: [coverage design](coverage-design.md). Tiers: [change authoring](change-authoring-workflow.md). Sequence uses [canonical registry](agent-command-policy.md#canonical-registry) names. E2e: [local e2e commands](running-e2e.md#local-e2e-commands).

<a id="work-types"></a>

| Work type | Run |
|-----------|-----|
| `gap-analysis` | Read APIs/docs |
| `baseline-capture` | Only the [platform coverage](running-e2e.md#platform-coverage-gate-blocking) rows for this diff; no `.only` |
| `implementation` | [Platform coverage](running-e2e.md#platform-coverage-gate-blocking) and [lint-by-tree](#lint-and-formatting) for this diff; `.only` local OK |
| `documentation` | Promote durable OKF / user docs / `AGENTS.md` / `CONTRIBUTING.md` after `implementation` when those would go stale, before `independent-review` ([change authoring § loop](change-authoring-workflow.md#loop)). [Lint](#lint-and-formatting) if the [markdown lint scope](#markdown-lint-scope) is touched. Always run the [CI docs gate](#ci-docs-gate) before closing this pass when the change set will be committed or PR'd. **Do not** run the independent OKF scan here. |
| `independent-review` | Rows that apply to **this** diff ([platform coverage](running-e2e.md#platform-coverage-gate-blocking), check-only [lint-by-tree](#lint-and-formatting)), frozen, no `.only`. Always include the [CI docs gate](#ci-docs-gate) and [commit-subject durability](#commit-subject-durability). [OKF scan](#okf-bundle-review) when the frozen tree includes `okf-bundle/`, `AGENTS.md` (root or `packages/core/`), or `CONTRIBUTING.md`. |
| `commit` | Always include [commit-subject durability](#commit-subject-durability) and the [CI docs gate](#ci-docs-gate) before `commit_gate` close ([change authoring § commit](change-authoring-workflow.md#commit)). |
| `pre-merge-validation` | [Platform coverage](running-e2e.md#platform-coverage-gate-blocking) for this diff; [lint-by-tree](#lint-and-formatting) / evidence rows that already apply; [CI docs gate](#ci-docs-gate); [truthful e2e checks](../ci-workflows/index.md#e2e-continue-on-error) |

<a id="lint-and-formatting"></a>

## Lint and formatting

This heading owns lint-by-tree, check vs `:fix`/`--replace` by work type, and when markdown check applies. Registry hops here: [canonical registry](agent-command-policy.md#canonical-registry), [constraints block](agent-command-policy.md#constraints-block).

**Check vs format.** `implementation` and `documentation`: after a check failure, run the allowlisted `:fix` then re-check. `yarn lint:android` already `--replace` (and `--set-exit-if-changed`). `independent-review` is **check-only** on the frozen tree ([§ frozen tree](change-authoring-workflow.md#frozen-tree)): run matching **check** commands; do not run `lint:ios:fix` or `lint:markdown:fix`. Frozen `independent-review` does **not** run `yarn lint:android` because that script is `--replace` only; Android format is not a frozen-pass check — apply it in `implementation`. Do not invent `npx google-java-format` or a check-only yarn name. A check failure is a finding; apply per [§ frozen tree](change-authoring-workflow.md#frozen-tree) (product/lint including iOS `:fix` and Android format → `implementation`; markdown format in the [markdown lint scope](#markdown-lint-scope) → `documentation`).

**Which trees.** [GMA-AD-3](../architecture-decisions.md#gma-ad-3) generated trees are never formatted; the canonical Android/iOS lint scripts exclude them. `yarn lint:js` only if `packages/core/src/` (script scope is `packages/core/src/`). Plugin JS: [Expo plugin](#expo-plugin) Jest, not `lint:js`. `packages/core/__tests__/` is not in `lint:js`. `yarn lint:android` if `packages/core/android/` **and** the work type may `--replace` (`implementation` / `documentation`) — formats **Java** only. Android **Kotlin** (`.kt`): repo-root `./gradlew ktlintFormat` when `packages/core/android/` has `.kt` changes and the work type may format (`implementation` / `documentation`; optional `-PinternalKtlintGitFilter`). Frozen `independent-review` runs `./gradlew ktlintCheck` only (not `ktlintFormat`, like `lint:android`). Optional local hook: `./gradlew addKtlintFormatGitPreCommitHook`; Invertase global pre-commit also invokes root `./gradlew ktlintFormat` when present — this repo does not ship an installed hook. `yarn lint:ios:check` if `packages/core/ios/`, including handwritten tests under `ios/Tests/`. Android lint likewise includes handwritten tests under `packages/core/android/`. Record every matching command's exit code in the [evidence package](#validation-evidence-package). A canonical lint command that fails to spawn is a failed check: keep the gate open, do not waive the row, do not brief a review pass to skip that linter, and do not substitute another formatter. `yarn lint:code` only when this diff includes `packages/core/src/` **and** `packages/core/android/` **and** `packages/core/ios/` **and** the work type may `--replace`; never as a stand-in for a single-tree lint; never on frozen `independent-review` (`yarn lint:code` / `yarn lint` include `lint:android`, which is `--replace`-only — see **Check vs format**). `yarn lint` is `lint:code` plus `tsc:compile` (same three-tree rule). Frozen three-tree: `lint:js`, `./gradlew ktlintCheck` (when `.kt` is in scope), and `lint:ios:check` only.

**Whitespace.** Run `git diff --check HEAD -- . ':(exclude,glob)packages/core/android/generated/**' ':(exclude,glob)packages/core/ios/generated/**'` against every change. This check remains blocking for all handwritten files, including handwritten native files. It excludes only the two [GMA-AD-3](../architecture-decisions.md#gma-ad-3) upstream-generated trees; do not format or patch those bytes to satisfy a generic whitespace check. `yarn codegen:verify` owns their integrity.

<a id="markdown-lint-scope"></a>

**Docs.** The **markdown lint scope** is `docs/**`, `README.md`, root `AGENTS.md`,
`packages/core/AGENTS.md`, and `reference-api-readme.md` (the globs in the root `package.json`
scripts). Run `yarn lint:markdown:check` when the diff touches that scope (local-only; CI does
not run it). Separately, always run the [CI docs gate](#ci-docs-gate) before closing
`documentation`, `independent-review`, `commit`, or `pre-merge-validation` for any change that
will be committed or PR'd — [Documentation](../ci-workflows/index.md#workflows) runs
`yarn lint:spellcheck` and `yarn lint:docs-links` on **every** PR with no path filter, including
OKF-only / `CONTRIBUTING.md`-only diffs. Link-check behavior:
[§ docs.page link check](#docs-page-link-check). Allowlist:
[agent command policy](agent-command-policy.md). User-docs sidebar:
[documentation site maintenance](../documentation-site-maintenance.md).

<a id="ci-docs-gate"></a>

### CI docs gate (every PR)

**Blocking for any PR-bound change set.** Match
[`.github/workflows/docs.yml`](../../.github/workflows/docs.yml) job `spelling`:

1. `yarn lint:spellcheck` — exit 0.
2. `yarn lint:docs-links` — exit 0, with error and warning counts recorded ([§ docs.page link check](#docs-page-link-check)).

Do not skip these because the diff omitted `docs/**` or touched only `okf-bundle/` /
`CONTRIBUTING.md`. CI has no path filter. Closing `documentation` / `independent-review` /
`commit_gate` without both exit codes is a process failure. On the runner,
[`docs.yml`](../../.github/workflows/docs.yml) warms cold Invertase / docs.page /
rnfirebase origins with a bounded `curl`, then retries `yarn lint:docs-links` via
`nick-fields/retry@v3` (5 attempts, 90s backoff) when cold origins still time out.
`@docs.page/cli` hardcodes a 10s external fetch timeout with no CLI / `docs.json` knob —
do not map Invertase-controlled hosts (`use.docs.page`, `rnfirebase.io`, `docs.page`) to
`severityOverride` warn. Local agents still run the command once (no local retry wrapper).

<a id="commit-subject-durability"></a>

### Commit-subject durability (always-on)

**Blocking for any commit- or PR-bound change set.** Independent of `documentation?` and of whether `okf-bundle/` is in the frozen tree. Inspect the intended git subject and PR title against [documentation-policy § subject durability](../documentation-policy.md#subject-durability) (and [§ commits as documentation](../documentation-policy.md#commits-as-documentation)). No yarn command — policy check only. Fail closed before staging / character-match and before closing `commit_gate`. Option ids in a proposed or staged subject are a **serious** review finding.

<a id="docs-page-link-check"></a>

### Docs.page link check

`yarn lint:docs-links` runs `docs check . --debug` with the exact root-pinned
`@docs.page/cli` version. Exit 0 is blocking for the [CI docs gate](#ci-docs-gate). Fix internal
failures and external 404, 5xx, DNS, abort, and timeout errors. Retry abort / timeout / 5xx at
least twice; only a later exit 0 closes the gate — a retried abort that still fails is still a
hard fail. When the checker reports abort/timeout, probe the URL (for example `curl -sI -L`)
before rewriting: HTTP 404 means replace the link with a current working official URL; do not
treat abort as “transient pass” without exit 0. External 401, 403, 405, and 429 bot-gate
responses are warnings and do not justify rewriting a valid link or weakening checker severity.
`docs.json` `check.severityOverrideHosts` may map a host to `warn` when that host's
timeouts/bot-gates are known CI noise (today: `support.google.com`, `github.com`); do not
blanket-ignore hosts.
Do not exclude or special-case the generated reference host, locally or in CI. A 404 there for a
symbol the deployed reference does not have yet (before the first deployment, or a new symbol
before the next Publish run) is resolved by deploying the reference
([CI workflows](../ci-workflows/index.md#workflows)), not by exclusion.

<a id="api-reference"></a>

## API reference

Run `yarn reference:api` when the diff changes `typedoc.json`, TypeDoc presentation/assets or
landing content, public source TSDoc under `packages/core/src/`, or reference deployment wiring.
The strict local build must exit 0 with no warnings (CI coverage:
[CI workflows](../ci-workflows/index.md#workflows)). Also run `yarn reference:api:gh-pages` when
the change can affect hosted URLs, generated content, or the Pages artifact; verify
`apidocs-out/` contains the expected symbol routes and ported teaching text. Run `yarn` and
then the reference build. When source TSDoc is in scope, run `yarn prepare` before source checks
and the reference build, following the canonical sequence.

Generated `apidocs-out/` is evidence, not source: it is gitignored and must not be edited or
staged. Commands and forbidden alternatives are owned by
[agent command policy § canonical registry](agent-command-policy.md#canonical-registry).

<a id="expo-plugin"></a>

## Expo plugin

**Blocking when the diff touches `packages/core/plugin/` or `packages/core/app.plugin.js`.** [GMA-AD-1](../architecture-decisions.md#gma-ad-1): `yarn prepare` (includes `build:plugin`) then **root** `yarn tests:jest packages/core/plugin/__tests__/`. Root Jest is the gate. `packages/core/plugin/jest.config.js` exists for expo-module-scripts; do not invoke it instead of root Jest, and do not delete it as “invented.”

E2e vs plugin Jest: [platform coverage](running-e2e.md#platform-coverage-gate-blocking).

<a id="okf-bundle-review"></a>

## OKF bundle review

This scan **is** `independent-review` of the frozen tree when `okf-bundle/`, `AGENTS.md`, or `CONTRIBUTING.md` is in that tree (here and below, `AGENTS.md` means root `AGENTS.md` and `packages/core/AGENTS.md`; the latter is owned by [agent steering surfaces](../documentation-site-maintenance.md#agent-steering-surfaces)) ([change authoring § loop](change-authoring-workflow.md#loop)). Do not run it during `documentation` (that work type only promotes durable text). This scan does **not** run `yarn lint:markdown:check` / `lint:markdown:fix` unless the frozen tree touches the [markdown lint scope](#markdown-lint-scope). Run the [OKF update contract](../documentation-policy.md#okf-update-contract):

1. Confirm durable learnings landed in the owning `okf-bundle/` doc. If the frozen tree is `AGENTS.md`-only or `CONTRIBUTING.md`-only, still confirm those files against the [OKF update contract](../documentation-policy.md#okf-update-contract) rows that apply to them, and still complete step 3.
2. Check `okf-bundle/testing/` for conflicts with verified behavior; report drift (do not edit on this frozen pass).
3. Independent scan of the **entire** `okf-bundle/` tree **and** `AGENTS.md` / `CONTRIBUTING.md` (an `AGENTS.md`-only or `CONTRIBUTING.md`-only frozen tree still scans all three). Include a short summary of what changed and which files were touched. Confirm every contract row: Canonical location, DRY, [Efficiency](../documentation-policy.md#efficiency), link hygiene, Durability. When confirming Durability, also hop to [§ subject durability](../documentation-policy.md#subject-durability) for any known staged subject / intended PR title for the change set — this does **not** replace the always-on [commit-subject durability](#commit-subject-durability) check. This frozen scan **reports only** ([§ frozen tree](change-authoring-workflow.md#frozen-tree)). Apply `okf-bundle/` / `AGENTS.md` / `CONTRIBUTING.md` findings in a new `documentation` pass, then another frozen scan — product/lint findings are [§ frozen tree](change-authoring-workflow.md#frozen-tree) (`implementation`), not this dump. Close `commit` only with a clean scan: [OKF update contract](../documentation-policy.md#okf-update-contract) and [§ commit](change-authoring-workflow.md#commit). Gate close is not a later escape hatch.

Goal: each iteration improves OKF and removes conflicting guidance. The contract owns check meanings; this scan hops there — do not skip the hop by treating this list as a thinner substitute.

<a id="validation-evidence-package"></a>

## Validation evidence package

**Blocking.** Record this table before closing gates or pushing. History rewrite invalidates it. E2e: Android/iOS named-script trios on [platform coverage](running-e2e.md#platform-coverage-gate-blocking); [local e2e](running-e2e.md#local-e2e-commands) is the name list and tee only. Apply only the rows this diff requires.

| Step | Command | Exit | Evidence |
|------|---------|------|----------|
| prepare | `yarn prepare` | 0 | if `packages/core/src/` or `packages/core/plugin/` or `packages/core/app.plugin.js` (or `packages/core/lib/` is stale) |
| tsc | `yarn tsc:compile` | 0 | if `packages/core/src/` or `packages/core/plugin/` or `packages/core/app.plugin.js` |
| jest | `yarn tests:jest <paths>` | 0 | N/N — if `packages/core/src/`, `packages/core/plugin/`, or `packages/core/__tests__/` |
| android JVM unit | Matching classic/Next-Gen command(s) from the [canonical registry](agent-command-policy.md#canonical-registry) | 0 | if a neutral/backend-specific Android test layout or Robolectric wiring changed — [platform coverage harness-only](running-e2e.md#platform-coverage-gate-blocking) |
| ios XCTest unit | `yarn tests:ios:unit` | 0 | if `packages/core/ios/Tests/` or `RNGoogleMobileAdsUnitTests.xcodeproj` / podspec `UnitTests` wiring — [platform coverage harness-only](running-e2e.md#platform-coverage-gate-blocking) |
| e2e iOS / Android | Android/iOS named-script trios on [platform coverage](running-e2e.md#platform-coverage-gate-blocking); [named-owner logs + optional tee](running-e2e.md#local-e2e-commands) | 0 | counts + printed invocation log root (or additional unique tee) — only if that table requires e2e |
| lint | [§ lint](#lint-and-formatting) for this diff. `yarn lint:ios:check` if `packages/core/ios/` (including tests). `yarn lint:android` if `packages/core/android/` Java and the work type may `--replace`. Root `./gradlew ktlintCheck` / `ktlintFormat` if `.kt`. `yarn lint:js` only if `packages/core/src/` (not plugin; not `packages/core/__tests__/`). `yarn lint:code` / `yarn lint` only when this diff includes `packages/core/src/` **and** `packages/core/android/` **and** `packages/core/ios/` and the work type may `--replace` | 0 per command | spawn failure is a failed check |
| whitespace | [§ lint](#lint-and-formatting) scoped `git diff --check` | 0 | all handwritten files; generated trees excluded |
| docs markdown | `yarn lint:markdown:check` | 0 | if the [markdown lint scope](#markdown-lint-scope) is touched (local-only) |
| CI docs gate | `yarn lint:spellcheck` then `yarn lint:docs-links` | 0, 0 | **always** for PR-bound change sets — [§ CI docs gate](#ci-docs-gate); record docs-links error and warning counts |
| subject durability | [§ commit-subject durability](#commit-subject-durability) → [policy](../documentation-policy.md#subject-durability) | pass | **always** for commit-/PR-bound change sets (no yarn command) |
| API reference | `yarn reference:api`, `yarn reference:api:gh-pages` | 0, warning-clean | when [§ API reference](#api-reference) applies |
| plugin | `yarn tests:jest packages/core/plugin/__tests__/` | 0 | if `packages/core/plugin/` or `packages/core/app.plugin.js` — [§ Expo plugin](#expo-plugin) |
| coverage | [evidence package](coverage-design.md#coverage-evidence-package) | — | required when `packages/core/src/` **or** `packages/core/android/` **or** `packages/core/ios/` **or** `packages/core/plugin/` TS; `packages/core/app.plugin.js`-only is `n/a` unless plugin TS changed |
| OKF scan | [§ OKF bundle review](#okf-bundle-review) | pass | if frozen tree includes `okf-bundle/`, `AGENTS.md` (root or `packages/core/`), or `CONTRIBUTING.md` — not during `documentation`; gate close is not a skip |
