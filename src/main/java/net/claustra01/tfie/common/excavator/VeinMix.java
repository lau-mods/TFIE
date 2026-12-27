package net.claustra01.tfie.common.excavator;

import blusunrize.immersiveengineering.api.crafting.StackWithChance;
import blusunrize.immersiveengineering.api.excavator.MineralMix;
import blusunrize.immersiveengineering.api.excavator.MineralVein;
import com.mojang.datafixers.util.Pair;
import net.claustra01.tfcm.worldgen.WorldgenDefinition.Vein;
import net.claustra01.tfcm.worldgen.WorldgenDefinition.WeightedBlock;
import net.dries007.tfc.util.collections.Weighted;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class VeinMix extends MineralMix
{
    public record Host(Block rock, Weighted<Block> ores) {}

    private final List<Host> hosts;

    VeinMix(Vein vein)
    {
        // The core sample model uses the same ore variants in the first host's texture.
        // Density and size scale the effective vein reserve instead of adding base failure chance.
        super(sample(vein.blocksByRock().values().iterator().next()), List.of(), 1, 0F,
                List.of(), block(vein.blocksByRock().keySet().iterator().next()));
        hosts = vein.blocksByRock().entrySet().stream().map(entry -> new Host(block(entry.getKey()),
                new Weighted<>(entry.getValue().stream().map(ore -> Pair.of(block(ore.block()), ore.weight()))
                        .toList()))).toList();
    }

    private static List<StackWithChance> sample(List<WeightedBlock> ores)
    {
        double total = ores.stream().mapToDouble(WeightedBlock::weight).sum();
        return ores.stream().map(ore -> new StackWithChance(new ItemStack(block(ore.block())),
                (float)(ore.weight()/total))).filter(stack -> !stack.stack().get().isEmpty()).toList();
    }

    private static Block block(String id)
    {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
    }

    public Host host(MineralVein vein)
    {
        if(hosts.size() == 1)
            return hosts.getFirst();
        long seed = ((long)vein.getPos().x() * 0x9E3779B97F4A7C15L)
                ^ ((long)vein.getPos().z() * 0xBF58476D1CE4E5B9L)
                ^ ((long)vein.getMineralName().toString().hashCode() * 0x94D049BB133111EBL);
        seed ^= seed >>> 30;
        seed *= 0xBF58476D1CE4E5B9L;
        seed ^= seed >>> 27;
        seed *= 0x94D049BB133111EBL;
        seed ^= seed >>> 31;
        return hosts.get(Math.floorMod(seed, hosts.size()));
    }

    public List<ItemStack> mine(ServerLevel level, BlockPos pos, MineralVein vein, RandomSource random)
    {
        if(vein.isDepleted())
            return List.of();
        Host host = host(vein);
        boolean success = random.nextFloat() >= vein.getFailChance(pos);
        Block block = success ? host.ores().get(random.nextDouble()) : host.rock();
        // Evaluate the table directly. Raw rock's getDrops would add TFCLoot.ISOLATED at an exposed wheel.
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.BLOCK_STATE, block.defaultBlockState())
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                .withParameter(LootContextParams.TOOL, new ItemStack(Items.NETHERITE_PICKAXE))
                .create(LootContextParamSets.BLOCK);
        List<ItemStack> stacks = level.getServer().reloadableRegistries().getLootTable(block.getLootTable())
                .getRandomItems(params, random);
        return stacks;
    }
}
