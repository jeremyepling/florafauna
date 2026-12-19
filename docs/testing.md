# Verifying FloraFauna

Run `./scripts/test_dev_world.ps1 -Scenario companions -Target 26.3 -Loader fabric` through the scripted client guard with all four checkout locks. The runner selects a fresh Field Day save for the scenario's companion set. `-SourceWorld` accepts a matching archive or a closed save directory. Existing development saves remain available when a baseline is absent. Add `-PrepareOnly` to verify save preparation without launching Minecraft. [Build missing Field Day baselines with the workspace recipe.](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/docs/test-worlds.md)

Start with 26.3 Fabric on JDK 25. In the Minecraft workspace, run `./Invoke-MinecraftParity.ps1 -Checkout <feature-checkout>` to test, assemble and compile scripted fixtures on every supported version and loader. Use Invoke-MinecraftCheck with Build for Gradle checks, Headless for server tests and ScriptedClient for the in-game fixtures. Use a private game directory and check the input guard.

Generate data with `./gradlew :26.1.2-neoforge:runData -PskipPlaytestSync`. For the cross-mod check use `./scripts/test_dev_world.ps1 -Scenario companions -DevMods all -SourceWorld <closed-save>` with all four checkout locks. Check both phases, including the named Hammer and Mallet, stage-specific diagnostics and owned dog after reload. Use -WorkshopDir, -HammerDir and -FrenchiesDir to select feature checkouts.

[Integration contracts](../INTEGRATIONS.md) · [Workspace verification](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/docs/testing.md)

## Main builds

The [shared patch action](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/docs/release-management.md) advances `mod_version` once per push that changes packaged content. Wait for **Main patch**, then fast-forward your local `main` before building playtest jars. An explicit version increase in the same push takes precedence.
