package net.claustra01.tfie.gametest.ig.metallurgy;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.claustra01.tfie.TFIE;
import net.claustra01.tfie.compat.ig.IGCatalog;
import net.claustra01.tfie.compat.ig.IGJarCatalog;
import net.claustra01.tfie.gametest.GameTestConfig;
import net.claustra01.tfie.gametest.ig.IGMachineGameTests;
import net.dries007.tfc.common.component.heat.HeatCapability;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import blusunrize.immersiveengineering.api.crafting.TagOutput;
import blusunrize.immersiveengineering.api.multiblocks.blocks.env.IMultiblockBEHelperMaster;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

@GameTestHolder(TFIE.MOD_ID)
@PrefixGameTestTemplate(false)
public final class IGMetallurgyGameTests
{
    private static final String TEMPLATE = "gametest/empty_platform";

    private IGMetallurgyGameTests()
    {
    }

    private static boolean unavailable()
    {
        return !ModList.get().isLoaded(IGCatalog.MOD_ID) || !ModList.get().isLoaded("firmalife");
    }

    /**
     * The expected casting table, copied by hand from the chapter table. It is deliberately not
     * derived from the implementation mapping so a wrong namespace or iron kind cannot agree
     * with itself.
     */
    private static final Map<String, String> TARGET_FLUIDS = Map.ofEntries(
            Map.entry("aluminum", "tfcm:metal/aluminum"),
            Map.entry("bronze", "tfc:metal/bronze"),
            Map.entry("chromium", "firmalife:metal/chromium"),
            Map.entry("cobalt", "tfcm:metal/cobalt"),
            Map.entry("copper", "tfc:metal/copper"),
            Map.entry("gold", "tfc:metal/gold"),
            Map.entry("hastelloy", "tfcm:metal/hastelloy"),
            Map.entry("iron", "tfc:metal/wrought_iron"),
            Map.entry("lead", "tfcm:metal/lead"),
            Map.entry("magnesium", "tfcm:metal/magnesium"),
            Map.entry("manganese", "tfcm:metal/manganese"),
            Map.entry("molybdenum", "tfcm:metal/molybdenum"),
            Map.entry("neodymium", "tfcm:metal/neodymium"),
            Map.entry("nickel", "tfc:metal/nickel"),
            Map.entry("osmium", "tfcm:metal/osmium"),
            Map.entry("pig_iron", "tfc:metal/pig_iron"),
            Map.entry("platinum", "tfcm:metal/platinum"),
            Map.entry("silver", "tfc:metal/silver"),
            Map.entry("stainless_steel", "firmalife:metal/stainless_steel"),
            Map.entry("steel", "tfc:metal/steel"),
            Map.entry("thorium", "tfcm:metal/thorium"),
            Map.entry("tin", "tfc:metal/tin"),
            Map.entry("titanium", "tfcm:metal/titanium"),
            Map.entry("tungsten", "tfcm:metal/tungsten"),
            Map.entry("uranium", "tfcm:metal/uranium"),
            Map.entry("vanadium", "tfcm:metal/vanadium"),
            Map.entry("zinc", "tfc:metal/zinc"),
            Map.entry("zirconium", "tfcm:metal/zirconium"));

    private record FluidAmount(String fluid, int amount)
    {
    }

    private record AlloyExpectation(String name, String output, int outputAmount,
                                    List<FluidAmount> inputs)
    {
    }

