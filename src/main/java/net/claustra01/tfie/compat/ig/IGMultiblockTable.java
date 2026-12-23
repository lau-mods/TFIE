package net.claustra01.tfie.compat.ig;

import net.minecraft.resources.ResourceLocation;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class IGMultiblockTable
{
    public record Replacement(ResourceLocation original, ResourceLocation replacement)
    {
    }

    public static final List<Replacement> STORAGE_REPLACEMENTS = List.of(
            new Replacement(ig("storage_block_high_speed_steel"),
                    tfcm("high_speed_steel")),
            new Replacement(ig("storage_block_titanium"), tfcm("titanium")),
            new Replacement(ig("storage_block_hastelloy"), tfcm("hastelloy")),
            new Replacement(ig("storage_block_stainless_steel"),
                    ResourceLocation.fromNamespaceAndPath("firmalife", "metal/block/stainless_steel")),
            new Replacement(
                    ResourceLocation.fromNamespaceAndPath("immersiveengineering", "storage_steel"),
                    ResourceLocation.fromNamespaceAndPath("tfc", "metal/block/steel")),
            new Replacement(ig("slab_high_speed_steel"), tfcm("high_speed_steel_slab")),
            new Replacement(ig("slab_titanium"), tfcm("titanium_slab")),
            new Replacement(ig("slab_stainless_steel"),
                    ResourceLocation.fromNamespaceAndPath("firmalife", "metal/block/stainless_steel_slab")),
            new Replacement(
                    ResourceLocation.fromNamespaceAndPath("immersiveengineering", "slab_storage_steel"),
                    ResourceLocation.fromNamespaceAndPath("tfc", "metal/block/steel_slab")));

    private IGMultiblockTable()
    {
    }

    public static Map<ResourceLocation, ResourceLocation> replacements()
    {
        Map<ResourceLocation, ResourceLocation> replacements = new LinkedHashMap<>();
        for(Replacement replacement : STORAGE_REPLACEMENTS)
            replacements.put(replacement.original(), replacement.replacement());
        return Map.copyOf(replacements);
    }

    public static List<ResourceLocation> strictBlockIds()
    {
        return STORAGE_REPLACEMENTS.stream().map(Replacement::replacement).toList();
    }

    public static List<ResourceLocation> templates()
    {
        return IGCatalog.MULTIBLOCK_TEMPLATES.stream()
                .map(name -> ResourceLocation.fromNamespaceAndPath(IGCatalog.MOD_ID,
                        "multiblocks/" + name)).toList();
    }

    private static ResourceLocation ig(String path)
    {
        return ResourceLocation.fromNamespaceAndPath(IGCatalog.MOD_ID, path);
    }

    private static ResourceLocation tfcm(String metal)
    {
        return ResourceLocation.fromNamespaceAndPath("tfcm", "metal/block/" + metal);
    }
}
