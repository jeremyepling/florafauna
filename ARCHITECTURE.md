# FloraFauna architecture

## State and authority

The shared sources own player progression, organisms, automation and recovery. FloraFaunaRegistry and the loader setup code bind those systems to Minecraft. SymbioteState represents player progression. DreamInsightEngine and SymbioteVoiceService interpret events for player feedback. Keep permission and progression decisions on the server. Client overlays can be absent.

HuskDeathHandler and HuskInteractionHandler span death, storage and recovery. An item has exactly one owner through this transition. Test a full inventory, a visitor, and an owner who disconnects during recovery. BufferTransfer and StorageTransfer bridge live storage with the embedded inventory primitives. Check actual accepted counts and preserve item components.

## Development and saves

Data generation supplies the matching target’s resources, including Fabric inputs from NeoForge. Run data generation before verifying packaged resources. Development plots may discover optional companions by ID. Their presence must never become a prerequisite for opening a core-only world. The composite Gradle build selects a matching loader and Minecraft target for each companion. The launcher and the companions fixture use all four standalone mods.
