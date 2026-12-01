package net.claustra01.tfie.compat.ig.metal;

import net.claustra01.tfie.compat.ig.IGCatalog;
import net.claustra01.tfie.compat.ig.IGJarCatalog;
import net.claustra01.tfie.common.metal.MetalTable;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;

import java.util.List;

/**
 * The F-031 removal set, derived from the pinned IG foundry registrations. Nugget and storage block
 * casts are never adopted, and Pig Iron only keeps its ingot cast.
 */
public final class IGMetallurgyLedger
{
    private IGMetallurgyLedger()
    {
    }

    public static List<ResourceLocation> disabledCastingIds()
    {
        if(!ModList.get().isLoaded(IGCatalog.MOD_ID))
            return List.of();
        return IGJarCatalog.recipes().stream()
                .filter(recipe -> recipe.type().equals("immersivegeology:foundry"))
                .filter(recipe -> {
                    String file = recipe.id().getPath()
                            .substring(recipe.id().getPath().lastIndexOf('/') + 1);
                    int separator = file.indexOf('_');
                    if(separator < 0)
                        return false;
                    String shape = file.substring(0, separator);
                    String metal = file.substring(separator + 1);
                    return shape.equals("nugget") || shape.equals("storage")
                            || metal.equals("pig_iron") && !shape.equals("ingot");
                })
                .map(IGJarCatalog.Recipe::id)
                .toList();
    }

    /**
     * The overrides whose TFCM target metal is disabled in the running configuration.
     */
    public static List<ResourceLocation> skippedForDisabledMaterials()
    {
        if(!ModList.get().isLoaded(IGCatalog.MOD_ID))
            return List.of();
        List<ResourceLocation> skipped = new java.util.ArrayList<>();
        for(IGJarCatalog.Recipe recipe : IGJarCatalog.recipes())
        {
            if(recipe.type().equals("immersivegeology:foundry"))
            {
                String file = recipe.id().getPath()
                        .substring(recipe.id().getPath().lastIndexOf('/') + 1);
                int separator = file.indexOf('_');
                if(separator >= 0 && disabled(file.substring(separator + 1)))
                    skipped.add(recipe.id());
            }
            else if(recipe.type().equals("immersivegeology:bulk_blast_furnace"))
            {
                String fluid = recipe.json().getAsJsonObject("melt").get("id").getAsString();
                if(disabled(IGMetalMapping.metalFromIgFluid(ResourceLocation.parse(fluid))))
                    skipped.add(recipe.id());
            }
        }
        return List.copyOf(skipped);
    }

    private static boolean disabled(String metal)
    {
        return MetalTable.entries().stream()
                .filter(entry -> entry.origin() == MetalTable.Origin.TFCM && entry.id().equals(metal))
                .findFirst()
                .map(entry -> !net.claustra01.tfcm.config.TFCMConfig.isMetalEnabled(entry.tfcmMetal()))
                .orElse(false);
    }
}
