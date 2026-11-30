package net.claustra01.tfie.gametest.itemsize;

import blusunrize.immersiveengineering.common.blocks.wooden.WoodenCrateBlockEntity;
import blusunrize.immersiveengineering.common.gui.CrateMenu;
import blusunrize.immersiveengineering.common.register.IEMenuTypes;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.claustra01.tfie.TFIE;
import net.claustra01.tfie.common.ModItems;
import net.claustra01.tfie.common.size.ItemSizeClassification;
import net.claustra01.tfie.compat.ig.IGCatalog;
import net.claustra01.tfie.config.TFIEConfig;
import net.dries007.tfc.common.blockentities.TFCChestBlockEntity;
import net.dries007.tfc.common.component.size.ItemSizeDefinition;
import net.dries007.tfc.common.component.size.ItemSizeManager;
import net.dries007.tfc.common.component.size.Size;
import net.dries007.tfc.common.component.size.Weight;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

@GameTestHolder(TFIE.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ItemSizeGameTests
{
    private static final String TEMPLATE = "gametest/empty_platform";
    private static final String IE = "immersiveengineering";
    private static final String IG = IGCatalog.MOD_ID;

    private ItemSizeGameTests()
    {
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID)
    public static void item_size_table_coverage(GameTestHelper helper)
    {
        ItemSizeClassification.requireCoverage(IE);
        if(ModList.get().isLoaded(IG))
            ItemSizeClassification.requireCoverage(IG);
        helper.assertTrue(!ItemSizeClassification.rows(IE).isEmpty(),
                "The IE item size table must not be empty");
        assertSourceCoverage(helper, IE);
        if(ModList.get().isLoaded(IG))
        {
            assertSourceCoverage(helper, IG);
            helper.assertTrue(!ItemSizeClassification.rows(IG).isEmpty(),
                    "The IG item size table must cover the loaded IG registry");
        }
        for(String id : List.of("immersiveengineering:fake_icon_achtung",
                "immersiveengineering:capacitor_creative", "immersiveengineering:shader_fox"))
            helper.assertTrue(ItemSizeClassification.row(ResourceLocation.parse(id)) != null,
                    "Creative-only or uncraftable items must still be classified: " + id);
        helper.succeed();
    }

    private static void assertSourceCoverage(GameTestHelper helper, String namespace)
    {
        List<String> failures = new ArrayList<>();
        List<TagKey<Item>> explicitTags = ItemSizeClassification.rows().values().stream()
                .filter(ItemSizeClassification.Row::hasStaticDefinition)
                .map(ItemSizeClassification::classificationTag)
                .distinct()
                .toList();
        Map<String, ItemSizeDefinition> sources = new HashMap<>();
        for(ItemSizeClassification.Row row : ItemSizeClassification.rows(namespace))
        {
            Item item = BuiltInRegistries.ITEM.get(row.id());
            if(item == Items.AIR)
            {
                failures.add(row.id() + " is not registered");
                continue;
            }
            ItemStack stack = new ItemStack(item);
            if(row.kind() == ItemSizeClassification.Kind.EXPLICIT)
            {
                if(!stack.is(ItemSizeClassification.classificationTag(row)))
                    failures.add(row.id() + " is absent from its TFIE classification tag");
            }
            else if(row.kind() == ItemSizeClassification.Kind.INHERITED)
            {
                if(explicitTags.stream().anyMatch(stack::is))
                    failures.add(row.id() + " is also in a TFIE classification tag");
                else if(!inheritedCovers(helper, sources, row, stack))
                    failures.add(row.id() + " is not covered by " + row.source());
            }
            else if(!ItemSizeClassification.isException(stack))
                failures.add(row.id() + " is not an IItemSize exception");
        }
        helper.assertTrue(failures.isEmpty(), String.join("; ", failures));
    }

    private static boolean inheritedCovers(GameTestHelper helper, Map<String, ItemSizeDefinition> sources,
                                           ItemSizeClassification.Row row, ItemStack stack)
    {
        if(row.source().equals("tfie:molds"))
            return stack.is(tag("tfie:molds"));
        ItemSizeDefinition definition = sources.get(row.source());
        if(definition == null)
        {
            Optional<Resource> resource = helper.getLevel().getServer().getResourceManager()
                    .getResource(ResourceLocation.parse(row.source()));
            if(resource.isEmpty())
                return false;
            try(InputStreamReader reader = new InputStreamReader(resource.get().open(), StandardCharsets.UTF_8))
            {
                JsonElement json = JsonParser.parseReader(reader);
                definition = ItemSizeDefinition.CODEC.parse(RegistryOps.create(JsonOps.INSTANCE,
                        helper.getLevel().registryAccess()), json).getOrThrow();
                sources.put(row.source(), definition);
            }
            catch(Exception exception)
            {
                return false;
            }
        }
        return definition.ingredient().test(stack);
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID)
    public static void item_size_adopted_values(GameTestHelper helper)
    {
        assertEffectiveValues(helper, IE);
        if(ModList.get().isLoaded(IG))
            assertEffectiveValues(helper, IG);

        ItemStack sheetMold = new ItemStack(ModItems.MOLD_SHEET.get());
        helper.assertTrue(ItemSizeManager.get(sheetMold).getSize(sheetMold) == Size.NORMAL
                        && ItemSizeManager.get(sheetMold).getWeight(sheetMold) == Weight.MEDIUM,
                "The sheet mold must keep the normal/medium tfie:molds classification");
        helper.assertTrue(sheetMold.getMaxStackSize() == 1,
                "The sheet mold must keep its stack limit of one");
        for(String id : List.of("immersiveengineering:mold_plate", "immersiveengineering:mold_rod",
                "immersiveengineering:mold_wire", "immersiveengineering:mold_gear"))
        {
            ItemStack mold = stack(id);
            helper.assertTrue(ItemSizeManager.get(mold).getSize(mold) == Size.NORMAL
                            && ItemSizeManager.get(mold).getWeight(mold) == Weight.MEDIUM,
                    "Every mold must keep normal/medium through tfie:molds: " + id);
        }

        assertShape(helper, "immersiveengineering:plate_steel", Size.NORMAL, Weight.MEDIUM);
        assertShape(helper, "tfc:metal/sheet/steel", Size.LARGE, Weight.MEDIUM);
        assertShape(helper, "immersiveengineering:dust_steel", Size.VERY_SMALL, Weight.VERY_LIGHT);
        assertShape(helper, "immersiveengineering:dust_sulfur", Size.VERY_SMALL, Weight.VERY_LIGHT);
        assertShape(helper, "immersiveengineering:storage_steel", Size.HUGE, Weight.LIGHT);
        assertShape(helper, "immersiveengineering:sheetmetal_steel", Size.SMALL, Weight.LIGHT);
        if(ModList.get().isLoaded(IG))
        {
            assertShape(helper, "immersivegeology:grit_titanium", Size.VERY_SMALL, Weight.VERY_LIGHT);
            assertShape(helper, "immersivegeology:powder_hematite", Size.VERY_SMALL, Weight.VERY_LIGHT);
            assertShape(helper, "immersivegeology:plate_titanium", Size.NORMAL, Weight.MEDIUM);
            assertShape(helper, "immersivegeology:storage_block_titanium", Size.HUGE, Weight.LIGHT);
            assertShape(helper, "immersivegeology:sheetmetal_block_titanium", Size.SMALL, Weight.LIGHT);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID, batch = "tfie_item_size_crate")
    public static void item_size_crate_storage(GameTestHelper helper)
    {
        List<ItemStack> accepted = List.of(
                stack("immersiveengineering:plate_steel"),
                stack("immersiveengineering:ingot_steel"),
                stack("immersiveengineering:stick_steel"),
                stack("immersiveengineering:wire_steel"),
                stack("immersiveengineering:nugget_steel"),
                stack("immersiveengineering:hemp_fabric"),
                stack("immersiveengineering:raw_block_aluminum"),
                stack("immersiveengineering:steel_door"));
        List<ItemStack> rejected = List.of(
                stack("immersiveengineering:storage_steel"));
        for(int index = 0; index < 2; index++)
        {
            BlockPos pos = new BlockPos(1 + index, 2, 1);
            helper.setBlock(pos, BuiltInRegistries.BLOCK.get(ResourceLocation.parse(
                    index == 0 ? "immersiveengineering:crate" : "immersiveengineering:reinforced_crate")));
            WoodenCrateBlockEntity crate = helper.getBlockEntity(pos);
            for(ItemStack sample : accepted)
                assertInsertion(helper, crate, sample, true);
            for(ItemStack sample : rejected)
                assertInsertion(helper, crate, sample, false);
        }

        BlockPos chestPos = new BlockPos(3, 2, 1);
        helper.setBlock(chestPos, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("tfc:wood/chest/oak")));
        TFCChestBlockEntity chest = helper.getBlockEntity(chestPos);
        IItemHandler chestInventory = chest.getInventoryHandler(null);
        ItemStack chestSample = stack("immersiveengineering:ingot_steel");
        helper.assertTrue(TFCChestBlockEntity.isValid(chestSample),
                "The TFC chest sample must satisfy its effective size limit");
        ItemStack chestRemainder = chestInventory.insertItem(0, chestSample.copy(), false);
        helper.assertTrue(chestRemainder.isEmpty(), "The TFC chest must accept the large ingot");
        ItemStack chestExtracted = chestInventory.extractItem(0, chestSample.getCount(), false);
        helper.assertTrue(chestExtracted.is(chestSample.getItem())
                        && chestExtracted.getCount() == chestSample.getCount(),
                "The TFC chest round trip must return the full stack without duplication");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID, timeoutTicks = 400,
            batch = "tfie_item_size_condition")
    public static void item_size_conditional_loading(GameTestHelper helper)
    {
        assertEffectiveValues(helper, IE);
        TagKey<Item> igPlate = tag("tfie:item_size/immersivegeology/plate");
        if(ModList.get().isLoaded(IG))
        {
            helper.assertTrue(BuiltInRegistries.ITEM.getTag(igPlate).isPresent()
                            && BuiltInRegistries.ITEM.getTag(igPlate).orElseThrow().size() > 0,
                    "With IG present the generated IG classification tag must resolve");
            assertEffectiveValues(helper, IG);
        }
        else
        {
            helper.assertTrue(BuiltInRegistries.ITEM.getTag(igPlate).map(values -> values.size() == 0)
                            .orElse(true),
                    "With IG absent the generated IG classification tag must stay empty");
            helper.assertTrue(ItemSizeClassification.rows(IG).stream().allMatch(row -> {
                return BuiltInRegistries.ITEM.get(row.id()) == Items.AIR;
            }), "With IG absent no IG item may resolve through the IE/IG table");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID, timeoutTicks = 400,
            batch = "tfie_item_size_reload")
    public static void item_size_datapack_override(GameTestHelper helper)
    {
        MinecraftServer server = helper.getLevel().getServer();
        List<String> originalPacks = List.copyOf(server.getPackRepository().getSelectedIds());
        Path pack = server.getWorldPath(LevelResource.DATAPACK_DIR).resolve("tfie-gametest-item-size");
        writeOverridePack(pack);
        server.getPackRepository().reload();
        String packId = server.getPackRepository().getAvailableIds().stream()
                .filter(value -> value.contains("tfie-gametest-item-size")).findFirst().orElseThrow();
        List<String> packs = new ArrayList<>(originalPacks);
        packs.add(packId);
        whenDone(helper, server.reloadResources(packs), () ->
        {
            assertShape(helper, "immersiveengineering:plate_steel", Size.HUGE, Weight.VERY_HEAVY);
            assertShape(helper, "immersiveengineering:plate_iron", Size.HUGE, Weight.VERY_HEAVY);
            deletePack(pack);
            server.getPackRepository().reload();
            whenDone(helper, server.reloadResources(originalPacks), () ->
            {
                assertShape(helper, "immersiveengineering:plate_steel", Size.NORMAL, Weight.MEDIUM);
                helper.succeed();
            });
        });
    }

    private static void assertEffectiveValues(GameTestHelper helper, String namespace)
    {
        for(ItemSizeClassification.Row row : ItemSizeClassification.rows(namespace))
        {
            Item item = BuiltInRegistries.ITEM.get(row.id());
            if(item == Items.AIR)
                continue;
            if(row.kind() == ItemSizeClassification.Kind.EXCEPTION)
            {
                helper.assertTrue(ItemSizeClassification.isException(new ItemStack(item)),
                        "An exception row must keep its IItemSize handler: " + row.id());
                continue;
            }
            assertShape(helper, row.id().toString(), row.size(), row.weight());
        }
    }

    private static void assertShape(GameTestHelper helper, String id, Size size, Weight weight)
    {
        ItemStack stack = stack(id);
        helper.assertTrue(!stack.isEmpty(), "The classification sample must exist: " + id);
        helper.assertTrue(ItemSizeManager.get(stack).getSize(stack) == size,
                id + " must resolve to size " + size + " but was "
                        + ItemSizeManager.get(stack).getSize(stack));
        helper.assertTrue(ItemSizeManager.get(stack).getWeight(stack) == weight,
                id + " must resolve to weight " + weight + " but was "
                        + ItemSizeManager.get(stack).getWeight(stack));
    }

    private static void assertInsertion(GameTestHelper helper, WoodenCrateBlockEntity crate,
                                        ItemStack sample, boolean accepted)
    {
        Size size = ItemSizeManager.get(sample).getSize(sample);
        boolean expected = size.isEqualOrSmallerThan(TFIEConfig.CRATE_MAXIMUM_ITEM_SIZE.get());
        helper.assertTrue(expected == accepted, "Crate sample classification does not match its accepted state: "
                + BuiltInRegistries.ITEM.getKey(sample.getItem()) + " is " + size);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        CrateMenu menu = new CrateMenu(IEMenuTypes.WOODEN_CRATE.get(), 0, player.getInventory(), crate);
        helper.assertTrue(menu.getSlot(0).mayPlace(sample) == expected,
                "Crate GUI insertion must follow the effective TFC size for "
                        + BuiltInRegistries.ITEM.getKey(sample.getItem()));
        crate.clearContent();
        player.getInventory().setItem(9, sample.copy());
        int count = sample.getCount();
        menu.quickMoveStack(player, WoodenCrateBlockEntity.CONTAINER_SIZE);
        helper.assertTrue((crate.isEmpty() != expected)
                        && player.getInventory().getItem(9).getCount() == (expected ? 0 : count),
                "Crate shift-click must neither lose nor duplicate " + sample.getItem());
        crate.clearContent();
        ItemStack remainder = crate.getInventoryCap().insertItem(0, sample.copy(), false);
        helper.assertTrue(remainder.isEmpty() == expected,
                "Crate capability insertion must use the effective size");
        helper.assertTrue(crate.getItem(0).getCount() == (expected ? count : 0)
                        && remainder.getCount() == (expected ? 0 : count),
                "Crate capability rejection must preserve the full stack");
        if(expected)
        {
            ItemStack extracted = crate.getInventoryCap().extractItem(0, count, false);
            helper.assertTrue(extracted.is(sample.getItem()) && extracted.getCount() == count,
                    "Crate extraction must return the full stack without duplication");
            helper.assertTrue(crate.isEmpty(), "Crate extraction must leave the slot empty");
        }
        crate.clearContent();
        player.discard();
    }

    private static ItemStack stack(String id)
    {
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        if(item == Items.AIR)
            throw new IllegalStateException("Missing item " + id);
        return new ItemStack(item);
    }

    private static TagKey<Item> tag(String id)
    {
        return TagKey.create(Registries.ITEM, ResourceLocation.parse(id));
    }

    private static void whenDone(GameTestHelper helper, CompletableFuture<?> future, Runnable action)
    {
        helper.runAfterDelay(1, new Runnable()
        {
            private int waited;

            @Override
            public void run()
            {
                if(future.isDone())
                    action.run();
                else if(++waited > 200)
                    helper.assertTrue(false, "The resource reload did not finish");
                else
                    helper.runAfterDelay(1, this);
            }
        });
    }

    private static void writeOverridePack(Path pack)
    {
        try
        {
            Files.createDirectories(pack.resolve("data/tfie/tfc/item_size/immersiveengineering"));
            Files.writeString(pack.resolve("pack.mcmeta"),
                    "{\"pack\":{\"pack_format\":48,\"description\":\"TFIE GameTest item sizes\"}}",
                    StandardCharsets.UTF_8);
            Files.writeString(pack.resolve(
                            "data/tfie/tfc/item_size/immersiveengineering/plate.json"),
                    """
                    {"ingredient":{"tag":"tfie:item_size/immersiveengineering/plate"},
                    "size":"huge","weight":"very_heavy"}
                    """, StandardCharsets.UTF_8);
        }
        catch(IOException exception)
        {
            throw new IllegalStateException("Could not write the item size GameTest pack", exception);
        }
    }

    private static void deletePack(Path pack)
    {
        try(var paths = Files.walk(pack))
        {
            for(Path path : paths.sorted(java.util.Comparator.reverseOrder()).toList())
                Files.deleteIfExists(path);
        }
        catch(IOException exception)
        {
            throw new IllegalStateException("Could not remove the item size GameTest pack", exception);
        }
    }
}
