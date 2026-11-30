package net.claustra01.tfie.common.size;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.claustra01.tfie.TFIE;
import net.dries007.tfc.common.component.size.IItemSize;
import net.dries007.tfc.common.component.size.Size;
import net.dries007.tfc.common.component.size.Weight;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The reviewed IE/IG item size table and the only place that defines the adopted size and weight
 * for those namespaces. Upstream definitions are recorded instead of repeated, and items whose
 * handler decides the size at runtime are recorded as exceptions.
 */
public final class ItemSizeClassification
{
    public enum Kind
    {
        EXPLICIT,
        INHERITED,
        EXCEPTION
    }

    public record Row(ResourceLocation id, Size size, Weight weight, Kind kind, String category, String source)
    {
        public boolean hasStaticDefinition()
        {
            return kind == Kind.EXPLICIT;
        }
    }

    private static final String TABLE = "/tfie/item_size_table.json";
    private static volatile Map<ResourceLocation, Row> rows;

    private ItemSizeClassification()
    {
    }

    public static Map<ResourceLocation, Row> rows()
    {
        Map<ResourceLocation, Row> loaded = rows;
        if(loaded == null)
        {
            synchronized(ItemSizeClassification.class)
            {
                loaded = rows;
                if(loaded == null)
                    rows = loaded = load();
            }
        }
        return loaded;
    }

    public static Row row(ResourceLocation id)
    {
        return rows().get(id);
    }

    public static List<Row> rows(String namespace)
    {
        List<Row> result = new ArrayList<>();
        for(Row row : rows().values())
            if(row.id().getNamespace().equals(namespace))
                result.add(row);
        return result;
    }

    public static TagKey<Item> classificationTag(Row row)
    {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(TFIE.MOD_ID,
                "item_size/" + row.id().getNamespace() + "/" + row.category()));
    }

    public static boolean isException(ItemStack stack)
    {
        Item item = stack.getItem();
        return item instanceof IItemSize
                || item instanceof BlockItem blockItem && blockItem.getBlock() instanceof IItemSize;
    }

    public static void requireCoverage(String namespace)
    {
        for(ResourceLocation id : net.minecraft.core.registries.BuiltInRegistries.ITEM.keySet())
            if(id.getNamespace().equals(namespace) && !rows().containsKey(id))
                throw new IllegalStateException("Missing item size classification for " + id);
    }

    private static Map<ResourceLocation, Row> load()
    {
        try(InputStream stream = ItemSizeClassification.class.getResourceAsStream(TABLE))
        {
            if(stream == null)
                throw new IllegalStateException("The item size table resource is missing: " + TABLE);
            JsonObject root = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                    .getAsJsonObject();
            JsonArray array = root.getAsJsonArray("rows");
            Map<ResourceLocation, Row> loaded = new LinkedHashMap<>();
            for(JsonElement element : array)
            {
                JsonObject json = element.getAsJsonObject();
                ResourceLocation id = ResourceLocation.parse(json.get("id").getAsString());
                Row row = new Row(id,
                        Size.valueOf(json.get("size").getAsString().toUpperCase(Locale.ROOT)),
                        Weight.valueOf(json.get("weight").getAsString().toUpperCase(Locale.ROOT)),
                        Kind.valueOf(json.get("kind").getAsString().toUpperCase(Locale.ROOT)),
                        json.get("category").getAsString(),
                        json.get("source").getAsString());
                if(loaded.put(id, row) != null)
                    throw new IllegalStateException("The item size table classifies " + id + " twice");
            }
            return Collections.unmodifiableMap(loaded);
        }
        catch(IOException exception)
        {
            throw new IllegalStateException("Unable to read the item size table " + TABLE, exception);
        }
    }
}