    private static final List<AlloyExpectation> ALLOYS = List.of(
            new AlloyExpectation("bronze", "tfc:metal/bronze", 10, List.of(
                    new FluidAmount("tfc:metal/copper", 9),
                    new FluidAmount("tfc:metal/tin", 1))),
            new AlloyExpectation("hastelloy", "tfcm:metal/hastelloy", 14, List.of(
                    new FluidAmount("tfc:metal/nickel", 7),
                    new FluidAmount("firmalife:metal/chromium", 3),
                    new FluidAmount("tfcm:metal/molybdenum", 2),
                    new FluidAmount("tfc:metal/wrought_iron", 1),
                    new FluidAmount("tfcm:metal/tungsten", 1))),
            new AlloyExpectation("stainless_steel", "firmalife:metal/stainless_steel", 8, List.of(
                    new FluidAmount("tfc:metal/steel", 5),
                    new FluidAmount("firmalife:metal/chromium", 2),
                    new FluidAmount("tfc:metal/nickel", 1))));

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID)
    public static void ig_metallurgy_override_set(GameTestHelper helper)
    {
        if(unavailable())
        {
            helper.succeed();
            return;
        }
        int adopted = 0;
        for(IGJarCatalog.Recipe recipe : IGJarCatalog.recipes())
        {
            String path = recipe.id().getPath();
            if(recipe.type().equals("immersivegeology:foundry"))
            {
                String file = path.substring(path.lastIndexOf('/') + 1);
                int separator = file.indexOf('_');
                String shape = file.substring(0, separator);
                String metal = file.substring(separator + 1);
                String fluid = TARGET_FLUIDS.get(metal);
                if(fluid == null)
                    fluid = sourceFluid(recipe.json());
                String output = expectedCastingItem(metal, shape, recipe.json());
                boolean forbidden = shape.equals("nugget") || shape.equals("storage")
                        || metal.equals("pig_iron") && !shape.equals("ingot");
                boolean missing = fluid == null || output == null
                        || !BuiltInRegistries.FLUID.containsKey(ResourceLocation.parse(fluid))
                        || !BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(output));
                if(forbidden || missing || disabledMaterial(metal))
                {
                    helper.assertTrue(helper.getLevel().getRecipeManager().byKey(recipe.id()).isEmpty(),
                            "The IG Foundry cast must be replaced or disabled: " + recipe.id());
                    continue;
                }
                Object value = helper.getLevel().getRecipeManager().byKey(recipe.id()).orElseThrow().value();
                SizedFluidIngredient input = (SizedFluidIngredient)field(value, "fluidIn");
                int amount = shape.equals("gear") ? 400 : 100;
                int count = shape.equals("rod") ? 2 : shape.equals("wire") ? 4 : 1;
                String mold = recipe.json().get("mold").getAsString();
                helper.assertTrue(input.amount() == amount
                                && input.ingredient().test(fluid(fluid))
                                && outputOf(value).is(item(output).getItem())
                                && outputOf(value).getCount() == count
                                && ((Item)field(value, "mold")) == item(mold).getItem(),
                        "The expected " + metal + " " + shape + " cast is " + amount + " mB " + fluid
                                + " to " + count + " " + output + " (actual " + input.amount() + " mB "
                                + outputOf(value) + ")");
                adopted++;
            }
            else if(recipe.type().equals("immersivegeology:bulk_blast_furnace"))
            {
                String melt = recipe.json().getAsJsonObject("melt").get("id").getAsString();
                String metal = metalOf(melt);
                String expected = TARGET_FLUIDS.getOrDefault(metal, melt);
                boolean disabled = disabledMaterial(metal);
                helper.assertTrue(helper.getLevel().getRecipeManager().byKey(recipe.id()).isPresent()
                                != disabled,
                        "The IG liquid smelting recipe must follow the adopted fluid set: " + recipe.id());
                if(disabled)
                    continue;
                Object value = helper.getLevel().getRecipeManager().byKey(recipe.id()).orElseThrow().value();
                helper.assertTrue(fluidOf(value, "meltPerUnit").is(fluid(expected).getFluid())
                                && fluidOf(value, "meltPerUnit").getAmount() == 100,
                        "The IG liquid smelting output must be 100 mB " + expected + ": " + recipe.id());
                if(recipe.json().has("rich_melt"))
                {
                    String rich = recipe.json().getAsJsonObject("rich_melt").get("id").getAsString();
                    String richExpected = TARGET_FLUIDS.getOrDefault(metalOf(rich), rich);
                    helper.assertTrue(fluidOf(value, "richMelt").is(fluid(richExpected).getFluid())
                                    && fluidOf(value, "richMelt").getAmount() == 100,
                            "The IG rich liquid smelting output must use the 100 mB Pig Iron basis: "
                                    + recipe.id());
                }
            }
            else if(recipe.type().equals("immersivegeology:foundry_alloying"))
                helper.assertTrue(helper.getLevel().getRecipeManager().byKey(recipe.id()).isPresent(),
                        "The adopted IG Foundry alloy must load: " + recipe.id());
            else if(recipe.type().equals("immersivegeology:rotary_kiln")
                    && path.equals("calcination/decompose_metal_oxide_uranium_to_uraniumingot"))
            {
                Object value = helper.getLevel().getRecipeManager().byKey(recipe.id())
                        .orElseThrow().value();
                helper.assertTrue(outputOf(value).is(item("tfcm:metal/ingot/uranium").getItem())
                                && outputOf(value).getCount() == 1,
                        "The Rotary Kiln uranium calcination must output the TFCM uranium ingot");
                Object tungsten = helper.getLevel().getRecipeManager().byKey(ResourceLocation.parse(
                                "immersivegeology:calcination/synthesis_tungstencarbide"))
                        .orElseThrow().value();
                helper.assertTrue(outputOf(tungsten).is(
                                item("immersivegeology:ingot_tungsten_carbide").getItem()),
                        "An IG-specific carbide keeps its IG output");
            }
        }
        helper.assertTrue(adopted > 0, "The adopted IG Foundry casts must load");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID)
    public static void ig_metallurgy_datagen_output(GameTestHelper helper)
    {
        if(unavailable() || GameTestConfig.disabledMaterials())
        {
            helper.succeed();
            return;
        }
        int checked = 0;
        Set<String> expectedPaths = new HashSet<>();
        Map<String, byte[]> rerun = rerunMetallurgyDataGen();
        for(IGJarCatalog.Recipe recipe : IGJarCatalog.recipes())
        {
            String path = recipe.id().getPath();
            if(recipe.type().equals("immersivegeology:foundry"))
            {
                String file = path.substring(path.lastIndexOf('/') + 1);
                int separator = file.indexOf('_');
                String shape = file.substring(0, separator);
                String metal = file.substring(separator + 1);
                String fluid = TARGET_FLUIDS.get(metal);
                if(fluid == null)
                    fluid = sourceFluid(recipe.json());
                String output = expectedCastingItem(metal, shape, recipe.json());
                int amount = shape.equals("gear") ? 400 : 100;
                int count = shape.equals("rod") ? 2 : shape.equals("wire") ? 4 : 1;
                boolean forbidden = shape.equals("nugget") || shape.equals("storage")
                        || metal.equals("pig_iron") && !shape.equals("ingot");
                JsonObject generated = generatedJson(helper, recipe.id());
                expectedPaths.add(recipePath(recipe.id()));
                if(forbidden)
                {
                    assertDisabled(helper, recipe.id(), generated);
                    helper.assertTrue(helper.getLevel().getRecipeManager().byKey(recipe.id()).isEmpty(),
                            "A disabled IG cast must not load: " + recipe.id());
                    continue;
                }
                helper.assertTrue("immersivegeology:foundry".equals(
                                generated.get("type").getAsString()),
                        "DataGen must keep the IG Foundry type for " + recipe.id());
                JsonObject input = generated.getAsJsonObject("input");
                helper.assertTrue(input.get("amount").getAsInt() == amount
                                && input.get("fluid").getAsString().equals(fluid),
                        "DataGen input mismatch for " + recipe.id());
                JsonObject result = generated.getAsJsonObject("result");
                helper.assertTrue(result.get("id").getAsString().equals(output)
                                && result.get("count").getAsInt() == count,
                        "DataGen result mismatch for " + recipe.id());
                helper.assertTrue(generated.get("mold").getAsString().equals(
                                recipe.json().get("mold").getAsString()),
                        "DataGen must keep the IG mold for " + recipe.id());
                List<String> metals = targetNamespace(fluid).equals("tfcm")
                        ? List.of(targetMetal(fluid)) : List.of();
                assertConditions(helper, generated, recipe.id(), List.of(output), List.of(fluid),
                        metals, targetNamespace(fluid).equals("firmalife"));
                helper.assertTrue(helper.getLevel().getRecipeManager().byKey(recipe.id()).isPresent(),
                        "An adopted IG cast must load: " + recipe.id());
                checked++;
            }
            else if(recipe.type().equals("immersivegeology:bulk_blast_furnace"))
            {
                String melt = recipe.json().getAsJsonObject("melt").get("id").getAsString();
                String expected = TARGET_FLUIDS.getOrDefault(metalOf(melt), melt);
                List<String> fluids = new ArrayList<>();
                List<String> metals = new ArrayList<>();
                fluids.add(expected);
                if(targetNamespace(expected).equals("tfcm"))
                    metals.add(targetMetal(expected));
                JsonObject generated = generatedJson(helper, recipe.id());
                expectedPaths.add(recipePath(recipe.id()));
                JsonObject generatedMelt = generated.getAsJsonObject("melt");
                helper.assertTrue(generatedMelt.get("id").getAsString().equals(expected)
                                && generatedMelt.get("amount").getAsInt() == scaled(
                                recipe.json().getAsJsonObject("melt").get("amount").getAsInt()),
                        "DataGen liquid smelting mismatch for " + recipe.id());
                if(recipe.json().has("rich_melt"))
                {
                    String rich = recipe.json().getAsJsonObject("rich_melt").get("id").getAsString();
                    String richExpected = TARGET_FLUIDS.getOrDefault(metalOf(rich), rich);
                    fluids.add(richExpected);
                    if(targetNamespace(richExpected).equals("tfcm"))
                        metals.add(targetMetal(richExpected));
                    JsonObject generatedRich = generated.getAsJsonObject("rich_melt");
                    helper.assertTrue(generatedRich.get("id").getAsString().equals(richExpected)
                                    && generatedRich.get("amount").getAsInt() == 100,
                            "DataGen rich liquid smelting mismatch for " + recipe.id());
                }
                if(recipe.json().has("melt_input"))
                {
                    JsonObject source = recipe.json().getAsJsonObject("melt_input");
                    String inputMetal = source.has("tag")
                            ? ResourceLocation.parse(source.get("tag").getAsString()).getPath()
                            : metalOf(source.get("fluid").getAsString());
                    String input = TARGET_FLUIDS.get(inputMetal);
                    JsonObject generatedInput = generated.getAsJsonObject("melt_input");
                    if(input == null)
                    {
                        boolean unchanged = source.has("tag")
                                ? generatedInput.has("tag") && generatedInput.get("tag")
                                .getAsString().equals(source.get("tag").getAsString())
                                : generatedInput.has("fluid") && generatedInput.get("fluid")
                                .getAsString().equals(source.get("fluid").getAsString());
                        helper.assertTrue(unchanged,
                                "An unmapped liquid input must keep its source for " + recipe.id());
                    }
                    else
                    {
                        fluids.add(input);
                        if(targetNamespace(input).equals("tfcm"))
                            metals.add(targetMetal(input));
                        helper.assertTrue(generatedInput.get("fluid").getAsString().equals(input)
                                        && generatedInput.get("amount").getAsInt() == scaled(
                                        source.get("amount").getAsInt()),
                                "DataGen liquid input mismatch for " + recipe.id());
                    }
                }
                assertConditions(helper, generated, recipe.id(), List.of(), fluids, metals,
                        fluids.stream().anyMatch(fluid -> targetNamespace(fluid).equals("firmalife")));
                helper.assertTrue(helper.getLevel().getRecipeManager().byKey(recipe.id()).isPresent(),
                        "An adopted liquid smelting recipe must load: " + recipe.id());
                checked++;
            }
            else if(recipe.type().equals("immersivegeology:rotary_kiln")
                    && path.equals("calcination/decompose_metal_oxide_uranium_to_uraniumingot"))
            {
                JsonObject generated = generatedJson(helper, recipe.id());
                expectedPaths.add(recipePath(recipe.id()));
                helper.assertTrue("immersivegeology:rotary_kiln".equals(
                                generated.get("type").getAsString()),
                        "DataGen must keep the Rotary Kiln type for " + recipe.id());
                helper.assertTrue(generated.getAsJsonObject("result").get("id").getAsString()
                                .equals("tfcm:metal/ingot/uranium"),
                        "DataGen must map the uranium calcination result to TFCM");
                assertConditions(helper, generated, recipe.id(),
                        List.of("tfcm:metal/ingot/uranium"), List.of(), List.of("uranium"), false);
                checked++;
            }
        }
        for(AlloyExpectation alloy : ALLOYS)
        {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath("immersivegeology",
                    "foundry_alloying/" + alloy.name());
            JsonObject generated = generatedJson(helper, id);
            expectedPaths.add(recipePath(id));
            helper.assertTrue("immersivegeology:foundry_alloying".equals(
                            generated.get("type").getAsString()),
                    "DataGen must keep the Foundry alloy type for " + id);
            JsonArray inputs = generated.getAsJsonArray("inputs");
            helper.assertTrue(inputs.size() == alloy.inputs().size(),
                    "DataGen alloy input count mismatch for " + id);
            List<String> fluids = new ArrayList<>();
            List<String> metals = new ArrayList<>();
            for(int index = 0; index < alloy.inputs().size(); index++)
            {
                FluidAmount expected = alloy.inputs().get(index);
                JsonObject input = inputs.get(index).getAsJsonObject();
                helper.assertTrue(input.get("fluid").getAsString().equals(expected.fluid())
                                && input.get("amount").getAsInt() == expected.amount(),
                        "DataGen alloy input mismatch for " + id);
                fluids.add(expected.fluid());
                if(targetNamespace(expected.fluid()).equals("tfcm"))
                    metals.add(targetMetal(expected.fluid()));
            }
            JsonObject result = generated.getAsJsonObject("result");
            helper.assertTrue(result.get("id").getAsString().equals(alloy.output())
                            && result.get("amount").getAsInt() == alloy.outputAmount(),
                    "DataGen alloy output mismatch for " + id);
            fluids.add(alloy.output());
            if(targetNamespace(alloy.output()).equals("tfcm"))
                metals.add(targetMetal(alloy.output()));
            assertConditions(helper, generated, id, List.of(), fluids, metals,
                    fluids.stream().anyMatch(fluid -> targetNamespace(fluid).equals("firmalife")));

            Object loaded = helper.getLevel().getRecipeManager().byKey(id).orElseThrow().value();
            List<SizedFluidIngredient> actual = alloyInputs(loaded);
            helper.assertTrue(actual.size() == alloy.inputs().size()
                            && alloy.inputs().stream().allMatch(expected ->
                            amount(actual, expected.fluid()) == expected.amount())
                            && alloyOutput(loaded).is(fluid(alloy.output()).getFluid())
                            && alloyOutput(loaded).getAmount() == alloy.outputAmount(),
                    "The loaded Foundry alloy must match the chapter table: " + id);
            checked++;
        }
        expectedPaths.add("data/tfie/ig/metallurgy_skipped.json");
        helper.assertTrue(expectedPaths.equals(rerun.keySet()),
                "The DataGen rerun must emit exactly the expected IG metallurgy set, but was "
                        + rerun.keySet());
        for(Map.Entry<String, byte[]> entry : rerun.entrySet())
            helper.assertTrue(Arrays.equals(committedBytes(helper, entry.getKey()), entry.getValue()),
                    "Rerunning DataGen must reproduce the committed bytes of " + entry.getKey());
        for(String directory : List.of("data/immersivegeology/recipe/foundry",
                "data/immersivegeology/recipe/foundry_alloying",
                "data/immersivegeology/recipe/bulk_blast_furnace",
                "data/immersivegeology/recipe/calcination"))
            for(String resource : committedResources(directory))
                helper.assertTrue(expectedPaths.contains(resource),
                        "A stale generated file is absent from the DataGen rerun: " + resource);
        helper.assertTrue(checked > 0, "The IG metallurgy DataGen output must be checked");
        helper.succeed();
    }

    private static String recipePath(ResourceLocation id)
    {
        return "data/" + id.getNamespace() + "/recipe/" + id.getPath() + ".json";
    }

    private static byte[] committedBytes(GameTestHelper helper, String path)
    {
        try(InputStream stream = IGMetallurgyGameTests.class.getResourceAsStream("/" + path))
        {
            helper.assertTrue(stream != null, "Missing DataGen output " + path);
            return stream.readAllBytes();
        }
        catch(IOException exception)
        {
            throw new IllegalStateException("Unable to read the DataGen output " + path, exception);
        }
    }

    private static List<String> committedResources(String directory)
    {
        URL url = IGMetallurgyGameTests.class.getResource("/" + directory);
        if(url == null || !"file".equals(url.getProtocol()))
            return List.of();
        try(var paths = Files.list(Path.of(url.toURI())))
        {
            return paths.filter(path -> path.getFileName().toString().endsWith(".json"))
                    .map(path -> directory + "/" + path.getFileName())
                    .toList();
        }
        catch(IOException | java.net.URISyntaxException exception)
        {
            throw new IllegalStateException("Unable to list the DataGen output " + directory,
                    exception);
        }
    }

    /**
     * Runs the same provider the data generator registers, so a hand-edited or stale committed
     * file cannot agree with itself.
     */
    private static Map<String, byte[]> rerunMetallurgyDataGen()
    {
        Path folder;
        try
        {
            folder = Files.createTempDirectory("tfie-ig-datagen");
        }
        catch(IOException exception)
        {
            throw new IllegalStateException("Unable to create the DataGen rerun folder", exception);
        }
        try
        {
            Class<?> type = Class.forName("net.claustra01.tfie.data.ig.IGMetallurgyRecipes");
            DataProvider provider = (DataProvider)type.getConstructor(PackOutput.class)
                    .newInstance(new PackOutput(folder));
            Map<String, byte[]> written = new LinkedHashMap<>();
            provider.run((path, data, hashCode) -> written.put(
                    folder.relativize(path).toString().replace(File.separatorChar, '/'), data))
                    .join();
            return written;
        }
        catch(ReflectiveOperationException exception)
        {
            throw new IllegalStateException("Unable to rerun the IG metallurgy DataGen provider",
                    exception);
        }
        finally
        {
            folder.toFile().delete();
        }
    }

    private static JsonObject generatedJson(GameTestHelper helper, ResourceLocation id)
    {
        String path = "/data/" + id.getNamespace() + "/recipe/" + id.getPath() + ".json";
        try(InputStream stream = IGMetallurgyGameTests.class.getResourceAsStream(path))
        {
            helper.assertTrue(stream != null, "Missing DataGen output " + path);
            return JsonParser.parseReader(new java.io.InputStreamReader(stream, StandardCharsets.UTF_8))
                    .getAsJsonObject();
        }
        catch(IOException exception)
        {
            throw new IllegalStateException("Unable to read the DataGen output " + path, exception);
        }
    }

    private static void assertDisabled(GameTestHelper helper, ResourceLocation id,
            JsonObject generated)
    {
        helper.assertTrue("tfie:empty".equals(generated.get("type").getAsString()),
                "A forbidden IG cast must be written as tfie:empty: " + id);
        boolean never = false;
        for(JsonElement element : generated.getAsJsonArray("neoforge:conditions"))
            never |= "neoforge:false".equals(element.getAsJsonObject().get("type").getAsString());
        helper.assertTrue(never, "A disabled IG cast must use neoforge:false: " + id);
    }

    private static void assertConditions(GameTestHelper helper, JsonObject generated,
            ResourceLocation id, List<String> items, List<String> fluids, List<String> metals,
            boolean firmalife)
    {
        List<String> expected = new ArrayList<>();
        expected.add("logged:" + id);
        expected.add("mod:immersivegeology");
        if(firmalife)
            expected.add("mod:firmalife");
        for(String item : items)
            expected.add("item:" + item);
        for(String fluid : fluids)
            expected.add("fluid:" + fluid);
        for(String metal : metals)
            expected.add("metal:" + metal.toUpperCase(Locale.ROOT));
        List<String> actual = conditionKeys(generated);
        helper.assertTrue(expected.equals(actual), "The generated conditions for " + id
                + " must be " + expected + " but were " + actual);
    }

    private static List<String> conditionKeys(JsonObject generated)
    {
        List<String> keys = new ArrayList<>();
        if(!generated.has("neoforge:conditions"))
            return keys;
        for(JsonElement element : generated.getAsJsonArray("neoforge:conditions"))
        {
            JsonObject condition = element.getAsJsonObject();
            if(!"tfie:logged_recipe".equals(condition.get("type").getAsString()))
                continue;
            keys.add("logged:" + condition.get("recipe").getAsString());
            for(JsonElement nested : condition.getAsJsonArray("conditions"))
            {
                JsonObject entry = nested.getAsJsonObject();
                switch(entry.get("type").getAsString())
                {
                    case "neoforge:mod_loaded" ->
                            keys.add("mod:" + entry.get("modid").getAsString());
                    case "neoforge:item_exists" ->
                            keys.add("item:" + entry.get("item").getAsString());
                    case "tfie:fluid_exists" ->
                            keys.add("fluid:" + entry.get("fluid").getAsString());
                    case "tfcm:metal_enabled" ->
                            keys.add("metal:" + entry.get("metal").getAsString());
                    default -> keys.add(entry.get("type").getAsString());
                }
            }
        }
        return keys;
    }

    private static int scaled(int igAmount)
    {
        return Math.max(1, Math.round(igAmount * 100.0F / 144.0F));
    }

    private static String targetMetal(String fluid)
    {
        return fluid.substring(fluid.lastIndexOf('/') + 1);
    }

    private static String targetNamespace(String fluid)
    {
        return fluid.substring(0, fluid.indexOf(':'));
    }

    private static String sourceFluid(JsonObject source)
    {
        JsonObject input = source.getAsJsonObject("input");
        if(input == null)
            return null;
        if(input.has("tag"))
            return "immersivegeology:fluid_" + ResourceLocation.parse(
                    input.get("tag").getAsString()).getPath();
        if(input.has("fluid"))
            return "immersivegeology:fluid_" + metalOf(input.get("fluid").getAsString());
        return null;
    }

    private static String expectedCastingItem(String metal, String shape, JsonObject source)
    {
        String fluid = TARGET_FLUIDS.get(metal);
        if(fluid == null)
        {
            JsonObject result = source.getAsJsonObject("result");
            return result == null || !result.has("id") ? null : result.get("id").getAsString();
        }
        String namespace = fluid.substring(0, fluid.indexOf(':'));
        String target = fluid.substring(fluid.lastIndexOf('/') + 1);
        String itemNamespace = shape.equals("ingot") || shape.equals("rod") ? namespace : "tfcm";
        return itemNamespace + ":metal/" + shape + "/" + target;
    }

    private static String metalOf(String fluidId)
    {
        String path = ResourceLocation.parse(fluidId).getPath();
        return path.startsWith("fluid_") ? path.substring("fluid_".length()) : path;
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID)
    public static void ig_liquid_smelting_mapping(GameTestHelper helper)
    {
        if(unavailable() || GameTestConfig.disabledMaterials())
        {
            helper.succeed();
            return;
        }
        Object hematite = bulkRecipe(helper, IGMachineGameTests.firstInTag("c:crushed_ore/hematite"));
        helper.assertTrue(hematite != null, "The hematite liquid smelting recipe must load");
        helper.assertTrue(fluidOf(hematite, "meltPerUnit").is(
                        fluid("tfc:metal/wrought_iron").getFluid())
                        && fluidOf(hematite, "meltPerUnit").getAmount() == 100,
                "Hematite must melt to 100 mB tfc:metal/wrought_iron");
        helper.assertTrue(fluidOf(hematite, "richMelt").is(fluid("tfc:metal/pig_iron").getFluid())
                        && fluidOf(hematite, "richMelt").getAmount() == 100,
                "The rich hematite regime must melt to the 100 mB Pig Iron amount");
        float min = floatField(hematite, "minYield");
        float max = floatField(hematite, "maxYield");
        helper.assertTrue(min == 0.2F && max == 0.9F
                        && Math.round(100 * metalFraction(hematite, 0.0F)) == 20
                        && Math.round(100 * metalFraction(hematite, 1.0F)) == 90,
                "The IG yield range must be preserved and applied to the 100 mB basis");
        helper.assertTrue(intMethod(hematite, "getTotalProcessTime") == 140
                        && intMethod(hematite, "getHeatRequired") == 0
                        && intMethod(hematite, "getTotalProcessEnergy") == 0,
                "The hematite liquid smelting time, heat and energy must be preserved");

        Object tin = bulkRecipe(helper, IGMachineGameTests.firstInTag("c:crushed_ore/cassiterite"));
        helper.assertTrue(tin != null && fluidOf(tin, "meltPerUnit").is(
                        fluid("tfc:metal/tin").getFluid())
                        && fluidOf(tin, "meltPerUnit").getAmount() == 100,
                "Tin must use the existing TFC tin fluid on the 100 mB basis");

        Object chromium = bulkRecipe(helper, IGMachineGameTests.firstInTag("c:oxide_pellet/chromium"));
        helper.assertTrue(chromium != null && fluidOf(chromium, "meltPerUnit").is(
                        fluid("firmalife:metal/chromium").getFluid())
                        && fluidOf(chromium, "meltPerUnit").getAmount() == 100
                        && intMethod(chromium, "getTotalProcessTime") == 164
                        && intMethod(chromium, "getHeatRequired") == 72,
                "Chromium must use the existing FirmaLife chromium fluid on the 100 mB basis");

        Object refining = refiningRecipe(helper, fluid("tfc:metal/pig_iron", 100));
        helper.assertTrue(refining != null && fluidOf(refining, "meltPerUnit").is(
                        fluid("tfc:metal/steel").getFluid())
                        && fluidOf(refining, "meltPerUnit").getAmount() == 100
                        && intMethod(refining, "getTotalProcessTime") == 320
                        && intMethod(refining, "getHeatRequired") == 150,
                "Pig Iron to Steel must stay a 100 mB tfc:metal/pig_iron to tfc:metal/steel process");
        SizedFluidIngredient input = (SizedFluidIngredient)field(refining, "meltInput");
        helper.assertTrue(input != null && input.ingredient().test(fluid("tfc:metal/pig_iron"))
                        && input.amount() == 100,
                "The Pig Iron to Steel input must accept 100 mB tfc:metal/pig_iron");

        helper.assertTrue(helper.getLevel().getRecipeManager()
                        .byKey(ResourceLocation.parse(
                                "immersivegeology:bulk_blast_furnace/hematite_to_molten_iron"))
                        .isPresent(),
                "The liquid smelting override must keep the original IG recipe ID");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID, timeoutTicks = 2200,
            batch = "tfie_ig_metallurgy_smelting")
    public static void ig_liquid_smelting_process(GameTestHelper helper)
    {
        if(unavailable() || GameTestConfig.disabledMaterials())
        {
            helper.succeed();
            return;
        }
        IGMachineGameTests.FormedMachine<?> furnace = IGMachineGameTests.formIg(helper,
                "bulk_blast_furnace", new BlockPos(1, 2, 1));
        IItemHandlerModifiable inventory = (IItemHandlerModifiable)invoke(furnace.state(),
                "getInventory");
        FluidTank tank = (FluidTank)invoke(furnace.state(), "getMetalTank");
        Object hematite = bulkRecipe(helper, IGMachineGameTests.firstInTag("c:crushed_ore/hematite"));

        // Rich regime: 8 ore with 10 coke reaches the 1.25 rich ratio, so the same recipe melts
        // to Pig Iron instead of Wrought Iron.
        inventory.setStackInSlot(0, stack("c:crushed_ore/hematite", 8));
        inventory.setStackInSlot(1, cokeStack(10));
        inventory.setStackInSlot(2, stack("c:metal_oxide/calcium", 2));
        setFloat(furnace.state(), "heat", 85.0F);
        for(int tick = 0; tick < 900; tick++)
            furnace.helper().tickServer();
        float richQuality = (float)invoke(furnace.state(), "getQuality");
        int expectedPigIron = Math.round(8 * fluidOf(hematite, "richMelt").getAmount()
                * metalFraction(hematite, richQuality));
        helper.assertTrue(tank.getFluid().is(fluid("tfc:metal/pig_iron").getFluid())
                        && tank.getFluidAmount() == expectedPigIron,
                "The rich hematite regime must produce the yield-scaled Pig Iron (expected "
                        + expectedPigIron + " mB, got " + tank.getFluidAmount() + ")");
        FluidStack pigIron = tank.drain(100, IFluidHandler.FluidAction.EXECUTE);
        helper.assertTrue(pigIron.getAmount() == 100 && pigIron.is(
                        fluid("tfc:metal/pig_iron").getFluid()),
                "The rich smelting result must be transferable to the Foundry");

        // The remaining Pig Iron is refined into Steel through the real process.
        int remainingPigIron = expectedPigIron - 100;
        for(int slot = 0; slot < inventory.getSlots(); slot++)
            inventory.setStackInSlot(slot, ItemStack.EMPTY);
        inventory.setStackInSlot(0, cokeStack(11));
        inventory.setStackInSlot(1, stack("c:metal_oxide/calcium", 4));
        setFloat(furnace.state(), "heat", 150.0F);
        for(int tick = 0; tick < 900; tick++)
            furnace.helper().tickServer();
        Object refining = refiningRecipe(helper, fluid("tfc:metal/pig_iron", 100));
        float refiningQuality = (float)invoke(furnace.state(), "getQuality");
        int expectedSteel = Math.round(remainingPigIron * metalFraction(refining, refiningQuality));
        helper.assertTrue(tank.getFluid().is(fluid("tfc:metal/steel").getFluid())
                        && tank.getFluidAmount() == expectedSteel,
                "Pig Iron to Steel must keep the 100 mB basis and yield (expected " + expectedSteel
                        + " mB, got " + tank.getFluidAmount() + ")");
        FluidStack steel = tank.drain(100, IFluidHandler.FluidAction.EXECUTE);
        helper.assertTrue(steel.getAmount() == 100 && steel.is(fluid("tfc:metal/steel").getFluid()),
                "The refined Steel must be transferable to the Foundry");
        IGMachineGameTests.clearArea(helper, furnace.origin(), furnace.size());

        Foundry foundry = formFoundry(helper);
        ResourceLocation mold = ResourceLocation.parse("immersivegeology:mold_ingot_graphite");
        castFluid(helper, foundry, pigIron, mold, item("tfc:metal/ingot/pig_iron"), 1);
        reset(foundry);
        castFluid(helper, foundry, steel, mold, item("tfc:metal/ingot/steel"), 1);
        IGMachineGameTests.clearArea(helper, foundry.origin(), foundry.size());
        helper.succeed();
    }

    private static ItemStack cokeStack(int count)
    {
        ItemStack coke = item("immersiveengineering:coal_coke");
        coke.setCount(count);
        return coke;
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID, timeoutTicks = 600,
            batch = "tfie_ig_metallurgy")
    public static void ig_casting_matrix(GameTestHelper helper)
    {
        if(unavailable() || GameTestConfig.disabledMaterials())
        {
            helper.succeed();
            return;
        }
        ResourceLocation ingot = ResourceLocation.parse("immersivegeology:mold_ingot_graphite");
        ResourceLocation plate = ResourceLocation.parse("immersivegeology:mold_plate_graphite");
        ResourceLocation rod = ResourceLocation.parse("immersivegeology:mold_rod_graphite");
        ResourceLocation wire = ResourceLocation.parse("immersivegeology:mold_wire_graphite");
        ResourceLocation gear = ResourceLocation.parse("immersivegeology:mold_gear_graphite");
        assertCast(helper, ingot, 100, "tfc:metal/copper", "tfc:metal/ingot/copper", 1);
        assertCast(helper, plate, 100, "tfc:metal/copper", "tfcm:metal/plate/copper", 1);
        assertCast(helper, rod, 100, "tfc:metal/copper", "tfc:metal/rod/copper", 2);
        assertCast(helper, wire, 100, "tfc:metal/copper", "tfcm:metal/wire/copper", 4);
        assertCast(helper, gear, 400, "tfc:metal/copper", "tfcm:metal/gear/copper", 1);

        Foundry foundry = formFoundry(helper);
        castInsufficient(helper, foundry, "tfc:metal/copper", 99, ingot);
        reset(foundry);
        castInsufficient(helper, foundry, "tfc:metal/copper", 99, plate);
        reset(foundry);
        castInsufficient(helper, foundry, "tfc:metal/copper", 99, wire);
        reset(foundry);
        castInsufficient(helper, foundry, "tfc:metal/copper", 399, gear);
        reset(foundry);
        cast(helper, foundry, "tfc:metal/copper", 100, ingot, item("tfc:metal/ingot/copper"), 1);
        reset(foundry);
        cast(helper, foundry, "tfc:metal/copper", 100, plate, item("tfcm:metal/plate/copper"), 1);
        reset(foundry);
        cast(helper, foundry, "tfc:metal/copper", 100, rod, item("tfc:metal/rod/copper"), 2);
        reset(foundry);
        cast(helper, foundry, "tfc:metal/copper", 100, wire, item("tfcm:metal/wire/copper"), 4);
        reset(foundry);
        cast(helper, foundry, "tfc:metal/copper", 400, gear, item("tfcm:metal/gear/copper"), 1);
        reset(foundry);
        cast(helper, foundry, "tfc:metal/tin", 100, ingot, item("tfc:metal/ingot/tin"), 1);
        IGMachineGameTests.clearArea(helper, foundry.origin(), foundry.size());
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID, timeoutTicks = 400,
            batch = "tfie_ig_metallurgy")
    public static void ig_iron_and_pig_iron(GameTestHelper helper)
    {
        if(unavailable())
        {
            helper.succeed();
            return;
        }
        ResourceLocation ingot = ResourceLocation.parse("immersivegeology:mold_ingot_graphite");
        Object iron = foundryRecipe(helper, fluid("tfc:metal/wrought_iron", 100), item(ingot));
        helper.assertTrue(iron != null && outputOf(iron).is(item("tfc:metal/ingot/wrought_iron").getItem())
                        && outputOf(iron).getCount() == 1,
                "Ordinary molten iron must cast the Wrought Iron ingot");
        helper.assertTrue(foundryRecipe(helper, fluid("tfc:metal/cast_iron", 100), item(ingot)) == null,
                "Ordinary iron casting must not accept Cast Iron");
        Object pig = foundryRecipe(helper, fluid("tfc:metal/pig_iron", 100), item(ingot));
        helper.assertTrue(pig != null && outputOf(pig).is(item("tfc:metal/ingot/pig_iron").getItem())
                        && outputOf(pig).getCount() == 1,
                "Pig Iron must cast one TFC Pig Iron Ingot from 100 mB");
        helper.assertTrue(foundryRecipe(helper, fluid("tfc:metal/pig_iron", 100),
                        item("immersivegeology:mold_plate_graphite")) == null,
                "Pig Iron must not cast an ordinary iron plate");
        helper.assertTrue(helper.getLevel().getRecipeManager().byKey(
                        ResourceLocation.parse("immersivegeology:foundry/plate_pig_iron")).isEmpty(),
                "The Pig Iron plate cast must be disabled");
        Object refining = refiningRecipe(helper, fluid("tfc:metal/pig_iron", 100));
        helper.assertTrue(refining != null && fluidOf(refining, "meltPerUnit").is(
                        fluid("tfc:metal/steel").getFluid()),
                "Pig Iron to Steel liquid smelting must remain");

        Object hastelloy = helper.getLevel().getRecipeManager()
                .byKey(ResourceLocation.parse(
                        "immersivegeology:foundry_alloying/hastelloy")).orElseThrow().value();
        List<SizedFluidIngredient> inputs = alloyInputs(hastelloy);
        helper.assertTrue(inputs.stream().anyMatch(input ->
                                input.amount() == 1 && input.ingredient().test(fluid("tfc:metal/wrought_iron"))),
                "The Hastelloy alloy input must use Wrought Iron");
        helper.assertTrue(inputs.stream().noneMatch(input ->
                        input.ingredient().test(fluid("tfc:metal/cast_iron"))),
                "The Hastelloy alloy input must not accept Cast Iron");

        if(!GameTestConfig.disabledMaterials())
        {
            Foundry foundry = formFoundry(helper);
            cast(helper, foundry, "tfc:metal/pig_iron", 100, ingot,
                    item("tfc:metal/ingot/pig_iron"), 1);
            IGMachineGameTests.clearArea(helper, foundry.origin(), foundry.size());
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID, timeoutTicks = 600,
            batch = "tfie_ig_metallurgy")
    public static void ig_forbidden_casts_and_reload(GameTestHelper helper)
    {
        if(unavailable())
        {
            helper.succeed();
            return;
        }
        assertForbidden(helper);
        helper.assertTrue(BuiltInRegistries.ITEM.containsKey(
                        ResourceLocation.parse("immersivegeology:nugget_tungsten_carbide")),
                "Disabling the nugget casts must keep the IG nugget item registration");
        helper.assertTrue(helper.getLevel().getRecipeManager().byKey(ResourceLocation.parse(
                        "immersivegeology:crafting/titanium_get_ingots_from_block")).isPresent(),
                "Disabling the storage block casts must keep the unrelated storage conversion");
        helper.assertTrue(foundryRecipe(helper, fluid("immersivegeology:fluid_copper", 100),
                        item("immersivegeology:mold_ingot_graphite")) == null,
                "The old IG fluid must not be accepted after the same-ID override");

        MinecraftServer server = helper.getLevel().getServer();
        List<String> packs = List.copyOf(server.getPackRepository().getSelectedIds());
        whenDone(helper, server.reloadResources(packs), () ->
        {
            assertForbidden(helper);
            helper.assertTrue(helper.getLevel().getRecipeManager()
                            .byKey(ResourceLocation.parse(
                                    "immersivegeology:foundry/ingot_copper")).isPresent(),
                    "The override must survive a reload");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID, timeoutTicks = 600,
            batch = "tfie_ig_metallurgy")
    public static void ig_foundry_alloys(GameTestHelper helper)
    {
        if(unavailable())
        {
            helper.succeed();
            return;
        }
        Object bronze = helper.getLevel().getRecipeManager()
                .byKey(ResourceLocation.parse(
                        "immersivegeology:foundry_alloying/bronze")).orElseThrow().value();
        List<SizedFluidIngredient> bronzeInputs = alloyInputs(bronze);
        helper.assertTrue(bronzeInputs.size() == 2
                        && amount(bronzeInputs, "tfc:metal/copper") == 9
                        && amount(bronzeInputs, "tfc:metal/tin") == 1
                        && alloyOutput(bronze).is(fluid("tfc:metal/bronze").getFluid())
                        && alloyOutput(bronze).getAmount() == 10,
                "Bronze must use the Copper 9 plus Tin 1 to Bronze 10 unit batch");
        Object hastelloy = helper.getLevel().getRecipeManager()
                .byKey(ResourceLocation.parse(
                        "immersivegeology:foundry_alloying/hastelloy")).orElseThrow().value();
        List<SizedFluidIngredient> hastelloyInputs = alloyInputs(hastelloy);
        helper.assertTrue(hastelloyInputs.size() == 5
                        && amount(hastelloyInputs, "tfc:metal/nickel") == 7
                        && amount(hastelloyInputs, "firmalife:metal/chromium") == 3
                        && amount(hastelloyInputs, "tfcm:metal/molybdenum") == 2
                        && amount(hastelloyInputs, "tfc:metal/wrought_iron") == 1
                        && amount(hastelloyInputs, "tfcm:metal/tungsten") == 1
                        && alloyOutput(hastelloy).is(fluid("tfcm:metal/hastelloy").getFluid())
                        && alloyOutput(hastelloy).getAmount() == 14,
                "Hastelloy must keep the 7/3/2/1/1 to 14 unit batch");
        Object stainless = helper.getLevel().getRecipeManager()
                .byKey(ResourceLocation.parse(
                        "immersivegeology:foundry_alloying/stainless_steel")).orElseThrow().value();
        List<SizedFluidIngredient> stainlessInputs = alloyInputs(stainless);
        helper.assertTrue(stainlessInputs.size() == 3
                        && amount(stainlessInputs, "tfc:metal/steel") == 5
                        && amount(stainlessInputs, "firmalife:metal/chromium") == 2
                        && amount(stainlessInputs, "tfc:metal/nickel") == 1
                        && alloyOutput(stainless).is(
                                fluid("firmalife:metal/stainless_steel").getFluid())
                        && alloyOutput(stainless).getAmount() == 8,
                "Stainless Steel must use the 5/2/1 to 8 unit batch");

        if(GameTestConfig.disabledMaterials())
        {
            helper.succeed();
            return;
        }
        // Running the unit batches through the Foundry also proves that no Arc Blueprint or
        // catalyst is required by the IG device.
        Foundry foundry = formFoundry(helper);
        alloy(helper, foundry, Map.of("tfc:metal/copper", 9, "tfc:metal/tin", 1),
                "tfc:metal/bronze", 10);
        reset(foundry);
        alloy(helper, foundry, Map.of("tfc:metal/copper", 18, "tfc:metal/tin", 2),
                "tfc:metal/bronze", 20);
        reset(foundry);
        alloy(helper, foundry, Map.of("tfc:metal/copper", 9), "tfc:metal/bronze", 0);
        reset(foundry);
        alloy(helper, foundry, Map.of("tfc:metal/copper", 5, "tfc:metal/tin", 1),
                "tfc:metal/bronze", 0);
        reset(foundry);
        alloy(helper, foundry, Map.of(
                        "tfc:metal/nickel", 7,
                        "firmalife:metal/chromium", 3,
                        "tfcm:metal/molybdenum", 2,
                        "tfc:metal/wrought_iron", 1,
                        "tfcm:metal/tungsten", 1),
                "tfcm:metal/hastelloy", 14);
        reset(foundry);
        alloy(helper, foundry, Map.of(
                        "tfc:metal/steel", 5,
                        "firmalife:metal/chromium", 2,
                        "tfc:metal/nickel", 1),
                "firmalife:metal/stainless_steel", 8);
        reset(foundry);
        alloy(helper, foundry, Map.of(
                        "tfc:metal/nickel", 14,
                        "firmalife:metal/chromium", 6,
                        "tfcm:metal/molybdenum", 4,
                        "tfc:metal/wrought_iron", 2,
                        "tfcm:metal/tungsten", 2),
                "tfcm:metal/hastelloy", 28);
        reset(foundry);
        alloy(helper, foundry, Map.of(
                        "tfc:metal/steel", 10,
                        "firmalife:metal/chromium", 4,
                        "tfc:metal/nickel", 2),
                "firmalife:metal/stainless_steel", 16);
        IGMachineGameTests.clearArea(helper, foundry.origin(), foundry.size());
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID, timeoutTicks = 800,
            batch = "tfie_ig_metallurgy_datapack")
    public static void ig_metallurgy_datapack_values(GameTestHelper helper)
    {
        if(unavailable())
        {
            helper.succeed();
            return;
        }
        MinecraftServer server = helper.getLevel().getServer();
        List<String> originalPacks = List.copyOf(server.getPackRepository().getSelectedIds());
        Path pack = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.DATAPACK_DIR)
                .resolve("tfie-gametest-ig-metallurgy");
        writeMetallurgyPack(pack);
        server.getPackRepository().reload();
        String packId = server.getPackRepository().getAvailableIds().stream()
                .filter(value -> value.contains("tfie-gametest-ig-metallurgy"))
                .findFirst().orElseThrow();
        List<String> packs = new ArrayList<>(originalPacks);
        packs.add(packId);
        whenDone(helper, server.reloadResources(packs), () ->
        {
            Object recipe = foundryRecipe(helper, fluid("tfc:metal/copper", 250),
                    item("immersivegeology:mold_ingot_graphite"));
            helper.assertTrue(recipe != null
                            && ((SizedFluidIngredient)field(recipe, "fluidIn")).amount() == 250
                            && outputOf(recipe).is(item("tfc:metal/ingot/copper").getItem())
                            && outputOf(recipe).getCount() == 3,
                    "The higher-priority datapack must replace the copper cast values");
            helper.assertTrue(helper.getLevel().getRecipeManager().byKey(ResourceLocation.parse(
                            "tfie_gametest_control:foundry/ingot_copper")).isPresent(),
                    "A same-path recipe in another namespace must survive the reload");
            Foundry foundry = formFoundry(helper);
            cast(helper, foundry, "tfc:metal/copper", 250,
                    ResourceLocation.parse("immersivegeology:mold_ingot_graphite"),
                    item("tfc:metal/ingot/copper"), 3);
            IGMachineGameTests.clearArea(helper, foundry.origin(), foundry.size());
            deletePack(pack);
            server.getPackRepository().reload();
            whenDone(helper, server.reloadResources(originalPacks), helper::succeed);
        });
    }

    private static void writeMetallurgyPack(Path pack)
    {
        try
        {
            Files.createDirectories(pack.resolve("data/immersivegeology/recipe/foundry"));
            Files.createDirectories(pack.resolve("data/tfie_gametest_control/recipe/foundry"));
            Files.writeString(pack.resolve("pack.mcmeta"),
                    "{\"pack\":{\"pack_format\":48,\"description\":\"TFIE GameTest IG metallurgy\"}}",
                    StandardCharsets.UTF_8);
            Files.writeString(pack.resolve(
                            "data/immersivegeology/recipe/foundry/ingot_copper.json"),
                    """
                    {"type":"immersivegeology:foundry","energy":1152,
                    "input":{"amount":250,"fluid":"tfc:metal/copper"},
                    "mold":"immersivegeology:mold_ingot_graphite",
                    "result":{"count":3,"id":"tfc:metal/ingot/copper"},"time":3}
                    """, StandardCharsets.UTF_8);
            Files.writeString(pack.resolve(
                            "data/tfie_gametest_control/recipe/foundry/ingot_copper.json"),
                    """
                    {"type":"immersivegeology:foundry","energy":1152,
                    "input":{"amount":100,"fluid":"tfc:metal/bismuth"},
                    "mold":"immersivegeology:mold_ingot_graphite",
                    "result":{"count":1,"id":"tfc:metal/ingot/bismuth"},"time":3}
                    """, StandardCharsets.UTF_8);
        }
        catch(java.io.IOException exception)
        {
            throw new IllegalStateException("Could not write the IG metallurgy GameTest pack",
                    exception);
        }
    }

    private static void deletePack(Path pack)
    {
        try(var paths = Files.walk(pack))
        {
            for(Path path : paths.sorted(java.util.Comparator.reverseOrder()).toList())
                Files.deleteIfExists(path);
        }
        catch(java.io.IOException exception)
        {
            throw new IllegalStateException("Could not remove the IG metallurgy GameTest pack",
                    exception);
        }
    }

    private static boolean disabledMaterial(String metal)
    {
        return GameTestConfig.disabledMaterials() && metal.equals("titanium");
    }

    private static void assertCast(GameTestHelper helper, ResourceLocation mold, int amount,
            String fluidId, String itemId, int count)
    {
        Object recipe = foundryRecipe(helper, fluid(fluidId, amount), item(mold));
        helper.assertTrue(recipe != null, "The " + itemId + " cast must load");
        SizedFluidIngredient input = (SizedFluidIngredient)field(recipe, "fluidIn");
        helper.assertTrue(input.amount() == amount
                        && item(recipe) == item(mold).getItem()
                        && outputOf(recipe).is(item(itemId).getItem())
                        && outputOf(recipe).getCount() == count,
                "The " + itemId + " cast must use " + amount + " mB and output " + count
                        + " (actual " + input.amount() + " mB, " + outputOf(recipe) + ")");
        helper.assertTrue(((Item)field(recipe, "mold")) == item(mold).getItem(),
                "The " + itemId + " cast must keep the IG mold");
    }

    private static void assertForbidden(GameTestHelper helper)
    {
        for(IGJarCatalog.Recipe recipe : IGJarCatalog.recipes())
        {
            if(!recipe.type().equals("immersivegeology:foundry"))
                continue;
            String file = recipe.id().getPath().substring(recipe.id().getPath().lastIndexOf('/') + 1);
            String shape = file.substring(0, file.indexOf('_'));
            String metal = file.substring(file.indexOf('_') + 1);
            if(shape.equals("nugget") || shape.equals("storage")
                    || metal.equals("pig_iron") && !shape.equals("ingot"))
                helper.assertTrue(helper.getLevel().getRecipeManager().byKey(recipe.id()).isEmpty(),
                        "The forbidden IG cast must stay disabled: " + recipe.id());
        }
    }

    private static Object foundryRecipe(GameTestHelper helper, FluidStack fluid, ItemStack mold)
    {
        try
        {
            Class<?> type = Class.forName(
                    "com.igteam.immersivegeology.common.block.multiblocks.recipe.FoundryRecipe");
            return type.getMethod("findRecipe", Level.class, FluidStack.class, ItemStack.class)
                    .invoke(null, helper.getLevel(), fluid, mold);
        }
        catch(ReflectiveOperationException exception)
        {
            throw new IllegalStateException("Unable to read the IG Foundry recipe", exception);
        }
    }

    private static Object bulkRecipe(GameTestHelper helper, ItemStack input)
    {
        try
        {
            Class<?> type = Class.forName(
                    "com.igteam.immersivegeology.common.block.multiblocks.recipe.BulkBlastFurnaceRecipe");
            return type.getMethod("findRecipe", Level.class, ItemStack.class)
                    .invoke(null, helper.getLevel(), input);
        }
        catch(ReflectiveOperationException exception)
        {
            throw new IllegalStateException("Unable to read the IG Bulk Blast Furnace recipe", exception);
        }
    }

    private static Object refiningRecipe(GameTestHelper helper, FluidStack input)
    {
        try
        {
            Class<?> type = Class.forName(
                    "com.igteam.immersivegeology.common.block.multiblocks.recipe.BulkBlastFurnaceRecipe");
            return type.getMethod("findRefiningRecipe", Level.class, FluidStack.class)
                    .invoke(null, helper.getLevel(), input);
        }
        catch(ReflectiveOperationException exception)
        {
            throw new IllegalStateException("Unable to read the IG refining recipe", exception);
        }
    }

    private static FluidStack fluidOf(Object recipe, String field)
    {
        return (FluidStack)field(recipe, field);
    }

    private static float floatField(Object recipe, String field)
    {
        try
        {
            return recipe.getClass().getField(field).getFloat(recipe);
        }
        catch(ReflectiveOperationException exception)
        {
            throw new IllegalStateException("Unable to read " + field, exception);
        }
    }

    private static float metalFraction(Object recipe, float quality)
    {
        try
        {
            return (float)recipe.getClass().getMethod("metalFraction", float.class)
                    .invoke(recipe, quality);
        }
        catch(ReflectiveOperationException exception)
        {
            throw new IllegalStateException("Unable to read the IG metal fraction", exception);
        }
    }

    private static int intMethod(Object recipe, String method)
    {
        try
        {
            return (int)recipe.getClass().getMethod(method).invoke(recipe);
        }
        catch(ReflectiveOperationException exception)
        {
            throw new IllegalStateException("Unable to read " + method, exception);
        }
    }

    @SuppressWarnings("unchecked")
    private static List<SizedFluidIngredient> alloyInputs(Object recipe)
    {
        return (List<SizedFluidIngredient>)field(recipe, "alloyInputs");
    }

    private static int amount(List<SizedFluidIngredient> inputs, String fluid)
    {
        return inputs.stream().filter(input -> input.ingredient().test(fluid(fluid)))
                .mapToInt(SizedFluidIngredient::amount).findFirst().orElse(0);
    }

    private static FluidStack alloyOutput(Object recipe)
    {
        return (FluidStack)field(recipe, "alloyOutput");
    }

    private static TagOutput tagOutput(Object recipe)
    {
        return (TagOutput)field(recipe, "itemOutput");
    }

    private static ItemStack outputOf(Object recipe)
    {
        return tagOutput(recipe).get();
    }

    private static Item item(Object recipe)
    {
        return (Item)field(recipe, "mold");
    }

    private static Object field(Object target, String name)
    {
        try
        {
            Field field = target.getClass().getField(name);
            return field.get(target);
        }
        catch(ReflectiveOperationException exception)
        {
            throw new IllegalStateException("Unable to read " + name + " from " + target.getClass(),
                    exception);
        }
    }

    private static void setFloat(Object target, String name, float value)
    {
        try
        {
            Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            field.setFloat(target, value);
        }
        catch(ReflectiveOperationException exception)
        {
            throw new IllegalStateException("Unable to write " + name + " on " + target.getClass(),
                    exception);
        }
    }

    private static Object invoke(Object target, String method)
    {
        try
        {
            return target.getClass().getMethod(method).invoke(target);
        }
        catch(ReflectiveOperationException exception)
        {
            throw new IllegalStateException("Unable to invoke " + method + " on " + target.getClass(),
                    exception);
        }
    }

    private static ItemStack stack(String tag, int count)
    {
        ItemStack stack = IGMachineGameTests.firstInTag(tag);
        stack.setCount(count);
        return stack;
    }

    private static Foundry formFoundry(GameTestHelper helper)
    {
        IGMachineGameTests.FormedMachine<?> machine = IGMachineGameTests.formIg(helper, "foundry",
                new BlockPos(1, 2, 1));
        return new Foundry((IMultiblockBEHelperMaster<?>)machine.helper(), machine.state(),
                machine.origin(), machine.size());
    }

    private static void cast(GameTestHelper helper, Foundry foundry, String fluidId, int amount,
            ResourceLocation mold, ItemStack expected, int count)
    {
        castFluid(helper, foundry, fluid(fluidId, amount), mold, expected, count);
    }

    private static void castFluid(GameTestHelper helper, Foundry foundry, FluidStack fluid,
            ResourceLocation mold, ItemStack expected, int count)
    {
        IItemHandlerModifiable inventory = inventory(foundry);
        inventory.setStackInSlot(constant("MOLD_SLOT"), item(mold));
        tanks(foundry)[0].fill(fluid.copy(), IFluidHandler.FluidAction.EXECUTE);
        energy(foundry).receiveEnergy(Integer.MAX_VALUE, false);
        for(int tick = 0; tick < 20; tick++)
            foundry.helper().tickServer();
        ItemStack output = inventory.getStackInSlot(constant("FIRST_OUTPUT_SLOT"));
        helper.assertTrue(output.is(expected.getItem()) && output.getCount() == count
                        && HeatCapability.getTemperature(output) == 0,
                "The IG Foundry must cast " + count + " " + expected + " from " + fluid.getAmount()
                        + " mB " + fluid.getFluid());
    }

    private static void castInsufficient(GameTestHelper helper, Foundry foundry, String fluidId,
            int amount, ResourceLocation mold)
    {
        IItemHandlerModifiable inventory = inventory(foundry);
        inventory.setStackInSlot(constant("MOLD_SLOT"), item(mold));
        FluidTank[] tanks = tanks(foundry);
        tanks[0].fill(fluid(fluidId, amount), IFluidHandler.FluidAction.EXECUTE);
        energy(foundry).receiveEnergy(Integer.MAX_VALUE, false);
        for(int tick = 0; tick < 20; tick++)
            foundry.helper().tickServer();
        helper.assertTrue(inventory.getStackInSlot(constant("FIRST_OUTPUT_SLOT")).isEmpty()
                        && tanks[0].getFluidAmount() == amount,
                "A cast must not start with less than the required " + amount + " mB");
    }

    private static void alloy(GameTestHelper helper, Foundry foundry,
            Map<String, Integer> inputs, String output, int amount)
    {
        FluidTank[] tanks = tanks(foundry);
        int index = 0;
        for(Map.Entry<String, Integer> input : inputs.entrySet())
            tanks[index++].fill(fluid(input.getKey(), input.getValue()),
                    IFluidHandler.FluidAction.EXECUTE);
        energy(foundry).receiveEnergy(Integer.MAX_VALUE, false);
        for(int tick = 0; tick < 220; tick++)
            foundry.helper().tickServer();
        int produced = 0;
        for(FluidTank tank : tanks)
            if(tank.getFluid().is(fluid(output).getFluid()))
                produced += tank.getFluidAmount();
        if(amount == 0)
            helper.assertTrue(produced == 0,
                    "An insufficient Foundry alloy must not start for " + output);
        else
            helper.assertTrue(produced == amount,
                    "The IG Foundry must produce " + amount + " mB " + output);
    }

    private static void reset(Foundry foundry)
    {
        for(FluidTank tank : tanks(foundry))
            tank.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE);
        IItemHandlerModifiable inventory = inventory(foundry);
        for(int slot = 0; slot < inventory.getSlots(); slot++)
            inventory.setStackInSlot(slot, ItemStack.EMPTY);
    }

    private static IItemHandlerModifiable inventory(Foundry foundry)
    {
        try
        {
            return (IItemHandlerModifiable)foundry.state().getClass().getMethod("getInventory")
                    .invoke(foundry.state());
        }
        catch(ReflectiveOperationException exception)
        {
            throw new IllegalStateException("Unable to read the Foundry inventory", exception);
        }
    }

    private static FluidTank[] tanks(Foundry foundry)
    {
        try
        {
            return (FluidTank[])foundry.state().getClass().getMethod("getTanks")
                    .invoke(foundry.state());
        }
        catch(ReflectiveOperationException exception)
        {
            throw new IllegalStateException("Unable to read the Foundry tanks", exception);
        }
    }

    private static IEnergyStorage energy(Foundry foundry)
    {
        try
        {
            return (IEnergyStorage)foundry.state().getClass().getMethod("getEnergy")
                    .invoke(foundry.state());
        }
        catch(ReflectiveOperationException exception)
        {
            throw new IllegalStateException("Unable to read the Foundry energy", exception);
        }
    }

    private static int constant(String name)
    {
        try
        {
            return Class.forName("com.igteam.immersivegeology.common.block.multiblocks.logic.FoundryLogic")
                    .getField(name).getInt(null);
        }
        catch(ReflectiveOperationException exception)
        {
            throw new IllegalStateException("Unable to read the Foundry constant " + name, exception);
        }
    }

    private static FluidStack fluid(String id)
    {
        return new FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.parse(id)), 1);
    }

    private static FluidStack fluid(String id, int amount)
    {
        return new FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.parse(id)), amount);
    }

    private static ItemStack item(String id)
    {
        return IGMachineGameTests.item(id);
    }

    private static ItemStack item(ResourceLocation id)
    {
        return IGMachineGameTests.item(id);
    }

    private static void whenDone(GameTestHelper helper, CompletableFuture<Void> future, Runnable action)
    {
        helper.runAfterDelay(1, new Runnable()
        {
            private int waited;

            @Override
            public void run()
            {
                if(future.isDone())
                {
                    if(future.isCompletedExceptionally())
                        helper.assertTrue(false, "The datapack reload failed");
                    else
                        action.run();
                }
                else if(++waited > 200)
                    helper.assertTrue(false, "The datapack reload did not finish");
                else
                    helper.runAfterDelay(1, this);
            }
        });
    }

    private record Foundry(IMultiblockBEHelperMaster<?> helper, Object state, BlockPos origin,
                           net.minecraft.core.Vec3i size)
    {
    }
}
