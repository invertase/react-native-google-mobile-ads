---
type: Reference
title: Architecture decisions (ADR)
description: Canonical owner of durable GMA product and tooling decisions.
tags: [okf, adr]
timestamp: 2026-08-22T00:00:00Z
---

# Architecture decisions (ADR)

**Canonical owner** of durable “what + why” decisions for this repo. Procedures and commands live in [testing](testing/index.md). Do not duplicate these decisions into ephemeral session trackers.

**Policy:** [OKF documentation policy](documentation-policy.md).

## Decision ID convention

Cite decisions as **`GMA-AD-<n>`**.

## Status legend

| Status       | Meaning                                                  |
| ------------ | -------------------------------------------------------- |
| **Accepted** | Decided; follow this.                                    |
| **Proposed** | Planned; not yet the rule.                               |
| **Rejected** | Considered and declined; keep so it is not re-litigated. |

Add rows when a refactor choice lands (module boundaries, codegen, plugin behavior, native backend). Do not paste decisions from other repos.

<a id="gma-ad-1"></a>

## GMA-AD-1 — Expo config plugin is a separate validation path — **Accepted**

The Expo config plugin under `packages/core/plugin/` is a **separate validation path**: Metro/Expo consume compiled plugin output, not `packages/core/plugin/src/`. Native e2e does not cover plugin JS/config by itself.

