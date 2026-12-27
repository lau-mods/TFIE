package net.claustra01.tfie.data.ig;

import blusunrize.immersiveengineering.api.crafting.IngredientWithSize;
import blusunrize.immersiveengineering.api.crafting.TagOutput;
import com.igteam.immersivegeology.common.block.multiblocks.recipe.BloomeryFuel;
import com.igteam.immersivegeology.common.block.multiblocks.recipe.BloomeryRecipe;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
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
        fuel(output, "coke", "immersiveengineering:coal_coke", 2400);
        fuel(output, "charcoal", "minecraft:charcoal", 1600);
        fuel(output, "bituminous_coal", "tfc:ore/bituminous_coal", 1600);
        fuel(output, "lignite", "tfc:ore/lignite", 1200);

        pellet(output, "native_copper", "copper", 200);
        pellet(output, "malachite", "copper", 200);
        pellet(output, "tetrahedrite", "copper", 200);
        pellet(output, "cassiterite", "tin", 400);
        pellet(output, "sphalerite", "zinc", 400);
        pellet(output, "garnierite", "nickel", 400);
        pellet(output, "native_gold", "gold", 200);
        pellet(output, "native_silver", "silver", 200);
        pellet(output, "bismuthinite", "bismuth", 200);
        pellet(output, "galena", Metal.LEAD, 200);
        pellet(output, "stibnite", Metal.ANTIMONY, 400);
    }

    private static void fuel(RecipeOutput output, String name, String item, int time)
    {
        Ingredient input = Ingredient.of(BuiltInRegistries.ITEM.get(ResourceLocation.parse(item)));
        output.accept(ResourceLocation.fromNamespaceAndPath(TFIE.MOD_ID, "bloomery/fuel/" + name),
                new BloomeryFuel(input, time), null, new ModLoadedCondition("immersivegeology"));
    }

    private static void pellet(RecipeOutput output, String ore, String metal, int time)
    {
        pellet(output, ore, ResourceLocation.fromNamespaceAndPath("tfc", "metal/ingot/" + metal), List.of(), time);
    }

    private static void pellet(RecipeOutput output, String ore, Metal metal, int time)
    {
        pellet(output, ore, ResourceLocation.fromNamespaceAndPath("tfcm", "metal/ingot/" + metal.id()),
                List.of(metal), time);
    }

    private static void pellet(RecipeOutput output, String ore, ResourceLocation result, List<Metal> metals, int time)
    {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(TFIE.MOD_ID, "bloomery/pellet/" + ore);
        ResourceLocation input = ResourceLocation.fromNamespaceAndPath("tfcm", "ore_processing/pellet/" + ore);
        BloomeryRecipe recipe = new BloomeryRecipe(
                new IngredientWithSize(Ingredient.of(BuiltInRegistries.ITEM.get(input)), 1),
                new TagOutput(BuiltInRegistries.ITEM.get(result)), time);
        output.accept(id, recipe, null, TFIEConditions.ig(id, "Crude Bloomery materials are unavailable",
                List.of(input, result), List.of(), metals, ore));
    }
}
