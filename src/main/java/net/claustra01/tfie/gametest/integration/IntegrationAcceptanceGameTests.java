package net.claustra01.tfie.gametest.integration;

import blusunrize.immersiveengineering.api.crafting.ArcFurnaceRecipe;
import blusunrize.immersiveengineering.api.crafting.MetalPressRecipe;
import blusunrize.immersiveengineering.api.crafting.SawmillRecipe;
import blusunrize.immersiveengineering.api.crafting.SqueezerRecipe;
import net.claustra01.tfie.TFIE;
import net.claustra01.tfie.common.ModDataComponents;
import net.claustra01.tfie.common.ModItems;
import net.claustra01.tfie.common.arc.ArcFurnaceRecipeSelection;
import net.claustra01.tfie.common.multiblock.FurnaceOutputCapacity;
import net.claustra01.tfie.common.recipes.ModeAwareArcFurnaceRecipe;
import net.claustra01.tfie.gametest.GameTestConfig;
import net.claustra01.tfie.gametest.metal.ExpectedMetals;
import net.dries007.tfc.common.component.heat.HeatCapability;
import net.minecraft.SharedConstants;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforgespi.language.IModInfo;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@GameTestHolder(TFIE.MOD_ID)
@PrefixGameTestTemplate(false)
public final class IntegrationAcceptanceGameTests
{
    private static final String TEMPLATE = "gametest/empty_platform";
    private static final List<String> PELLETS = List.of(
            "native_copper", "native_gold", "hematite", "native_silver", "cassiterite",
            "bismuthinite", "garnierite", "malachite", "magnetite", "limonite", "sphalerite",
            "tetrahedrite", "galena", "magnesite", "bauxite", "uraninite", "chromite", "rutile",
            "zircon", "cobaltite", "stibnite", "native_platinum", "wolframite", "pyrolusite",
            "monazite", "thorianite", "native_iridium", "native_osmium", "spodumene", "carobbiite",
            "native_naquadah", "mithril_matrix", "borax", "desh", "ostrum", "calorite");
    private static final List<ArcRoute> ARC_ROUTES = List.of(
            arc("bismuth_bronze", 3, "tfc:metal/ingot/copper", 3,
                    ingredient("tfc:metal/ingot/zinc", 1), ingredient("tfc:metal/ingot/bismuth", 1)),
            arc("black_bronze", 4, "tfc:metal/ingot/copper", 2,
                    ingredient("tfc:metal/ingot/silver", 1), ingredient("tfc:metal/ingot/gold", 1)),
            arc("brass", 1, "tfc:metal/ingot/copper", 9, ingredient("tfc:metal/ingot/zinc", 1)),
            arc("bronze", 2, "tfc:metal/ingot/copper", 9, ingredient("tfc:metal/ingot/tin", 1)),
            arc("rose_gold", 1, "tfc:metal/ingot/gold", 3, ingredient("tfc:metal/ingot/copper", 1)),
            arc("sterling_silver", 1, "tfc:metal/ingot/silver", 3,
                    ingredient("tfc:metal/ingot/copper", 2)),
            arc("weak_steel", 1, "tfc:metal/ingot/steel", 6,
                    ingredient("tfc:metal/ingot/nickel", 2), ingredient("tfc:metal/ingot/black_bronze", 2)),
            arc("weak_blue_steel", 1, "tfc:metal/ingot/black_steel", 10,
                    ingredient("tfc:metal/ingot/steel", 5), ingredient("tfc:metal/ingot/bismuth_bronze", 2),
                    ingredient("tfc:metal/ingot/sterling_silver", 3)),
            arc("weak_red_steel", 2, "tfc:metal/ingot/black_steel", 10,
                    ingredient("tfc:metal/ingot/steel", 5), ingredient("tfc:metal/ingot/brass", 2),
                    ingredient("tfc:metal/ingot/rose_gold", 3)),
            arc("constantan", 5, "tfc:metal/ingot/copper", 1, ingredient("tfc:metal/ingot/nickel", 1)),
            arc("electrum", 2, "tfc:metal/ingot/gold", 1, ingredient("tfc:metal/ingot/silver", 1)),
            arc("invar", 2, "tfc:metal/ingot/wrought_iron", 2, ingredient("tfc:metal/ingot/nickel", 1)),
            arc("osmiridium", 1, "tfcm:metal/ingot/osmium", 2, ingredient("tfcm:metal/ingot/iridium", 1)),
            arc("solder", 1, "tfcm:metal/ingot/antimony", 2,
                    ingredient("tfc:metal/ingot/bismuth", 1), ingredient("tfc:metal/ingot/tin", 1)),
            arc("hastelloy", 2, "tfc:metal/ingot/nickel", 7,
                    ingredient("firmalife:metal/ingot/chromium", 3),
                    ingredient("tfcm:metal/ingot/molybdenum", 2),
                    ingredient("tfc:metal/ingot/wrought_iron", 1),
                    ingredient("tfcm:metal/ingot/tungsten", 1)),
            arc("high_speed_steel", 3, "tfc:metal/ingot/steel", 12,
                    ingredient("tfcm:metal/ingot/tungsten", 1), ingredient("tfcm:metal/ingot/vanadium", 1),
                    ingredient("tfcm:metal/ingot/molybdenum", 1), ingredient("tfcm:metal/ingot/manganese", 1)),
            arc("stainless_steel", 2, "tfc:metal/ingot/steel", 5,
                    ingredient("firmalife:metal/ingot/chromium", 2),
                    ingredient("tfc:metal/ingot/nickel", 1)),
            arc("andesite_alloy_from_zinc", 1, "tfc:rock/loose/andesite", 1,
                    ingredient("tfcm:metal/nugget/zinc", 1)),
            arc("andesite_alloy_from_tin", 2, "tfc:rock/loose/andesite", 1,
                    ingredient("tfcm:metal/nugget/tin", 1)),
            arc("extreme_alloy", 6, "tfcm:metal/ingot/tough_alloy", 1,
                    ingredient("tfcm:metal/ingot/hard_carbon", 1)),
            arc("ferroboron", 6, "tfcm:metal/ingot/boron", 1,
                    ingredient("tfc:metal/ingot/steel", 1)),
            arc("hard_carbon", 6, "immersiveengineering:dust_hop_graphite", 1,
                    ingredient("tfc:powder/diamond", 1)),
            arc("hsla_steel", 6, "tfc:metal/ingot/wrought_iron", 15,
                    ingredient("tfcm:metal/ingot/manganese", 1)),
            arc("super_alloy", 6, "tfcm:metal/ingot/titanium", 1,
                    ingredient("tfcm:metal/ingot/tough_alloy", 1)),
            arc("tough_alloy", 6, "tfcm:metal/ingot/ferroboron", 1,
                    ingredient("tfcm:metal/ingot/lithium", 1)),
            arc("zircaloy", 6, "tfcm:metal/ingot/zirconium", 7,
                    ingredient("tfc:metal/ingot/tin", 1)),
            arc("steel", 1, "tfc:metal/ingot/wrought_iron", 1,
                    ingredient("immersiveengineering:dust_coke", 1)));
    private static final List<String> SQUEEZER_CROPS = List.of(
            "alfalfa", "barley", "beet", "cabbage", "canola", "carrot", "cassava", "jute",
            "maize", "melon", "oat", "onion", "peanut", "pumpkin", "radish", "red_bell_pepper",
            "rice", "rye", "soybean", "squash", "tomato", "wheat", "yellow_bell_pepper");
    private static final List<String> CLOCHE_CROPS = List.of(
            "alfalfa", "barley", "beet", "cabbage", "canola", "carrot", "cassava", "garlic",
            "green_bean", "jute", "lentil", "maize", "melon", "oat", "onion", "papyrus", "peanut",
            "potato", "pumpkin", "radish", "red_bell_pepper", "rice", "rye", "soybean", "squash",
            "sugarcane", "tomato", "wheat", "yellow_bell_pepper");
    private static final List<String> TFC_WOODS = List.of(
            "acacia", "ash", "aspen", "birch", "blackwood", "chestnut", "douglas_fir", "hickory",
            "kapok", "mangrove", "maple", "oak", "palm", "pine", "rosewood", "sequoia", "spruce",
            "sycamore", "white_cedar", "willow");
    private static final List<String> AFC_WOODS = List.of(
            "araucaria", "baobab", "beech", "cypress", "eucalyptus", "fig", "ginkgo", "hevea", "ipe",
            "ironwood", "mahoe", "mahogany", "teak", "tualang");
    private static final List<String> OVERDIMS_WOODS = List.of("crimson", "warped");
    private static final Set<String> DRILL_HEADS = Set.of(
            "anvil/drillhead_iron", "anvil/drillhead_steel", "anvil/drillhead_black_steel",
            "anvil/drillhead_blue_steel", "anvil/drillhead_red_steel", "anvil/drillhead_invar",
            "anvil/drillhead_titanium", "anvil/drillhead_netherite", "anvil/drillhead_tungsten_steel");

