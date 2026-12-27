package net.claustra01.tfie.compat.ig;

import com.google.gson.JsonObject;
import net.claustra01.tfie.common.metal.MetalTable;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Data extracted from the pinned Immersive Geology distribution. Nothing here loads an IG class,
 * so the base game keeps the same optional boundary as before the integration exists.
 */
public final class IGCatalog
{
    public static final String MOD_ID = "immersivegeology";
    public static final String VERSION = "0.9.1-b5526";
    public static final String DISTRIBUTION =
            "modrinth:vYa8GL4r:5aLa4sNz ImmersiveGeology-0.9.1-b5526.jar "
                    + "sha1 14857c3ee253196063d52ddb86719a160ba4e2a9";
    public static final String SOURCE_REF = "NF-1.21.1-0.9.1-b5526";

    public static final List<String> MULTIBLOCK_TEMPLATES = List.of(
            "alternator", "ballmill", "bloomery", "bulk_blast_furnace", "centrifuge",
            "chemical_reactor", "coredrill", "crystallizer", "foundry", "geothermal_exchanger",
            "gravity_separator", "pelletizer", "reverberation_furnace", "rotary_kiln",
            "small_chemical_reactor", "steam_turbine");

    public record BasicArc(String path, String inputTag, String inputItem, String outputItem,
                           String additiveTag, String secondaryTag, float secondaryChance,
                           int energy, int time)
    {
    }

    public static final List<BasicArc> BASIC_ARC = List.of(
            new BasicArc("aluminium_oxide_to_ingot", "c:metal_oxide/aluminum",
                    "immersivegeology:metal_oxide_aluminum", "tfcm:metal/ingot/aluminum",
                    "c:dusts/coal_coke", "c:powders/cryolite", 0.5F, 204_800, 400),
            new BasicArc("alumina_to_ingot", "c:powders/alumina",
                    "immersivegeology:powder_alumina", "tfcm:metal/ingot/aluminum",
                    "c:dusts/coal_coke", "c:powders/cryolite", 0.4F, 10_240, 200),
            new BasicArc("vanadium_to_ingot", "c:metal_oxide/vanadium",
                    "immersivegeology:metal_oxide_vanadium", "tfcm:metal/ingot/vanadium",
                    "c:grits/magnesium", "c:metal_oxide/magnesium", 0.9F, 10_240, 200));

    private IGCatalog()
    {
    }

    /**
     * The ledger is derived from the recipe metadata extracted from the pinned IG jar. TFIE-owned
     * terminal Arc routes are replaced so their outputs stay in the TFC/TFCM item set.
     */
    public static List<ResourceLocation> disabledRecipeIds()
    {
        if(!ModList.get().isLoaded(MOD_ID))
            return List.of();
        Set<ResourceLocation> ids = new LinkedHashSet<>();
        Set<String> nuggetConversions = new HashSet<>();
        for(MetalTable.MetalEntry metal : MetalTable.entries())
        {
            nuggetConversions.add("crafting/get_ingot_from_" + metal.id() + "_nuggets");
            nuggetConversions.add("crafting/get_nuggets_from_" + metal.id() + "_ingot");
        }
        // The catalog is sorted by ID, so identical Crusher recipes keep the first ID.
        Set<JsonObject> crushers = new HashSet<>();
        for(IGJarCatalog.Recipe recipe : IGJarCatalog.recipes())
        {
            String path = recipe.id().getPath();
            if(recipe.type().equals("immersiveengineering:arc_furnace")
                    && (isDirectArc(recipe, path) || isMetalRecoveryArc(path)))
                ids.add(recipe.id());
            else if(recipe.type().equals("immersiveengineering:metal_press")
                    && isTfieMetalPress(recipe))
                ids.add(recipe.id());
            else if(nuggetConversions.contains(path)
                    || recipe.type().equals("immersiveengineering:blast_furnace")
                    || recipe.type().equals("immersiveengineering:blast_furnace_fuel")
                    || recipe.type().equals("immersiveengineering:coke_oven")
                    || recipe.type().equals("immersivegeology:bloomery_fuel"))
                ids.add(recipe.id());
            else if(recipe.type().equals("immersiveengineering:crusher")
                    && (path.equals("crushing/crush_crush_quartz_to_oxide") || !crushers.add(recipe.json())))
                ids.add(recipe.id());
            else if(recipe.type().equals("immersivegeology:bloomery")
                    && path.startsWith("roasting/bloomery_") && hasIngotOutput(recipe))
                ids.add(recipe.id());
        }
        return List.copyOf(ids);
    }

    private static boolean isDirectArc(IGJarCatalog.Recipe recipe, String path)
    {
        Set<String> inputs = Set.copyOf(recipe.primaryInputs());
        if(inputs.stream().anyMatch(value -> value.startsWith("c:crystal/") || value.startsWith("c:grits/")))
            return true;
        if(inputs.contains("c:powders/alumina") || inputs.contains("c:metal_oxide/aluminum")
                || inputs.contains("c:metal_oxide/vanadium"))
            return true;
        return path.startsWith("arc_smelting/arc_ingot_");
    }

