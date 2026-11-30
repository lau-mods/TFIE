package net.claustra01.tfie.data.providers;

import net.claustra01.tfie.TFIE;
import net.claustra01.tfie.common.size.ItemSizeClassification;
import net.claustra01.tfie.compat.ig.IGCatalog;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

import java.util.concurrent.CompletableFuture;

/**
 * Classification tags are generated from the table. Inherited and exception rows are absent so
 * no item receives a second, competing definition.
 */
public final class ItemSizeTags extends ItemTagsProvider
{
    public ItemSizeTags(PackOutput output, CompletableFuture<HolderLookup.Provider> registries,
                        ExistingFileHelper existingFileHelper)
    {
        super(output, registries, CompletableFuture.completedFuture(TagsProvider.TagLookup.empty()),
                TFIE.MOD_ID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider registries)
    {
        for(ItemSizeClassification.Row row : ItemSizeClassification.rows().values())
        {
            if(!row.hasStaticDefinition())
                continue;
            if(row.id().getNamespace().equals(IGCatalog.MOD_ID))
                tag(ItemSizeClassification.classificationTag(row)).addOptional(row.id());
            else
            {
                Item item = BuiltInRegistries.ITEM.get(row.id());
                if(item == Items.AIR)
                    throw new IllegalStateException("The item size table names an unregistered IE item " + row.id());
                tag(ItemSizeClassification.classificationTag(row)).add(item);
            }
        }
    }

    @Override
    public String getName()
    {
        return "TFIE item size classification tags";
    }
}
