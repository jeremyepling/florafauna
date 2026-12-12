# Item Input System

Living storage intake system that collects dropped items and transfers them to vanilla storage.

## Overview

Item Inputs and Field Relays collect nearby drops and transfer them through a paired Storage Anchor.

## How it works

1. The server takes an offer from the dropped item, inserts what fits and returns the remainder immediately.
2. A client trail shows collection. The item can already be in storage while the trail is moving.
3. The intake checks the paired anchor and commits each destination separately. A partial insertion reduces the source stack by the exact accepted count.
4. A full destination triggers backoff. A full intake leaves uncollected drops on the ground under normal Minecraft despawn rules.

## Blocks

| Block | Purpose |
|-------|---------|
| **Storage Anchor** | Scans for nearby containers, provides storage destinations |
| **Item Input** | Collects items, buffers, transfers to anchor's storage |
| **Field Relay** | Large-scale collection for farms and mob grinders |

## Configuration Values

### Collection

| Setting | Default | Description |
|---------|---------|-------------|
| `collectRadius` | 8 blocks | Scan radius for dropped items |
| `collectIntervalTicks` | 10 ticks | Time between collection scans |
| `maxItemEntitiesPerCollect` | 8 | Max item entities collected per cycle |
| `maxItemsPerCollect` | 64 | Max total items collected per cycle |
| `animationDurationTicks` | 20 ticks | Time for item to animate to input |

### Buffer

| Setting | Default | Description |
|---------|---------|-------------|
| `maxBufferedStacks` | 27 stacks | Buffer capacity (like a chest) |

### Transfer

| Setting | Default | Description |
|---------|---------|-------------|
| `transferIntervalTicks` | 20 ticks | Time between transfer attempts |
| `maxStacksPerTransferTick` | 4 stacks | Max unique stacks transferred per tick |
| `maxItemsPerTransferTick` | 256 items | Max total items transferred per tick |

### Blocked State

| Setting | Default | Description |
|---------|---------|-------------|
| `blockedRetryBaseTicks` | 40 ticks | Initial retry delay when blocked |
| `blockedRetryMaxTicks` | 600 ticks | Maximum retry delay (exponential backoff) |

### Storage Anchor

| Setting | Value | Description |
|---------|-------|-------------|
| Scan radius | 8 blocks | Range for auto-detecting containers |
| Scan interval | 100 ticks (5s) | Time between container scans |

## Visual States

| State | Condition | Behavior |
|-------|-----------|----------|
| NORMAL | Buffer empty | Idle |
| WORKING | Transferring items | Active animation |
| BLOCKED | No storage or storage full | Warning visuals, exponential backoff |

## Storage Destinations

### Priority Order
1. Explicitly linked containers (highest)
2. Auto-detected containers within radius

### Valid Destinations
- Chests
- Barrels
- Other blocks that expose `Capabilities.Item.BLOCK` as a `ResourceHandler<ItemResource>`

## Pairing

Item Inputs must be paired to a Storage Anchor to transfer items.

| Action | Result |
|--------|--------|
| Right-click an unpaired Item Input with an empty hand | Pair to the nearest Storage Anchor in range |
| Right-click a paired Item Input with an empty hand | Show pairing and buffer status |
| Shift-right-click a paired Item Input with an empty hand | Unpair from the anchor |

A replacement anchor has a new ID. Pair the input again even when the replacement uses the original coordinates.

## Storage and removal

The shared transfer code uses each loader’s storage adapter. Reducing the configured capacity preserves existing overflow slots for extraction. Removing an intake releases its remaining contents. The server retries rejected drop spawns in loaded chunks.

## Verification

The headless GameTest `florafauna:item_input_collects_and_transfers` exercises transfer into a chest using the checked-in `florafauna:plots/item_input` structure. From the checkout root, run `.\gradlew.bat runData` to prepare generated mod resources, then `.\gradlew.bat runGameTestServer`.
