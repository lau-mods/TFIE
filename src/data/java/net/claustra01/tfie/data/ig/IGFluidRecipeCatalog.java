package net.claustra01.tfie.data.ig;

import com.google.gson.JsonObject;
import net.claustra01.tfie.compat.ig.IGJarCatalog;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Enumerates the pinned IG liquid smelting, foundry casting and foundry alloy recipes. The
 * registrations themselves drive the override set; no per-metal recipe ID list is kept here.
 */
public final class IGFluidRecipeCatalog
{
    public record Source(ResourceLocation id, JsonObject json)
    {
        public String path()
        {
            return id.getPath();
        }
    }

    private IGFluidRecipeCatalog()
    {
    }

    public static List<Source> smelting()
    {
        return sources("immersivegeology:bulk_blast_furnace");
    }

    public static List<Source> casting()
    {
        return sources("immersivegeology:foundry");
    }

    public static List<Source> alloying()
    {
        return sources("immersivegeology:foundry_alloying");
    }

    public static List<Source> calcination()
    {
        return sources("immersivegeology:rotary_kiln");
    }

    private static List<Source> sources(String type)
    {
        return IGJarCatalog.recipes().stream()
                .filter(recipe -> recipe.type().equals(type))
                .map(recipe -> new Source(recipe.id(), recipe.json().deepCopy()))
                .toList();
    }
}
