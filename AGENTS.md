# FloraFauna agent guide

Use a fresh matching Field Day save for save-based playtests. See [testing instructions](docs/testing.md) for `scripts/test_dev_world.ps1` and rebuild missing baselines with the workspace recipe. Keep generated saves out of Git.

Start integration on **26.3 Fabric**. Every feature, control, UI change and fix must reach every supported version and both loaders in this checkout. Keep one shared implementation and regression case. Limit version-specific adapters to API, resource format and provider differences. After focused checks, run `./Invoke-MinecraftParity.ps1 -Checkout <this-checkout>` from the Minecraft workspace to test, assemble and compile scripted fixtures for every declared target. Verify affected gameplay paths on the applicable targets. Report build, server and client coverage separately.

CI runs in the background. Never wait for CI or the automatic patch workflow to merge, package or finish a task. Follow the workspace publishing rules after focused local checks. Report CI failures with the affected commit and run link, then defer repairs until requested.

When this checkout is part of Jeremy's local Minecraft workspace, also read `C:\code\minecraft\AGENTS.md` for shared worktree, testing and publishing rules.

Use this guide for work in any FloraFauna checkout. The core mod targets Minecraft 1.21.1, 26.1.2, 26.3, 26.4 and 26.4.1 with Fabric and NeoForge. Use Java 25 to run Gradle and install a Java 21 toolchain for the 1.21.1 targets. Keep the editing target on 26.1.2 NeoForge for commits. Check `versions/<target>/gradle.properties`, `build.gradle`, `fabric.gradle` and the Gradle wrapper for the versions in the assigned branch. Keep implementation and assets on the current Minecraft APIs. Hammer and Frenchies have independent repositories and test suites. [Companion setup](DEVELOPMENT.md#combined-development)

## Coordinate work across agents

- Delegate independent features to workers in separate named worktrees as soon as their inputs are available. Read-only reviews can run alongside implementation. Coordinate changes that need the same files or Git ref.
- Run `git worktree list --porcelain` from any checkout of this repository. Check each candidate's branch, status, unmerged commits and active assignment before using it. Preserve local edits, detached commits and saves.
- Base new features on a known commit of current `main` unless another base is requested. Create a separate branch and worktree for each editable feature. See the [worktree instructions](DEVELOPMENT.md#worktree-workflow).
- Give the worker its absolute checkout path, branch, base SHA, scope and observable acceptance checks. Use the same handoff for built-in subagents and agents running in separate tools. Workers verify their checkout with `git rev-parse --show-toplevel` and `git status --short --branch` before editing, and run commands and patches inside their assigned checkout.
- The worker owns code, registration, resources and tests for its feature. Agree on ownership when work touches the same registry ID, data component, packet, datagen provider, language file or GameTest registration. The coordinator reviews the combined behavior.

## Implement a feature

Java sources live under `src/main/java/net/j40climb/florafauna/`. Start with the nearest feature README and a working neighboring feature. The [developer guide](DEVELOPMENT.md#project-structure) indexes the feature guides.

| Area | Where to work |
| --- | --- |
| Gameplay | Keep blocks, entities and items with their feature under `common/`. Player symbiotes live in `common/symbiote/` and mob symbiotes in `common/mobsymbiote/`. Keep feature-specific network payloads with the feature. |
| Registration | Shared `setup/FloraFaunaRegistry.java` defines content for both loaders. Loader-specific `setup/FloraFaunaSetup.java` wires native packet and lifecycle APIs. Shared `setup/FloraFaunaCreativeItems.java` defines creative contents. |
| Client | Loader-specific `setup/ClientSetup.java` under `src/fabric/java` or `src/neoforge/java` registers shared screens, entity renderers, keys and HUD layers. Follow the current screen and render-state extraction patterns. |
| Data and assets | `common/datagen/` contains shared providers. Version-specific recipe and tag providers live under `versions/<target>/target/java/`. Put authored resources under `src/main/resources/`; generated output lives under ignored `versions/<target>/build/generated/resources/datagen/`. Use translatable player-facing text and add keys to `assets/florafauna/lang/en_us.json` under the resources root. |

For a block, follow its block item, block entity (if needed), creative tab, model, texture, loot, tags and translations through registration. Wood sets are driven by `common/block/wood/WoodType.java`. For a mob, follow a neighboring entity's attributes, spawn rules and model layers in `common/entity/RegisterEntityEvents.java`, renderer in `ClientSetup`, and applicable spawn egg and resources. The patched Minecraft source jar is in `versions/<target>/build/moddev/artifacts/` after Gradle prepares the development artifacts.

Any agent can use the detailed [block checklist](docs/development/block-wizard.md), [entity checklist](docs/development/entity-wizard.md), or [Blockbench import guide](docs/development/blockbench-integration.md) when a feature needs them.

## Verify from the assigned checkout

Use PowerShell 7 and the checkout's Gradle wrapper on Windows. During iteration, run the smallest check that observes the behavior being changed. A follow-up edit or a worker handoff usually needs only the affected check.

| What changed | Check during iteration |
| --- | --- |
| Documentation or instructions | Inspect the diff and validate any changed commands. |
| Java configuration, codecs, cycling or other pure logic | Run the relevant JUnit class or method in the repository that owns the feature. |
| Server gameplay, loot, placement or permissions | Run one headless GameTest by ID, e.g. `.\gradlew.bat '-PgameTestFilter=florafauna:saved_barrier_pen_filters' :26.1.2-neoforge:runGameTestServer`. Use a namespaced wildcard for related cases such as `florafauna:mob_barrier_*`. Check the log for the expected test names and count. |
| Input, rendering, walking or a save/rejoin interaction | When the behavior needs a real client, run the affected scenario, e.g. `.\scripts\test_dev_world.ps1 -Scenario barrier`. Each scenario manages its own launch phases. |
| Generated data or assets | Run `.\gradlew.bat :26.1.2-neoforge:runData` on a fresh checkout or after changing generation inputs, then inspect the affected files and exercise the consuming feature. |

For a change spanning repositories, use `-PdevMods=all` with the chosen target's `runGameTestServer` task. Exercise the saved world and player through `.\scripts\test_dev_world.ps1 -Target 26.3 -Scenario companions -DevMods all`. See the [local checkout and version setup](DEVELOPMENT.md#combined-development).

Reserve [headless checks for all targets](DEVELOPMENT.md#build--run) for an explicit wider pass. Run independent client scenarios concurrently when their outputs and game directories are isolated. Keep save/rejoin phases in order. Use `.\scripts\test_dev_world.ps1 -All` with the appropriate `-Target` and `-Loader` for a release, a shared client change that affects every scenario, or an explicit full pass. After fixing a failure, rerun the failed or affected checks. Report what actually ran.

GitHub Actions generates data and packages all ten targets on pushes and pull requests. Ready-for-review PRs, pushes and manual Build workflow runs also exercise the headless suite and client startup. Keep an active iteration in a draft PR if it needs only packaging and unit checks.

- Register headless gameplay checks in `test/FloraFaunaGameTests.java`. For player input, screens, persistence across restarts or rendering, use the applicable [client playtest](DEVELOPMENT.md#automated-client-playtests). The scenarios live in `src/playtest/java/`. Run them against a closed dev save; the runner creates its own copies and writes logs and screenshots under `versions/<target>/.tmp/world-playtests/`.
- Use IntelliJ IDEA for interactive Run/Debug. Open the individual checkout as a Gradle project with JDK 25 and sync it. When the IntelliJ integration is available, select the matching open project and use its named `Client` or `GameTestServer` configuration. For unattended checks use that checkout's wrapper. Keep the developer's other open projects available.
- Run independent builds, GameTests and in-process client scenarios concurrently. Separate worktrees isolate Gradle outputs. For a composite build, account for writes in each included source checkout. Give simultaneous games separate saves, run directories and ports. A scripted click or framebuffer capture can run in parallel. Reserve desktop input or foreground focus for the steps that actually use it.
- Keep the shared dev-world template for deliberate template edits. The save and sync helpers replace worlds; use the disposable client playtests for automated verification.

## Integrate and report

Commit scoped changes on the assigned feature branch and report its commit, observable behavior, checks and any remaining manual verification. Push each completed feature branch to the verified Jeremy-owned remote after its checks and verify the remote contains the completed commit. Coordinate one publishing owner per branch and follow the shared GitHub publishing rules in `C:/code/minecraft/AGENTS.md` on this PC. When features need to run together, merge their tested commits on a local integration branch, resolve shared registrations, and verify the combined code. For publication to `main`, use the checkout that owns `main`, reconcile with the remote and push the verified history with a normal Git push.

## Shared Minecraft Toolkit

Read the workspace minecraft-toolkit skill when changing shared code. Check module selection and revision in `gradle/toolkit/toolkit.properties`. Edit shared Java in `minecraft-toolkit` and use its `Sync-Toolkit.ps1` to refresh the checked-in snapshot. The build generates private classes per target. Run final tests and packaging without the local `toolkitDir` override. Players need no separate toolkit jar.

## Engineering context

[Architecture](ARCHITECTURE.md) · [Integrations](INTEGRATIONS.md) · [Testing](docs/testing.md) · [Ecosystem](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/ARCHITECTURE.md)
For shared changes, check the workspace impact report and the participating repositories before editing. Verify standalone behavior as well as each affected contract.