    /**
     * IG adds static Arc recipes that recycle its own gears and structure parts back into metal
     * items. TFIE disables the same metal-product recycling everywhere, so these exact paths are
     * removed instead of leaving a second source of IG/IE metal items.
     */
    private static boolean isMetalRecoveryArc(String path)
    {
        return path.startsWith("arc_smelting/recycle_") || path.endsWith("_extraction");
    }

    private static boolean isTfieMetalPress(IGJarCatalog.Recipe recipe)
    {
        String shape = metalPressShape(recipe.mold());
        return !shape.isEmpty() && isTfieMetal(metalPressMetal(recipe, shape));
    }

    private static String metalPressShape(String mold)
    {
        for(MetalTable.Shape shape : MetalTable.Shape.values())
            if(shape.mold.toString().equals(mold))
                return shape.id;
        return "";
    }

    private static String metalPressMetal(IGJarCatalog.Recipe recipe, String shape)
    {
        for(String output : recipe.outputs())
        {
            String path = ResourceLocation.parse(output).getPath();
            int separator = path.lastIndexOf('/');
            String metal = separator >= 0 ? path.substring(separator + 1) : path;
            if(metal.startsWith(shape + "_"))
                metal = metal.substring(shape.length() + 1);
            if(metal.endsWith("_" + shape))
                metal = metal.substring(0, metal.length() - shape.length() - 1);
            if(!metal.isEmpty())
                return metal;
        }
        return "";
    }

    private static boolean hasIngotOutput(IGJarCatalog.Recipe recipe)
    {
        return recipe.outputs().stream().anyMatch(value -> {
            String path = ResourceLocation.parse(value).getPath();
            return path.endsWith("ingot") || path.contains("/ingot/")
                    || path.startsWith("ingot_") || path.contains("_ingot");
        });
    }

    /**
     * Chromium, Stainless Steel and Hastelloy are TFIE-owned only while FirmaLife supplies Chromium,
     * so their IG routes must stay available in an IG-only configuration.
     */
    public static boolean requiresFirmalifeForDisable(ResourceLocation recipe)
    {
        String path = recipe.getPath();
        if(isMetalRecoveryArc(path) || path.startsWith("crafting/") || path.startsWith("crushing/"))
            return false;
        return path.contains("chromium") || path.contains("stainless_steel") || path.contains("hastelloy");
    }

    public static List<ResourceLocation> basicArcRecipeIds()
    {
        return BASIC_ARC.stream().map(row -> ResourceLocation.fromNamespaceAndPath(
                "tfie", "arcfurnace/ig/" + row.path())).toList();
    }

    public static List<ResourceLocation> metalPressConflictIds()
    {
        return disabledRecipeIds().stream()
                .filter(id -> id.getPath().startsWith("metal_press/")).toList();
    }

    public static List<ResourceLocation> metalPressControlIds()
    {
        if(!ModList.get().isLoaded(MOD_ID))
            return List.of();
        return IGJarCatalog.recipes().stream()
                .filter(recipe -> recipe.type().equals("immersiveengineering:metal_press"))
                .filter(recipe -> !metalPressShape(recipe.mold()).isEmpty())
                .filter(recipe -> !isTfieMetal(metalPressMetal(recipe,
                        metalPressShape(recipe.mold()))))
                .map(IGJarCatalog.Recipe::id)
                .toList();
    }

    public static boolean isTfieMetal(String metal)
    {
        return MetalTable.entries().stream().anyMatch(entry -> entry.id().equals(metal));
    }

    /**
     * The dedicated server omits IG's own copies of these common materials because TFC, TFCM and
     * FirmaLife already own them. The catalogue records the omission separately so the loaded IG
     * registry still matches the pinned distribution exactly.
     */
    private static final Set<String> DEDUPLICATED_METALS = Set.of(
            "aluminum", "copper", "gold", "iron", "lead", "nickel", "silver", "steel", "uranium");

    private static final List<String> DEDUPLICATED_SHAPES = List.of(
            "ingot_", "nugget_", "plate_", "rod_", "wire_", "slab_", "stairs_",
            "storage_block_", "sheetmetal_block_", "sheetmetal_slab_", "sheetmetal_stairs_", "fluid_");

    public static boolean isUpstreamDeduplicated(ResourceLocation id)
    {
        if(!id.getNamespace().equals(MOD_ID))
            return false;
        String path = id.getPath();
        if(path.equals("powder_saltpeter"))
            return true;
        for(String metal : DEDUPLICATED_METALS)
            for(String shape : DEDUPLICATED_SHAPES)
                if(path.equals(shape + metal))
                    return true;
        return false;
    }
}