Commands: [validation checklist § Expo plugin](testing/validation-checklist.md#expo-plugin) (root Jest is the gate). When to run e2e vs plugin Jest: [running e2e § platform coverage](testing/running-e2e.md#platform-coverage-gate-blocking).

<a id="gma-ad-2"></a>

## GMA-AD-2 — Yarn workspaces + Lerna/Nx prepare — **Accepted**

This repo is a **Yarn 4 workspaces** monorepo. The core npm package
`react-native-google-mobile-ads` lives in `packages/core/`; public scoped mediation
adapters live in `packages/{applovin,facebook,inmobi,mintegral,moloco,pangle,unity,vungle,yandex}/`.
semantic-release versions core plus all public adapters in lockstep; the publish
workflow's convergent `lerna publish from-package` step is the only npm uploader
([CI publish convergence](ci-workflows/index.md#publish-podfile-lock)).
`packages/_template/` is a private scaffold and is never published. The example app
stays at `RNGoogleMobileAdsExample/` and depends on the core package via the workspace
protocol (not `portal:`).

Root `yarn prepare` runs `yarn lerna:prepare` (Lerna 9 + Nx cache, `neverConnectToCloud`). Per-package `prepare` performs genversion, bob (`lib/`), and the Expo plugin build. Do not invent a second task runner.

Package TypeScript extends root `tsconfig.packages.base.json`. Root `eslint.config.js` is the shared flat ESLint config for workspace packages (`tooling/*` will reuse it when lint is wired for that tree). Private Appium harness: `@invertase/rngma-appium` under `tooling/appium/` ([Appium](testing/running-e2e.md#appium-scaffold)). Core publishes explicit `exports` where `react-native`, `source`, `import`, and `require` each nest `types` (`react-native` / `source` / `import` → `./lib/typescript/module/index.d.ts`; `require` → `./lib/typescript/commonjs/index.d.ts`); `react-native` and `source` `default` → `./src/index.ts`; `import`/`require` `default` → dual Bob JS; bare `default` → CJS. Bob `esm` dual build under `lib/commonjs`, `lib/module`, and `lib/typescript/{commonjs,module}`.

Commands: [agent command policy](testing/agent-command-policy.md). Product trees: [change authoring](testing/change-authoring-workflow.md).

<a id="gma-ad-3"></a>

## GMA-AD-3 — Commit library Codegen — **Accepted**

`packages/core` ships React Native Codegen output as package source. Its
`codegenConfig.includesGeneratedCode` is `true`; Android artifacts live under
`packages/core/android/generated/` and iOS artifacts under
`packages/core/ios/generated/`. Gradle, CocoaPods, and Android autolinking
consume those package-owned trees, so consumer builds do not regenerate core
library code. Android autolinking enters through the handwritten
`packages/core/android/cmake/CMakeLists.txt`, which adds the generated JNI tree
and disables `-Wdeprecated-declarations` on its target. Newer React Native
lines can deprecate JNI APIs the committed output still calls (0.89 deprecates
the `cachedMethodID` `invokeJavaMethod` overload), and React Native's `-Werror`
would otherwise fail consumer builds.

Generation uses the example-owned React Native toolchain ([GMA-AD-4](#gma-ad-4))
with `--source library`
and always wipes a platform output tree before writing it. Generated files are
committed, published by the package's existing `android/` and `ios/` file
entries, and excluded from handwritten-source formatting. Do not hand-edit
them. Handwritten-file whitespace and diff checks explicitly exclude both
generated trees; `yarn codegen:verify` owns their generated-byte integrity. The
verification command first requires both trees to contain tracked
index entries, then regenerates them and rejects tracked drift, deletions, and
untracked extras only under those two paths.

This decision applies only to the core library. The example app and its
example-only `@invertase/rngma-testing` probe do not set
`includesGeneratedCode`; their app-level artifacts remain build-time and
uncommitted. Routine e2e performs the separate app-source iOS generation needed
before CocoaPods, while Android Gradle continues to generate app/probe metadata
during its build. Commands: [agent command policy](testing/agent-command-policy.md).

<a id="gma-ad-4"></a>

## GMA-AD-4 — Pin the Codegen toolchain — **Accepted**

The React Native line of `RNGoogleMobileAdsExample/` owns core library Codegen.
The example pins `react-native` and `@react-native/codegen` to the committed
React Native line, and pins the `@react-native-community/cli` family used by
generation and example launch — `cli`, `cli-platform-android`, and
`cli-platform-ios` — to exact **21.0.0**. The shared runner resolves that
workspace toolchain, verifies every pin at runtime (declared and resolved),
then uses React Native's generator. Root and package manifests must not
provide a competing React Native toolchain or use floating toolchain ranges.
Core and adapter peer dependencies must expose the same React Native minimum
as the committed template line.

Committed Codegen is React-Native-version-specific. Updating the example's
React Native line is one coordinated breaking change: update all compatible
example and root React Native tooling pins, wipe and regenerate both committed
core trees, run `codegen:self-check` and `codegen:verify`, and rebuild/test both
native platforms.

A **CLI-only bump** of that 21.0 family is not a React Native line change:
update the example pins, lockfile, and exact self-check/verify assertions to
the new version, then run `codegen:self-check` and `codegen:verify`. Regenerate
committed core output only when that verification finds drift. Do not wipe
and rewrite the trees as a ritual when verify is already clean.

CI runs `codegen:verify`; routine e2e consumes the committed core trees and
generates only example/probe app-source metadata. Commands:
[agent command policy](testing/agent-command-policy.md).

The generated directories remain package source and must never be patched by
hand. CocoaPods preserves their package-local header layout, and the npm
package's existing `android/` and `ios/` entries publish both trees.

<a id="gma-ad-5"></a>

## GMA-AD-5 — Dual Android GMA backends (classic + Next-Gen) — **Accepted**

Android links **exactly one** Google Mobile Ads SDK per app build. Classic
`com.google.android.gms:play-services-ads` and Next-Gen
`com.google.android.libraries.ads.mobile.sdk:ads-mobile-sdk` cannot coexist:
types, builders, initialization, callbacks, views, and preload APIs differ. The
split is an **SDK axis**, orthogonal to React Native New Architecture (already
required in v17).

**Selection.** Build-time only via Expo plugin `androidSdk`, bare
`app.json` `android_sdk`, or Gradle `RNGMA_ANDROID_BACKEND` /
`-PRNGMA_ANDROID_BACKEND`. Accepted values: `classic`, `legacy` (synonym →
classic), `nextgen`. Internal source sets and the JS capability value stay
`classic` / `android-classic`. **v17** defaults to classic (Next-Gen opt-in);
**v18** flips the default to Next-Gen with classic retained as the same-toggle
escape hatch. User-facing guide: [`docs/next-gen-sdk.mdx`](../docs/next-gen-sdk.mdx).

**Layout.** Shared-first source sets: backend-neutral RN plumbing lives in
`packages/core/android/src/main`; SDK-coupled implementations live in
`src/classic` and `src/nextgen`. JVM tests: neutral `src/test`; coupled
`src/testClassic` / `src/testNextgen`. Commands:
[agent command policy](testing/agent-command-policy.md).

**Exclusion.** When Next-Gen is selected, core depends on `ads-mobile-sdk` and
excludes classic `play-services-ads` / `play-services-ads-lite`. Scoped AdMob
mediation adapter packages read `rootProject.ext.rngmaAndroidBackend` and apply
the same classic exclusions on their `com.google.ads.mediation:*` dependencies
so adapters cannot reintroduce classic transitively.

**Detection.** One JS contract: native `getConstants().backend` → public
`getAdCapabilities().backend` (`ios` | `android-classic` | `android-next-gen`).
No Android-only public JS property. Native brownfield code may use the stable
Kotlin accessor `ReactNativeGoogleMobileAds.backend`.

**GAM.** Google Ad Manager unit IDs and request fields load through the same
Next-Gen builders as AdMob; do not add a GAM rejection path.

**Mediation hosts.** AdMob-hosted adapters are supported under Next-Gen.
Non-AdMob mediation hosts (for example MAX) cannot select Next-Gen — document
only; do not invent a dual-host bridge.

**Pinned formats.** Picture-in-Picture (`PictureInPictureAd`, **Preview**),
dedicated `IconAd` (**Alpha**, Android Next-Gen), and swipeable interstitial
(`SwipeableInterstitialAd`, **Private beta**) ship in core with capability gates
via `getAdCapabilities()`; preload/signal surfaces beyond the wrapped load/show
paths stay out of scope until a queue owns them.

<a id="gma-ad-6"></a>

## GMA-AD-6 — Exclude four external outcomes, not owned integration behavior — **Accepted**

Blocking success criteria exclude only live generation or observation of these
four externally controlled outcomes:

- a UMP consent outcome that requires a maintained production-configured app
  ID and consent form;
- a Google Ad Manager app event emitted by served inventory;
- execution paths internal to Google or third-party mediation SDK binaries;
  and
- successful fill from a real mediation network.

Owned integration behavior at each boundary remains in scope. Type contracts,
request/configuration forwarding, callback and delegate wiring, app-event
name and payload mapping, lifecycle ordering, adapter/plugin configuration,
and deterministic error handling require Jest, type-test, Android JVM, iOS
XCTest, or Appium ownership as appropriate.

This decision accepts no other coverage exception and does not expand the
four exclusions above. The frozen executable candidate records them as the
only accepted ledger labels (`GMA-AD-6:UMP-consent-outcome`,
`GMA-AD-6:GAM-app-event-inventory`, `GMA-AD-6:vendor-SDK-internal`,
`GMA-AD-6:mediation-network-fill`) in
[executable freeze](testing/running-e2e.md#executable-freeze). Official
Google test-unit reward-earned delivery (`earned=true` after show-close on
rewarded and rewarded-interstitial paths, both platforms) is Appium-owned
and blocking. Paid-event counter/payload markers and manual-impression
lifecycle canaries may be logged as diagnostics; their absence must not fail
product tests and must not claim server impression reporting. Owned
paid-event, creative-click, reward-callback, and GAM manual-impression
wiring stays below Appium (Jest / native; Android classic and Next-Gen JVM
OwnedCallbacks; iOS XCTest OwnedCallbacks) without becoming a fifth
external exclusion. Native JaCoCo/LCOV collection remains a separate
evidence path ([coverage design § native agent
collection](testing/coverage-design.md#native-agent-collection)). Broad
paid/click/impression/reward exceptions, a general iOS LCOV exporter
exception, and a broad Next-Gen Jacoco-validity exception are rejected
there.

Tests may use fakes, spies, direct callback invocation, and official test ad
units without claiming those four external outcomes are deterministic. Live
evidence for one of the four may be retained as a non-blocking diagnostic,
but its absence is not a product-test failure. Procedures:
[API-wide e2e coverage](testing/running-e2e.md#api-wide-e2e-coverage),
[executable freeze](testing/running-e2e.md#executable-freeze), and
[coverage design](testing/coverage-design.md).
