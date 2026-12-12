# Blockbench integration

Follow the shared worktree, architecture and verification instructions. [AGENTS.md](../../AGENTS.md)

## Find the export

Use the export path in the user's request when supplied. Otherwise read the local `dev/blockbench-config.local.json` and use its `exportPath` value. Accept absolute or relative paths and resolve a relative path from the assigned checkout. If neither location is available, ask where the export is. The configuration is gitignored.

Inspect the actual files and match their subject to the requested block, item or entity. Identify the Java or JSON model, animation definitions, texture PNGs, and whether this updates an existing feature. Preserve original exports and use the target feature's package, registry ID and asset namespace for the imported files.

## Integrate

- For an entity, adapt the exported model's part names, pivots, layer and animations to the feature's existing renderer and render state. Keep animation channels aligned with model part names. Register the model layer in each loader’s `ClientSetup` along with the renderer when introducing a new entity. For an existing entity, update its current wiring. [Frenchies repository](https://github.com/jeremyepling/frenchies) · [NeoForge events](../../src/neoforge/java/net/j40climb/florafauna/common/entity/RegisterEntityEvents.java) · [Fabric setup](../../src/fabric/java/net/j40climb/florafauna/setup/FloraFaunaSetup.java) · [NeoForge client](../../src/neoforge/java/net/j40climb/florafauna/setup/ClientSetup.java) · [Fabric client](../../src/fabric/java/net/j40climb/florafauna/setup/ClientSetup.java)
- For block and item JSON exports, check the blockstate variant or item definition that selects the model, then resolve every texture reference to a PNG. Authored blockstates, models, item definitions and textures belong under `src/main/resources/assets/florafauna/`. Check the model provider's handling of authored models so generation preserves the intended resource. [Asset tree](../../src/main/resources/assets/florafauna) · [Model provider](../../src/main/java/net/j40climb/florafauna/common/datagen/FloraFaunaModelProvider.java)
- For newly registered content, follow the relevant specialist's registration, creative-tab, translation and data-generation checklist. [Block wizard](block-wizard.md) · [Entity wizard](entity-wizard.md)

Run the applicable build and data checks, then use the client to inspect the model at its real scale, including textures, variants and animation transitions. Report any missing export by name and identify the asset or animation it prevents you from verifying.
