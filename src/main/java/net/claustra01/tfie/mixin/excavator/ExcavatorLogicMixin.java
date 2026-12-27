package net.claustra01.tfie.mixin.excavator;

import blusunrize.immersiveengineering.api.excavator.ExcavatorHandler;
import blusunrize.immersiveengineering.api.excavator.MineralMix;
import blusunrize.immersiveengineering.api.excavator.MineralVein;
import blusunrize.immersiveengineering.api.excavator.MineralWorldInfo;
import blusunrize.immersiveengineering.api.multiblocks.blocks.env.IMultiblockBEHelperMaster;
import blusunrize.immersiveengineering.api.multiblocks.blocks.env.IMultiblockLevel;
import blusunrize.immersiveengineering.common.blocks.multiblocks.logic.BucketWheelLogic;
import blusunrize.immersiveengineering.common.blocks.multiblocks.logic.ExcavatorLogic;
import blusunrize.immersiveengineering.common.util.DroppingMultiblockOutput;
import com.llamalad7.mixinextras.sugar.Local;
import net.claustra01.tfie.common.excavator.BucketDrops;
import net.claustra01.tfie.common.excavator.Deposits;
import net.claustra01.tfie.common.excavator.VeinMix;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import java.util.List;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ExcavatorLogic.class, remap = false)
public abstract class ExcavatorLogicMixin
{
    @Shadow @Final public static BlockPos WHEEL_CENTER;

    @Shadow
    private static IMultiblockBEHelperMaster<BucketWheelLogic.State> getWheel(IMultiblockLevel level)
    {
        throw new AssertionError();
    }

    @Inject(method = "computeComparatorValue", at = @At("HEAD"), cancellable = true)
    private static void tfie$comparator(ExcavatorLogic.State state, IMultiblockLevel level,
            CallbackInfoReturnable<Integer> callback)
    {
        if(!Deposits.enabled() || ExcavatorHandler.mineralVeinYield <= 0)
            return;
        if(getWheel(level) == null)
        {
            callback.setReturnValue(0);
            return;
        }
        MineralWorldInfo info = ExcavatorHandler.getMineralWorldInfo(level.getRawLevel(), level.toAbsolute(WHEEL_CENTER));
        if(info == null || info.getAllVeins().isEmpty())
        {
            callback.setReturnValue(0);
            return;
        }
        var veins = info.getAllVeins();
        float sum = 0F;
        for(var entry : veins)
        {
            MineralVein vein = entry.getFirst();
            int yield = Deposits.yield(vein.getMineralName());
            sum += Math.max(0F, (yield - vein.getDepletion()) / (float)yield);
        }
        callback.setReturnValue(Mth.ceil((sum / veins.size()) * 15.0F));
    }

    @Inject(method = "fillBucket", at = @At("HEAD"), cancellable = true)
    private void tfie$mine(MineralVein vein, MineralMix mix, BlockPos pos, BucketWheelLogic.State wheel,
            int bucket, IMultiblockLevel level, CallbackInfoReturnable<Boolean> callback)
    {
        if(mix instanceof VeinMix deposit)
        {
            ServerLevel server = (ServerLevel)level.getRawLevel();
            var stacks = deposit.mine(server, pos, vein, server.random);
            if(!stacks.isEmpty())
                wheel.digStacks.set(bucket, stacks.getFirst());
            if(stacks.size() > 1)
                ((BucketDrops)wheel).tfie$extraDrops().put(bucket, List.copyOf(stacks.subList(1, stacks.size())));
            else
                ((BucketDrops)wheel).tfie$extraDrops().remove(bucket);
            callback.setReturnValue(!stacks.isEmpty());
        }
    }

    @Redirect(method = "tickServer", at = @At(value = "INVOKE",
            target = "Lblusunrize/immersiveengineering/common/util/DroppingMultiblockOutput;insertOrDrop(Lnet/minecraft/world/item/ItemStack;Lblusunrize/immersiveengineering/api/multiblocks/blocks/env/IMultiblockLevel;)V"))
    private void tfie$emptyBucket(DroppingMultiblockOutput output, ItemStack stack, IMultiblockLevel level,
            @Local BucketWheelLogic.State wheel, @Local(ordinal = 0) int target)
    {
        output.insertOrDrop(stack, level);
        var extra = ((BucketDrops)wheel).tfie$extraDrops().remove(target);
        if(extra != null)
            extra.forEach(drop -> output.insertOrDrop(drop, level));
    }
}
