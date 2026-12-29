package net.claustra01.tfie.gametest.ig;

import blusunrize.immersiveengineering.api.crafting.ArcFurnaceRecipe;
import blusunrize.immersiveengineering.api.crafting.CrusherRecipe;
import blusunrize.immersiveengineering.api.crafting.MetalPressRecipe;
import blusunrize.immersiveengineering.api.multiblocks.TemplateMultiblock;
import blusunrize.immersiveengineering.api.utils.DirectionUtils;
import com.google.common.hash.Hashing;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.claustra01.tfie.TFIE;
import net.claustra01.tfie.common.ModDataComponents;
import net.claustra01.tfie.common.ModItems;
import net.claustra01.tfie.common.arc.ArcFurnaceRecipeSelection;
import net.claustra01.tfie.common.excavator.Deposits;
import net.claustra01.tfie.common.recipes.ModeAwareArcFurnaceRecipe;
import net.claustra01.tfie.common.multiblock.MultiblockStrictness;
import net.claustra01.tfie.compat.ig.IGAlloyTable;
import net.claustra01.tfie.compat.ig.IGCatalog;
import net.claustra01.tfie.compat.ig.IGJarCatalog;
import net.claustra01.tfie.compat.ig.IGMultiblockTable;
import net.claustra01.tfie.compat.ig.metal.IGMetallurgyLedger;
import net.claustra01.tfie.gametest.GameTestConfig;
import net.claustra01.tfie.util.EmptyRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforgespi.language.IModInfo;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

@GameTestHolder(TFIE.MOD_ID)
@PrefixGameTestTemplate(false)
public final class IGGameTests
{
    private static final String TEMPLATE = "gametest/empty_platform";
    private static final Map<String, int[]> TEMPLATE_SIZES = Map.ofEntries(
            Map.entry("alternator", new int[]{7, 7, 5}),
            Map.entry("ballmill", new int[]{5, 4, 4}),
            Map.entry("bloomery", new int[]{2, 3, 2}),
            Map.entry("bulk_blast_furnace", new int[]{3, 8, 3}),
            Map.entry("centrifuge", new int[]{5, 3, 5}),
            Map.entry("chemical_reactor", new int[]{9, 6, 9}),
            Map.entry("coredrill", new int[]{9, 11, 9}),
            Map.entry("crystallizer", new int[]{3, 3, 3}),
            Map.entry("foundry", new int[]{5, 5, 5}),
            Map.entry("geothermal_exchanger", new int[]{5, 7, 3}),
            Map.entry("gravity_separator", new int[]{3, 6, 3}),
            Map.entry("pelletizer", new int[]{3, 3, 4}),
            Map.entry("reverberation_furnace", new int[]{6, 12, 6}),
            Map.entry("rotary_kiln", new int[]{8, 3, 3}),
            Map.entry("small_chemical_reactor", new int[]{4, 6, 3}),
            Map.entry("steam_turbine", new int[]{3, 5, 12}));

