package net.claustra01.tfie.gametest.excavator;

import blusunrize.immersiveengineering.api.crafting.IERecipeTypes;
import blusunrize.immersiveengineering.api.excavator.ExcavatorHandler;
import blusunrize.immersiveengineering.api.excavator.ExcavatorHandler.MineralSelection;
import blusunrize.immersiveengineering.api.excavator.MineralMix;
import blusunrize.immersiveengineering.api.excavator.MineralVein;
import blusunrize.immersiveengineering.common.IESaveData;
import net.claustra01.tfie.common.excavator.Deposits;
import net.claustra01.tfie.common.excavator.VeinMix;
import net.claustra01.tfie.config.TFIEConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;

@GameTestHolder("tfie_excavator")
public final class ExcavatorGameTests
{
    private static final String PHASE = System.getProperty("tfie.gametest.excavator", "");
    private static final String TEMPLATE = "tfie_excavator:gametest/empty_platform";

    @GameTestGenerator
    public static List<TestFunction> tests()
    {
        var tests = new ArrayList<TestFunction>();
        if(PHASE.isEmpty())
            return tests;
        if(PHASE.equals("Prepare") || PHASE.equals("Disabled"))
            tests.add(new TestFunction("mixes", "replacement_and_reload", TEMPLATE, 500, 0, true,
                    ExcavatorGameTests::reload));
        if(PHASE.equals("Prepare") || PHASE.equals("Overdims"))
        {
            tests.add(new TestFunction("selection", "dimensions_and_sizes", TEMPLATE, 100, 0, true,
                    ExcavatorGameTests::selection));
            tests.add(new TestFunction("loot", "host_rock_loot", TEMPLATE, 100, 0, true,
                    MiningTests::rocks));
        }
        if(PHASE.equals("Prepare"))
            tests.add(new TestFunction("loot", "density_and_block_loot", TEMPLATE, 100, 0, true,
                    MiningTests::ores));
        tests.add(new TestFunction("save", "saved_deposits", TEMPLATE, 100, 0, true,
                ExcavatorGameTests::restart));
        return tests;
    }

    static ResourceLocation id(String dimension, String vein)
    {
        return ResourceLocation.parse("tfie:excavator/"+dimension+"/"
                +HexFormat.of().formatHex(vein.getBytes(StandardCharsets.UTF_8)));
    }

