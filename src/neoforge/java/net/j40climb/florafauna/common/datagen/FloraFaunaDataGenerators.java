//? if >=26.3 {
/*package net.j40climb.florafauna.common.datagen;

import net.j40climb.florafauna.common.block.wood.WoodTransformsProvider;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;

public class FloraFaunaDataGenerators {
    public static void gatherRegistries(GatherDataRegistryEntriesEvent event) {
        event.lootTable(new LootTableProvider.SubProviderEntry(FloraFaunaBlockLootTableProvider::new, LootContextParamSets.BLOCK));
        event.recipe(FloraFaunaRecipeProvider::new);
    }

    public static void gatherClientData(GatherDataEvent.Client event) {
        //? if >=26.4 {
        event.addProvider(FloraFaunaModelProvider::new);
        //?} else {
        event.createProvider(FloraFaunaModelProvider::new);
        //?}
        gatherServerProviders(event);
    }

    public static void gatherServerData(GatherDataEvent.Server event) {
        gatherServerProviders(event);
    }

    private static void gatherServerProviders(GatherDataEvent event) {
        //? if >=26.4 {
        event.addProvider(FloraFaunaBlockTagsProvider::new);
        event.addProvider(FloraFaunaItemTagsProvider::new);
        event.addProvider(FloraFaunaEntityTypeTagsProvider::new);
        event.addProvider(WoodTransformsProvider::new);
        //?} else {
        event.createProvider(FloraFaunaBlockTagsProvider::new);
        event.createProvider(FloraFaunaItemTagsProvider::new);
        event.createProvider(FloraFaunaEntityTypeTagsProvider::new);
        event.createProvider(WoodTransformsProvider::new);
        //?}
    }
}
*///?}
