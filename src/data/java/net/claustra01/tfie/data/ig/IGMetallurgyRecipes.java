package net.claustra01.tfie.data.ig;

import com.google.common.hash.Hashing;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.claustra01.tfie.TFIE;
import net.claustra01.tfie.compat.ig.IGCatalog;
import net.claustra01.tfie.compat.ig.metal.IGMetalMapping;
import net.claustra01.tfie.compat.ig.metal.IGMetalMapping.Namespace;
import net.claustra01.tfie.compat.ig.metal.IGMetalMapping.Target;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

/**
 * Emits the same-ID IG liquid smelting, casting and Foundry alloy overrides. Existing IG recipe
 * registrations are enumerated; a metal is never listed by its full recipe ID set.
 */
public final class IGMetallurgyRecipes implements DataProvider
{
    private final Path outputFolder;
    private final List<String> skips = new ArrayList<>();

    public IGMetallurgyRecipes(PackOutput output)
    {
        this.outputFolder = output.getOutputFolder();
    }

    @Override
    public CompletableFuture<?> run(CachedOutput output)
    {
        if(!ModList.get().isLoaded(IGCatalog.MOD_ID))
            return CompletableFuture.completedFuture(null);

        List<IGFoundryRecipes.Entry> entries = new ArrayList<>(IGFoundryRecipes.casting(skips));
        entries.addAll(IGFoundryRecipes.alloys(skips));
        entries.addAll(smelting());
        Set<String> written = new LinkedHashSet<>();
        for(IGFoundryRecipes.Entry entry : entries)
            write(output, entry.id(), entry.json(), written);
        removeStale(written);

        JsonObject report = new JsonObject();
        JsonArray skipped = new JsonArray();
        for(String skip : skips)
        {
            String[] parts = skip.split(": ", 2);
            JsonObject entry = new JsonObject();
            entry.addProperty("recipe", parts[0]);
            entry.addProperty("reason", parts.length > 1 ? parts[1] : skip);
            skipped.add(entry);
            TFIE.LOGGER.warn("Skipping IG metallurgy override {}: {}", parts[0],
                    parts.length > 1 ? parts[1] : skip);
        }
        report.add("skipped", skipped);
        writeFile(output, "data/tfie/ig/metallurgy_skipped.json", report);
        return CompletableFuture.completedFuture(null);
    }

    private List<IGFoundryRecipes.Entry> smelting()
    {
        List<IGFoundryRecipes.Entry> entries = new ArrayList<>();
        for(IGFluidRecipeCatalog.Source source : IGFluidRecipeCatalog.smelting())
        {
            JsonObject json = source.json();
            List<ResourceLocation> fluids = new ArrayList<>();
            List<String> tfcmMetals = new ArrayList<>();
            boolean valid = true;
            if(json.has("melt"))
                valid = mapMelt(json.getAsJsonObject("melt"), fluids, tfcmMetals);
            if(valid && json.has("rich_melt"))
                valid = mapMelt(json.getAsJsonObject("rich_melt"), fluids, tfcmMetals);
            if(valid && json.has("melt_input"))
                valid = mapMeltInput(json.getAsJsonObject("melt_input"), fluids);
            if(!valid)
            {
                skips.add(source.id() + ": a target liquid metal fluid is not registered");
                entries.add(IGFoundryRecipes.disabled(source.id()));
                continue;
            }
            boolean firmalife = fluids.stream()
                    .anyMatch(fluid -> fluid.getNamespace().equals("firmalife"));
            IGFoundryRecipes.addConditions(json, source.id(),
                    "the liquid smelting target fluid is unavailable", List.of(), fluids,
                    tfcmMetals, firmalife);
            entries.add(new IGFoundryRecipes.Entry(source.id(), json));
        }
        return entries;
    }

    private boolean mapMeltInput(JsonObject input, List<ResourceLocation> fluids)
    {
        String metal = input.has("tag")
                ? ResourceLocation.parse(input.get("tag").getAsString()).getPath()
                : IGMetalMapping.metalFromIgFluid(
                        ResourceLocation.parse(input.get("fluid").getAsString()));
        Target target = IGMetalMapping.target(metal);
        if(target == null)
            return true;
        ResourceLocation fluid = target.fluid();
        if(!BuiltInRegistries.FLUID.containsKey(fluid))
            return false;
        input.remove("tag");
        input.addProperty("fluid", fluid.toString());
        input.addProperty("amount", IGMetalMapping.scaleIngotAmount(
                input.get("amount").getAsInt()));
        fluids.add(fluid);
        return true;
    }

    private boolean mapMelt(JsonObject melt, List<ResourceLocation> fluids,
            List<String> tfcmMetals)
    {
        ResourceLocation igFluid = ResourceLocation.parse(melt.get("id").getAsString());
        Target target = IGMetalMapping.target(IGMetalMapping.metalFromIgFluid(igFluid));
        ResourceLocation fluid = target == null ? igFluid : target.fluid();
        if(!BuiltInRegistries.FLUID.containsKey(fluid))
            return false;
        melt.addProperty("id", fluid.toString());
        melt.addProperty("amount", IGMetalMapping.scaleIngotAmount(melt.get("amount").getAsInt()));
        fluids.add(fluid);
        if(target != null && target.namespace() == Namespace.TFCM)
            tfcmMetals.add(target.metal());
        return true;
    }

    private void write(CachedOutput output, ResourceLocation id, JsonObject json,
            Set<String> written)
    {
        String path = "data/" + id.getNamespace() + "/recipe/" + id.getPath() + ".json";
        writeFile(output, path, json);
        written.add(path);
    }

    private void removeStale(Set<String> written)
    {
        for(String directory : List.of("foundry", "foundry_alloying", "bulk_blast_furnace"))
        {
            Path folder = outputFolder.resolve("data/immersivegeology/recipe/" + directory);
            if(!Files.isDirectory(folder))
                continue;
            try(Stream<Path> files = Files.list(folder))
            {
                for(Path file : files.filter(path -> path.getFileName().toString().endsWith(".json"))
                        .filter(path -> !written.contains("data/immersivegeology/recipe/" + directory
                                + "/" + path.getFileName())).toList())
                    Files.delete(file);
            }
            catch(IOException exception)
            {
                throw new IllegalStateException("Unable to remove stale IG metallurgy overrides",
                        exception);
            }
        }
    }

    private void writeFile(CachedOutput output, String path, JsonObject json)
    {
        byte[] data = new GsonBuilder().setPrettyPrinting().create().toJson(json)
                .concat("\n").getBytes(StandardCharsets.UTF_8);
        try
        {
            output.writeIfNeeded(outputFolder.resolve(path), data, Hashing.sha1().hashBytes(data));
        }
        catch(IOException exception)
        {
            throw new IllegalStateException("Unable to write the IG metallurgy resource " + path,
                    exception);
        }
    }

    @Override
    public String getName()
    {
        return "TFIE Immersive Geology metallurgy recipes";
    }
}