    private static void reload(GameTestHelper helper)
    {
        var server = helper.getLevel().getServer();
        boolean enabled = PHASE.equals("Prepare");
        helper.assertValueEqual(TFIEConfig.REPLACE_MINERAL_DEPOSITS.get(), enabled, "replacement");
        helper.assertValueEqual(TFIEConfig.MINIMUM_VEIN_SIZE.get(), 20, "minimum");
        checkMixes(helper, enabled);
        Path file = Path.of("config/tfcm/overworld.yaml");
        try
        {
            String original = Files.readString(file);
            Files.writeString(file, "veins: []");
            TFIEConfig.REPLACE_MINERAL_DEPOSITS.set(!enabled);
            TFIEConfig.MINIMUM_VEIN_SIZE.set(100);
            server.reloadResources(server.getPackRepository().getSelectedIds()).join();
            checkMixes(helper, enabled);
            Files.writeString(file, original);
            TFIEConfig.REPLACE_MINERAL_DEPOSITS.set(enabled);
            TFIEConfig.MINIMUM_VEIN_SIZE.set(20);
        }
        catch(IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
        helper.succeed();
    }

    private static void checkMixes(GameTestHelper helper, boolean enabled)
    {
        ServerLevel level = helper.getLevel();
        var recipes = level.getRecipeManager().getAllRecipesFor(IERecipeTypes.MINERAL_MIX.get());
        var names = MineralMix.RECIPES.getRecipeNames(level);
        helper.assertValueEqual(names.size(), recipes.size(), "IE cache and RecipeManager");
        for(String id : List.of("immersiveengineering:super_mineral_vein", "othermod:foreign_mix", "testpack:foreign_mix"))
            helper.assertValueEqual(names.contains(ResourceLocation.parse(id)), !enabled, id);
        helper.assertValueEqual(names.stream().filter(key -> key.getNamespace().equals("immersiveengineering")
                && key.getPath().startsWith("mineral/")).count(), enabled ? 0L : 23L, "standard mixes");
        var selection = new MineralSelection(level, Set.of(level.getBiome(BlockPos.ZERO)));
        helper.assertTrue(selection.getTotalWeight() > 0, "No minerals available");
        helper.assertTrue(recipes.stream().allMatch(holder -> (holder.value() instanceof VeinMix) == enabled),
                "Mixed upstream and YAML recipes");
        if(enabled)
        {
            var shared = id("minecraft/overworld", "shared");
            helper.assertTrue(names.contains(shared), "YAML snapshot missing");
            helper.assertValueEqual(MineralMix.getTranslationKey(shared), "tfcm.ore_name.native_copper", "translated name");
        }
        else
        {
            var nether = level.getServer().getLevel(Level.NETHER);
            var upstream = new MineralSelection(nether, Set.of(nether.getBiome(BlockPos.ZERO)));
            helper.assertTrue(upstream.getMinerals().stream().anyMatch(holder ->
                    holder.id().toString().equals("othermod:foreign_mix")
                            && !holder.value().getRandomOre(new java.util.Random(23)).isEmpty()), "Foreign mining");
        }
    }

    private static void selection(GameTestHelper helper)
    {
        boolean all = PHASE.equals("Overdims");
        helper.assertValueEqual(TFIEConfig.MINIMUM_VEIN_SIZE.get(), all ? 0 : 20, "minimum");
        var server = helper.getLevel().getServer();
        var surface = new MineralSelection(helper.getLevel(), Set.of());
        helper.assertValueEqual(surface.getMinerals().size(), 4, "Disabled, geode or unresolved ore");
        var end = new MineralSelection(server.getLevel(Level.END), Set.of());
        helper.assertValueEqual(end.getMinerals().size(), all ? 9 : 6, "Distinct deposits in End");
        for(String type : List.of("cluster", "disc", "pipe"))
            for(int size : List.of(19, 20, 21))
            {
                String name = type.equals("cluster") && size == 20 ? "shared" : type+"_"+size;
                helper.assertValueEqual(end.getMinerals().stream().anyMatch(holder ->
                        holder.id().equals(id("minecraft/the_end", name))), size >= 20 || all, name);
            }
        var deep = Deposits.candidates(ResourceLocation.parse("fixture:deep/ore"));
        helper.assertValueEqual(deep.mixes().iterator().next().value().outputs.getFirst().stack().get().getItem(), Items.IRON_BLOCK,
                "Custom dimension path");
        helper.assertValueEqual(MineralMix.getTranslationKey(
                        id("fixture/deep/ore", "shared")), "tfie.vein.fixture", "TFIE-owned vein name");
        helper.assertTrue(Deposits.candidates(ResourceLocation.parse("fixture:missing")) == null, "Missing file");
        helper.assertTrue(Deposits.candidates(ResourceLocation.parse("fixture:empty")).mixes().isEmpty(), "Empty file");
        helper.assertValueEqual(Deposits.candidates(ResourceLocation.parse("fixture:small")).mixes().size(),
                all ? 1 : 0, "Filtered file");
        ratio(helper, server.getLevel(Level.NETHER), 0.8);
        helper.succeed();
    }

    private static void ratio(GameTestHelper helper, ServerLevel level, double expected)
    {
        var selection = new MineralSelection(level, Set.of(level.getBiome(BlockPos.ZERO)));
        var mixes = List.copyOf(selection.getMinerals());
        helper.assertValueEqual(mixes.size(), 2, "Nether candidates");
        RandomSource random = RandomSource.create(9184);
        int common = 0;
        for(int i = 0; i < 10000; i++)
            if(mixes.get(selection.getRandomWeight(random)).id().equals(id("minecraft/the_nether", "shared")))
                common++;
        helper.assertTrue(Math.abs(common/10000D-expected) < 0.02, "Unexpected inverse rarity count "+common);
    }

    private static void restart(GameTestHelper helper)
    {
        var server = helper.getLevel().getServer();
        ServerLevel level = server.getLevel(Level.NETHER);
        var shared = id("minecraft/the_nether", "shared");
        int yield = ExcavatorHandler.mineralVeinYield;
        boolean prepare = PHASE.equals("Prepare");
        boolean active = !PHASE.equals("Disabled");
        boolean changed = PHASE.equals("Verify");
        if(changed)
            ratio(helper, level, 1D/3);
        // The rarity, minimum size and removal changes each affect a different saved deposit.
        for(String name : List.of("rare", "shared", "pipe_21"))
        {
            boolean rare = name.equals("rare");
            var world = rare ? level : server.getLevel(Level.END);
            var id = id(rare ? "minecraft/the_nether" : "minecraft/the_end", name);
            var pos = new ColumnPos(name.equals("shared") ? 6000 : 6100, 4000);
            if(prepare)
            {
                var vein = new MineralVein(pos, id, 23);
                vein.setDepletion(234);
                ExcavatorHandler.addVein(world.dimension(), vein);
            }
            var stored = ExcavatorHandler.getMineralVeinList().get(world.dimension()).stream()
                    .filter(vein -> vein.getPos().equals(pos)).findFirst().orElseThrow();
            helper.assertValueEqual(stored.getMineralName(), id, "Stable ID");
            helper.assertValueEqual(stored.getRadius(), 23, "Stable radius");
            helper.assertValueEqual(stored.getDepletion(), 234, "Stable depletion");
            var center = new BlockPos(pos.x(), 50, pos.z());
            boolean visible = active && (rare || !changed);
            helper.assertValueEqual(ExcavatorHandler.getMineralWorldInfo(world, center).getAllVeins().size(),
                    visible ? 1 : 0, "Drill visibility "+name);
            helper.assertValueEqual(ExcavatorHandler.getRandomMineral(world, center) != null, visible,
                    "Mining visibility "+name);
        }
        for(int index : List.of(0, 1))
        {
            var pos = new ColumnPos(5000+index*100, 4000);
            int depletion = index == 0 ? 317 : yield;
            if(prepare)
            {
                var vein = new MineralVein(pos, shared, 31);
                vein.setDepletion(depletion);
                ExcavatorHandler.addVein(Level.NETHER, vein);
            }
            var stored = ExcavatorHandler.getMineralVeinList().get(Level.NETHER).stream()
                    .filter(vein -> vein.getPos().equals(pos)).findFirst().orElseThrow();
            helper.assertValueEqual(stored.getMineralName(), shared, "Saved vein id");
            helper.assertValueEqual(stored.getRadius(), 31, "Saved radius");
            helper.assertValueEqual(stored.getDepletion(), depletion, "Saved depletion");
            helper.assertValueEqual(stored.isDepleted(), index == 1, "Exhaustion");
            var center = new BlockPos(pos.x(), 50, pos.z());
            var info = ExcavatorHandler.getMineralWorldInfo(level, center);
            helper.assertValueEqual(info.getAllVeins().size(), active ? 1 : 0, "Drill visibility");
            helper.assertValueEqual(ExcavatorHandler.getRandomMineral(level, center) != null, active, "Mining visibility");
            if(active)
            {
                var mix = (VeinMix)stored.getMineral(level);
                int expectedYield = changed ? 13440 : 3360;
                helper.assertValueEqual(mix.failChance, 0F, "No base failure");
                helper.assertValueEqual(Deposits.yield(shared), expectedYield, "Scaled effective yield");
                helper.assertValueEqual(mix.background == Blocks.NETHERRACK, !changed, "Host");
                var probe = new MineralVein(pos, shared, 31);
                probe.setDepletion(3360);
                helper.assertValueEqual(probe.isDepleted(), !changed, "Density change updates exhaustion threshold");
                var random = RandomSource.create(547);
                boolean mined = false;
                for(int i = 0; i < 32; i++)
                    for(var drop : mix.mine(level, center, stored, random))
                    {
                        helper.assertTrue(index == 0, "Depleted vein yielded items");
                        if(drop.is(changed ? Items.DIAMOND_BLOCK : Items.ANCIENT_DEBRIS))
                            mined = true;
                    }
                helper.assertValueEqual(mined, index == 0, "New mining conditions");
            }
        }
        if(prepare)
        {
            IESaveData.markInstanceDirty();
            server.saveEverything(false, true, false);
        }
        helper.succeed();
    }
}
