package net.claustra01.tfie.data.ig;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.claustra01.tfie.compat.ig.IGAlloyTable;
import net.claustra01.tfie.compat.ig.metal.IGMetalMapping;
import net.claustra01.tfie.compat.ig.metal.IGMetalMapping.Namespace;
import net.claustra01.tfie.compat.ig.metal.IGMetalMapping.Target;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Builds the same-ID IG Foundry overrides. Casting keeps the IG mold, energy and time; the fluid
 * and output follow the chapter table. Nugget, storage block and the unused Pig Iron shapes are
 * disabled instead of being silently redirected.
 */
public final class IGFoundryRecipes
{
    public record Entry(ResourceLocation id, JsonObject json)
    {
    }

    private static final Set<String> CAST_SHAPES = Set.of("ingot", "plate", "rod", "wire", "gear");

    private IGFoundryRecipes()
    {
    }

    public static List<Entry> casting(List<String> skips)
    {
        List<Entry> entries = new ArrayList<>();
        for(IGFluidRecipeCatalog.Source source : IGFluidRecipeCatalog.casting())
        {
            String file = source.path().substring(source.path().lastIndexOf('/') + 1);
            int separator = file.indexOf('_');
            if(separator < 0)
                continue;
            String shape = file.substring(0, separator);
            String igMetal = file.substring(separator + 1);
            if(shape.equals("nugget") || shape.equals("storage")
                    || igMetal.equals("pig_iron") && !shape.equals("ingot"))
            {
                entries.add(disabled(source.id()));
                continue;
            }
            if(!CAST_SHAPES.contains(shape))
                throw new IllegalStateException("Unhandled IG Foundry cast shape " + shape
                        + " in " + source.id());

            ResourceLocation output = castingOutput(source.json(), igMetal, shape);
            ResourceLocation fluid = IGMetalMapping.fluid(igMetal, sourceFluid(source.json(), igMetal));
            if(output == null || !BuiltInRegistries.ITEM.containsKey(output))
            {
                skips.add(source.id() + ": the target " + shape + " item is not registered: " + output);
                entries.add(disabled(source.id()));
                continue;
            }
            if(!BuiltInRegistries.FLUID.containsKey(fluid))
            {
                skips.add(source.id() + ": the target fluid " + fluid + " is not registered");
                entries.add(disabled(source.id()));
                continue;
            }

            JsonObject json = source.json();
            json.remove("neoforge:conditions");
            JsonObject input = new JsonObject();
            input.addProperty("amount", IGMetalMapping.castingAmount(shape));
            input.addProperty("fluid", fluid.toString());
            json.add("input", input);
            JsonObject result = new JsonObject();
            result.addProperty("id", output.toString());
            result.addProperty("count", IGMetalMapping.castingCount(shape));
            json.add("result", result);
            Target target = IGMetalMapping.target(igMetal);
            addConditions(json, source.id(), "the " + igMetal + " " + shape
                            + " cast has no registered target item or fluid",
                    List.of(output), List.of(fluid), target == null || target.namespace() != Namespace.TFCM
                            ? List.of() : List.of(target.metal()),
                    target != null && target.namespace() == Namespace.FIRMALIFE);
            entries.add(new Entry(source.id(), json));
        }
        return entries;
    }

    public static List<Entry> alloys(List<String> skips)
    {
        List<Entry> entries = new ArrayList<>();
        List<IGFluidRecipeCatalog.Source> sources = IGFluidRecipeCatalog.alloying();
        for(IGAlloyTable.Unit unit : IGAlloyTable.UNITS)
        {
            String name = ResourceLocation.parse(unit.outputFluid()).getPath();
            name = name.substring(name.lastIndexOf('/') + 1);
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath("immersivegeology",
                    "foundry_alloying/" + name);
            IGFluidRecipeCatalog.Source source = sources.stream()
                    .filter(candidate -> candidate.id().equals(id))
                    .findFirst().orElse(null);
            if(source == null)
            {
                skips.add(id + ": the pinned IG foundry alloy recipe is absent");
                continue;
            }

            List<ResourceLocation> fluids = new ArrayList<>();
            List<String> tfcmMetals = new ArrayList<>();
            boolean firmalife = false;
            JsonArray inputs = new JsonArray();
            for(IGAlloyTable.Input input : unit.inputs())
            {
                ResourceLocation fluid = ResourceLocation.parse(input.fluid());
                JsonObject part = new JsonObject();
                part.addProperty("amount", input.amount());
                part.addProperty("fluid", fluid.toString());
                inputs.add(part);
                fluids.add(fluid);
                Target target = targetOf(fluid);
                if(target != null && target.namespace() == Namespace.TFCM)
                    tfcmMetals.add(target.metal());
                firmalife |= target != null && target.namespace() == Namespace.FIRMALIFE;
            }
            ResourceLocation output = ResourceLocation.parse(unit.outputFluid());
            fluids.add(output);
            Target outputTarget = targetOf(output);
            if(outputTarget != null && outputTarget.namespace() == Namespace.TFCM)
                tfcmMetals.add(outputTarget.metal());
            firmalife |= outputTarget != null && outputTarget.namespace() == Namespace.FIRMALIFE;

            boolean missing = false;
            for(ResourceLocation fluid : fluids)
            {
                if(!BuiltInRegistries.FLUID.containsKey(fluid))
                {
                    skips.add(id + ": the target fluid " + fluid + " is not registered");
                    missing = true;
                    break;
                }
            }
            if(missing)
            {
                entries.add(disabled(id));
                continue;
            }

            JsonObject json = source.json();
            json.add("inputs", inputs);
            JsonObject result = new JsonObject();
            result.addProperty("amount", unit.inputs().stream().mapToInt(IGAlloyTable.Input::amount).sum());
            result.addProperty("id", output.toString());
            json.add("result", result);
            addConditions(json, id, "the " + name + " Foundry alloy has no registered target fluid",
                    List.of(), fluids, tfcmMetals, firmalife);
            entries.add(new Entry(id, json));
        }
        return entries;
    }

