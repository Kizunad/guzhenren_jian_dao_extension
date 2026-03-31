package dev.guzhenren.jian_dao_extension.data;

import dev.guzhenren.jian_dao_extension.GuzhenrenJianDaoExtensionMod;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.world.item.Items;

public final class ModRecipeProvider extends RecipeProvider {
    public ModRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput recipeOutput) {
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, GuzhenrenJianDaoExtensionMod.FRAME_BLOCK.get(), 4)
                .define('#', Items.STONE)
                .define('R', Items.REDSTONE)
                .pattern("##")
                .pattern("R#")
                .unlockedBy(getHasName(Items.REDSTONE), has(Items.REDSTONE))
                .save(recipeOutput);

        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, GuzhenrenJianDaoExtensionMod.FRAME_PROBE.get())
                .define('R', Items.REDSTONE)
                .define('S', Items.STICK)
                .pattern(" R")
                .pattern("S ")
                .unlockedBy(getHasName(Items.REDSTONE), has(Items.REDSTONE))
                .save(recipeOutput);
    }
}
