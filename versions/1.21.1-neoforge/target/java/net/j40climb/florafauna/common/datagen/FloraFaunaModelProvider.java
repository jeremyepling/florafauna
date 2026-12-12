package net.j40climb.florafauna.common.datagen;

import net.j40climb.florafauna.FloraFauna;
import net.j40climb.florafauna.common.block.wood.WoodType;
import net.j40climb.florafauna.setup.FloraFaunaRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ModelFile;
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

        for (var type : WoodType.values()) {
            var wood = type.getBlockSet();
            var planks = blockTexture(wood.planks().get());
            logBlock(wood.log().get());
            logBlock(wood.strippedLog().get());
            var bark = blockTexture(wood.log().get());
            axisBlock(wood.wood().get(), bark, bark);
            var strippedBark = blockTexture(wood.strippedLog().get());
            axisBlock(wood.strippedWood().get(), strippedBark, strippedBark);
            simpleBlockWithItem(wood.planks().get(), cubeAll(wood.planks().get()));
            slabBlock(wood.slab().get(), planks, planks);
            fenceBlock(wood.fence().get(), planks);
            fenceGateBlock(wood.fenceGate().get(), planks);
            for (Block block : new Block[] { wood.log().get(), wood.strippedLog().get(), wood.wood().get(), wood.strippedWood().get(),
                    wood.slab().get(), wood.fenceGate().get() }) {
                simpleBlockItem(block, new ModelFile.ExistingModelFile(blockTexture(block), models().existingFileHelper));
            }
            String fence = BuiltInRegistries.BLOCK.getKey(wood.fence().get()).getPath();
            simpleBlockItem(wood.fence().get(), models().fenceInventory(fence + "_inventory", planks));
        }

        for (Item item : new Item[] { FloraFaunaRegistry.DORMANT_SYMBIOTE.get(), FloraFaunaRegistry.MOB_SYMBIOTE.get(),
                FloraFaunaRegistry.FERRIC_POPPY_ITEM.get(), FloraFaunaRegistry.GECKO_SPAWN_EGG.get(), FloraFaunaRegistry.LIZARD_SPAWN_EGG.get() }) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            itemModels().withExistingParent(id.getPath(), mcLoc("item/generated")).texture("layer0", id.withPrefix("item/"));
        }
    }
}