    private IntegrationAcceptanceGameTests()
    {
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID)
    public static void baseline_and_required_dependency_contract(GameTestHelper helper)
    {
        var tfie = ModList.get().getModContainerById(TFIE.MOD_ID).orElseThrow().getModInfo();
        helper.assertTrue(tfie.getModId().equals("tfie"),
                "The running artifact must identify as tfie");
        helper.assertTrue(Runtime.version().feature() == 21,
                "The integration runtime must use Java 21");
        helper.assertTrue(SharedConstants.getCurrentVersion().getName().equals("1.21.1"),
                "The integration runtime must use Minecraft 1.21.1");
        helper.assertTrue(ModList.get().getModContainerById("neoforge").orElseThrow()
                        .getModInfo().getVersion().toString().equals("21.1.267"),
                "The integration runtime must use NeoForge 21.1.267");

        Set<String> required = tfie.getDependencies().stream()
                .filter(dependency -> dependency.getType() == IModInfo.DependencyType.REQUIRED)
                .map(IModInfo.ModVersion::getModId).collect(Collectors.toSet());
        helper.assertTrue(required.equals(Set.of(
                        "neoforge", "minecraft", "tfc", "immersiveengineering", "tfcm", "patchouli")),
                "Every baseline dependency must be declared required so a partial TFIE cannot start");
        for(String dependency : required)
            helper.assertTrue(ModList.get().isLoaded(dependency),
                    "The complete integration configuration is missing " + dependency);

        RecipeHolder<MetalPressRecipe> press = MetalPressRecipe.findRecipe(
                item("immersiveengineering:mold_plate"), item("tfc:metal/ingot/copper"), helper.getLevel());
        helper.assertTrue(press != null && press.id().equals(id("tfie:metalpress/plate/copper"))
                        && press.value().output.get().is(itemType("tfcm:metal/plate/copper")),
                "The complete configuration must perform the adopted Copper plate processing");
        SqueezerRecipe squeezer = recipe(helper, "tfie:squeezer/wheat", SqueezerRecipe.class);
        helper.assertTrue(squeezer.input.test(item("tfc:seeds/wheat"))
                        && squeezer.fluidOutput.is(fluid("immersiveengineering:plantoil"))
                        && squeezer.fluidOutput.getAmount() == 80,
                "The complete configuration must perform seed squeezing");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID)
    public static void optional_configuration_matrix(GameTestHelper helper)
    {
        String configuration = GameTestConfig.expectedMod();
        Set<String> expected = switch(configuration)
        {
            case "firmalife" -> Set.of("firmalife");
            case "firmalife-ig", "disabled-materials-ig" -> Set.of("firmalife", "immersivegeology");
            case "advancedtfctech" -> Set.of("advancedtfctech");
            case "afc" -> Set.of("afc");
            case "tfcoverdims" -> Set.of("tfcoverdims");
            case "all" -> Set.of("firmalife", "advancedtfctech", "afc", "tfcoverdims");
            default -> Set.of();
        };
        Set<String> loaded = Set.of("firmalife", "advancedtfctech", "afc", "tfcoverdims",
                        "immersivegeology").stream()
                .filter(mod -> ModList.get().isLoaded(mod)).collect(Collectors.toSet());
        helper.assertTrue(loaded.equals(expected),
                "Optional configuration " + configuration + " loaded " + loaded + " instead of " + expected);

        Set<String> optionalMetadata = ModList.get().getModContainerById(TFIE.MOD_ID).orElseThrow()
                .getModInfo().getDependencies().stream()
                .filter(dependency -> dependency.getType() == IModInfo.DependencyType.OPTIONAL)
                .map(IModInfo.ModVersion::getModId).collect(Collectors.toSet());
        helper.assertTrue(optionalMetadata.equals(Set.of("firmalife", "advancedtfctech",
                        "immersivegeology")),
                "Only FirmaLife, Advanced TFC Tech and Immersive Geology may be optional metadata dependencies");
        helper.assertTrue(optionalMetadata.stream().noneMatch(Set.of("afc", "tfcoverdims")::contains),
                "AFC and Overdims must remain runtime-only recipe conditions");

        for(String recipe : List.of(
                "mixer/firmalife/olive_oil_water", "mixer/firmalife/tallow", "mixer/firmalife/lye",
                "mixer/firmalife/caramel", "squeezer/firmalife/wild_honeycomb",
                "refinery/firmalife/milk_vinegar"))
            assertPresentExactlyWhen(helper, "tfie:" + recipe, loaded.contains("firmalife"));

        Set<String> expectedSawmills = sawmillPaths(TFC_WOODS);
        if(loaded.contains("afc"))
            expectedSawmills.addAll(sawmillPaths(AFC_WOODS));
        if(loaded.contains("tfcoverdims"))
            expectedSawmills.addAll(sawmillPaths(OVERDIMS_WOODS));
        assertRecipeSet(helper, "sawmill/", expectedSawmills);
        assertSawmillRows(helper, TFC_WOODS, "tfc");
        if(loaded.contains("afc"))
            assertSawmillRows(helper, AFC_WOODS, "afc");
        if(loaded.contains("tfcoverdims"))
            assertSawmillRows(helper, OVERDIMS_WOODS, "tfcoverdims");
        helper.assertTrue(helper.getLevel().getRecipeManager().getRecipeIds()
                        .noneMatch(recipeId -> recipeId.toString().contains("beneath")),
                "Beneath wood must not be added in any optional configuration");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID)
    public static void full_expected_recipe_set(GameTestHelper helper)
    {
        Set<String> pressExpected = new LinkedHashSet<>();
        for(ExpectedMetals.Entry metal : ExpectedMetals.available())
            for(String shape : ExpectedMetals.SHAPES)
                pressExpected.add("metalpress/" + shape + "/" + metal.id());
        assertRecipeSet(helper, "metalpress/", pressExpected);

        Set<String> pelletExpected = PELLETS.stream().filter(ore ->
                        !(ore.equals("chromite") && !ModList.get().isLoaded("firmalife"))
                                && !(ore.equals("hematite") && disabledMaterials())
                                && !(ore.equals("rutile") && disabledMaterials()))
                .map(ore -> "arcfurnace/pellet/" + ore)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        assertRecipeSet(helper, "arcfurnace/pellet/", pelletExpected);

        Set<String> alloyExpected = ARC_ROUTES.stream()
                .filter(route -> !route.path().equals("steel"))
                .filter(route -> !disabledMaterials() || !route.path().equals("super_alloy"))
                .filter(route -> ModList.get().isLoaded("firmalife")
                        || !Set.of("hastelloy", "stainless_steel").contains(route.path()))
                .map(route -> "arcfurnace/alloy/" + route.path())
                .collect(Collectors.toCollection(LinkedHashSet::new));
        assertRecipeSet(helper, "arcfurnace/alloy/", alloyExpected);
        helper.assertTrue(helper.getLevel().getRecipeManager().byKey(id("tfie:arcfurnace/steel")).isPresent(),
                "The independent Arc set must contain the Steel route");

        Set<String> blastExpected = Set.of("hematite", "magnetite", "limonite").stream()
                .filter(ore -> !ore.equals("hematite") || !disabledMaterials())
                .map(ore -> "blastfurnace/pellet/" + ore)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        blastExpected.add("blastfurnace/cast_iron");
        assertRecipeSet(helper, "blastfurnace/", blastExpected);
        assertRecipeSet(helper, "alloysmelter/", Set.of(
                "alloysmelter/brass", "alloysmelter/bronze", "alloysmelter/constantan",
                "alloysmelter/electrum", "alloysmelter/invar", "alloysmelter/andesite_alloy_from_zinc",
                "alloysmelter/andesite_alloy_from_tin", "alloysmelter/insulating_glass"));
        Set<String> headsExpected = new LinkedHashSet<>(DRILL_HEADS);
        if(disabledMaterials())
            headsExpected.remove("anvil/drillhead_titanium");
        assertRecipeSet(helper, "anvil/drillhead_", headsExpected);
        assertRecipeSet(helper, "cloche/", CLOCHE_CROPS.stream()
                .map(crop -> "cloche/" + crop)
                .collect(Collectors.toCollection(LinkedHashSet::new)));
        Set<String> seedRecipes = SQUEEZER_CROPS.stream().map(crop -> "squeezer/" + crop)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Set<String> actualSeedRecipes = recipeIds(helper, "squeezer/").stream()
                .filter(path -> !path.startsWith("squeezer/firmalife/"))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        helper.assertTrue(actualSeedRecipes.equals(seedRecipes),
                "Seed Squeezer set differs: missing=" + difference(seedRecipes, actualSeedRecipes)
                        + ", extra=" + difference(actualSeedRecipes, seedRecipes));

        Set<String> woodExpected = sawmillPaths(TFC_WOODS);
        if(ModList.get().isLoaded("afc"))
            woodExpected.addAll(sawmillPaths(AFC_WOODS));
        if(ModList.get().isLoaded("tfcoverdims"))
            woodExpected.addAll(sawmillPaths(OVERDIMS_WOODS));
        assertRecipeSet(helper, "sawmill/", woodExpected);
        if("all".equals(System.getProperty("tfie.gametest.expectedMod")))
            helper.assertTrue(pressExpected.size() == 375 && pelletExpected.size() == 36
                            && alloyExpected.size() == 26 && woodExpected.size() == 144,
                    "The all-mod configuration must reach the 375/36/26/144 maxima");
        if(disabledMaterials())
        {
            helper.assertTrue(pressExpected.stream().noneMatch(path -> path.endsWith("/titanium"))
                            && !pelletExpected.contains("arcfurnace/pellet/hematite")
                            && !pelletExpected.contains("arcfurnace/pellet/rutile"),
                    "Disabled metal and ore rows must be omitted without replacement");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID)
    public static void arc_conflict_heat_and_waiting_integration(GameTestHelper helper)
    {
        List<ArcRoute> enabled = ARC_ROUTES.stream()
                .filter(route -> !disabledMaterials() || !route.path().equals("super_alloy"))
                .filter(route -> ModList.get().isLoaded("firmalife")
                        || !Set.of("hastelloy", "stainless_steel").contains(route.path()))
                .toList();
        Set<String> keys = new HashSet<>();
        for(ArcRoute route : enabled)
        {
            String recipeId = route.path().equals("steel") ? "tfie:arcfurnace/steel"
                    : "tfie:arcfurnace/alloy/" + route.path();
            ModeAwareArcFurnaceRecipe recipe = recipe(helper, recipeId, ModeAwareArcFurnaceRecipe.class);
            helper.assertTrue(recipe.mode() == route.mode()
                            && recipe.input.getCount() == route.mainCount()
                            && recipe.input.test(itemWithCount(route.main(), route.mainCount()))
                            && recipe.additives.size() == route.additives().size(),
                    recipeId + " differs from the independent mode/main/additive table");
            for(int index = 0; index < route.additives().size(); index++)
            {
                ArcIngredient additive = route.additives().get(index);
                helper.assertTrue(recipe.additives.get(index).getCount() == additive.count()
                                && recipe.additives.get(index).test(itemWithCount(additive.item(), additive.count())),
                        recipeId + " has the wrong additive at index " + index);
            }
            helper.assertTrue(keys.add(route.mode() + "|" + route.main()),
                    "Two Arc routes share the same mode and main input: " + route);

            ItemStack main = itemWithCount(route.main(), route.mainCount());
            NonNullList<ItemStack> forward = routeAdditives(route, false);
            NonNullList<ItemStack> reverse = routeAdditives(route, true);
            assertSelected(helper, main, forward, arcInventory(route.mode()), recipeId);
            assertSelected(helper, main, reverse, arcInventory(route.mode()), recipeId);
        }

        ItemStackHandler inventory = arcInventory(3);
        ItemStack copper = itemWithCount("tfc:metal/ingot/copper", 9);
        NonNullList<ItemStack> additives = additives("tfc:metal/ingot/zinc", null);
        helper.assertTrue(ArcFurnaceRecipeSelection.find(helper.getLevel(), copper, additives, inventory) == null,
                "Mode 3 Copper and Zinc must wait for Bismuth instead of selecting Brass");
        additives = additives("tfc:metal/ingot/zinc", "tfc:metal/ingot/bismuth");
        assertSelected(helper, copper, additives, inventory, "tfie:arcfurnace/alloy/bismuth_bronze");

        inventory = arcInventory(1);
        assertSelected(helper, copper, additives, inventory, "tfie:arcfurnace/alloy/brass");
        inventory = arcInventory(5);
        assertSelected(helper, copper, additives("tfc:metal/ingot/nickel", "tfc:metal/ingot/zinc"),
                inventory, "tfie:arcfurnace/alloy/constantan");

        ItemStack pellet = disabledMaterials()
                ? item("tfcm:ore_processing/pellet/magnetite")
                : item("tfcm:ore_processing/pellet/hematite");
        for(int mode = 0; mode <= 8; mode++)
        {
            ItemStackHandler basicInventory = mode == 0 ? new ItemStackHandler(26) : arcInventory(mode);
            RecipeHolder<ArcFurnaceRecipe> selected = ArcFurnaceRecipeSelection.find(helper.getLevel(), pellet,
                    NonNullList.withSize(4, ItemStack.EMPTY), basicInventory);
            helper.assertTrue(selected != null && selected.id().getPath().startsWith("arcfurnace/pellet/"),
                    "Pellet processing must work without a Blueprint and in mode " + mode);

            RecipeHolder<ArcFurnaceRecipe> glass = ArcFurnaceRecipeSelection.find(helper.getLevel(),
                    itemWithCount("minecraft:glass", 2),
                    additives("tfcm:metal/dust/wrought_iron", null), basicInventory);
            helper.assertTrue(glass != null && glass.id().equals(id("tfie:arcfurnace/insulating_glass")),
                    "Insulating Glass processing must work without a Blueprint and in mode " + mode);
        }

        ItemStack cold = item("tfc:metal/ingot/copper");
        ItemStack hot = cold.copy();
        HeatCapability.setTemperature(hot, 700);
        ItemStackHandler full = new ItemStackHandler(2);
        full.setStackInSlot(0, hot);
        full.setStackInSlot(1, itemWithCount("minecraft:cobblestone", 64));
        helper.assertTrue(!FurnaceOutputCapacity.canFitAll(full, new int[]{0, 1}, List.of(cold)),
                "A completed Arc output must wait when only an incompatible stack has space");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID)
    public static void legacy_differences_and_non_additions(GameTestHelper helper)
    {
        Recipe<?> coke = recipe(helper, "tfie:cokeoven/bituminous_coal", Recipe.class);
        helper.assertTrue(coke instanceof blusunrize.immersiveengineering.api.crafting.CokeOvenRecipe oven
                        && oven.time == 6000 && oven.creosoteOutput == 500 && oven.input.getCount() == 16,
                "Coke Oven data must retain the 6000-tick, sixteen-input batch contract");
        SqueezerRecipe seed = recipe(helper, "tfie:squeezer/wheat", SqueezerRecipe.class);
        helper.assertTrue(seed.fluidOutput.is(fluid("immersiveengineering:plantoil"))
                        && seed.fluidOutput.getAmount() == 80,
                "Seeds must use the corrected Squeezer Plant Oil route");
        helper.assertTrue(helper.getLevel().getRecipeManager().byKey(
                        id("tfc:anvil/metal/ingot/high_carbon_steel")).isPresent()
                        && helper.getLevel().getRecipeManager().byKey(
                        id("tfc:anvil/high_carbon_steel_ingot")).isEmpty(),
                "Slag integration must target the current High Carbon Steel recipe ID only");

        Recipe<?> craftingTable = recipe(helper, "immersiveengineering:crafting/craftingtable", Recipe.class);
        helper.assertTrue(craftingTable.getIngredients().stream().anyMatch(ingredient ->
                        ingredient.test(item("tfie:treated_wood_lumber"))),
                "The IE Crafting Table must consume Treated Wood Lumber");
        for(String absent : List.of(
                "tfie:crafting/chemthrower_tfc", "tfie:crafting/jerrycan_tfc",
                "tfie:crafting/blueprint_special_bullet", "immersiveengineering:crusher/wool",
                "tfie:blueprint/mold_block", "tfie:metalpress/block_steel",
                "tfie:metalpress/block_uranium"))
            helper.assertTrue(helper.getLevel().getRecipeManager().byKey(id(absent)).isEmpty(),
                    "The non-addition ledger must not contain " + absent);
        helper.assertTrue(helper.getLevel().getRecipeManager().byKey(id("minecraft:bucket")).isEmpty(),
                "TFIE must not restore the Minecraft Bucket crafting route");

        if(ModList.get().isLoaded("afc"))
        {
            Item rubber = itemType("afc:rubber_bar");
            for(RecipeHolder<?> holder : helper.getLevel().getRecipeManager().getRecipes())
                if(holder.id().getNamespace().equals(TFIE.MOD_ID))
                {
                    helper.assertTrue(!holder.value().getResultItem(helper.getLevel().registryAccess()).is(rubber),
                            "TFIE must not add an AFC Rubber output route: " + holder.id());
                    helper.assertTrue(holder.value().getIngredients().stream().noneMatch(ingredient ->
                                    java.util.Arrays.stream(ingredient.getItems()).anyMatch(stack -> stack.is(rubber))),
                            "TFIE must not consume AFC Rubber in a new route: " + holder.id());
                }
        }
        helper.succeed();
    }

    private static void assertSelected(GameTestHelper helper, ItemStack input,
                                       NonNullList<ItemStack> additives, ItemStackHandler inventory,
                                       String expected)
    {
        RecipeHolder<ArcFurnaceRecipe> selected = ArcFurnaceRecipeSelection.find(
                helper.getLevel(), input, additives, inventory);
        helper.assertTrue(selected != null && selected.id().equals(id(expected)),
                "Arc selected " + (selected == null ? "nothing" : selected.id()) + " instead of " + expected);
    }

    private static ItemStackHandler arcInventory(int mode)
    {
        ItemStackHandler inventory = new ItemStackHandler(26);
        ItemStack blueprint = ModItems.ARC_FURNACE_BLUEPRINT.toStack();
        blueprint.set(ModDataComponents.ARC_FURNACE_MODE, mode);
        inventory.setStackInSlot(1, blueprint);
        return inventory;
    }

    private static NonNullList<ItemStack> additives(String first, String second)
    {
        NonNullList<ItemStack> additives = NonNullList.withSize(4, ItemStack.EMPTY);
        if(first != null)
            additives.set(0, item(first));
        if(second != null)
            additives.set(1, item(second));
        return additives;
    }

    private static NonNullList<ItemStack> routeAdditives(ArcRoute route, boolean reverse)
    {
        List<ArcIngredient> ordered = new ArrayList<>(route.additives());
        if(reverse)
            java.util.Collections.reverse(ordered);
        NonNullList<ItemStack> additives = NonNullList.withSize(4, ItemStack.EMPTY);
        for(int index = 0; index < ordered.size(); index++)
        {
            ArcIngredient ingredient = ordered.get(index);
            additives.set(index, itemWithCount(ingredient.item(), ingredient.count()));
        }
        return additives;
    }

    private static Set<String> sawmillPaths(List<String> woods)
    {
        Set<String> paths = new LinkedHashSet<>();
        for(String wood : woods)
            for(String shape : List.of("log", "wood", "stripped_log", "planks"))
                paths.add("sawmill/" + wood + "/" + shape);
        return paths;
    }

    private static void assertSawmillRows(GameTestHelper helper, List<String> woods, String namespace)
    {
        for(String wood : woods)
            for(String shape : List.of("log", "wood", "stripped_log", "planks"))
            {
                String recipeId = "tfie:sawmill/" + wood + "/" + shape;
                SawmillRecipe recipe = recipe(helper, recipeId, SawmillRecipe.class);
                String inputShape = shape.equals("stripped_log") ? "stripped_log" : shape;
                ItemStack input = item(namespace + ":wood/" + inputShape + "/" + wood);
                int outputCount = shape.equals("planks") ? 4 : 12;
                helper.assertTrue(recipe.input.test(input)
                                && recipe.output.get().is(itemType(namespace + ":wood/lumber/" + wood))
                                && recipe.output.get().getCount() == outputCount,
                        recipeId + " does not process its exact wood row");
            }
    }

    private static void assertRecipeSet(GameTestHelper helper, String prefix, Set<String> expected)
    {
        Set<String> actual = recipeIds(helper, prefix);
        helper.assertTrue(actual.equals(expected),
                "Recipe set " + prefix + " differs: missing=" + difference(expected, actual)
                        + ", extra=" + difference(actual, expected));
    }

    private static Set<String> difference(Set<String> first, Set<String> second)
    {
        Set<String> difference = new LinkedHashSet<>(first);
        difference.removeAll(second);
        return difference;
    }

    private static Set<String> recipeIds(GameTestHelper helper, String prefix)
    {
        return helper.getLevel().getRecipeManager().getRecipeIds()
                .filter(recipeId -> recipeId.getNamespace().equals(TFIE.MOD_ID)
                        && recipeId.getPath().startsWith(prefix))
                .map(ResourceLocation::getPath)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static void assertPresentExactlyWhen(GameTestHelper helper, String recipeId, boolean expected)
    {
        helper.assertTrue(helper.getLevel().getRecipeManager().byKey(id(recipeId)).isPresent() == expected,
                recipeId + " did not follow its optional integration condition");
    }

    private static boolean disabledMaterials()
    {
        return GameTestConfig.disabledMaterials();
    }

    private static ArcRoute arc(String path, int mode, String main, int mainCount,
                                ArcIngredient... additives)
    {
        return new ArcRoute(path, mode, main, mainCount, List.of(additives));
    }

    private static ArcIngredient ingredient(String item, int count)
    {
        return new ArcIngredient(item, count);
    }

    private static <T extends Recipe<?>> T recipe(GameTestHelper helper, String value, Class<T> type)
    {
        Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(id(value)).orElseThrow().value();
        helper.assertTrue(type.isInstance(recipe), value + " has the wrong recipe type");
        return type.cast(recipe);
    }

    private static ItemStack item(String value)
    {
        return itemType(value).getDefaultInstance();
    }

    private static ItemStack itemWithCount(String value, int count)
    {
        return new ItemStack(itemType(value), count);
    }

    private static Item itemType(String value)
    {
        return BuiltInRegistries.ITEM.get(id(value));
    }

    private static net.minecraft.world.level.material.Fluid fluid(String value)
    {
        return BuiltInRegistries.FLUID.get(id(value));
    }

    private static ResourceLocation id(String value)
    {
        return ResourceLocation.parse(value);
    }

    private record ArcRoute(String path, int mode, String main, int mainCount, List<ArcIngredient> additives)
    {
    }

    private record ArcIngredient(String item, int count)
    {
    }
}
