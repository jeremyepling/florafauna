package net.j40climb.florafauna.common.datagen;

import net.j40climb.florafauna.FloraFauna;
import net.j40climb.florafauna.setup.FloraFaunaRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public class FloraFaunaModelProvider extends BlockStateProvider {
    public FloraFaunaModelProvider(PackOutput output, ExistingFileHelper files) {
        super(output, FloraFauna.MOD_ID, files);
    }

    @Override
    protected void registerStatesAndModels() {
        for (Block block : new Block[] { FloraFaunaRegistry.TEAL_MOSS_BLOCK.get(), FloraFaunaRegistry.SYMBIOTE_CONTAINMENT_CHAMBER.get(),
                FloraFaunaRegistry.MOB_BARRIER.get(), FloraFaunaRegistry.STORAGE_ANCHOR.get() }) {
            simpleBlockWithItem(block, cubeAll(block));
        }

        for (Item item : new Item[] { FloraFaunaRegistry.DORMANT_SYMBIOTE.get(), FloraFaunaRegistry.MOB_SYMBIOTE.get(),
                FloraFaunaRegistry.FERRIC_POPPY_ITEM.get(), FloraFaunaRegistry.GECKO_SPAWN_EGG.get(), FloraFaunaRegistry.LIZARD_SPAWN_EGG.get() }) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            itemModels().withExistingParent(id.getPath(), mcLoc("item/generated")).texture("layer0", id.withPrefix("item/"));
        }
    }
}
