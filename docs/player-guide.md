# FloraFauna player guide

## Start your first bond

Look for one of five Resonant Blooms within 100 blocks of world spawn in a new Overworld. These starter flowers appear only once. You can also find wild blooms in plains and forests. Break it, eat one pollen, and use the other with an oak plank and white wool to craft a Cocoon Chamber. Eating pollen a friend harvested also counts as first contact. Choose **Bind** at the chamber. [Symbiote progression guide](../src/main/java/net/j40climb/florafauna/common/symbiote/README.md)

**Minecraft Java 1.21.1, 26.1.2, 26.3, 26.4 and 26.4.1** on Fabric or NeoForge. Install the jar for your game version and loader. Fabric also needs Fabric API.

Minecraft 26.4 and 26.4.1 both use Fabric Loader `0.20.1` with Fabric API `0.170.0+26.4.1`. NeoForge builds use `26.4.0.34-beta` for Minecraft 26.4 and `26.4.1.3-beta` for 26.4.1.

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

Back up the whole world before upgrading. Existing station queues and husks migrate as their owners and chunks load. See [save ownership and recovery](../ARCHITECTURE.md#save-ownership-and-recovery) before rolling back.