    static Entry disabled(ResourceLocation id)
    {
        JsonObject json = new JsonObject();
        json.addProperty("type", "tfie:empty");
        JsonArray conditions = new JsonArray();
        JsonObject never = new JsonObject();
        never.addProperty("type", "neoforge:false");
        conditions.add(never);
        json.add("neoforge:conditions", conditions);
        return new Entry(id, json);
    }

    static void addConditions(JsonObject json, ResourceLocation recipe, String reason,
            List<ResourceLocation> items, List<ResourceLocation> fluids, List<String> tfcmMetals,
            boolean firmalife)
    {
        JsonArray nested = json.has("neoforge:conditions")
                ? json.getAsJsonArray("neoforge:conditions") : new JsonArray();
        JsonObject condition = new JsonObject();
        condition.addProperty("type", "tfie:logged_recipe");
        condition.addProperty("recipe", recipe.toString());
        condition.addProperty("reason", reason);
        JsonArray checks = new JsonArray();
        loaded(checks, "immersivegeology");
        if(firmalife)
            loaded(checks, "firmalife");
        for(ResourceLocation item : items)
        {
            JsonObject exists = new JsonObject();
            exists.addProperty("type", "neoforge:item_exists");
            exists.addProperty("item", item.toString());
            checks.add(exists);
        }
        for(ResourceLocation fluid : fluids)
        {
            JsonObject exists = new JsonObject();
            exists.addProperty("type", "tfie:fluid_exists");
            exists.addProperty("fluid", fluid.toString());
            checks.add(exists);
        }
        for(String metal : tfcmMetals)
        {
            var entry = IGMetalMapping.tfcmMetal(metal);
            if(entry == null)
                continue;
            JsonObject enabled = new JsonObject();
            enabled.addProperty("type", "tfcm:metal_enabled");
            enabled.addProperty("metal", entry.tfcmMetal().name());
            checks.add(enabled);
        }
        condition.add("conditions", checks);
        nested.add(condition);
        json.add("neoforge:conditions", nested);
    }

    private static void loaded(JsonArray checks, String modId)
    {
        JsonObject condition = new JsonObject();
        condition.addProperty("type", "neoforge:mod_loaded");
        condition.addProperty("modid", modId);
        checks.add(condition);
    }

    /**
     * The input fluid comes from the source registration, never from the recipe filename.
     */
    private static ResourceLocation sourceFluid(JsonObject json, String igMetal)
    {
        JsonObject input = json.getAsJsonObject("input");
        String metal = igMetal;
        if(input != null)
        {
            if(input.has("tag"))
                metal = ResourceLocation.parse(input.get("tag").getAsString()).getPath();
            else if(input.has("fluid"))
                metal = IGMetalMapping.metalFromIgFluid(
                        ResourceLocation.parse(input.get("fluid").getAsString()));
        }
        return ResourceLocation.fromNamespaceAndPath("immersivegeology", "fluid_" + metal);
    }

    private static ResourceLocation castingOutput(JsonObject json, String igMetal, String shape)
    {
        if(IGMetalMapping.target(igMetal) != null)
            return IGMetalMapping.castingItem(igMetal, shape, null);
        JsonObject result = json.getAsJsonObject("result");
        if(result == null || !result.has("id"))
            return null;
        return IGMetalMapping.castingItem(igMetal, shape,
                ResourceLocation.parse(result.get("id").getAsString()));
    }

    private static Target targetOf(ResourceLocation fluid)
    {
        return IGMetalMapping.target(fluid.getPath().substring(fluid.getPath().lastIndexOf('/') + 1));
    }
}
