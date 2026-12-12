package net.claustra01.tfie.data.ig;

import blusunrize.immersiveengineering.api.crafting.IngredientWithSize;
import blusunrize.immersiveengineering.api.crafting.TagOutput;
import com.igteam.immersivegeology.common.block.multiblocks.recipe.BloomeryRecipe;
import net.claustra01.tfcm.common.metal.Metal;
import net.claustra01.tfie.TFIE;
import net.claustra01.tfie.common.condition.TFIEConditions;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class IGBloomeryRecipes extends RecipeProvider
{
    public IGBloomeryRecipes(PackOutput output, CompletableFuture<HolderLookup.Provider> registries)
    {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput output)
    {
        briquet(output, "native_copper", "copper", 200);
        briquet(output, "malachite", "copper", 200);
        briquet(output, "tetrahedrite", "copper", 200);
        briquet(output, "cassiterite", "tin", 400);
        briquet(output, "sphalerite", "zinc", 400);
        briquet(output, "garnierite", "nickel", 400);
        briquet(output, "native_gold", "gold", 200);
        briquet(output, "native_silver", "silver", 200);
        briquet(output, "bismuthinite", "bismuth", 200);
        briquet(output, "galena", Metal.LEAD, 200);
        briquet(output, "stibnite", Metal.ANTIMONY, 400);
    }

    private static void briquet(RecipeOutput output, String ore, String metal, int time)
    {
        briquet(output, ore, ResourceLocation.fromNamespaceAndPath("tfc", "metal/ingot/" + metal), List.of(), time);
    }

    private static void briquet(RecipeOutput output, String ore, Metal metal, int time)
    {
        briquet(output, ore, ResourceLocation.fromNamespaceAndPath("tfcm", "metal/ingot/" + metal.id()),
                List.of(metal), time);
    }

    private static void briquet(RecipeOutput output, String ore, ResourceLocation result, List<Metal> metals, int time)
    {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(TFIE.MOD_ID, "bloomery/briquet/" + ore);
        ResourceLocation input = ResourceLocation.fromNamespaceAndPath("tfcm", "ore_processing/briquet/" + ore);
        BloomeryRecipe recipe = new BloomeryRecipe(
                new IngredientWithSize(Ingredient.of(BuiltInRegistries.ITEM.get(input)), 1),
                new TagOutput(BuiltInRegistries.ITEM.get(result)), time);
        output.accept(id, recipe, null, TFIEConditions.ig(id, "Crude Bloomery materials are unavailable",
                List.of(input, result), List.of(), metals, ore));
    }
}
