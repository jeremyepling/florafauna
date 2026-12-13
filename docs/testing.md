# Verifying FloraFauna

Use JDK 25 and the local wrapper. Run `./gradlew :26.1.2-neoforge:test :26.1.2-neoforge:assemble -PskipPlaytestSync` and repeat for Fabric. In the Minecraft workspace use Invoke-MinecraftCheck with Build for Gradle checks, Headless for server tests and ScriptedClient for the in-game fixtures. Use a private game directory and check the input guard.

Generate data with `./gradlew :26.1.2-neoforge:runData -PskipPlaytestSync`. For the cross-mod check use `./scripts/test_dev_world.ps1 -Scenario companions -DevMods all -SourceWorld <closed-save>` with all four checkout locks. Check both phases, including the named Hammer and Mallet, stage-specific diagnostics and owned dog after reload. Use -WorkshopDir, -HammerDir and -FrenchiesDir to select feature checkouts.

[Integration contracts](../INTEGRATIONS.md) · [Workspace verification](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/docs/testing.md)

## Main builds

The [shared patch action](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/docs/release-management.md) advances `mod_version` once per push that changes packaged content. Wait for **Main patch**, then fast-forward your local `main` before building playtest jars. An explicit version increase in the same push takes precedence.
