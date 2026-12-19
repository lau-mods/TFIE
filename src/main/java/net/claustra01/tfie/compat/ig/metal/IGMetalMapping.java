package net.claustra01.tfie.compat.ig.metal;

import net.claustra01.tfie.common.metal.MetalTable;
import net.minecraft.resources.ResourceLocation;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The chapter table that connects IG liquid metal to the existing TFC, TFCM and FirmaLife fluids.
 * The table is explicit: a name is never used to decide a namespace or an iron kind.
 */
public final class IGMetalMapping
{
    public static final int IG_INGOT_BASIS = 144;
    public static final int TFIE_INGOT_BASIS = 100;

    public enum Namespace
    {
        TFC,
        TFCM,
        FIRMALIFE
    }

    public record Target(String metal, Namespace namespace)
    {
        public ResourceLocation fluid()
        {
            return ResourceLocation.fromNamespaceAndPath(switch(namespace)
            {
                case TFC -> "tfc";
                case TFCM -> "tfcm";
                case FIRMALIFE -> "firmalife";
            }, "metal/" + metal);
        }
    }

    private static final Map<String, Target> TARGETS = targets();

    private IGMetalMapping()
    {
    }

    public static Target target(String igMetal)
    {
        if(igMetal.equals("iron"))
            return new Target("wrought_iron", Namespace.TFC);
        if(igMetal.equals("pig_iron"))
            return new Target("pig_iron", Namespace.TFC);
        return TARGETS.get(igMetal);
    }

    /**
     * IG metals that have no TFC, TFCM or FirmaLife counterpart keep their IG fluid ID.
     */
    public static ResourceLocation fluid(String igMetal, ResourceLocation igFluid)
    {
        Target target = target(igMetal);
        return target == null ? igFluid : target.fluid();
    }

    public static ResourceLocation castingItem(String igMetal, String shape, ResourceLocation igItem)
    {
        Target target = target(igMetal);
        if(target == null)
            return igItem;
        return ResourceLocation.fromNamespaceAndPath(switch(shape)
        {
            case "ingot" -> switch(target.namespace())
            {
                case TFC -> "tfc";
                case TFCM -> "tfcm";
                case FIRMALIFE -> "firmalife";
            };
            case "rod" -> switch(target.namespace())
            {
                case TFC -> "tfc";
                case TFCM -> "tfcm";
                case FIRMALIFE -> "firmalife";
            };
            default -> "tfcm";
        }, "metal/" + shape + "/" + target.metal());
    }

    public static int castingAmount(String shape)
    {
        return shape.equals("gear") ? 400 : TFIE_INGOT_BASIS;
    }

    public static int castingCount(String shape)
    {
        return switch(shape)
        {
            case "rod" -> 2;
            case "wire" -> 4;
            default -> 1;
        };
    }

    public static int scaleIngotAmount(int igAmount)
    {
        return Math.max(1, Math.round(igAmount * (float)TFIE_INGOT_BASIS / IG_INGOT_BASIS));
    }

    public static String metalFromIgFluid(ResourceLocation fluid)
    {
        String path = fluid.getPath();
        return path.startsWith("fluid_") ? path.substring("fluid_".length()) : path;
    }

    public static MetalTable.MetalEntry tfcmMetal(String metal)
    {
        return MetalTable.entries().stream()
                .filter(entry -> entry.origin() == MetalTable.Origin.TFCM && entry.id().equals(metal))
                .findFirst().orElse(null);
    }

    private static Map<String, Target> targets()
    {
        Map<String, Target> targets = new LinkedHashMap<>();
        MetalTable.TFC_METAL_IDS.forEach(metal ->
                targets.put(metal, new Target(metal, Namespace.TFC)));
        MetalTable.FIRMALIFE_METAL_IDS.forEach(metal ->
                targets.put(metal, new Target(metal, Namespace.FIRMALIFE)));
        MetalTable.entries().stream()
                .filter(entry -> entry.origin() == MetalTable.Origin.TFCM)
                .forEach(entry -> targets.put(entry.id(), new Target(entry.id(), Namespace.TFCM)));
        return Map.copyOf(targets);
    }
}
