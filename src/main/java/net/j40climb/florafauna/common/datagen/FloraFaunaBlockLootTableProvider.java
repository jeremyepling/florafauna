package net.j40climb.florafauna.common.datagen;

import net.j40climb.florafauna.common.block.wood.WoodType;
import net.j40climb.florafauna.common.block.wood.WoodBlockSet;
import net.j40climb.florafauna.setup.FloraFaunaRegistry;
import net.minecraft.core.Holder;
//? if <26.3 {
import net.minecraft.core.HolderLookup;
//?} else {
/*import net.minecraft.data.loot.LootTableSubProvider;
*///?}
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;
import java.util.Set;

public class FloraFaunaBlockLootTableProvider extends BlockLootSubProvider {
    //? if <26.3 {
    protected FloraFaunaBlockLootTableProvider(HolderLookup.Provider provider) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), provider);
    //?} else {
    /*protected FloraFaunaBlockLootTableProvider(LootTableSubProvider.Context context) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), context);
    *///?}
    }

    @Override
    protected void generate() {
        dropSelf(FloraFaunaRegistry.TEAL_MOSS_BLOCK.get());
        dropSelf(FloraFaunaRegistry.THREADROOT.get());
        dropSelf(FloraFaunaRegistry.SYMBIOTE_CONTAINMENT_CHAMBER.get());
        dropSelf(FloraFaunaRegistry.COCOON_CHAMBER.get());
        add(FloraFaunaRegistry.MOB_BARRIER.get(), noDrop());
        dropSelf(FloraFaunaRegistry.SLIME_GRATE.get());

        // Husk drops nothing - items are retrieved via interaction
        add(FloraFaunaRegistry.HUSK.get(), noDrop());

        // Item Input System blocks
        dropSelf(FloraFaunaRegistry.STORAGE_ANCHOR.get());
        dropSelf(FloraFaunaRegistry.ITEM_INPUT.get());
        dropSelf(FloraFaunaRegistry.FIELD_RELAY.get());

        // Mining Anchor System blocks
        dropSelf(FloraFaunaRegistry.TIER1_MINING_ANCHOR.get());
        dropSelf(FloraFaunaRegistry.TIER2_MINING_ANCHOR.get());
        // Feral pods drop nothing - items spill on break (handled in block code)
        add(FloraFaunaRegistry.TIER1_POD.get(), noDrop());
        // Hardened pods drop themselves with inventory (handled in block code)
        add(FloraFaunaRegistry.TIER2_POD.get(), noDrop());

        // Mob Transport System blocks
        dropSelf(FloraFaunaRegistry.MOB_INPUT.get());
        dropSelf(FloraFaunaRegistry.MOB_OUTPUT.get());

        // Iron Garden System blocks
        // Ferric Poppy drops the ferric poppy item (for crafting into nuggets)
        dropOther(FloraFaunaRegistry.FERRIC_POPPY.get(), FloraFaunaRegistry.FERRIC_POPPY_ITEM.get());

        // Wood blocks - all drop themselves (slabs use special loot table)
        for (WoodType woodType : WoodType.values()) {
            WoodBlockSet wood = woodType.getBlockSet();
            dropSelf(wood.log().get());
            dropSelf(wood.strippedLog().get());
            dropSelf(wood.wood().get());
            dropSelf(wood.strippedWood().get());
            dropSelf(wood.planks().get());
            add(wood.slab().get(), createSlabItemTable(wood.slab().get()));
            dropSelf(wood.fence().get());
            dropSelf(wood.fenceGate().get());
        }
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return FloraFaunaRegistry.BLOCKS.getEntries().stream()
                .filter(block -> !block.equals(FloraFaunaRegistry.RESONANT_BLOOM))
                .map(Holder::value)::iterator;
    }
}
