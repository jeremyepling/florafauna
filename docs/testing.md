# Verifying FloraFauna

## All four mods in Workbench

Run one Minecraft and loader pair at a time with Java 25 for Gradle. Keep Java 21 installed for the 1.21.1 toolchain. From the FloraFauna checkout on this PC, use a new evidence filename for each run.

```powershell
./scripts/test_integrations.ps1 -Target 1.21.1 -Loader neoforge -CoreDir $PWD -HammerDir C:/code/minecraft/hammer/main -WorkshopDir C:/code/minecraft/builders-workshop/main -FrenchiesDir C:/code/minecraft/frenchies/main -EvidencePath ".tmp/integration-$([guid]::NewGuid()).json"
```

This command locks the four checkouts and runs hidden clients through the installed workspace guard. Do not wrap it in a second checkout lock. The dedicated server uses the existing accepted Field Day EULA for the loader and closes after creating a fresh superflat world. Each fixture places its own plot in a private copy. No station layout or manual save is needed. Pass `-PrepareOnly` to check headless preparation, or `-Offline` to use cached dependencies.

The default runs both cases. `-Scenario companions` checks the Forged and Tempest debug lines, stripping an oak log on the X axis and oak wood on the Z axis without changing either axis, and the mined block, named tools, symbiote and owned dog across a restart. `-Scenario shared-wheels` uses Hammer's client with the three other jars assembled by this checkout. It checks that the original C hold expires on a tool swap, and a fresh Mallet click selects Roof. A pass requires the hidden guard, matching Minecraft, loader and mod versions and each phase's own result and completion record. The JSON links each case to its log files.

## Individual scenarios

Run `./scripts/test_dev_world.ps1 -Scenario companions -Target 1.21.1 -Loader neoforge` through the scripted client guard with all four checkout locks. The runner selects a fresh Field Day save for the scenario's companion set. `-SourceWorld` accepts a matching archive or a closed save directory. Existing development saves remain available when a baseline is absent. Add `-PrepareOnly` to verify save preparation without launching Minecraft. [Build missing Field Day baselines with the workspace recipe.](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/docs/test-worlds.md)

Start with 1.21.1 NeoForge. Run Gradle on JDK 25 with the Java 21 game toolchain. In the Minecraft workspace, run `./Invoke-MinecraftParity.ps1 -Checkout <feature-checkout>` to test, assemble and compile scripted fixtures on every supported version and loader. Use Invoke-MinecraftCheck with Build for Gradle checks, Headless for server tests and ScriptedClient for the in-game fixtures. Use a private game directory and check the input guard.

Generate data with `./gradlew :26.1.2-neoforge:runData -PskipPlaytestSync`. For the cross-mod check use `./scripts/test_dev_world.ps1 -Scenario companions -DevMods all -SourceWorld <closed-save>` with all four checkout locks. Check both phases, including the named Hammer and Mallet, stage-specific diagnostics and owned dog after reload. Use -WorkshopDir, -HammerDir and -FrenchiesDir to select feature checkouts.

[Integration contracts](../INTEGRATIONS.md) · [Workspace verification](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/docs/testing.md)

## Main builds

The [shared patch action](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/docs/release-management.md) advances `mod_version` once per push that changes packaged content. Wait for **Main patch**, then fast-forward your local `main` before building playtest jars. An explicit version increase in the same push takes precedence.
