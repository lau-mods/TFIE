package net.claustra01.tfie.data.providers;

import com.google.gson.JsonObject;
import net.claustra01.tfie.TFIE;
import net.claustra01.tfie.common.size.ItemSizeClassification;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class ItemSizeDefinitions extends TFIEJsonProvider
{
    private static final String NAMESPACE = "immersiveengineering";

    public ItemSizeDefinitions(PackOutput output)
    {
        this(output, "TFIE IE item sizes", NAMESPACE);
    }

    protected ItemSizeDefinitions(PackOutput output, String name, String namespace)
    {
        super(output, name, PackOutput.Target.DATA_PACK, "tfc/item_size/" + namespace);
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cached)
    {
        return write(cached, NAMESPACE, true);
    }

    protected final CompletableFuture<?> write(CachedOutput cached, String namespace, boolean requireCoverage)
    {
        if(requireCoverage)
            ItemSizeClassification.requireCoverage(namespace);
        Map<String, ItemSizeClassification.Row> groups = new LinkedHashMap<>();
        for(ItemSizeClassification.Row row : ItemSizeClassification.rows(namespace))
        {
            if(!row.hasStaticDefinition())
                continue;
            ItemSizeClassification.Row existing = groups.putIfAbsent(row.category(), row);
            if(existing != null && (existing.size() != row.size() || existing.weight() != row.weight()))
                throw new IllegalStateException(namespace + " item size category " + row.category()
                        + " mixes different adopted values");
        }
        return CompletableFuture.allOf(groups.values().stream()
                .map(row -> save(cached, ResourceLocation.fromNamespaceAndPath(TFIE.MOD_ID, row.category()),
                        definition(ItemSizeClassification.classificationTag(row), row)))
                .toArray(CompletableFuture[]::new));
    }

    static JsonObject definition(TagKey<Item> tag, ItemSizeClassification.Row row)
    {
        JsonObject ingredient = new JsonObject();
        ingredient.addProperty("tag", tag.location().toString());
        JsonObject json = new JsonObject();
        json.add("ingredient", ingredient);
        json.addProperty("size", row.size().getSerializedName());
        json.addProperty("weight", row.weight().getSerializedName());
        return json;
    }
}
