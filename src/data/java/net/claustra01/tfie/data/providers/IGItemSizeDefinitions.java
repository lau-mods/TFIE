package net.claustra01.tfie.data.providers;

import net.claustra01.tfie.compat.ig.IGCatalog;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;

import java.util.concurrent.CompletableFuture;

/**
 * IG is optional, so every definition points at a generated tag. With IG absent the tags stay
 * empty and no item-size ingredient names an unregistered IG item. IG registers data-generation
 * only items that are absent from the runtime registry, so runtime coverage is checked by
 * ItemSizeGameTests instead.
 */
public final class IGItemSizeDefinitions extends ItemSizeDefinitions
{
    public IGItemSizeDefinitions(PackOutput output)
    {
        super(output, "TFIE IG item sizes", IGCatalog.MOD_ID);
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cached)
    {
        return write(cached, IGCatalog.MOD_ID, false);
    }
}
