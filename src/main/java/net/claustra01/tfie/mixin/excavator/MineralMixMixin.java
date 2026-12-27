package net.claustra01.tfie.mixin.excavator;

import blusunrize.immersiveengineering.api.excavator.MineralMix;
import net.claustra01.tfie.common.excavator.Deposits;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MineralMix.class, remap = false)
public abstract class MineralMixMixin
{
    @Inject(method = "getTranslationKey", at = @At("HEAD"), cancellable = true)
    private static void tfie$veinName(ResourceLocation id, CallbackInfoReturnable<String> callback)
    {
        String key = Deposits.translation(id);
        if(key != null)
            callback.setReturnValue(key);
    }
}
