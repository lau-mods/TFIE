package net.claustra01.tfie.data.ig;

import com.google.common.hash.Hashing;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.claustra01.tfie.TFIE;
import net.claustra01.tfie.compat.ig.IGCatalog;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.neoforged.fml.ModList;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import java.util.jar.JarFile;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;

/**
 * Adds the TFCM 20 Powder to 1 Pellet compression to the IG Pelletizer. The TFCM ore pellet tags
 * drive the series set, and the matching {@code c:metal/powder/<ore>} tag is the input, so a
 * series is never listed by its full item ID here.
 */
public final class IGPelletizerRecipes implements DataProvider
{
    private static final String TFCM = "tfcm";
    private static final String PELLET_TAG_PREFIX = "data/c/tags/item/metal/pellet/";
    private static final String POWDER_TAG_PREFIX = "data/c/tags/item/metal/powder/";
    private static final int POWDER_COUNT = 20;
    private static final int ENERGY = 4100;
    private static final int TIME = 600;

    private final Path outputFolder;

    public IGPelletizerRecipes(PackOutput output)
    {
        this.outputFolder = output.getOutputFolder();
    }

    @Override
    public CompletableFuture<?> run(CachedOutput output)
    {
        if(!ModList.get().isLoaded(IGCatalog.MOD_ID) || !ModList.get().isLoaded(TFCM))
            return CompletableFuture.completedFuture(null);

        Set<String> written = new TreeSet<>();
        for(Series series : series())
        {
            String path = "data/tfie/recipe/pelletizer/" + series.ore() + ".json";
            writeFile(output, path, recipe(series));
            written.add(path);
        }
        String berylPath = "data/tfie/recipe/pelletizer/beryl.json";
        writeFile(output, berylPath, berylRecipe());
        written.add(berylPath);
        removeStale(written);
        TFIE.LOGGER.info("Wrote {} IG Pelletizer powder compression recipes", written.size());
        return CompletableFuture.completedFuture(null);
    }

    private record Series(String ore, String pellet)
    {
    }

    private static List<Series> series()
    {
        List<Series> series = new ArrayList<>();
        Path file = ModList.get().getModFileById(TFCM).getFile().getFilePath();
        try(JarFile jar = new JarFile(file.toFile()))
        {
            for(ZipEntry entry : java.util.Collections.list(jar.entries()))
            {
                String name = entry.getName();
                if(entry.isDirectory() || !name.startsWith(PELLET_TAG_PREFIX)
                        || !name.endsWith(".json"))
                    continue;
                String ore = name.substring(PELLET_TAG_PREFIX.length(),
                        name.length() - ".json".length());
                if(ore.contains("/") || ore.equals("beryl"))
                    continue;
                if(jar.getEntry(POWDER_TAG_PREFIX + ore + ".json") == null)
                {
                    TFIE.LOGGER.warn("Skipping IG Pelletizer recipe for {}: no powder tag", ore);
                    continue;
                }
                List<String> values = values(jar, name);
                if(values.size() != 1)
                    throw new IllegalStateException("The TFCM pellet tag " + ore
                            + " must hold exactly one item: " + values);
                series.add(new Series(ore, values.getFirst()));
            }
        }
        catch(IOException exception)
        {
            throw new IllegalStateException("Unable to read the TFCM pellet tags", exception);
        }
        series.sort(java.util.Comparator.comparing(Series::ore));
        return series;
    }

    private static List<String> values(JarFile jar, String entry) throws IOException
    {
        List<String> values = new ArrayList<>();
        try(InputStreamReader reader = new InputStreamReader(jar.getInputStream(jar.getEntry(entry)),
                StandardCharsets.UTF_8))
        {
            for(var value : JsonParser.parseReader(reader).getAsJsonObject()
                    .getAsJsonArray("values"))
                values.add(value.isJsonPrimitive() ? value.getAsString()
                        : value.getAsJsonObject().get("id").getAsString());
        }
        return values;
    }

    private static JsonObject recipe(Series series)
    {
        JsonObject json = new JsonObject();
        json.addProperty("type", "immersivegeology:pelletizer");
        json.addProperty("energy", ENERGY);
        JsonObject predicate = new JsonObject();
        predicate.addProperty("tag", "c:metal/powder/" + series.ore());
        JsonObject input = new JsonObject();
        input.add("basePredicate", predicate);
        input.addProperty("count", POWDER_COUNT);
        json.add("input", input);
        JsonObject result = new JsonObject();
        result.addProperty("id", series.pellet());
        json.add("result", result);
        json.addProperty("time", TIME);
        JsonArray conditions = new JsonArray();
        conditions.add(condition("neoforge:mod_loaded", "modid", "immersivegeology"));
        conditions.add(condition("neoforge:mod_loaded", "modid", TFCM));
        conditions.add(condition("tfcm:ore_enabled", "ore", series.ore()));
        json.add("neoforge:conditions", conditions);
        return json;
    }

    private static JsonObject berylRecipe()
    {
        JsonObject json = new JsonObject();
        json.addProperty("type", "immersivegeology:pelletizer");
        json.addProperty("energy", ENERGY);
        JsonObject predicate = new JsonObject();
        predicate.addProperty("item", "tfc:powder/emerald");
        JsonObject input = new JsonObject();
        input.add("basePredicate", predicate);
        input.addProperty("count", POWDER_COUNT);
        json.add("input", input);
        JsonObject result = new JsonObject();
        result.addProperty("id", "tfcm:ore_processing/pellet/beryl");
        json.add("result", result);
        json.addProperty("time", TIME);
        JsonArray conditions = new JsonArray();
        conditions.add(condition("neoforge:mod_loaded", "modid", "immersivegeology"));
        conditions.add(condition("neoforge:mod_loaded", "modid", TFCM));
        conditions.add(condition("neoforge:item_exists", "item", "tfcm:ore_processing/pellet/beryl"));
        conditions.add(condition("tfcm:metal_enabled", "metal", "beryllium"));
        json.add("neoforge:conditions", conditions);
        return json;
    }

    private static JsonObject condition(String type, String key, String value)
    {
        JsonObject condition = new JsonObject();
        condition.addProperty("type", type);
        condition.addProperty(key, value);
        return condition;
    }

    private void removeStale(Set<String> written)
    {
        Path folder = outputFolder.resolve("data/tfie/recipe/pelletizer");
        if(!Files.isDirectory(folder))
            return;
        try(Stream<Path> files = Files.list(folder))
        {
            for(Path file : files.filter(path -> path.getFileName().toString().endsWith(".json"))
                    .filter(path -> !written.contains("data/tfie/recipe/pelletizer/"
                            + path.getFileName())).toList())
                Files.delete(file);
        }
        catch(IOException exception)
        {
            throw new IllegalStateException("Unable to remove stale IG Pelletizer recipes",
                    exception);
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
            throw new IllegalStateException("Unable to write the IG Pelletizer resource " + path,
                    exception);
        }
    }

    @Override
    public String getName()
    {
        return "TFIE Immersive Geology pelletizer recipes";
    }
}
