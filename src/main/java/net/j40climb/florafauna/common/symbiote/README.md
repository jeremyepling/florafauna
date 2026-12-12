# Symbiote System

AI-driven companion system with abilities, voice output, dreams, and death recovery.

## Overview

The Symbiote is a permanent player companion that provides abilities, observational commentary, dream insights, and death recovery through the Husk system. The symbiote has personality - it speaks rarely, with deadpan wit, and tracks player progress.

## Binding Process

1. **Find a Resonant Bloom.** New Overworlds start with five spread around world spawn, each within 100 blocks. These Blooms are placed once and do not regrow after breaking. You can also find Blooms naturally in plains and forests. Breaking one gives two pollen and starts the spore encounter.
2. **Eat one pollen** to record first contact and prepare for binding. A friend can supply the pollen. Preparation has no deadline.
3. **Make a Cocoon Chamber** from the other pollen, an oak plank, and white wool. Select **Bind** to bond the carried spore. A Dormant Symbiote item can still be used to rebind an existing symbiote.
4. **Explore and learn** - The bond gives nearby-bloom perception; 25 jumps across two biomes unlock Jump Boost I. Resting at the chamber gives increasingly direct guidance while this adaptation is unfinished.

## Symbiote States

| State | Description | Abilities |
|-------|-------------|-----------|
| UNBOUND | No symbiote | None |
| READY_TO_BIND | Defined in the enum. Pollen records readiness in the separate `symbioteBindable` field. | None |
| BONDED_ACTIVE | Full symbiote bond | Enabled |
| BONDED_WEAKENED | After death, before recovery | Disabled |

## State Transitions

```
UNBOUND ──(consume pollen)──> UNBOUND + symbioteBindable
UNBOUND + symbioteBindable ──(bind in cocoon)──> BONDED_ACTIVE
BONDED_ACTIVE ──(die)──> BONDED_WEAKENED + Restoration Husk
BONDED_WEAKENED ──(interact with husk)──> BONDED_ACTIVE
```

## Abilities

| Ability | Effect while the bond is active | How to get it |
|---------|---------------------------------|---------------|
| Dash | Burst in the direction you are looking and land safely from that dash. Default key is Mouse 4. | Sprint-jump 20 times after binding. |
| Feather Falling | Cancels fall damage. | Survive five falls that deal damage after binding. |
| Speed | +20% or +40% movement speed, equivalent to Speed I or II. | Sprint 100 blocks after binding for level 1 and 500 total for level 2. |
| Jump Boost | +0.10 jump velocity per level, equivalent to vanilla Jump Boost. | Jump 25 times across at least two biomes after binding to earn level 1. The dev command `/florafauna symbiote setJumpBoost <level>` can set levels 0–4. |

Speed and Jump Boost are passive. The stronger of the bond bonus and a potion's corresponding bonus applies. The potion keeps its own timer, and the bond bonus resumes when it wears off. Run `/florafauna debug on` to see the configured increases and remaining actions.

## Player Data

Stored as player attachment (`PLAYER_SYMBIOTE_DATA`):

| Field | Type | Description |
|-------|------|-------------|
| `symbioteState` | SymbioteState | Current bond state |
| `bondTime` | long | Game time of bonding |
| `tier` | int | Symbiote tier level |
| `dash` | boolean | Dash ability unlocked |
| `featherFalling` | boolean | Feather falling unlocked |
| `speed` | boolean | Speed boost unlocked |
| `jumpBoost` | int | Jump boost level (0 = off) |

## Voice System

The symbiote speaks through a tiered cooldown system:

### Voice Tiers

| Tier | Type | Global Cooldown | Category Dampening |
|------|------|-----------------|-------------------|
| Tier 1 | Ambient | 5 minutes | 1 minute |
| Tier 2 | Breakthrough | 30 minutes | 1 hour |

**Post-Tier-2 Lockout**: After a Tier 2 message, Tier 1 is silenced for 15 minutes.

### Observation Categories

| Category | Triggers |
|----------|----------|
| ENVIRONMENTAL_HAZARD | Cold water, lava, drowning |
| COMBAT_DAMAGE | Mob attacks |
| FALL_DAMAGE | Fall damage |
| PLAYER_STATE | Hunger, low health |
| SLEEP | Sleep events |
| BONDING_MILESTONE | Initial bond, tier up |
| MINING_ANCHOR | Fill warnings |

### Chaos Suppression

After 5+ damage events in quick succession, voice output is suppressed to avoid spam during intense combat.

## Dream System

Dreams provide guidance when the player is stuck:

### Dream Levels

| Level | Name | Color | Style |
|-------|------|-------|-------|
| L1 | Reflective | Gray | Vague, poetic |
| L2 | Directional | Purple | Clearer hints |
| L3 | Anchored | Light Purple | Specific guidance |

Dreams escalate with repeated sleep when no progress is made.

## Progress Tracking

The symbiote tracks player progress through concept signals:

### Signal States

| State | Description |
|-------|-------------|
| UNSEEN | Never encountered |
| SEEN | Observed once |
| TOUCHED | Interacted with multiple times |
| STABILIZED | Consistent engagement |
| INTEGRATED | Completed |
| NEGLECTED | Progress has stalled |

### Stall Detection

If progress stalls (same state for extended time), dreams become more direct.

## Items

| Item | Purpose |
|------|---------|
| **Dormant Symbiote** | Carries symbiote data, used for binding |
| **Symbiotic Pollen** | Consumable that prepares player for binding |

## Related Systems

- **Cocoon Chamber** - Block where binding occurs, sets spawn point
- The [Symbiotic Husk guide](../block/husk/README.md) covers death recovery and the copied-world recovery playtest.
- The [Mining Anchor guide](../block/mininganchor/README.md) covers storage, binding and waypoint controls.

## Commands

Use these commands as a creative player or with game master permission.

| Command | Effect |
|---------|--------|
| `/florafauna symbiote check` | Show the player's symbiote data. |
| `/florafauna symbiote bond` or `unbond` | Apply or remove the bond for testing. |
| `/florafauna symbiote toggle <ability>` | Toggle `dash`, `featherFalling` or `speed`. |
| `/florafauna symbiote dream` | Request a dream under normal eligibility rules. |
| `/florafauna symbiote dream force <level>` | Trigger a dream at level 1, 2 or 3. |
| `/florafauna symbiote cooldown reset` | Clear voice cooldowns. |
| `/florafauna symbiote reset` | Remove the bond and reset abilities, progress signals and voice cooldowns. |
