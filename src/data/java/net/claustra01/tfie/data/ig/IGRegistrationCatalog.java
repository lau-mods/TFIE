package net.claustra01.tfie.data.ig;

import com.google.common.hash.Hashing;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.claustra01.tfie.compat.ig.IGCatalog;
import net.claustra01.tfie.compat.ig.IGJarCatalog;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public final class IGRegistrationCatalog implements DataProvider
{
    private final Path outputFolder;

    public IGRegistrationCatalog(net.minecraft.data.PackOutput output)
    {
        this.outputFolder = output.getOutputFolder();
    }

    @Override
    public CompletableFuture<?> run(CachedOutput output)
    {
        if(!ModList.get().isLoaded(IGCatalog.MOD_ID))
            return CompletableFuture.completedFuture(null);

        JsonObject root = new JsonObject();
        root.addProperty("version", IGCatalog.VERSION);
        root.addProperty("distribution", IGCatalog.DISTRIBUTION);
        root.addProperty("sourceRef", IGCatalog.SOURCE_REF);
        root.add("items", array(IGJarCatalog.items()));
        root.add("blocks", array(IGJarCatalog.blocks()));
        root.add("fluids", array(IGJarCatalog.fluids()));

        List<IGJarCatalog.Recipe> recipes = IGJarCatalog.recipes();
        root.add("recipes", array(recipes.stream().map(IGJarCatalog.Recipe::id).toList()));
        JsonObject types = new JsonObject();
        JsonObject recipeData = new JsonObject();
        for(IGJarCatalog.Recipe recipe : recipes)
        {
            types.addProperty(recipe.id().toString(), recipe.type());
            JsonObject data = new JsonObject();
            data.addProperty("type", recipe.type());
            data.add("inputs", strings(recipe.inputs()));
            data.add("outputs", strings(recipe.outputs()));
            if(!recipe.mold().isEmpty())
                data.addProperty("mold", recipe.mold());
            recipeData.add(recipe.id().toString(), data);
        }
        root.add("recipeTypes", types);
        root.add("recipeData", recipeData);
        root.add("templates", array(IGJarCatalog.templates()));
        Map<ResourceLocation, String> worldgen = IGJarCatalog.worldgenHashes();
        root.add("worldgen", array(List.copyOf(worldgen.keySet())));
        JsonObject hashes = new JsonObject();
        worldgen.entrySet().stream().sorted(Map.Entry.comparingByKey(
                        Comparator.comparing(ResourceLocation::toString)))
                .forEach(entry -> hashes.addProperty(entry.getKey().toString(), entry.getValue()));
        root.add("worldgenHashes", hashes);

        byte[] data = new GsonBuilder().setPrettyPrinting().create().toJson(root)
                .concat("\n").getBytes(StandardCharsets.UTF_8);
        try
        {
            output.writeIfNeeded(outputFolder.resolve("data/tfie/ig/catalog.json"),
                    data, Hashing.sha1().hashBytes(data));
        }
        catch(IOException exception)
        {
            throw new IllegalStateException("Unable to write the IG registration catalog", exception);
        }
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public String getName()
    {
        return "TFIE Immersive Geology registration catalog";
    }

    private static JsonArray array(List<ResourceLocation> ids)
    {
        JsonArray array = new JsonArray();
        ids.stream().map(ResourceLocation::toString).sorted().forEach(array::add);
        return array;
    }

    private static JsonArray strings(List<String> values)
    {
        JsonArray array = new JsonArray();
        values.forEach(array::add);
        return array;
    }
}
