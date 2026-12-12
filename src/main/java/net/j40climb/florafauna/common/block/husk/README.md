# Symbiotic Husk System

Death recovery system that preserves player inventory and symbiote progression.

## Overview

When a bonded player dies, an owner-only husk marks the recovery site. The player’s private saved data holds the inventory, the death ID and the marker location. The server records only the original 41 slots and leaves extra equipment slots to their normal handlers. Death cancellation and keepInventory bypass recovery entirely. Vanilla handles Vanishing items.

An owner can retrieve items from an older husk after another death. Only the current restoration death ID can reactivate the bond. The owner must restore the bond before unbinding or resetting it. Breaking the active husk also restores the bond.

When the owner returns to a loaded recovery site, the server replaces a missing marker and updates the locator if it moves. A copied marker at a different position cannot pay out. Old saves migrate when the owner uses the husk. If the old block is removed first, its contents wait in the Overworld’s saved data until the owner returns.

## How It Works

1. **Death** - Player dies with bonded symbiote
2. **Husk Creation** - Inventory stored in husk at valid position near death
3. **Weakened State** - Player respawns with symbiote abilities disabled
4. **Locator** - HUD bar guides player to Restoration Husk
5. **Recovery** - Right-click husk to retrieve items and restore abilities

## Symbiote State Machine

| State | Description | On Death |
|-------|-------------|----------|
| UNBOUND | No symbiote | Normal death (no husk) |
| READY_TO_BIND | Unbonded enum state. Eating pollen marks an unbound player bindable. | Normal death (no husk) |
| BONDED_ACTIVE | Full symbiote abilities | Creates Restoration Husk, transitions to WEAKENED |
| BONDED_WEAKENED | Abilities disabled | Creates Container Husk, stays WEAKENED |

## Husk Types

| Type | Created When | Stores Items | Restores Abilities | Locator Bar | Particles |
|------|--------------|--------------|-------------------|-------------|-----------|
| RESTORATION | Die while BONDED_ACTIVE | Yes | Yes | Yes | Yes |
| CONTAINER | Die while BONDED_WEAKENED | Yes | No | No | Yes |
| BROKEN | After all items retrieved | No | No | No | No |

## Storage Layout

| Slots | Contents |
|-------|----------|
| 0-8 | Hotbar |
| 9-35 | Main inventory |
| 36-39 | Armor (feet, legs, chest, head) |
| 40 | Offhand |

**Total: 41 slots** (full player inventory)

## Placement Rules

| Death Scenario | Husk Placement |
|----------------|----------------|
| In fluid | First air cell above the fluid surface |
| In air (falling) | First solid block below |
| In void (below world) | Beside the cocoon, else near world spawn |
| Blocked position | Search upward (10 blocks), then radial (5 blocks) |
| All searches fail | Beside the cocoon, else near world spawn |

Placement uses dry, replaceable cells on solid ground or air immediately over a fluid surface. The regenerated End arrival platform and the selected respawn cells stay clear.

## Search Parameters

| Parameter | Value |
|-----------|-------|
| Max upward search | 10 blocks |
| Max radial search | 5 blocks |
| Radial Y variance | +/- 2 blocks |

## Interaction Rules

| Action | Result |
|--------|--------|
| Right-click (owner) | Transfer items to inventory |
| Right-click (non-owner) | "This husk does not recognize you" |
| Inventory full | Remaining items stay in husk |
| All items retrieved | Husk transitions to BROKEN |
| Break husk (owner) | Remaining items drop once. A vetoed drop waits for a retry. |
| Break husk (non-owner) | Prevented |

## Item Transfer Priority

1. Try original slot first (armor back to armor slot, etc.)
2. If original slot occupied, add to any available slot
3. If inventory full, item remains in husk

Both recoverable husk types emit light and ambient fireflies. The broken shell stops emitting both.

## Restoration Husk Features

- **Locator Bar** - HUD element pointing to husk location
- **Ability Restore** - Symbiote transitions WEAKENED → ACTIVE on interaction
- **Dimension Tracked** - Works across dimensions

## Verification

From the checkout root, run `.\scripts\test_dev_world.ps1 -Scenario recovery` using a closed dev save. The player binds at the cocoon, dies, respawns, and reopens the world. The test checks that the husk retains the counted items and that a second interaction cannot pay them out again.

Run `.\scripts\test_husk_multiplayer.ps1 -Offline` for the dedicated-server ownership and partial-stack test. For the manual version, start at page four of the `recovery` lectern with two players in Survival. The kit has a death stack of 17 amethyst shards, a separate stack of 64 and 35 cobblestone to occupy the other slots. Each player can count what they received after rejoining.
