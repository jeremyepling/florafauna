package net.j40climb.florafauna.common.datagen;

import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import java.util.List;
import java.util.Set;

public final class FloraFaunaDataGenerators {
    public static void gatherData(GatherDataEvent event) {
        var generator = event.getGenerator();
        var output = generator.getPackOutput();
        var registries = event.getLookupProvider();
        var files = event.getExistingFileHelper();
        generator.addProvider(event.includeClient(), new FloraFaunaModelProvider(output, files));
        generator.addProvider(event.includeServer(), new LootTableProvider(output, Set.of(),
                List.of(new LootTableProvider.SubProviderEntry(FloraFaunaBlockLootTableProvider::new, LootContextParamSets.BLOCK)), registries));
        var blocks = generator.addProvider(event.includeServer(), new FloraFaunaBlockTagsProvider(output, registries, files));
        generator.addProvider(event.includeServer(), new FloraFaunaItemTagsProvider(output, registries, blocks.contentsGetter(), files));
        generator.addProvider(event.includeServer(), new FloraFaunaEntityTypeTagsProvider(output, registries, files));
        generator.addProvider(event.includeServer(), new FloraFaunaRecipeProvider(output, registries));
    }

    private FloraFaunaDataGenerators() {}
}
