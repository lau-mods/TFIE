package net.claustra01.tfie.mixin.excavator;

import blusunrize.immersiveengineering.api.excavator.MineralVein;
import net.claustra01.tfie.common.excavator.Deposits;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MineralVein.class, remap = false)
public abstract class MineralVeinMixin
{
    @Shadow public abstract ResourceLocation getMineralName();

    @Shadow public abstract int getDepletion();

    @Inject(method = "isDepleted", at = @At("HEAD"), cancellable = true)
    private void tfie$scaledDepletion(CallbackInfoReturnable<Boolean> callback)
    {
        int yield = Deposits.yield(getMineralName());
        callback.setReturnValue(yield > 0 && getDepletion() >= yield);
    }
}
