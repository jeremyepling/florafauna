# FloraFauna

**Find a strange bloom. Bond with what lives inside it. Grow a base around your new abilities.** FloraFauna adds a survival progression built around a living symbiote, recoverable gear, and organic automation.

- **Earn powers by playing.** Your symbiote adapts as you explore. Sprint, jump across biomes, and survive falls to unlock bursts of speed, higher jumps, a dash, and fall protection.
- **Get your gear back after death.** Follow the locator to your Restoration Husk to recover your inventory and reactivate your bond.
- **Grow a storage network.** Route dropped items into linked storage and mine into living pods that can feed hoppers.
- **Move mobs through your base.** Send bonded animals between paired stations and use selective barriers to keep the right mobs in each pen.

## Start your first bond

Look for one of five Resonant Blooms within 100 blocks of world spawn in a new Overworld. These starter flowers appear only once. You can also find wild blooms in plains and forests. Break it, eat one pollen, and use the other with an oak plank and white wool to craft a Cocoon Chamber. Eating pollen a friend harvested also counts as first contact. Choose **Bind** at the chamber. [Symbiote progression guide](src/main/java/net/j40climb/florafauna/common/symbiote/README.md)

**Minecraft Java 1.21.1, 26.1.2, 26.3 and 26.4** on Fabric or NeoForge. Install the jar for your game version and loader. Fabric also needs Fabric API. Add [Hammer](https://github.com/jeremyepling/hammer) for mining and [Frenchies](https://github.com/jeremyepling/frenchies) for dog companions.

For Minecraft 26.4, the build uses Fabric Loader `0.20.1` with Fabric API `0.169.3+26.4.1`, or NeoForge `26.4.0.21-beta`.

## Craft living automation

After you bind at the Cocoon Chamber, look for another Resonant Bloom. Craft one spare Symbiotic Pollen with a dandelion to make two **Threadroot**. Plant one on dirt or grass and use bone meal to harvest extra Threadroot for crafting. The planted root stays in place.

Picking up Threadroot unlocks these recipes in the recipe book. Each craft uses one Threadroot in the center of the crafting grid.

| Recipe | Other ingredients |
|---|---|
| Storage Anchor | 5 planks, 2 iron ingots, 1 copper ingot |
| Item Input | 3 planks, 2 string, 2 copper ingots |
| Field Relay | 3 copper ingots, 1 redstone dust |
| Feral Mining Anchor | 4 stone, 2 iron ingots |
| Hardened Mining Anchor | 5 obsidian, 2 copper ingots, 1 diamond |
| Mob Input | 3 planks, 2 leather, 2 string |
| Mob Output | 3 planks, 2 wooden fences, 2 copper ingots |
| Mob Barrier ×4 | 6 iron bars, 2 string |
| Containment Chamber | 4 iron ingots, 3 glass, 1 copper ingot |

Sneak and mine a Mob Barrier with a pickaxe to recover its filter. Sneak and use a held barrier on a placed one to copy its filter without placing or spending another barrier.

## Storage, travel and death

- Re-pair an intake if you replace its Storage Anchor. Reducing the configured number of slots leaves older stacks available for delivery. If a destination is full, the intake keeps the remaining items.
- Pair mob stations in the same dimension. Leave a safe exit above the output. If a station disappears, keep its former position loaded and clear a safe space above it so pending passengers can return.
- Husks respect **keepInventory** and **Curse of Vanishing**. Partial recovery leaves the remainder for the owner. A previous husk can return its items, but only the active restoration husk can restore the bond.

Back up the whole world before upgrading. Existing station queues and husks migrate as their owners and chunks load. See [save ownership and recovery](ARCHITECTURE.md#save-ownership-and-recovery) before rolling back.

## Development Setup

Read the [FloraFauna agent guide](AGENTS.md) in the active checkout. It covers registry ownership, cross-loader source layout, and the development and test workflow. For shared skill installation, see the [Minecraft workspace setup](https://github.com/jeremyepling/minecraft-workspace/blob/main/README.md).

### Agent skills for FloraFauna

- Use [minecraft-content-registration](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/skills/minecraft-content-registration/SKILL.md) to add or diagnose a block, item, or entity, including generated and authored resources on both loaders.
- Use [minecraft-item-custody](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/skills/minecraft-item-custody/SKILL.md) for ownership, stack data, and recovery rules such as the husk inventory recovery path.
- Use [minecraft-mod-compatibility](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/skills/minecraft-mod-compatibility/SKILL.md) for Hammer or Frenchies integration and [minecraft-mod-playtest](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/skills/minecraft-mod-playtest/SKILL.md) to verify gameplay. Use [minecraft-scenario-authoring](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/skills/minecraft-scenario-authoring/SKILL.md) when the regression needs a repeatable fixture.
- Use [minecraft-version-parity](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/skills/minecraft-version-parity/SKILL.md) to compare or port target behavior and [minecraft-release-maintenance](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/skills/minecraft-release-maintenance/SKILL.md) for release checks and version coverage.

### Prerequisites

- Java 25 for the build and 26.x, plus a Java 21 toolchain for 1.21.1
- Git
- PowerShell 7 for the Windows worktree and playtest scripts

### Build & Run

Maintain Minecraft 1.21.1, 26.1.2, 26.3 and 26.4 together on `main`, with Fabric and NeoForge builds for each. Start feature branches from `main`, edit shared gameplay once, and test all targets before merging. Stonecutter defaults to editing 26.1.2 NeoForge. Use target-specific code or resources where Minecraft or loader APIs differ. The 1.21.1 targets use Java 21 and the 26.x targets use Java 25. Fabric uses Loom and NeoForge uses ModDevGradle. Exact dependencies live in `versions/<minecraft-version>-<loader>/gradle.properties` and the loader build scripts.

To build one JAR, generate that target's data first, then package it in a second invocation.

```powershell
.\gradlew.bat :26.1.2-neoforge:runData
.\gradlew.bat :26.1.2-neoforge:build
```

JARs use `<mod-id>-<minecraft-version>-<loader>-<mod-version>.jar`. For example, FloraFauna 0.0.2 for Minecraft 26.1.2 NeoForge builds to `versions/26.1.2-neoforge/build/libs/florafauna-26.1.2-neoforge-0.0.2.jar`. The root `gradle.properties` sets `mod_version` for all targets, independently of the Minecraft and loader versions. Install the matching loader and, for Fabric, Fabric API. Fabric builds generate and consume shared data from the matching NeoForge target automatically. Each subproject owns its compiled classes, launch files and JARs. To run the full headless checks for all targets from a clean checkout, use PowerShell 7.

```powershell
foreach ($target in (Get-ChildItem versions -Directory | Where-Object { Test-Path (Join-Path $_.FullName 'gradle.properties') }).Name) {
    .\gradlew.bat ":${target}:runData"
    if ($LASTEXITCODE) { throw "Datagen failed for $target" }
    .\gradlew.bat ":${target}:build" ":${target}:runGameTestServer"
    if ($LASTEXITCODE) { throw "Verification failed for $target" }
}
```

For a shorter iteration, `:<target>:check` runs unit and compilation checks. Use `.\gradlew.bat '-PgameTestFilter=florafauna:saved_barrier_pen_filters' :26.1.2-fabric:runGameTestServer` to check the saved barrier pen on Fabric. GitHub Actions generates data, runs the Gradle build and uploads one JAR for each of the eight targets on pushes and pull requests. Pushes, ready-for-review pull requests and manual Build runs also run the headless GameTests and client startup checks.

### Combined development

FloraFauna, Hammer, Frenchies and [Builder’s Workshop](https://github.com/jeremyepling/builders-workshop) can each run on their own. To play or develop with them together, choose the mods for a particular Minecraft version. A Stonecutter companion checkout supplies both targets. [Hammer source and tests](https://github.com/jeremyepling/hammer) · [Frenchies source and tests](https://github.com/jeremyepling/frenchies)

Use `florafauna/main`, `hammer/main`, `builders-workshop/main` and `frenchies/main` in the grouped workspace, or place the four repositories side by side. Gradle selects the companion subproject matching the core task's Minecraft version and loader. For older NeoForge-only companion checkouts, the grouped layout also supports `hammer/26.3` and `frenchies/26.3`.

Select `none` (the default), `hammer`, `frenchies`, `builders-workshop` or `all` with `-PdevMods`. Gradle builds the selected local companions and adds their jars to the run. On a fresh checkout, generate the core data for each target you plan to use.

```powershell
.\gradlew.bat :26.1.2-neoforge:runData
.\gradlew.bat -PdevMods=hammer :26.1.2-neoforge:runClient
.\gradlew.bat :26.3-neoforge:runData
.\gradlew.bat -PdevMods=all :26.3-neoforge:runClient
.\gradlew.bat -PdevMods=all :26.3-neoforge:assembleDevMods
.\gradlew.bat -PdevMods=all :26.3-fabric:assembleDevMods
```

For feature worktrees or other locations, pass `-PhammerDir=../path-to-hammer`, `-PfrenchiesDir=../path-to-frenchies` and `-Pbuilders-workshopDir=../path-to-workshop`. Each selected checkout must declare the matching mod ID and Minecraft version. To make all four mods your usual setup, save a personal IntelliJ Gradle run configuration for each target with its qualified `runClient` task and `-PdevMods=all`.

**Installing the jars.** The collection task writes the core and selected companion jars to `versions/<target>/build/dev-mods/<minecraft-version>/`. The 26.3 example above writes to `versions/26.3-neoforge/build/dev-mods/26.3/`. Copy the chosen jars into the client and server `mods` directories for that Minecraft version.

**Opening a bundled-mod save.** Back up the closed world, replace the old FloraFauna jar with the split core and install the matching companion jars for any Hammer or Frenchie content present in the save before its first load. The companions retain the original `florafauna:*` registry IDs. In a original migration test, the split mods loaded and saved the named Hammer with its original vein settings and charge, and the sitting Frenchie retained its UUID and owner.

### IntelliJ editing target

Open the checkout as a Gradle project using JDK 25. To open a worker in a separate window, run `.\scripts\open_idea.ps1 -Path ..\florafauna-1`. In IntelliJ's Gradle tool window, run the root task **Set active project to 26.3-neoforge**, then reload the Gradle project. The shared `src` tree now exposes the 26.3 branches of Stonecutter conditionals. Use the selected subproject's `runClient` or `runGameTestServer` task. Run its `runData` before the first launch.

Before committing, run the root task **Reset active project**, reload Gradle, and verify `stonecutter.gradle` selects `26.1.2-neoforge`. The same switch and reset tasks are available from the wrapper.

```powershell
.\gradlew.bat 'Set active project to 26.3-neoforge'
.\gradlew.bat 'Reset active project'
```

Qualified build and test commands work from either editing target. Shared gameplay, tests and assets live under `src/`. Target-specific data providers, renderer hooks, mixins, access transformers and structure variants live under `versions/<target>/target/`.

### Dev World

The client opens the save named `dev` under `versions/26.1.2-neoforge/run/client-<checkout>-<profile>/saves/` for 26.1.2 and `versions/26.3-neoforge/run/client-<checkout>-<profile>/saves/` for 26.3. Single-mod profiles use the selected key or `core`. The full profile is `builders-workshop-frenchies-hammer`. Existing saves remain in their original folders. The shared template lives in `dev/world-template/dev/` in the main checkout and is gitignored. The worktree creation helper seeds new slots from that template when present. On first launch, Gradle can also seed a missing save from a template present in the same checkout. To reuse a pre-split dev save, close the game and copy the world folder from the older `client-<checkout>/saves/` into the chosen profile’s `saves/` directory. Select the companions used by that world before opening the copy.

Joining the dev world applies these settings automatically.

- All recipes unlocked
- Daylight cycle stopped (time set to day)
- Weather cycle stopped
- Easy difficulty
- No advancement announcements

To update the shared dev world, follow these steps.

1. `.\scripts\edit_dev_world.ps1` — launches the client in your worktree
2. Make the changes in-game and exit the client.
3. To publish those world edits, run `.\scripts\save_dev_world.ps1` from the source checkout (add `-f` on a feature branch). This replaces the shared template.
4. To distribute that template, run `.\scripts\sync_dev_world.ps1` from the main checkout. This replaces the other worktrees' dev saves. For playtesting, use the disposable copies below.

### FloraFauna Field Garden

Open the 26.1.2 **FloraFauna Field Garden** save for a walkthrough in the installed mod. Read the book at spawn and use the button opposite it to choose Survival or travel to one of 15 practice plots. Use `/function garden:home` to come back. [Player routes and fresh world builder](scripts/field_garden/README.md)

### Test plots

Use the shared dev world for a walkthrough. The managed plots start at X 96, Z -48. Each setup comes from a checked-in Minecraft structure and can also run in its own world. In a development client with commands enabled, run these in chat.

```mcfunction
/ffplot build all
/ffplot list
/ffplot visit recovery
```

`/ffplot list` shows the plots available with the current mods. The `hammer` and `tool_actions` plots require Hammer. The `frenchie` plot requires Frenchies. Each plot has a named sign and a lectern with instructions, supplies to collect and expected results. The second walkthrough begins on page four in both the recovery and Frenchie guides. The supply barrel holds the starting kit. At `item_input`, bring one diamond from Creative so the test chest is the only nearby storage destination.

| Plot ID | What you can check |
| --- | --- |
| `item_input` | Pair an input to an anchor and follow a dropped diamond to its chest. |
| `recovery` | Recover an inventory after rejoining. With a second player, try another player's husk and count a partial stack through a restart. |
| `pods` | Mine three stones into a pod and count the hopper payout after moving it. |
| `frenchie` | Check sleep, sitting and waking in the pen. Carry a tamed dog in the frontpack through a restart and put it down once. |
| `hammer` | Mine a 3×3 wall and floor, check the backing and strip a log. |
| `transport` | Link an input and output, then capture and release a bonded cow. |
| `barrier` | Configure a barrier and check its outline against the dark backdrop. |
| `anchor_bench` | Compare the original feral and hardened anchor stations. Count three cobblestone delivered by the detached pod into its hopper. |
| `barrier_pens` | Test the west filter with a gecko or a Frenchie and the copper-golem ID and friendly-mob tag in the east pen. |
| `creeper_fear` | Bring a cat and a bonded creeper to the facing sides of the two pens. Watch for gunpowder and cooldown. |
| `blaze_fear` | Use the snow and tall barrier walls to observe a bonded blaze drop rods. |
| `enderman_fear` | Use the original diorite surfaces or pumpkin-headed stands to trigger pearl drops. |
| `long_route` | Pair the saved transport station's endpoints, offset by 13 blocks east and 6 south, and release a bonded cow. |
| `tool_actions` | Compare fresh hammer use targets with the original strip of leaves, stripped logs, farmland and path. |
| `iron_garden` | Bond an iron golem and watch it plant, convert and harvest poppies. Interrupt it and time its return to gardening. |

For **one plot in its own world**, create a Creative superflat save with commands enabled, run `/ffplot build recovery` and then `/ffplot visit recovery`. Reopen that save directly with `.\gradlew.bat "-PdevSave=recovery-lab" :26.1.2-neoforge:runClient`, using its actual folder name under `versions/26.1.2-neoforge/run/client-<checkout>-<profile>/saves/`. You can also place the same structure at a chosen position with vanilla `/place template florafauna:plots/recovery ~ ~ ~` in a clear area. Use `/ffplot build` for plots you want to visit by name.

Run `/ffplot build all` again to add newly registered plots. Existing installations keep your changes. In an older save, `/ffplot reset recovery` and `/ffplot reset frenchie` install their expanded books and restock their kits. Resetting a plot replaces its blocks and storage. Mobs, player inventories, bonds, time and gamerules belong to the world or player. Use an isolated save for tests that need fresh player state or change the time of day.

#### What came from the original saves

The shared template supplied both anchor tiers and their hoppers near X 21, Z -43, the two barrier pens near X 33, Z -54, the paired cat and creeper pens near X 36, Z -66, the blaze and enderman enclosures near Z -81 and -93, and the long transport route. The older playable save supplied the tool-action strip near X 22, Z -66. The original cocoon and its supply chest are in `recovery`. The intake, anchor and chest keep their original relative layout in `item_input`. The current GameTest and the walkthrough use that plot. The older `florafauna:test_item_input_to_chest` identifier remains available to saved structure blocks.

The captured pens retain their wall filters, heights and sight lines. Portable fixtures start with fresh actors from the kits, empty mob queues and unpaired machines. The anchor bench leaves space for attached pods to regrow. Its detached pod starts with a counted sample. Signs and lecterns replace the original labels and authoring blocks. A walkthrough can be rebuilt from the structures on fresh terrain with `/ffplot build all`.

#### Coverage and next checks

The headless suite runs the three fear pens through panic, a counted species-specific drop and cooldown. It also checks the captured barrier collision filters, extraction from the bench pod, and blocked intake retry after space opens in a full chest. The `plots` client scenario visits every available entrance, pairs and resets the long route, restarts the world and opens a field guide. The gameplay client scenarios below exercise inputs, rendering and save persistence.

The iron garden GameTests use the same soil bed, flowers and chest as the walkthrough. For husk ownership, run `.\scripts\test_husk_multiplayer.ps1 -Offline` to start a local dedicated server with two clients. The owner dies with 17 shards. A visitor tries to claim them, then the owner makes room for one shard and reconnects to recover the other 16. The Frenchies repository owns coat and frontpack checks. The core `companions` scenario checks the dog and equipment with all four mods loaded.

The recovery scenario already opens the cocoon screen and uses its spawn and bind buttons. A remaining visual check is to render the containment screen and the station item models and inspect their textures.

#### Adding a plot

1. Build the setup in a scratch world. An existing plot makes a convenient starting point. Face south from the entrance at relative `(2, 1, 0)`. Place the sign at `(0, 1, 1)`, lectern at `(2, 1, 1)` and supply barrel at `(4, 1, 1)`. Put the plot ID on the third sign line and give the book a setup page, action page and expected-result page.
2. Use a structure block in Save mode with the name `florafauna:plots/<id>`. Include the floor, clear air and the entrance. Exclude entities and the authoring block. Start with empty test inventories and unpaired machines so the fixture can move between worlds. Copy the exported `.nbt` from the save's `generated/florafauna/structure/plots/` into [the structure directory](src/main/resources/data/florafauna/structure/plots/).
3. Add an entry with a new permanent slot to [DevPlot.java](src/main/java/net/j40climb/florafauna/dev/DevPlot.java). The lowercase enum name is the ID. Slots form four columns on 32-block centers. Each template can occupy up to 28×48×28 blocks (X×Y×Z). The manager finds the surface on first placement and saves the elevation.
4. A headless GameTest can reference `DevPlot.<NAME>.structure()` and assert positions relative to the structure origin. A client scenario can call `DevPlot.<NAME>.place(level, origin)` once during setup and drive the player through the interaction. Leave restart phases to read the saved state. The item-input GameTest and the plots client scenario exercise the fixture through both paths.

### Automated client playtests

Close the source world, then run this from the checkout in PowerShell 7 with Java 25. The default source is the selected target's singleplayer `dev` save.

```powershell
.\scripts\test_dev_world.ps1 -Target 26.3 -Scenario barrier
.\scripts\test_dev_world.ps1 -Target 26.3 -Scenario companions -DevMods all -SourceWorld 'C:\path\to\a\closed\save'
.\scripts\test_dev_world.ps1 -Scenario recovery -SourceWorld 'C:\path\to\a\closed\26.1.2\save'
.\scripts\test_dev_world.ps1 -All  # Defaults to 26.1.2
.\scripts\test_dev_world.ps1 -Target 26.3 -All
.\scripts\test_dev_world.ps1 -Target 26.3 -Loader fabric -All -SourceWorld 'C:\path\to\a\closed\save'
.\scripts\test_husk_multiplayer.ps1 -Target 26.3
.\scripts\test_husk_multiplayer.ps1 -Target 26.3 -Loader fabric
```

For an integrated headless run, use `.\gradlew.bat -PdevMods=all :26.3-neoforge:runGameTestServer`. The `companions` client scenario exercises all four mods. To exercise a core scenario with one companion, use `-Scenario recovery -DevMods hammer`. The script accepts `-HammerDir`, `-WorkshopDir` and `-FrenchiesDir` for other checkout locations.

Each scenario launches a real Minecraft client in a fresh copy of the save. When 26.3 opens a 26.1.2 source world, the runner selects Minecraft’s **Create Backup and Load** option for the copy and continues through the 26.3 file upgrade. Let the test control the client until it exits.

| Scenario | What the client and integrated server check |
| --- | --- |
| `plots` | Build one fixture and the combined layout, visit all guides, preserve an edit across rebuild and restart, reset one plot and open its book. |
| `recovery` | Drink stew, bind at a cocoon, walk, die, respawn, restart the game, and recover the original inventory exactly once. |
| `companions` | Equip a named Hammer and dormant symbiote, tame a Frenchie, mine stone and verify the same dog and equipment after restarting. |
| `barrier` | Place a configured mob barrier, verify its settings on both sides, and compare screenshots with the barrier item held and with an empty hand. |
| `pods` | Mine drops into storage, restart the game, move the packed pod, and count what a hopper delivers. |
| `transport` | Bond and capture a named cow, restart, release it once, and verify its identity and recapture cooldown. |
| `slime` | Play a note, watch the bonded slime split and rejoin at the grate, and check the hopper and bond after restarting. |
| `spider` | Bond a spider, see it hanging upside down, shear its line, and collect one string. |

The script prints the output directory under `versions/<target>/.tmp/world-playtests`. Each scenario has its own world and per-phase results. The `companions/screenshots` folder contains the view after rejoining with the Hammer and the Frenchie. The plots, recovery and barrier scenarios also save screenshots. A failed assertion produces a nonzero script exit. The ordinary mod jar excludes the playtest driver.

### Worktree Workflow

Use a named worktree for each feature. In the grouped layout, run `git worktree add -b feature/new-mob ../worktrees/new-mob main` from `florafauna/main`. Independent features and checks can start together. For an existing numbered-slot layout, the following helpers are also available.

```powershell
.\scripts\wt_list.ps1                          # List existing worktrees
.\scripts\new_worktree.ps1 4 feature/new-mob  # Create a new branch and slot
.\scripts\new_worktree.ps1 5                  # Create an idle detached slot
```

The numbered folders are reusable checkouts. Give each independent feature its own branch. In an idle, clean detached slot, run `git switch -c feature/<name> main` before editing. Each slot has separate build outputs, generated resources and game saves. Gradle shares downloaded dependencies and Minecraft assets across slots.

From the main checkout, use PowerShell 7 to build and test the slots currently assigned to your batch:

```powershell
.\scripts\test_worktrees.ps1 -Slot 1,2,3
```

Logs are written under each slot's `.tmp/worktree-tests`. When ready to publish a committed feature, run `.\scripts\merge.ps1` manually from its worktree. It updates and pushes `main` via the checkout that owns it, removes the merged feature branches and leaves the worker detached. If the remote feature has additional commits, it keeps both feature branches. For merge conflicts, resolve and commit in the main checkout, then rerun the helper from the feature worktree.

### Publishing

Set the registry project IDs in [`.github/mod-publishing.json`](.github/mod-publishing.json) after registering each project. Use separate Modrinth projects for testing and production. Add the release notes to [CHANGELOG.md](CHANGELOG.md) and follow the [shared publishing setup](https://github.com/jeremyepling/minecraft-workspace/blob/feature/mod-ci/ci/README.md). Add Hammer and Frenchies as optional dependencies after their production projects have registry IDs. For a prerelease tested with those companions, use a base version above `0.0.2` so the companions accept the standalone core.

## Project Structure

Shared gameplay, models, registry definitions and creative contents live in `src/main/java`, in the `net.j40climb.florafauna` package. Loader entrypoints, setup and native platform adapters live in `src/fabric/java` and `src/neoforge/java`. Stonecutter selects the `fabric` and `neoforge` conditionals and applies shared Minecraft API replacements from `gradle/version-compat.gradle`. Target-specific APIs and resources live under `versions/<target>/target`. See [AGENTS.md](AGENTS.md#implement-a-feature) for implementation conventions.

- [Player symbiote](src/main/java/net/j40climb/florafauna/common/symbiote/README.md) and [husk recovery](src/main/java/net/j40climb/florafauna/common/block/husk/README.md)
- [Mining anchors and pods](src/main/java/net/j40climb/florafauna/common/block/mininganchor/README.md) and [item intake](src/main/java/net/j40climb/florafauna/common/block/iteminput/README.md)
- [Slime grate farm](src/main/java/net/j40climb/florafauna/common/block/slimegrate/README.md)
- [Mob barriers](src/main/java/net/j40climb/florafauna/common/block/mobbarrier/README.md) and [mob fear](src/main/java/net/j40climb/florafauna/common/mobsymbiote/fear/README.md)
- [Spider silk habitat](src/main/java/net/j40climb/florafauna/common/mobsymbiote/silk/README.md)

## Engineering context

[Architecture](ARCHITECTURE.md) · [Integrations](INTEGRATIONS.md) · [Testing](docs/testing.md) · [Ecosystem](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/ARCHITECTURE.md)
