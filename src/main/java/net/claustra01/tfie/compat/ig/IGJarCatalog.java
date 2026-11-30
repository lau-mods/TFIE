package net.claustra01.tfie.compat.ig;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarFile;
import java.util.zip.ZipEntry;

/**
 * Reads the pinned Immersive Geology jar without loading any IG class. The extracted item, block and
 * fluid assets, recipe metadata and resource hashes are the source for the ledger and DataGen catalog.
 */
public final class IGJarCatalog
{
    /**
     * Item models present in the pinned IG jar that do not correspond to a registered item.
     */
    private static final Set<String> MODEL_ONLY = Set.of(
            "misc_stone", "drawing_table", "blueprint_multiblock_plans", "trconcrete",
            "misc_stainless_steel", "misc_refractory_brick",
            "ig_toolkit_0", "ig_toolkit_1", "ig_toolkit_2");

    public record Recipe(ResourceLocation id, String type, JsonObject json)
    {
        public List<String> inputs()
        {
            Set<String> values = new LinkedHashSet<>();
            for(String field : List.of("input", "itemInput", "fluidInputA", "fluidInputB", "fluidInputC",
                    "additives", "ingredients", "basePredicate", "catalyst"))
                if(json.has(field))
                    collect(json.get(field), values);
            return List.copyOf(values);
        }

        public List<String> primaryInputs()
        {
            Set<String> values = new LinkedHashSet<>();
            for(String field : List.of("input", "itemInput", "fluidInputA", "fluidInputB", "fluidInputC"))
                if(json.has(field))
                    collect(json.get(field), values);
            return List.copyOf(values);
        }

        public List<String> outputs()
        {
            Set<String> values = new LinkedHashSet<>();
            for(String field : List.of("result", "results", "fluidResult", "slag", "byproduct",
                    "secondaries", "output"))
                if(json.has(field))
                    collect(json.get(field), values);
            return List.copyOf(values);
        }

        public String mold()
        {
            return json.has("mold") ? json.get("mold").getAsString() : "";
        }
    }

    private static List<Recipe> recipes;
    private static Map<ResourceLocation, String> worldgenHashes;

    private IGJarCatalog()
    {
    }

    public static synchronized List<Recipe> recipes()
    {
        if(recipes != null)
            return recipes;
        List<Recipe> loaded = new ArrayList<>();
        try(JarFile jar = new JarFile(modFile().toFile()))
        {
            String prefix = "data/" + IGCatalog.MOD_ID + "/recipe/";
            for(ZipEntry entry : Collections.list(jar.entries()))
            {
                String name = entry.getName();
                if(entry.isDirectory() || !name.startsWith(prefix) || !name.endsWith(".json"))
                    continue;
                String path = name.substring(prefix.length(), name.length() - ".json".length());
                try(InputStreamReader reader = new InputStreamReader(jar.getInputStream(entry),
                        StandardCharsets.UTF_8))
                {
                    JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                    loaded.add(new Recipe(ResourceLocation.fromNamespaceAndPath(IGCatalog.MOD_ID, path),
                            json.get("type").getAsString(), json));
                }
            }
        }
        catch(IOException exception)
        {
            throw new IllegalStateException("Unable to read the pinned IG recipe catalog", exception);
        }
        loaded.sort(java.util.Comparator.comparing(recipe -> recipe.id().toString()));
        recipes = List.copyOf(loaded);
        return recipes;
    }

    /**
     * Item ids are the item models that are not themselves parents of another model and that are
     * not one of the model-only entries emitted by the pinned IG datagen. IG keeps its shared
     * parent models under {@code models/item/base/}, and it also ships a few item models whose
     * entries are not registered in this distribution.
     */
    public static List<ResourceLocation> items()
    {
        Map<ResourceLocation, JsonObject> models = itemModels();
        Set<ResourceLocation> parents = new LinkedHashSet<>();
        for(JsonObject model : models.values())
        {
            if(!model.has("parent") || !model.get("parent").isJsonPrimitive())
                continue;
            String value = model.get("parent").getAsString();
            ResourceLocation parent = value.contains(":")
                    ? ResourceLocation.parse(value)
                    : ResourceLocation.fromNamespaceAndPath(IGCatalog.MOD_ID, value);
            if(!parent.getNamespace().equals(IGCatalog.MOD_ID))
                continue;
            String path = parent.getPath();
            if(path.startsWith("item/"))
                path = path.substring("item/".length());
            parents.add(ResourceLocation.fromNamespaceAndPath(IGCatalog.MOD_ID, path));
        }
        List<ResourceLocation> ids = new ArrayList<>();
        for(ResourceLocation id : models.keySet())
            if(!parents.contains(id) && !MODEL_ONLY.contains(id.getPath()))
                ids.add(id);
        ids.sort(java.util.Comparator.comparing(ResourceLocation::toString));
        return List.copyOf(ids);
    }

    private static Map<ResourceLocation, JsonObject> itemModels()
    {
        Map<ResourceLocation, JsonObject> models = new LinkedHashMap<>();
        try(JarFile jar = new JarFile(modFile().toFile()))
        {
            String prefix = "assets/" + IGCatalog.MOD_ID + "/models/item/";
            for(ZipEntry entry : Collections.list(jar.entries()))
            {
                String name = entry.getName();
                if(entry.isDirectory() || !name.startsWith(prefix) || !name.endsWith(".json"))
                    continue;
                ResourceLocation id = ResourceLocation.fromNamespaceAndPath(IGCatalog.MOD_ID,
                        name.substring(prefix.length(), name.length() - ".json".length()));
                try(InputStreamReader reader = new InputStreamReader(jar.getInputStream(entry),
                        StandardCharsets.UTF_8))
                {
                    models.put(id, JsonParser.parseReader(reader).getAsJsonObject());
                }
            }
        }
        catch(IOException exception)
        {
            throw new IllegalStateException("Unable to read the pinned IG item models", exception);
        }
        return models;
    }

