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
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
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
    private static final List<TagKey<Item>> LOOSE_ROCK = List.of(
            "c:stones/loose", "tfc:stones/loose/igneous_intrusive", "tfc:stones/loose/igneous_extrusive",
            "tfc:stones/loose/metamorphic", "tfc:stones/loose/sedimentary").stream()
            .map(id -> TagKey.create(Registries.ITEM, ResourceLocation.parse(id))).toList();

    public record Host(Block rock, Weighted<Block> ores) {}

    private final List<Host> hosts;

    VeinMix(Vein vein)
    {
        // The core sample model uses the same ore variants in the first host's texture.
        super(sample(vein.blocksByRock().values().iterator().next()), List.of(), 1, 1-vein.density(),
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

    public Host host(RandomSource random)
    {
        return hosts.get(random.nextInt(hosts.size()));
    }

    public List<ItemStack> mine(ServerLevel level, BlockPos pos, MineralVein vein, RandomSource random)
    {
        if(vein.isDepleted())
            return List.of();
        Host host = host(random);
        boolean success = random.nextFloat() >= failChance && random.nextFloat() >= vein.getFailChance(pos);
        Block block = success ? host.ores().get(random.nextDouble()) : host.rock();
        // Evaluate the table directly. Raw rock's getDrops would add TFCLoot.ISOLATED at an exposed wheel.
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.BLOCK_STATE, block.defaultBlockState())
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                .withParameter(LootContextParams.TOOL, new ItemStack(Items.NETHERITE_PICKAXE))
                .create(LootContextParamSets.BLOCK);
        List<ItemStack> stacks = level.getServer().reloadableRegistries().getLootTable(block.getLootTable())
                .getRandomItems(params, random);
        if(!success)
            stacks.removeIf(stack -> LOOSE_ROCK.stream().noneMatch(stack::is));
        return stacks;
    }
}
