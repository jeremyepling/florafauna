package net.j40climb.florafauna.common.datagen;

import net.j40climb.florafauna.FloraFauna;
import net.j40climb.florafauna.setup.FloraFaunaRegistry;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.*;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import java.util.concurrent.CompletableFuture;

public class FloraFaunaRecipeProvider extends RecipeProvider {
    public FloraFaunaRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput output) {
        // Iron Garden System recipes
        // Ferric Poppy -> 3 Iron Nuggets (shapeless)
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.IRON_NUGGET, 3)
                .requires(FloraFaunaRegistry.FERRIC_POPPY_ITEM.get())
                .unlockedBy("has_ferric_poppy", has(FloraFaunaRegistry.FERRIC_POPPY_ITEM.get()))
                .save(output, FloraFauna.MOD_ID + ":iron_nuggets_from_ferric_poppy");

        ShapelessRecipeBuilder.shapeless(RecipeCategory.DECORATIONS, FloraFaunaRegistry.COCOON_CHAMBER.get())
                .requires(Items.OAK_PLANKS)
                .requires(Blocks.WHITE_WOOL)
                .requires(FloraFaunaRegistry.SYMBIOTIC_POLLEN.get())
                .unlockedBy("has_symbiotic_pollen", has(FloraFaunaRegistry.SYMBIOTIC_POLLEN.get()))
                .save(output);
    }
}
