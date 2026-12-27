package net.claustra01.tfie.gametest.excavator;

import blusunrize.immersiveengineering.api.excavator.MineralVein;
import net.claustra01.tfie.common.excavator.Deposits;
import net.claustra01.tfie.common.excavator.VeinMix;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class MiningTests
{
    private static final BlockPos CENTER = new BlockPos(3, 2, 3);

    private static MineralVein vein(GameTestHelper helper, String dimension, String name)
    {
        BlockPos pos = helper.absolutePos(CENTER);
        return new MineralVein(new ColumnPos(pos.getX(), pos.getZ()),
                ExcavatorGameTests.id("minecraft/"+dimension, name), 20);
    }

    static void ores(GameTestHelper helper)
    {
        var level = helper.getLevel();
        var pos = helper.absolutePos(CENTER);
        helper.setBlock(CENTER.below(), Blocks.DIAMOND_ORE);
        var random = RandomSource.create(2345);
        var vein = vein(helper, "overworld", "shared");
        VeinMix mix = (VeinMix)vein.getMineral(level);
        helper.assertValueEqual(mix.failChance, 0F, "No base failure");
        helper.assertValueEqual(Deposits.yield(vein.getMineralName()), 3200, "Scaled effective yield");
        var counts = new HashMap<String, Integer>();
        int attempts = 24000;
        for(int offset : List.of(0, 16))
        {
            int successes = 0;
            BlockPos target = pos.east(offset);
            for(int trial = 0; trial < attempts; trial++)
                for(ItemStack stack : mix.mine(level, target, vein, random))
                {
                    String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
                    if(path.startsWith("ore/"))
                    {
                        successes++;
                        if(offset == 0)
                            counts.merge(path, 1, Integer::sum);
                    }
                }
            if(offset == 0)
                helper.assertValueEqual(successes, attempts, "Center must always yield ore");
            else
            {
                double expected = 1-0.64*0.64*(3-2*0.64);
                helper.assertTrue(Math.abs(successes/(double)attempts-expected) < 0.012, "Success count "+successes);
            }
            if(offset == 0)
                for(var ore : Map.of("native_copper", 0.75, "native_gold", 0.25).entrySet())
                    for(var grade : Map.of("poor", 0.7, "normal", 0.25, "rich", 0.05).entrySet())
                    {
                        String key = "ore/"+grade.getKey()+"_"+ore.getKey();
                        helper.assertTrue(Math.abs(counts.getOrDefault(key, 0)/(double)successes
                                -ore.getValue()*grade.getValue()) < 0.02, key+" "+counts);
                    }
        }
        for(String name : List.of("hosts", "multi", "graphite"))
        {
            var sample = name.equals("graphite") ? vein(helper, "the_end", "shared")
                    : vein(helper, "overworld", name);
            var deposit = (VeinMix)sample.getMineral(level);
            Block block = switch(name)
            {
                case "hosts" -> Blocks.ANCIENT_DEBRIS;
                case "multi" -> Blocks.POTTED_POPPY;
                default -> BuiltInRegistries.BLOCK.get(ResourceLocation.parse("tfc:ore/graphite/granite"));
            };
            for(int trial = 0; trial < 32; trial++)
            {
                var actual = deposit.mine(level, pos, sample, random);
                var expected = Block.getDrops(block.defaultBlockState(), level, pos, null, null,
                        new ItemStack(Items.NETHERITE_PICKAXE));
                helper.assertValueEqual(expected.size(), name.equals("multi") ? 2 : 1, name+" fixture");
                helper.assertValueEqual(actual.size(), expected.size(), name+" stacks");
                for(int i = 0; i < expected.size(); i++)
                    helper.assertTrue(ItemStack.matches(actual.get(i), expected.get(i)), name+" drops");
            }
        }
        helper.assertEntityNotPresent(EntityType.EXPERIENCE_ORB);
        helper.assertBlockPresent(Blocks.DIAMOND_ORE, CENTER.below());
        helper.succeed();
    }

    static void rocks(GameTestHelper helper)
    {
        boolean overdims = ModList.get().isLoaded("tfcoverdims");
        helper.assertValueEqual(overdims, "Overdims".equals(System.getProperty("tfie.gametest.excavator")), "Overdims");
        var level = helper.getLevel();
        var pos = helper.absolutePos(CENTER).east(20);
        var granite = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("tfc:rock/raw/granite"));
        var hosts = List.of(granite, Blocks.NETHERRACK, Blocks.END_STONE, Blocks.BLACKSTONE);
        for(String name : List.of("hosts", "rocks"))
        {
            var template = vein(helper, "overworld", name);
            VeinMix mix = (VeinMix)template.getMineral(level);
            var counts = new int[4];
            var representatives = new MineralVein[4];
            for(int i = 0; i < 4000; i++)
            {
                var sample = new MineralVein(new ColumnPos(i * 17, i * 31), template.getMineralName(), 20);
                int index = hosts.indexOf(mix.host(sample).rock());
                helper.assertTrue(index >= 0, name+" unexpected host rock");
                counts[index]++;
                if(representatives[index] == null)
                    representatives[index] = sample;
            }
            for(int index = 0; index < hosts.size(); index++)
            {
                helper.assertTrue(Math.abs(counts[index]-1000) <= 100, "Host selections "+counts[index]);
                MineralVein fixed = representatives[index];
                Block block = hosts.get(index);
                BlockPos edge = new BlockPos(fixed.getPos().x() + 20, pos.getY(), fixed.getPos().z());
                var random = RandomSource.create(916 + index);
                var reference = RandomSource.create(916 + index);
                for(int trial = 0; trial < 200; trial++)
                {
                    var actual = mix.mine(level, edge, fixed, random);
                    reference.nextFloat();
                    var params = new LootParams.Builder(level)
                            .withParameter(LootContextParams.TOOL, new ItemStack(Items.NETHERITE_PICKAXE))
                            .withParameter(LootContextParams.BLOCK_STATE, block.defaultBlockState())
                            .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(edge))
                            .create(LootContextParamSets.BLOCK);
                    var expected = level.getServer().reloadableRegistries().getLootTable(block.getLootTable())
                            .getRandomItems(params, reference);
                    helper.assertValueEqual(actual.size(), expected.size(), name+" host drops count "+block);
                    for(int i = 0; i < expected.size(); i++)
                        helper.assertTrue(ItemStack.matches(expected.get(i), actual.get(i)),
                                name+" wrong host drops "+block);
                    if(index > 0 && !overdims)
                        helper.assertTrue(actual.size() == 1 && actual.getFirst().is(block.asItem())
                                && actual.getFirst().getCount() == 1, "Expected raw host block drop "+block);
                    else
                    {
                        int count = actual.getFirst().getCount();
                        helper.assertTrue(count >= (index == 0 ? 1 : 2) && count <= 4, "Loose count "+count);
                    }
                }
            }
        }
        helper.succeed();
    }
}
