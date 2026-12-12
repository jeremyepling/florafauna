# FloraFauna architecture

## State and authority

The shared sources own player progression, organisms, automation and recovery. FloraFaunaRegistry and the loader setup code bind those systems to Minecraft. SymbioteState represents player progression. DreamInsightEngine and SymbioteVoiceService interpret events for player feedback. Keep permission and progression decisions on the server. Client overlays can be absent.

## Save ownership and recovery

| State | Server authority | How it changes |
| --- | --- | --- |
| Loose item | Item entity, then the collecting block during insertion | Detach the offer before a neighbour callback can collect it again. Return the unaccepted quantity with the same components. The trail packet only draws an animation. |
| Buffered stack | Intake or pod slots | Debit each accepted quantity before contacting another destination. Overflow slots stay available for extraction. A rejected item spawn goes to the level’s pending drop queue. |
| Containment or pod | The current block instance | Menus verify the live instance. Pod removal drains once, with a single packed item for a Hardened Pod. The anchor checks the pod type and parent before removing a block. |
| Passenger | One per-level MobTransferData record keyed by original entity UUID | Handoff moves the record between station queues. A station ID distinguishes replacements. Successful world insertion retires the record. A veto or unsafe exit leaves the record pending. |
| Death | Private player attachment keyed by death ID | The husk marks a location. Partial claims update the record and inventory together. An older death cannot settle a newer bond. Missing markers are repaired in loaded chunks. |

The server processes each action on its game thread. A menu, pairing selection or destination can be stale even within one tick. Check the level, current block instance and pairing revision at the point of use. The server sends private progression data only to its owner. Inventory details stay out of chunk update tags.

### Upgrading and diagnosing a save

Start with a backup of the complete world, including player data, entities, chunks and saved data from every dimension. Test the upgrade on a copy. A downgrade requires the matching backup.

- Coordinate-only storage links need reciprocal endpoints. Old vacuum claims are released when the item loads. Old in-block husks migrate on owner interaction, or go to pending recovery if removed first.
- Legacy station queues migrate to the dimension’s `florafauna:mob_transfers` data. The station stores its ID. A missing or conflicting legacy identity goes into the non-deliverable quarantine list for inspection. Keep the original UUID when investigating conflicts.
- Newly accepted passenger records are limited to 64 KiB each and 32 per output. A loaded entity with the same UUID in any dimension prevents release. Check the server log for identity conflicts and missing entity types. Restore any missing entity provider before retrying.
- For an orphaned passenger, load the former station position and provide a safe exit. Retries visit a bounded number of records at a time. An item spawn rejected on removal stays in `pending_inventory_drops` until the chunk is loaded and the spawn succeeds.

Minecraft saves entities, blocks, player data and level data separately. The in-game checks cover normal operations and retries. They cannot guarantee an atomic commit across a power failure or a restore mixing different snapshots. A live UUID lookup also cannot see an entity in an unloaded chunk.

### Regression checks

Run the headless suite on both loaders. Focus on `intake_named_partial_delivery`, `intake_rejects_replacement_anchor`, `mob_output_cross_dimension_uuid_conflict`, `husk_partial_recovery` and `husk_old_remainder_cannot_restore_new_death`. Use the two-client husk script for visitor, disconnect and restart behavior. Use the transport and pods scenarios on copies of a closed save for rejoin checks.

## Development and saves

Data generation supplies the matching targetâ€™s resources, including Fabric inputs from NeoForge. Run data generation before verifying packaged resources. Development plots may discover optional companions by ID. Their presence must never become a prerequisite for opening a core-only world. The composite Gradle build selects a matching loader and Minecraft target for each companion. The launcher and the companions fixture use all four standalone mods.