    private IGGameTests()
    {
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID)
    public static void cryolite_washing_output(GameTestHelper helper) throws java.io.IOException
    {
        MinecraftServer server = helper.getLevel().getServer();
        String expected = "tfcm:ore_processing/powder/cryolite";
        helper.assertTrue(item(expected).getDefaultInstance().is(TagKey.create(Registries.ITEM,
                        ResourceLocation.parse("c:powders/cryolite"))),
                "TFCM Cryolite Powder must be usable for aluminum smelting");
        var table = server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                ResourceLocation.parse("tfcm:ore_processing/dirty_dust/cryolite")));
        var drops = table.getRandomItems(new LootParams.Builder(helper.getLevel()).create(LootContextParamSets.EMPTY));
        int count = drops.stream().filter(stack -> stack.is(item(expected))).mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(count == 1 && drops.stream().noneMatch(stack -> stack.is(item("minecraft:redstone"))),
                "Panning and sluicing Cryolite must yield one " + expected);

        for(String suffix : List.of("", "_without_byproduct"))
        {
            ResourceLocation recipe = ResourceLocation.parse(
                    "tfcm:recipe/compat/create/splashing/dirty_dust/cryolite" + suffix + ".json");
            try(var reader = server.getResourceManager().openAsReader(recipe))
            {
                JsonArray results = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("results");
                helper.assertTrue(results.get(0).getAsJsonObject().get("id").getAsString().equals(expected),
                        recipe + " must yield " + expected);
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID)
    public static void ig_registration_boundary(GameTestHelper helper)
    {
        boolean loaded = ModList.get().isLoaded(IGCatalog.MOD_ID);
        if(!loaded)
        {
            helper.assertTrue(BuiltInRegistries.ITEM.keySet().stream()
                            .noneMatch(id -> id.getNamespace().equals(IGCatalog.MOD_ID))
                            && BuiltInRegistries.BLOCK.keySet().stream()
                            .noneMatch(id -> id.getNamespace().equals(IGCatalog.MOD_ID))
                            && BuiltInRegistries.FLUID.keySet().stream()
                            .noneMatch(id -> id.getNamespace().equals(IGCatalog.MOD_ID))
                            && helper.getLevel().getRecipeManager().getRecipeIds()
                            .noneMatch(id -> id.getNamespace().equals(IGCatalog.MOD_ID))
                            && helper.getLevel().getServer().getResourceManager().listResources(
                            "worldgen", id -> id.getNamespace().equals(IGCatalog.MOD_ID)).isEmpty(),
                    "The base configuration must not load IG registrations, recipes or worldgen");
            helper.assertTrue(BuiltInRegistries.BLOCK.keySet().stream()
                            .noneMatch(id -> id.getNamespace().equals(IGCatalog.MOD_ID)
                                    && id.getPath().contains("_ore_"))
                    && helper.getLevel().getServer().getResourceManager().listResources("worldgen",
                    id -> id.getNamespace().equals(IGCatalog.MOD_ID)
                            && (id.getPath().startsWith("worldgen/configured_feature/")
                            || id.getPath().startsWith("worldgen/placed_feature/"))).isEmpty(),
                    "The base configuration must not register IG ores or vein worldgen");
            helper.succeed();
            return;
        }

        String version = ModList.get().getModContainerById(IGCatalog.MOD_ID).orElseThrow()
                .getModInfo().getVersion().toString();
        helper.assertTrue(version.equals(IGCatalog.VERSION),
                "The integration must use the pinned IG distribution, found " + version);
        Set<String> optional = ModList.get().getModContainerById(TFIE.MOD_ID).orElseThrow()
                .getModInfo().getDependencies().stream()
                .filter(dependency -> dependency.getType() == IModInfo.DependencyType.OPTIONAL)
                .map(IModInfo.ModVersion::getModId).collect(java.util.stream.Collectors.toSet());
        helper.assertTrue(optional.contains(IGCatalog.MOD_ID),
                "IG must be an optional NeoForge dependency");
        helper.assertTrue(BuiltInRegistries.ITEM.keySet().stream()
                        .anyMatch(id -> id.getNamespace().equals(IGCatalog.MOD_ID))
                        && BuiltInRegistries.BLOCK.keySet().stream()
                        .anyMatch(id -> id.getNamespace().equals(IGCatalog.MOD_ID))
                        && BuiltInRegistries.FLUID.keySet().stream()
                        .anyMatch(id -> id.getNamespace().equals(IGCatalog.MOD_ID)),
                "The IG item, block and fluid registrations must be visible to the data catalog");
        Set<String> jarOres = IGJarCatalog.blocks().stream()
                .map(ResourceLocation::toString)
                .filter(id -> id.contains("_ore_"))
                .collect(java.util.stream.Collectors.toSet());
        Set<String> loadedOres = BuiltInRegistries.BLOCK.keySet().stream()
                .filter(id -> id.getNamespace().equals(IGCatalog.MOD_ID) && id.getPath().contains("_ore_"))
                .map(ResourceLocation::toString)
                .collect(java.util.stream.Collectors.toSet());
        helper.assertTrue(jarOres.equals(loadedOres),
                "The IG ore block registrations must match the pinned jar, missing="
                        + difference(jarOres, loadedOres) + " extra=" + difference(loadedOres, jarOres));
        helper.assertTrue(helper.getLevel().getRecipeManager().getRecipeIds()
                        .noneMatch(id -> id.getNamespace().equals(TFIE.MOD_ID)
                                && (id.getPath().startsWith("worldgen/") || id.getPath().startsWith("ore/"))),
                "TFIE must not add IG ore or vein worldgen under its namespace");

        try
        {
            Resource resource = helper.getLevel().getServer().getResourceManager().getResource(
                            ResourceLocation.fromNamespaceAndPath(TFIE.MOD_ID, "ig/catalog.json"))
                    .orElseThrow();
            try(InputStream stream = resource.open())
            {
                JsonObject catalog = JsonParser.parseString(new String(stream.readAllBytes(),
                        StandardCharsets.UTF_8)).getAsJsonObject();
                helper.assertTrue(catalog.get("version").getAsString().equals(IGCatalog.VERSION)
                                && !catalog.getAsJsonArray("items").isEmpty()
                                && !catalog.getAsJsonArray("blocks").isEmpty()
                                && !catalog.getAsJsonArray("fluids").isEmpty()
                                && !catalog.getAsJsonArray("recipes").isEmpty()
                                && catalog.getAsJsonObject("recipeTypes").size() ==
                                catalog.getAsJsonArray("recipes").size()
                                && catalog.getAsJsonObject("recipeData").size() ==
                                catalog.getAsJsonArray("recipes").size()
                                && !catalog.getAsJsonArray("templates").isEmpty()
                                && !catalog.getAsJsonArray("worldgen").isEmpty(),
                        "The extracted IG registration catalog must carry the pinned version and all registries");
                assertPinnedRegistrations(helper, IGJarCatalog.items(),
                        BuiltInRegistries.ITEM.keySet(), "item");
                assertPinnedRegistrations(helper, IGJarCatalog.blocks(),
                        BuiltInRegistries.BLOCK.keySet(), "block");
                assertPinnedRegistrations(helper, IGJarCatalog.fluids(),
                        BuiltInRegistries.FLUID.keySet(), "fluid");
                Set<String> expectedRecipes = new HashSet<>();
                for(var id : catalog.getAsJsonArray("recipes"))
                    expectedRecipes.add(id.getAsString());
                IGCatalog.disabledRecipeIds()
                        .forEach(id -> expectedRecipes.remove(id.toString()));
                IGMetallurgyLedger.disabledCastingIds()
                        .forEach(id -> expectedRecipes.remove(id.toString()));
                IGMetallurgyLedger.skippedForDisabledMaterials()
                        .forEach(id -> expectedRecipes.remove(id.toString()));
                if(Deposits.enabled())
                {
                    JsonObject recipeTypes = catalog.getAsJsonObject("recipeTypes");
                    for(var entry : recipeTypes.entrySet())
                        if(entry.getValue().getAsString().equals("immersiveengineering:mineral_mix"))
                            expectedRecipes.remove(entry.getKey());
                }
                assertIds(helper, expectedRecipes,
                        helper.getLevel().getRecipeManager().getRecipeIds()
                                .collect(java.util.stream.Collectors.toSet()), "recipe");
                for(var template : catalog.getAsJsonArray("templates"))
                {
                    ResourceLocation templateId = ResourceLocation.parse(template.getAsString());
                    helper.assertTrue(helper.getLevel().getServer().getResourceManager().getResource(
                                    ResourceLocation.fromNamespaceAndPath(templateId.getNamespace(),
                                            "structure/" + templateId.getPath() + ".nbt")).isPresent(),
                            "The extracted IG multiblock template must exist: " + template);
                }
                for(var recipe : catalog.getAsJsonObject("recipeData").entrySet())
                {
                    JsonObject data = recipe.getValue().getAsJsonObject();
                    helper.assertTrue(data.has("type") && data.has("inputs") && data.has("outputs"),
                            "The extracted IG recipe metadata must include type, inputs and outputs: "
                                    + recipe.getKey());
                }
                JsonObject hashes = catalog.getAsJsonObject("worldgenHashes");
                Set<String> loadedWorldgen = new HashSet<>();
                for(var entry : helper.getLevel().getServer().getResourceManager().listResources(
                        "worldgen", id -> id.getNamespace().equals(IGCatalog.MOD_ID)).entrySet())
                {
                    ResourceLocation id = entry.getKey();
                    loadedWorldgen.add(id.getPath());
                    String hash = hashes.has(id.toString()) ? hashes.get(id.toString()).getAsString() : "";
                    try(InputStream worldgenStream = entry.getValue().open())
                    {
                        helper.assertTrue(Hashing.sha1().hashBytes(worldgenStream.readAllBytes()).toString()
                                        .equals(hash),
                                "The loaded IG worldgen resource must match the pinned jar: " + id);
                    }
                }
                Set<String> catalogWorldgen = new HashSet<>();
                for(var worldgen : catalog.getAsJsonArray("worldgen"))
                    catalogWorldgen.add(ResourceLocation.parse(worldgen.getAsString()).getPath());
                helper.assertTrue(loadedWorldgen.equals(catalogWorldgen),
                        "The loaded IG worldgen resources must match the pinned distribution");
                Set<String> jarVeins = IGJarCatalog.worldgenHashes().keySet().stream()
                        .map(ResourceLocation::getPath)
                        .filter(path -> path.startsWith("worldgen/configured_feature/")
                                || path.startsWith("worldgen/placed_feature/"))
                        .collect(java.util.stream.Collectors.toSet());
                Set<String> loadedVeins = loadedWorldgen.stream()
                        .filter(path -> path.startsWith("worldgen/configured_feature/")
                                || path.startsWith("worldgen/placed_feature/"))
                        .collect(java.util.stream.Collectors.toSet());
                helper.assertTrue(jarVeins.equals(loadedVeins),
                        "The IG vein worldgen must match the pinned jar, missing="
                                + difference(jarVeins, loadedVeins) + " extra="
                                + difference(loadedVeins, jarVeins));
            }
        }
        catch(Exception exception)
        {
            helper.assertTrue(false, "The IG registration catalog must be readable: " + exception);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID)
    public static void ig_disabled_and_retained_recipes(GameTestHelper helper)
    {
        if(!ModList.get().isLoaded(IGCatalog.MOD_ID))
        {
            helper.succeed();
            return;
        }
        helper.assertTrue(IGCatalog.disabledRecipeIds().size() == 235,
                "Expected 86 Arc, 24 Press, 38 blasting, 2 blast fuels, 3 coking, 9 Bloomery, "
                        + "9 Bloomery fuels, 54 nugget conversions and 10 Crusher IDs");
        for(ResourceLocation id : IGCatalog.disabledRecipeIds())
            helper.assertTrue(removed(helper, id),
                    "The IG ledger recipe must not load: " + id);
        helper.assertTrue(helper.getLevel().getRecipeManager()
                        .byKey(ResourceLocation.parse(
                                "immersivegeology:arc_smelting/arc_dust_vanadium_to_ingot")).isEmpty(),
                "The original IG vanadium terminal route must be replaced by the TFIE route");
        for(ResourceLocation id : IGCatalog.basicArcRecipeIds())
            helper.assertTrue(helper.getLevel().getRecipeManager().byKey(id).isPresent(),
                    "The terminal IG Arc process must load as a TFIE-owned basic recipe: " + id);
        for(String id : List.of(
                "immersivegeology:crusher/copper_normal_ore_to_dirty_crushed",
                "immersivegeology:crushing/crush_crushed_ore_copper_to_coppergrit",
                "immersivegeology:wash/wash_dirty_crushed_ore_copper_to_crushed_ore",
                "immersivegeology:chemical_reactor/leach_crushed_ore_copper_to_slurry",
                "immersivegeology:roasting/roast_crushed_ore_chalcopyrite_to_slag",
                "immersivegeology:arc_smelting/arc_separate_oxides_from_chromite"))
            helper.assertTrue(helper.getLevel().getRecipeManager()
                            .byKey(ResourceLocation.parse(id)).isPresent(),
                    "IG beneficiation, roasting, washing or chemical processing must remain: " + id);
        CrusherRecipe copperCrushing = (CrusherRecipe)helper.getLevel().getRecipeManager()
                .byKey(ResourceLocation.parse(
                        "immersivegeology:crusher/copper_normal_ore_to_dirty_crushed"))
                .orElseThrow().value();
        helper.assertTrue(copperCrushing.output.get().is(item("immersivegeology:dirty_crushed_ore_copper"))
                        && copperCrushing.output.get().getCount() == 1
                        && copperCrushing.getBaseEnergy() > 0 && copperCrushing.getBaseTime() > 0,
                "The retained IG copper crushing route must keep its output and machine cost");
        helper.assertTrue(helper.getLevel().getRecipeManager()
                        .byKey(ResourceLocation.parse("immersivegeology:arc_smelting/arc_aluminium_oxide_to_ingot"))
                        .isEmpty(),
                "The replaced IG terminal Arc source must not remain");
        for(String id : List.of("immersiveengineering:arcfurnace/ore_copper",
                "immersiveengineering:arcfurnace/dust_copper",
                "immersiveengineering:arc_recycling_list"))
            helper.assertTrue(helper.getLevel().getRecipeManager()
                            .byKey(ResourceLocation.parse(id)).isEmpty(),
                    "The IG integration must not restore a forbidden IE route: " + id);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID)
    public static void ig_basic_arc_without_blueprint(GameTestHelper helper)
    {
        if(!ModList.get().isLoaded(IGCatalog.MOD_ID))
        {
            helper.succeed();
            return;
        }
        for(IGCatalog.BasicArc row : IGCatalog.BASIC_ARC)
        {
            ItemStack main = firstInTag(row.inputTag());
            helper.assertTrue(!main.isEmpty(), "The retained IG input tag must resolve: " + row.inputTag());
            helper.assertTrue(!firstInTag(row.additiveTag()).isEmpty()
                            && !firstInTag(row.secondaryTag()).isEmpty(),
                    "The retained IG Arc additive and secondary tags must resolve: " + row.path());
            NonNullList<ItemStack> additives = NonNullList.withSize(4, ItemStack.EMPTY);
            additives.set(0, firstInTag("c:dusts/coal_coke"));
            additives.set(1, firstInTag("c:powders/cryolite"));
            additives.set(2, firstInTag("c:grits/magnesium"));
            for(int mode = 0; mode <= 8; mode++)
            {
                ItemStackHandler inventory = new ItemStackHandler(26);
                if(mode > 0)
                {
                    ItemStack blueprint = ModItems.ARC_FURNACE_BLUEPRINT.toStack();
                    blueprint.set(ModDataComponents.ARC_FURNACE_MODE, mode);
                    inventory.setStackInSlot(1, blueprint);
                }
                RecipeHolder<ArcFurnaceRecipe> selected = ArcFurnaceRecipeSelection.find(
                        helper.getLevel(), main.copy(), additives, inventory);
                helper.assertTrue(selected != null && selected.id().equals(
                                ResourceLocation.fromNamespaceAndPath("tfie",
                                        "arcfurnace/ig/" + row.path())),
                        row.path() + " must be a basic Arc process without a Blueprint in mode " + mode);
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID)
    public static void ig_alloy_table_and_candidate_uniqueness(GameTestHelper helper)
    {
        if(!ModList.get().isLoaded(IGCatalog.MOD_ID))
        {
            helper.succeed();
            return;
        }
        List<RecipeHolder<?>> alloys = helper.getLevel().getRecipeManager().getRecipes().stream()
                .filter(holder -> holder.id().getNamespace().equals(TFIE.MOD_ID)
                        && holder.id().getPath().startsWith("arcfurnace/alloy/")).toList();
        helper.assertTrue(alloys.size() == 26, "The TFIE alloy set must contain twenty-six recipes, found "
                + alloys.size() + ": " + alloys.stream().map(holder -> holder.id().toString()).toList());
        helper.assertTrue(helper.getLevel().getRecipeManager()
                        .byKey(ResourceLocation.parse("tfie:arcfurnace/steel")).isPresent(),
                "The TFIE Arc set must add Steel for twenty-seven total recipes");

        Set<String> keys = new HashSet<>();
        for(RecipeHolder<?> holder : alloys)
        {
            ModeAwareArcFurnaceRecipe recipe = (ModeAwareArcFurnaceRecipe)holder.value();
            ItemStack sample = recipe.input.getMatchingStacks()[0];
            helper.assertTrue(keys.add(recipe.mode() + "|"
                            + BuiltInRegistries.ITEM.getKey(sample.getItem())),
                    "Two TFIE Arc recipes share one mode and main input: " + holder.id());
        }
        ModeAwareArcFurnaceRecipe steelRecipe = (ModeAwareArcFurnaceRecipe)helper.getLevel()
                .getRecipeManager().byKey(ResourceLocation.parse("tfie:arcfurnace/steel"))
                .orElseThrow().value();
        helper.assertTrue(keys.add(steelRecipe.mode() + "|"
                        + BuiltInRegistries.ITEM.getKey(steelRecipe.input.getMatchingStacks()[0].getItem())),
                "The Steel recipe must not duplicate a mode and main input");
        helper.assertTrue(keys.size() == 27 && 27 * 26 / 2 == 351,
                "The twenty-seven TFIE Arc recipes must cover 351 pairwise combinations without duplicates");

        ModeAwareArcFurnaceRecipe stainless = (ModeAwareArcFurnaceRecipe)helper.getLevel()
                .getRecipeManager().byKey(ResourceLocation.parse(
                        "tfie:arcfurnace/alloy/stainless_steel")).orElseThrow().value();
        helper.assertTrue(stainless.mode() == 2 && stainless.input.getCount() == 5
                        && stainless.additives.size() == 2
                        && stainless.additives.get(0).getCount() == 2
                        && stainless.additives.get(1).getCount() == 1
                        && stainless.getBaseOutputs().getFirst().getCount() == 8
                        && stainless.getTotalProcessEnergy() == 204_800
                        && stainless.getTotalProcessTime() == 400,
                "Stainless Steel must use mode 2, Steel 5, Chromium 2, Nickel 1, output 8, 204800 FE and 400 ticks");
        helper.assertTrue(IGAlloyTable.UNITS.size() == 3
                        && IGAlloyTable.UNITS.get(0).inputs().get(0).amount() == 9
                        && IGAlloyTable.UNITS.get(0).inputs().get(1).amount() == 1
                        && IGAlloyTable.UNITS.get(1).inputs().stream()
                        .mapToInt(IGAlloyTable.Input::amount).sum() == 14
                        && IGAlloyTable.UNITS.get(2).inputs().stream()
                        .mapToInt(IGAlloyTable.Input::amount).sum() == 8,
                "The shared IG Foundry table must record the Bronze, Hastelloy and Stainless Steel ratios");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID)
    public static void ig_terminal_arc_recipe_values(GameTestHelper helper)
    {
        if(!ModList.get().isLoaded(IGCatalog.MOD_ID))
        {
            helper.succeed();
            return;
        }
        for(IGCatalog.BasicArc row : IGCatalog.BASIC_ARC)
        {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(TFIE.MOD_ID,
                    "arcfurnace/ig/" + row.path());
            ArcFurnaceRecipe recipe = (ArcFurnaceRecipe)helper.getLevel().getRecipeManager()
                    .byKey(id).orElseThrow().value();
            helper.assertTrue(recipe instanceof ModeAwareArcFurnaceRecipe mode && mode.mode() == 0,
                    "The IG terminal Arc recipe must work without a Blueprint mode: " + id);
            helper.assertTrue(recipe.input.getMatchingStacks().length > 0
                            && recipe.getTotalProcessEnergy() == row.energy()
                            && recipe.getTotalProcessTime() == row.time()
                            && recipe.getBaseOutputs().getFirst().getItem() == item(row.outputItem()),
                    "The IG terminal Arc recipe must keep its source input, cost and output: " + id);
        }
        for(String source : List.of(
                "arc_smelting/arc_aluminium_oxide_to_ingot",
                "arc_smelting/arc_dust_alumina_to_ingot",
                "arc_smelting/arc_dust_vanadium_to_ingot"))
            helper.assertTrue(helper.getLevel().getRecipeManager()
                            .byKey(ResourceLocation.parse("immersivegeology:" + source)).isEmpty(),
                    "The original IG terminal Arc source must stay replaced: " + source);

        ModeAwareArcFurnaceRecipe stainless = (ModeAwareArcFurnaceRecipe)helper.getLevel()
                .getRecipeManager().byKey(ResourceLocation.parse(
                        "tfie:arcfurnace/alloy/stainless_steel")).orElseThrow().value();
        helper.assertTrue(stainless.mode() == 2 && stainless.slag.get().isEmpty()
                        && stainless.secondaryOutputs.isEmpty()
                        && stainless.getBaseOutputs().getFirst().is(
                        item("firmalife:metal/ingot/stainless_steel"))
                        && stainless.getBaseOutputs().getFirst().getCount() == 8,
                "Stainless Steel must be mode 2 with eight ingots and no extra outputs");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID)
    public static void ig_metal_press_conflicts(GameTestHelper helper)
    {
        if(!ModList.get().isLoaded(IGCatalog.MOD_ID))
        {
            helper.succeed();
            return;
        }
        helper.assertTrue(IGCatalog.metalPressConflictIds().size() == 24,
                "Every overlapping IG Metal Press recipe must be in the exact disable set");
        for(ResourceLocation id : IGCatalog.metalPressConflictIds())
            helper.assertTrue(removed(helper, id),
                    "An overlapping IG Metal Press recipe must not load: " + id);
        for(ResourceLocation id : IGCatalog.metalPressControlIds())
            helper.assertTrue(helper.getLevel().getRecipeManager().byKey(id).isPresent(),
                    "A non-overlapping IG Metal Press recipe must remain: " + id);
        MetalPressRecipe control = (MetalPressRecipe)helper.getLevel().getRecipeManager()
                .byKey(ResourceLocation.parse(
                        "immersivegeology:metal_press/ingot_to_plate_tungsten_carbide"))
                .orElseThrow().value();
        ItemStack controlOutput = control.output.get();
        helper.assertTrue(!controlOutput.isEmpty() && controlOutput.getCount() > 0
                        && control.getTotalProcessEnergy() > 0 && control.getTotalProcessTime() > 0,
                "The non-overlapping IG Metal Press control must keep its output, count, cost and time");
        for(String shape : List.of("plate", "rod", "wire"))
            for(String metal : List.of("chromium", "hastelloy", "high_speed_steel", "magnesium",
                    "manganese", "molybdenum", "neodymium", "stainless_steel", "thorium", "titanium",
                    "vanadium", "zirconium"))
            {
                if(shape.equals("wire") && !metal.equals("titanium"))
                    continue;
                if(shape.equals("rod") && metal.equals("high_speed_steel"))
                    continue;
                RecipeHolder<MetalPressRecipe> selected = MetalPressRecipe.findRecipe(
                        new ItemStack(item("immersiveengineering:mold_" + shape)),
                        firstInTag("c:ingots/" + metal), helper.getLevel());
                if(GameTestConfig.disabledMaterials()
                        && (metal.equals("titanium") || metal.equals("stainless_steel")))
                    helper.assertTrue(selected == null || selected.id().getNamespace().equals(TFIE.MOD_ID),
                            "A disabled or absent material must not select the IG Metal Press function");
                else
                    helper.assertTrue(selected != null
                                    && selected.id().getNamespace().equals(TFIE.MOD_ID),
                            "The overlapping " + metal + " " + shape + " function must be unique to TFIE");
            }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID)
    public static void ig_multiblock_templates_and_strict_ids(GameTestHelper helper)
    {
        if(!ModList.get().isLoaded(IGCatalog.MOD_ID))
        {
            helper.succeed();
            return;
        }
        Map<String, String> slabTypes = Map.of(
                "tfc:metal/block/steel_slab", "top",
                "tfcm:metal/block/titanium_slab", "top",
                "tfcm:metal/block/high_speed_steel_slab", "bottom",
                "firmalife:metal/block/stainless_steel_slab", "bottom");
        Map<String, Integer> replaced = new HashMap<>();
        for(String name : IGCatalog.MULTIBLOCK_TEMPLATES)
        {
            CompoundTag template = template(helper, name);
            ListTag size = template.getList("size", Tag.TAG_INT);
            int[] expected = TEMPLATE_SIZES.get(name);
            helper.assertTrue(size.size() == 3 && size.getInt(0) == expected[0]
                            && size.getInt(1) == expected[1] && size.getInt(2) == expected[2],
                    name + " must keep its IG template dimensions");
            ListTag palette = template.getList("palette", Tag.TAG_COMPOUND);
            for(int index = 0; index < palette.size(); index++)
            {
                ResourceLocation block = ResourceLocation.tryParse(
                        palette.getCompound(index).getString("Name"));
                helper.assertTrue(!IGMultiblockTable.replacements().containsKey(block),
                        name + " must not keep the old storage block " + block);
                String slabType = slabTypes.get(block.toString());
                if(slabType != null)
                {
                    CompoundTag properties = palette.getCompound(index).getCompound("Properties");
                    helper.assertTrue(slabType.equals(properties.getString("type"))
                                    && "false".equals(properties.getString("waterlogged")),
                            name + " must preserve the slab state for " + block);
                }
                if(IGMultiblockTable.replacements().containsValue(block))
                    replaced.merge(block.toString(), 1, Integer::sum);
            }
        }
        for(IGMultiblockTable.Replacement replacement : IGMultiblockTable.STORAGE_REPLACEMENTS)
        {
            helper.assertTrue(MultiblockStrictness.requiresExactBlock(replacement.replacement()),
                    "The replacement must use strict exact-ID matching: " + replacement.replacement());
            helper.assertTrue(replaced.getOrDefault(replacement.replacement().toString(), 0) > 0,
                    "At least one transformed multiblock must contain " + replacement.replacement());
        }
        helper.assertTrue(IGMultiblockTable.templates().size() == 16,
                "All sixteen IG multiblock templates must be covered");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID, timeoutTicks = 1_200,
            batch = "tfie_ig_multiblock")
    public static void ig_multiblock_forms_with_adopted_materials(GameTestHelper helper)
    {
        if(!ModList.get().isLoaded(IGCatalog.MOD_ID))
        {
            helper.succeed();
            return;
        }
        List<TemplateMultiblock> candidates = igTemplates().stream()
                .filter(template -> template.getStructure(helper.getLevel()).stream()
                        .anyMatch(info -> IGMultiblockTable.replacements()
                                .containsValue(BuiltInRegistries.BLOCK.getKey(info.state().getBlock()))))
                .sorted(Comparator.comparingInt(template -> volume(template.getSize(helper.getLevel()))))
                .toList();
        helper.assertTrue(!candidates.isEmpty(),
                "At least one IG multiblock template must use the adopted storage blocks");
        BlockPos origin = helper.absolutePos(new BlockPos(0, 1, 0));
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(igFormationItem()));

        for(TemplateMultiblock template : candidates)
        {
            for(Direction facing : List.of(Direction.SOUTH, Direction.WEST, Direction.NORTH, Direction.EAST))
                for(Mirror mirror : List.of(Mirror.NONE, Mirror.FRONT_BACK))
                {
                    StructurePlaceSettings settings = settings(facing, mirror);
                    BlockPos trigger = transformed(settings, origin, template.getTriggerOffset());
                    BlockPos master = transformed(settings, origin, template.getMasterFromOriginOffset());
                    clearArea(helper, origin, template.getSize(helper.getLevel()));
                    placeTransformed(helper, template, origin, settings);
                    helper.assertTrue(template.createStructure(helper.getLevel(), trigger, facing, player),
                            template.getTemplateLocation() + " must form facing " + facing + " mirror " + mirror);
                    BlockEntity formed = helper.getLevel().getBlockEntity(master);
                    helper.assertTrue(formed != null,
                            "The formed IG multiblock must have a master block entity at " + master);
                    Block part = helper.getLevel().getBlockState(master).getBlock();
                    for(StructureTemplate.StructureBlockInfo info : template.getStructure(helper.getLevel()))
                    {
                        if(info.state().isAir())
                            continue;
                        BlockPos position = transformed(settings, origin, info.pos());
                        helper.assertTrue(helper.getLevel().getBlockState(position).is(part),
                                template.getTemplateLocation() + " must form non-replaced part " + position);
                    }
                    helper.assertTrue(helper.getLevel().getBlockState(trigger).is(part),
                            "The IG formation trigger must become the multiblock part");

                    if(facing == Direction.SOUTH && mirror == Mirror.NONE)
                    {
                        CompoundTag saved = ChunkSerializer.write(helper.getLevel(),
                                helper.getLevel().getChunkAt(master));
                        boolean savedMaster = false;
                        for(var tag : saved.getList("block_entities", net.minecraft.nbt.Tag.TAG_COMPOUND))
                            if(tag instanceof CompoundTag entity
                                    && entity.getInt("x") == master.getX()
                                    && entity.getInt("y") == master.getY()
                                    && entity.getInt("z") == master.getZ())
                                savedMaster = true;
                        helper.assertTrue(savedMaster,
                                "The formed IG multiblock must be written to the chunk block entities");
                        ProtoChunk reloaded = ChunkSerializer.read(helper.getLevel(),
                                helper.getLevel().getPoiManager(),
                                new RegionStorageInfo(TFIE.MOD_ID, helper.getLevel().dimension(), "chunk"),
                                new ChunkPos(master), saved);
                        helper.assertTrue(reloaded.getBlockState(master).is(part),
                                "The formed IG multiblock must survive a chunk save and read");
                    }

                    StructureTemplate.StructureBlockInfo adopted = adopted(template, helper);
                    BlockPos adoptedPos = transformed(settings, origin, adopted.pos());
                    ResourceLocation adoptedId = BuiltInRegistries.BLOCK.getKey(adopted.state().getBlock());
                    template.disassemble(helper.getLevel(), origin, mirror == Mirror.FRONT_BACK,
                            facing.getOpposite());
                    helper.assertTrue(helper.getLevel().getBlockState(adoptedPos).is(adopted.state().getBlock()),
                            "Dismantling the IG multiblock must restore " + adoptedId);

                    if(facing == Direction.SOUTH && mirror == Mirror.NONE)
                    {
                        ResourceLocation replacement = adoptedId;
                        ResourceLocation original = IGMultiblockTable.replacements().entrySet().stream()
                                .filter(entry -> entry.getValue().equals(replacement))
                                .findFirst().orElseThrow().getKey();
                        clearArea(helper, origin, template.getSize(helper.getLevel()));
                        placeTransformed(helper, template, origin, settings);
                        helper.getLevel().setBlockAndUpdate(adoptedPos,
                                BuiltInRegistries.BLOCK.get(original).defaultBlockState());
                        helper.assertTrue(!template.createStructure(helper.getLevel(), trigger, facing, player),
                                "The old IG storage block must not substitute for " + replacement);
                        Block substitute = sameTagSubstitute(replacement, adopted.state().getBlock());
                        if(substitute != null)
                        {
                            clearArea(helper, origin, template.getSize(helper.getLevel()));
                            placeTransformed(helper, template, origin, settings);
                            helper.getLevel().setBlockAndUpdate(adoptedPos,
                                    substitute.defaultBlockState());
                            helper.assertTrue(!template.createStructure(helper.getLevel(), trigger, facing,
                                            player),
                                    "A same-tag storage block must not substitute for " + replacement);
                        }
                    }
                }
        }
        clearArea(helper, origin, new net.minecraft.core.Vec3i(16, 16, 16));
        helper.succeed();
    }

    private static StructureTemplate.StructureBlockInfo adopted(TemplateMultiblock template,
                                                                 GameTestHelper helper)
    {
        return template.getStructure(helper.getLevel()).stream()
                .filter(info -> IGMultiblockTable.replacements()
                        .containsValue(BuiltInRegistries.BLOCK.getKey(info.state().getBlock())))
                .findFirst().orElseThrow();
    }

    private static StructurePlaceSettings settings(Direction facing, Mirror mirror)
    {
        Rotation rotation = DirectionUtils.getRotationBetweenFacings(Direction.NORTH, facing.getOpposite());
        return new StructurePlaceSettings().setRotation(rotation).setMirror(mirror);
    }

    private static BlockPos transformed(StructurePlaceSettings settings, BlockPos origin, BlockPos offset)
    {
        return origin.offset(StructureTemplate.calculateRelativePosition(settings, offset));
    }

    private static void placeTransformed(GameTestHelper helper, TemplateMultiblock template,
                                         BlockPos origin, StructurePlaceSettings settings)
    {
        template.getTemplate(helper.getLevel()).template().placeInWorld(helper.getLevel(), origin, origin,
                settings, helper.getLevel().getRandom(), Block.UPDATE_ALL);
    }

    private static Block sameTagSubstitute(ResourceLocation replacement, Block adopted)
    {
        String path = replacement.getPath();
        String metal = path.substring(path.lastIndexOf('/') + 1);
        return BuiltInRegistries.BLOCK.getTag(net.minecraft.tags.TagKey.create(
                        net.minecraft.core.registries.Registries.BLOCK,
                        ResourceLocation.fromNamespaceAndPath("c", "storage_blocks/" + metal)))
                .flatMap(values -> values.stream().map(holder -> holder.value())
                        .filter(block -> block != adopted).findFirst()).orElse(null);
    }

    private static void clearArea(GameTestHelper helper, BlockPos origin, net.minecraft.core.Vec3i size)
    {
        for(BlockPos position : BlockPos.betweenClosed(origin.offset(-2, 0, -2),
                origin.offset(size.getX() + 2, size.getY() + 2, size.getZ() + 2)))
            helper.getLevel().setBlock(position, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),
                    Block.UPDATE_ALL);
    }

    private static int volume(net.minecraft.core.Vec3i size)
    {
        return size.getX() * size.getY() * size.getZ();
    }

    private static net.minecraft.world.item.Item igFormationItem()
    {
        return BuiltInRegistries.ITEM.stream()
                .filter(item -> item.getClass().getName()
                        .equals("com.igteam.immersivegeology.common.item.IGMBFormationItem"))
                .findFirst().orElseThrow();
    }

    private static List<TemplateMultiblock> igTemplates()
    {
        List<TemplateMultiblock> templates = new ArrayList<>();
        try
        {
            Class<?> holder = Class.forName(
                    "com.igteam.immersivegeology.core.registration.IGRegistrationHolder");
            java.lang.reflect.Field field = holder.getField("MB_TEMPLATE_MAP");
            for(Object value : ((Map<?, ?>)field.get(null)).values())
                if(value instanceof TemplateMultiblock template)
                    templates.add(template);
        }
        catch(ReflectiveOperationException exception)
        {
            throw new IllegalStateException("Unable to read the IG multiblock templates", exception);
        }
        return templates;
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID, timeoutTicks = 400)
    public static void ig_ledger_reload_and_disabled_materials(GameTestHelper helper)
    {
        if(!ModList.get().isLoaded(IGCatalog.MOD_ID))
        {
            helper.succeed();
            return;
        }
        assertLedger(helper);
        MinecraftServer server = helper.getLevel().getServer();
        CompletableFuture<Void> reload = server.reloadResources(
                server.getPackRepository().getSelectedIds());
        whenDone(helper, reload, () ->
        {
            assertLedger(helper);
            helper.assertTrue(helper.getLevel().getRecipeManager()
                            .byKey(ResourceLocation.parse("tfie:arcfurnace/steel")).isPresent(),
                    "The reload must retain the TFIE Steel recipe");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID)
    public static void ig_display_values(GameTestHelper helper)
    {
        if(!ModList.get().isLoaded(IGCatalog.MOD_ID))
        {
            helper.succeed();
            return;
        }
        ModeAwareArcFurnaceRecipe stainless = (ModeAwareArcFurnaceRecipe)helper.getLevel()
                .getRecipeManager().byKey(ResourceLocation.parse(
                        "tfie:arcfurnace/alloy/stainless_steel")).orElseThrow().value();
        helper.assertTrue(stainless.mode() == 2 && stainless.input.getCount() == 5
                        && stainless.additives.get(0).getCount() == 2
                        && stainless.additives.get(1).getCount() == 1
                        && stainless.getBaseOutputs().getFirst().getCount() == 8
                        && stainless.getTotalProcessEnergy() == 204_800
                        && stainless.getTotalProcessTime() == 400,
                "The Stainless Steel JEI display values must match the adopted Arc recipe");
        var titaniumHolder = helper.getLevel().getRecipeManager()
                .byKey(ResourceLocation.parse("tfie:metalpress/plate/titanium"));
        if(GameTestConfig.disabledMaterials())
            helper.assertTrue(titaniumHolder.isEmpty(),
                    "Disabled Titanium must not be displayed");
        else
        {
            MetalPressRecipe titanium = (MetalPressRecipe)titaniumHolder.orElseThrow().value();
            helper.assertTrue(titanium.output.get().getCount() == 1
                            && titanium.getTotalProcessEnergy() == 2_400
                            && titanium.getTotalProcessTime() == 60,
                    "The JEI display must use the TFIE Metal Press quantities and cost");
        }
        for(IGCatalog.BasicArc row : IGCatalog.BASIC_ARC)
            helper.assertTrue(helper.getLevel().getRecipeManager()
                            .byKey(ResourceLocation.fromNamespaceAndPath(TFIE.MOD_ID,
                                    "arcfurnace/ig/" + row.path())).isPresent(),
                    "The basic IG Arc display must include " + row.path());
        helper.assertTrue(IGMultiblockTable.STORAGE_REPLACEMENTS.stream()
                        .allMatch(replacement -> MultiblockStrictness.requiresExactBlock(
                                replacement.replacement())),
                "The displayed IG multiblock materials must use the strict adopted blocks");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID, timeoutTicks = 400,
            batch = "tfie_ig_ledger_reload")
    public static void ig_ledger_datapack_override(GameTestHelper helper)
    {
        if(!ModList.get().isLoaded(IGCatalog.MOD_ID))
        {
            helper.succeed();
            return;
        }
        MinecraftServer server = helper.getLevel().getServer();
        List<String> originalPacks = List.copyOf(server.getPackRepository().getSelectedIds());
        Path pack = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.DATAPACK_DIR)
                .resolve("tfie-gametest-ig-ledger");
        writeLedgerPack(pack);
        server.getPackRepository().reload();
        String packId = server.getPackRepository().getAvailableIds().stream()
                .filter(value -> value.contains("tfie-gametest-ig-ledger")).findFirst().orElseThrow();
        List<String> packs = new ArrayList<>(originalPacks);
        packs.add(packId);
        whenDone(helper, server.reloadResources(packs), () ->
        {
            helper.assertTrue(helper.getLevel().getRecipeManager()
                            .byKey(ResourceLocation.parse(
                                    "ledger_test:arc_smelting/arc_crystal_copper_to_copperingot")).isPresent(),
                    "A same-path recipe in another namespace must survive the IG ledger reload");
            for(ResourceLocation id : IGCatalog.disabledRecipeIds())
                helper.assertTrue(removed(helper, id),
                        "The IG ledger entry must not resurrect after reload: " + id);
            ModeAwareArcFurnaceRecipe changed = (ModeAwareArcFurnaceRecipe)helper.getLevel()
                    .getRecipeManager().byKey(ResourceLocation.parse(
                            "tfie:arcfurnace/ig/alumina_to_ingot")).orElseThrow().value();
            helper.assertTrue(changed.getTotalProcessEnergy() == 10_241
                            && changed.getTotalProcessTime() == 201
                            && changed.getBaseOutputs().getFirst().getCount() == 2,
                    "The higher-priority datapack must replace the basic IG Arc recipe");
            ItemStackHandler inventory = new ItemStackHandler(26);
            NonNullList<ItemStack> additives = NonNullList.withSize(4, ItemStack.EMPTY);
            additives.set(0, firstInTag("c:dusts/coal_coke"));
            additives.set(1, firstInTag("c:powders/cryolite"));
            RecipeHolder<ArcFurnaceRecipe> selected = ArcFurnaceRecipeSelection.find(helper.getLevel(),
                    firstInTag("c:powders/alumina"), additives, inventory);
            helper.assertTrue(selected != null && selected.id().equals(ResourceLocation.parse(
                            "tfie:arcfurnace/ig/alumina_to_ingot")),
                    "The overridden basic IG Arc recipe must be selected for a new process");
            IGMachineGameTests.runOverriddenAluminaArc(helper);

            deleteLedgerPack(pack);
            server.getPackRepository().reload();
            whenDone(helper, server.reloadResources(originalPacks), helper::succeed);
        });
    }

    private static void writeLedgerPack(Path pack)
    {
        try
        {
            Files.createDirectories(pack.resolve("data/tfie/recipe/arcfurnace/ig"));
            Files.createDirectories(pack.resolve("data/ledger_test/recipe/arc_smelting"));
            Files.writeString(pack.resolve("pack.mcmeta"),
                    "{\"pack\":{\"pack_format\":48,\"description\":\"TFIE GameTest IG ledger\"}}",
                    StandardCharsets.UTF_8);
            Files.writeString(pack.resolve("data/tfie/recipe/arcfurnace/ig/alumina_to_ingot.json"),
                    """
                    {"type":"tfie:arc_furnace","additives":[{"tag":"c:dusts/coal_coke"},
                    {"tag":"c:powders/cryolite"}],"energy":10241,"input":{"tag":"c:powders/alumina"},
                    "results":[{"count":2,"id":"tfcm:metal/ingot/aluminum"}],"time":201}
                    """, StandardCharsets.UTF_8);
            Files.writeString(pack.resolve(
                            "data/ledger_test/recipe/arc_smelting/arc_crystal_copper_to_copperingot.json"),
                    "{\"type\":\"minecraft:crafting_shapeless\",\"category\":\"misc\","
                            + "\"ingredients\":[{\"item\":\"minecraft:stone\"}],"
                            + "\"result\":{\"id\":\"minecraft:cobblestone\",\"count\":1}}",
                    StandardCharsets.UTF_8);
        }
        catch(java.io.IOException exception)
        {
            throw new IllegalStateException("Could not write the IG ledger GameTest pack", exception);
        }
    }

    private static void deleteLedgerPack(Path pack)
    {
        try(var paths = Files.walk(pack))
        {
            for(Path path : paths.sorted(java.util.Comparator.reverseOrder()).toList())
                Files.deleteIfExists(path);
        }
        catch(java.io.IOException exception)
        {
            throw new IllegalStateException("Could not remove the IG ledger GameTest pack", exception);
        }
    }

    private static Set<String> filteredIgRecipes()
    {
        Set<String> ids = new HashSet<>();
        for(String metal : List.of("aluminum", "bronze", "chromium", "cobalt", "copper", "gold", "hastelloy",
                "high_speed_steel", "lead", "magnesium", "manganese", "molybdenum", "neodymium", "nickel",
                "osmium", "platinum", "silver", "stainless_steel", "steel", "thorium", "tin", "titanium",
                "tungsten", "uranium", "vanadium", "zinc", "zirconium"))
        {
            ids.add("immersivegeology:crafting/get_ingot_from_" + metal + "_nuggets");
            ids.add("immersivegeology:crafting/get_nuggets_from_" + metal + "_ingot");
        }
        for(String path : List.of("blastfuel/normal_anthracite", "blastfuel/normal_block_anthracite",
                "blasting/blast_crude_steel_extraction", "blasting/blast_slag_millerite_to_nuggets",
                "coking/lignite_brick_to_coal_coke", "coking/normal_bituminous_to_coke",
                "coking/normal_block_bituminous_to_coke", "crushing/crush_crush_quartz_to_oxide"))
            ids.add("immersivegeology:" + path);
        for(String fuel : List.of("coal", "coke", "charcoal", "anthracite_normal", "bituminous_normal",
                "lignite_normal", "block_anthracite_normal", "block_bituminous_normal", "block_lignite_normal"))
            ids.add("immersivegeology:bloomery/bloomery_fuel_" + fuel);
        for(String pair : List.of("alumina_to_aluminum", "apatite_to_calcium", "chromite_to_chromium",
                "copper_to_copper", "fluorite_to_hydrofluoric_acid", "monazite_to_neodymium",
                "scheelite_to_tungsten", "uraninite_to_uranium", "wolframite_to_iron"))
            ids.add("immersivegeology:crushing/crush_crushed_ore_" + pair + "grit2");
        return ids;
    }

    private static void assertLedger(GameTestHelper helper)
    {
        for(String id : filteredIgRecipes())
            helper.assertTrue(helper.getLevel().getRecipeManager().byKey(ResourceLocation.parse(id)).isEmpty(),
                    "Filtered IG recipe present: " + id);
        for(ResourceLocation id : IGCatalog.disabledRecipeIds())
            helper.assertTrue(removed(helper, id),
                    "The IG ledger entry must stay removed after reload: " + id);
        for(ResourceLocation id : IGCatalog.basicArcRecipeIds())
            helper.assertTrue(helper.getLevel().getRecipeManager().byKey(id).isPresent(),
                    "The basic IG Arc replacement must stay loaded: " + id);
        if(GameTestConfig.disabledMaterials())
        {
            for(String shape : List.of("plate", "rod", "wire"))
                helper.assertTrue(MetalPressRecipe.findRecipe(
                                new ItemStack(item("immersiveengineering:mold_" + shape)),
                                firstInTag("c:ingots/titanium"), helper.getLevel()) == null,
                        "Disabled Titanium must not fall back to the IG " + shape + " route");
            helper.assertTrue(helper.getLevel().getRecipeManager()
                            .byKey(ResourceLocation.parse("tfie:arcfurnace/pellet/hematite")).isEmpty(),
                    "Disabled Hematite must stay omitted after reload");
        }
    }

    private static void assertIds(GameTestHelper helper, JsonArray expected,
                                  Set<ResourceLocation> actual, String label)
    {
        Set<String> expectedIds = new HashSet<>();
        for(var id : expected)
            expectedIds.add(id.getAsString());
        assertIds(helper, expectedIds, actual, label);
    }

    private static void assertIds(GameTestHelper helper, Set<String> expectedIds,
                                  Set<ResourceLocation> actual, String label)
    {
        Set<String> actualIds = actual.stream()
                .filter(id -> id.getNamespace().equals(IGCatalog.MOD_ID))
                .map(ResourceLocation::toString).collect(java.util.stream.Collectors.toSet());
        helper.assertTrue(expectedIds.equals(actualIds),
                "The loaded IG " + label + " set must match the pinned catalog, missing="
                        + difference(expectedIds, actualIds) + " extra=" + difference(actualIds, expectedIds));
    }

    private static void assertPinnedRegistrations(GameTestHelper helper, List<ResourceLocation> pinned,
                                                  Set<ResourceLocation> actual, String label)
    {
        Set<String> expectedIds = pinned.stream().map(ResourceLocation::toString)
                .collect(java.util.stream.Collectors.toSet());
        Set<String> actualIds = actual.stream()
                .filter(id -> id.getNamespace().equals(IGCatalog.MOD_ID))
                .map(ResourceLocation::toString).collect(java.util.stream.Collectors.toSet());
        helper.assertTrue(expectedIds.containsAll(actualIds),
                "The loaded IG " + label + " must not add registrations outside the pinned jar, extra="
                        + difference(actualIds, expectedIds));
        Set<String> missing = difference(expectedIds, actualIds);
        missing.removeIf(id -> IGCatalog.isUpstreamDeduplicated(ResourceLocation.parse(id)));
        helper.assertTrue(missing.isEmpty(),
                "The loaded IG " + label + " is missing non-deduplicated pinned registrations: "
                        + missing);
    }

    private static Set<String> difference(Set<String> left, Set<String> right)
    {
        Set<String> difference = new HashSet<>(left);
        difference.removeAll(right);
        return difference;
    }

    private static CompoundTag template(GameTestHelper helper, String name)
    {
        try
        {
            Resource resource = helper.getLevel().getServer().getResourceManager().getResource(
                            ResourceLocation.fromNamespaceAndPath(IGCatalog.MOD_ID,
                                    "structure/multiblocks/" + name + ".nbt"))
                    .orElseThrow();
            try(InputStream stream = resource.open())
            {
                return NbtIo.readCompressed(stream, NbtAccounter.unlimitedHeap());
            }
        }
        catch(Exception exception)
        {
            throw new IllegalStateException("Unable to read transformed IG template " + name, exception);
        }
    }

    private static boolean removed(GameTestHelper helper, ResourceLocation id)
    {
        RecipeHolder<?> holder = helper.getLevel().getRecipeManager().byKey(id).orElse(null);
        return holder == null || holder.value() instanceof EmptyRecipe;
    }

    private static ItemStack firstInTag(String tag)
    {
        return BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, ResourceLocation.parse(tag)))
                .flatMap(values -> values.stream().findFirst())
                .map(value -> new ItemStack(value.value())).orElse(ItemStack.EMPTY);
    }

    private static net.minecraft.world.item.Item item(String id)
    {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    private static void whenDone(GameTestHelper helper, CompletableFuture<?> future, Runnable then)
    {
        helper.runAfterDelay(1, new Runnable()
        {
            private int waited;

            @Override
            public void run()
            {
                if(future.isDone())
                {
                    then.run();
                }
                else if(++waited > 200)
                {
                    helper.assertTrue(false, "The resource reload did not finish");
                }
                else
                {
                    helper.runAfterDelay(1, this);
                }
            }
        });
    }
}
