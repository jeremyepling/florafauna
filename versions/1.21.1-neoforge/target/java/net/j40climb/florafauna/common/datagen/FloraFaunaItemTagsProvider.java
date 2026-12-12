package net.j40climb.florafauna.common.datagen;

import net.j40climb.florafauna.FloraFauna;
import net.j40climb.florafauna.common.block.wood.WoodType;
import net.j40climb.florafauna.common.block.wood.WoodBlockSet;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.ItemTags;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.world.level.block.Block;

import net.neoforged.neoforge.common.data.ExistingFileHelper;
import java.util.concurrent.CompletableFuture;

public class FloraFaunaItemTagsProvider extends ItemTagsProvider {

    public FloraFaunaItemTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider,
                                      CompletableFuture<TagsProvider.TagLookup<Block>> blocks, ExistingFileHelper files) {
        super(output, lookupProvider, blocks, FloraFauna.MOD_ID, files);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        // Wood block items - add to appropriate tags
        for (WoodType woodType : WoodType.values()) {
            WoodBlockSet wood = woodType.getBlockSet();

            // Logs item tag
            tag(ItemTags.LOGS)
                    .add(wood.log().get().asItem())
                    .add(wood.strippedLog().get().asItem())
                    .add(wood.wood().get().asItem())
                    .add(wood.strippedWood().get().asItem());

            // Logs that burn item tag
            tag(ItemTags.LOGS_THAT_BURN)
                    .add(wood.log().get().asItem())
                    .add(wood.strippedLog().get().asItem())
                    .add(wood.wood().get().asItem())
                    .add(wood.strippedWood().get().asItem());

            // Planks item tag
            tag(ItemTags.PLANKS)
                    .add(wood.planks().get().asItem());

            // Slabs item tag
            tag(ItemTags.WOODEN_SLABS)
                    .add(wood.slab().get().asItem());

            // Fences item tag
            tag(ItemTags.WOODEN_FENCES)
                    .add(wood.fence().get().asItem());
            tag(ItemTags.FENCES)
                    .add(wood.fence().get().asItem());

            // Fence gates item tag
            tag(ItemTags.FENCE_GATES)
                    .add(wood.fenceGate().get().asItem());
        }
    }

}
