package net.claustra01.tfie.data.recipes;

import blusunrize.immersiveengineering.api.crafting.BlastFurnaceRecipe;
import blusunrize.immersiveengineering.api.crafting.IngredientWithSize;
import blusunrize.immersiveengineering.api.crafting.TagOutput;
import net.claustra01.tfie.TFIE;
import net.claustra01.tfie.common.condition.TFIEConditions;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class BlastFurnaceRecipes extends RecipeProvider
{
    private static final int BRIQUET_TIME = 1200;
    private static final ResourceLocation BLOOM = ResourceLocation.parse("tfc:raw_iron_bloom");

    public BlastFurnaceRecipes(PackOutput output, CompletableFuture<HolderLookup.Provider> registries)
    {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput output)
    {
        for(String ore : List.of("hematite", "magnetite", "limonite"))
            bloom(output, "briquet/" + ore, "tfcm:ore_processing/briquet/" + ore, BRIQUET_TIME, ore);
        bloom(output, "cast_iron", "tfc:metal/ingot/cast_iron", BRIQUET_TIME / 4, null);
    }

    private static void bloom(RecipeOutput output, String path, String inputId, int time, String ore)
    {
        ResourceLocation input = ResourceLocation.parse(inputId);
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(TFIE.MOD_ID, "blastfurnace/" + path);
        BlastFurnaceRecipe recipe = new BlastFurnaceRecipe(
                new TagOutput(new ItemStack(BuiltInRegistries.ITEM.get(BLOOM))),
                new IngredientWithSize(Ingredient.of(BuiltInRegistries.ITEM.get(input))),
                time, TagOutput.EMPTY);
        output.accept(id, recipe, null, TFIEConditions.recipe(id,
                ore == null ? "Cast Iron ingot is unavailable" : "Blast Furnace briquet is unavailable",
                null, List.of(input, BLOOM), List.of(), null, ore));
    }
}
