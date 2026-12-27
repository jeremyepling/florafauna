package net.j40climb.florafauna.common.datagen;

import net.j40climb.florafauna.FloraFauna;
import net.j40climb.florafauna.setup.FloraFaunaRegistry;
import net.minecraft.advancements.Advancement;
import net.minecraft.data.recipes.*;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.world.item.Items;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.crafting.Recipe;

public class FloraFaunaRecipeProvider extends RecipeProvider {
    public FloraFaunaRecipeProvider(BootstrapContext<Recipe<?>> recipes, BootstrapContext<Advancement> advancements) {
        super(recipes, advancements, FloraFauna.MOD_ID);
    }

    @Override
    public void buildRecipes() {
        // Iron Garden System recipes
        // Ferric Poppy -> 3 Iron Nuggets (shapeless)
        ShapelessRecipeBuilder.shapeless(items, RecipeCategory.MISC, Items.IRON_NUGGET, 3)
                .requires(FloraFaunaRegistry.FERRIC_POPPY_ITEM.get())
                .unlockedBy("has_ferric_poppy", has(FloraFaunaRegistry.FERRIC_POPPY_ITEM.get()))
                .save(output, FloraFauna.MOD_ID + ":iron_nuggets_from_ferric_poppy");

        ShapelessRecipeBuilder.shapeless(items, RecipeCategory.DECORATIONS, FloraFaunaRegistry.COCOON_CHAMBER.get())
                .requires(Items.OAK_PLANKS)
                .requires(ItemTags.WOOL)
                .requires(FloraFaunaRegistry.SYMBIOTIC_POLLEN.get())
                .unlockedBy("has_symbiotic_pollen", has(FloraFaunaRegistry.SYMBIOTIC_POLLEN.get()))
                .save(output);
    }
}
