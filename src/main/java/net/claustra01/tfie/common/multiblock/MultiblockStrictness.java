package net.claustra01.tfie.common.multiblock;

import net.claustra01.tfie.compat.ig.IGMultiblockTable;
import net.minecraft.resources.ResourceLocation;

import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class MultiblockStrictness
{
    private static final Set<ResourceLocation> STRICT_BLOCKS = Stream.concat(
            Stream.of(
                    ResourceLocation.fromNamespaceAndPath("tfc", "metal/block/steel"),
                    ResourceLocation.fromNamespaceAndPath("tfc", "metal/block/black_steel"),
                    ResourceLocation.fromNamespaceAndPath("tfc", "fire_bricks"),
                    ResourceLocation.fromNamespaceAndPath("tfc", "crucible")),
            IGMultiblockTable.strictBlockIds().stream()).collect(Collectors.toUnmodifiableSet());

    private MultiblockStrictness()
    {
    }

    public static boolean requiresExactBlock(ResourceLocation id)
    {
        return STRICT_BLOCKS.contains(id);
    }
}