    public static List<ResourceLocation> blocks()
    {
        return assets("blockstates/").stream()
                .filter(id -> !MODEL_ONLY.contains(id.getPath()))
                .toList();
    }

    /**
     * Every IG fluid owns a `<fluid>_block` block, so the block assets enumerate the fluid set as well.
     */
    public static List<ResourceLocation> fluids()
    {
        List<ResourceLocation> fluids = new ArrayList<>();
        for(ResourceLocation block : blocks())
        {
            String path = block.getPath();
            if(!path.endsWith("_block"))
                continue;
            String fluid = path.substring(0, path.length() - "_block".length());
            fluids.add(ResourceLocation.fromNamespaceAndPath(IGCatalog.MOD_ID, fluid));
            fluids.add(ResourceLocation.fromNamespaceAndPath(IGCatalog.MOD_ID, fluid + "_flowing"));
        }
        fluids.sort(java.util.Comparator.comparing(ResourceLocation::toString));
        return List.copyOf(fluids);
    }

    private static List<ResourceLocation> assets(String directory)
    {
        List<ResourceLocation> ids = new ArrayList<>();
        try(JarFile jar = new JarFile(modFile().toFile()))
        {
            String prefix = "assets/" + IGCatalog.MOD_ID + "/" + directory;
            for(ZipEntry entry : Collections.list(jar.entries()))
            {
                String name = entry.getName();
                if(entry.isDirectory() || !name.startsWith(prefix) || !name.endsWith(".json"))
                    continue;
                ids.add(ResourceLocation.fromNamespaceAndPath(IGCatalog.MOD_ID,
                        name.substring(prefix.length(), name.length() - ".json".length())));
            }
        }
        catch(IOException exception)
        {
            throw new IllegalStateException("Unable to read the pinned IG " + directory + " assets", exception);
        }
        ids.sort(java.util.Comparator.comparing(ResourceLocation::toString));
        return List.copyOf(ids);
    }

    public static List<ResourceLocation> templates()
    {
        List<ResourceLocation> templates = new ArrayList<>();
        try(JarFile jar = new JarFile(modFile().toFile()))
        {
            String prefix = "data/" + IGCatalog.MOD_ID + "/structure/multiblocks/";
            for(ZipEntry entry : Collections.list(jar.entries()))
            {
                String name = entry.getName();
                if(entry.isDirectory() || !name.startsWith(prefix) || !name.endsWith(".nbt"))
                    continue;
                templates.add(ResourceLocation.fromNamespaceAndPath(IGCatalog.MOD_ID,
                        "multiblocks/" + name.substring(prefix.length(), name.length() - ".nbt".length())));
            }
        }
        catch(IOException exception)
        {
            throw new IllegalStateException("Unable to read the pinned IG multiblock templates", exception);
        }
        templates.sort(java.util.Comparator.comparing(ResourceLocation::toString));
        return templates;
    }

    public static synchronized Map<ResourceLocation, String> worldgenHashes()
    {
        if(worldgenHashes != null)
            return worldgenHashes;
        Map<ResourceLocation, String> hashes = new LinkedHashMap<>();
        try(JarFile jar = new JarFile(modFile().toFile()))
        {
            String prefix = "data/" + IGCatalog.MOD_ID + "/worldgen/";
            for(ZipEntry entry : Collections.list(jar.entries()))
            {
                String name = entry.getName();
                if(entry.isDirectory() || !name.startsWith(prefix) || !name.endsWith(".json"))
                    continue;
                try(InputStream stream = jar.getInputStream(entry))
                {
                    String path = name.substring(("data/" + IGCatalog.MOD_ID + "/").length());
                    hashes.put(ResourceLocation.fromNamespaceAndPath(IGCatalog.MOD_ID, path),
                            sha1(stream.readAllBytes()));
                }
            }
        }
        catch(IOException exception)
        {
            throw new IllegalStateException("Unable to read the pinned IG worldgen data", exception);
        }
        worldgenHashes = Collections.unmodifiableMap(hashes);
        return worldgenHashes;
    }

    private static void collect(JsonElement element, Set<String> values)
    {
        if(element.isJsonArray())
        {
            for(JsonElement value : element.getAsJsonArray())
                collect(value, values);
            return;
        }
        if(!element.isJsonObject())
            return;
        for(Map.Entry<String, JsonElement> field : element.getAsJsonObject().entrySet())
        {
            JsonElement value = field.getValue();
            if(value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()
                    && List.of("tag", "item", "id", "fluid").contains(field.getKey()))
                values.add(value.getAsString());
            else
                collect(value, values);
        }
    }

    private static String sha1(byte[] data)
    {
        try
        {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(data));
        }
        catch(NoSuchAlgorithmException exception)
        {
            throw new IllegalStateException("SHA-1 is unavailable", exception);
        }
    }

    private static Path modFile()
    {
        return ModList.get().getModFileById(IGCatalog.MOD_ID).getFile().getFilePath();
    }
}
