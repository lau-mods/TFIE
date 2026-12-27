package net.claustra01.tfie.mixin.excavator;

import blusunrize.immersiveengineering.api.excavator.MineralMix;
import blusunrize.immersiveengineering.common.items.CoresampleItem;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.claustra01.tfie.common.excavator.Deposits;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Objects;

@Mixin(value = CoresampleItem.class, remap = false)
public abstract class CoresampleItemMixin
{
    // Previously drilled samples can outlive a deleted recipe. IE dereferences it in both views.
    @ModifyVariable(method = "getCoresampleInfo", at = @At("HEAD"), argsOnly = true)
    private static CoresampleItem.ItemData tfie$visible(CoresampleItem.ItemData data,
            @Local(argsOnly = true) Level level)
    {
        if(level == null)
            return data;
        var veins = data.veins().stream()
                .filter(vein -> MineralMix.RECIPES.getById(level, vein.mineral()) != null).toList();
        return new CoresampleItem.ItemData(data.position(), veins, data.timestamp());
    }

    @Inject(method = "getMineralMixes", at = @At("RETURN"), cancellable = true)
    private static void tfie$model(CallbackInfoReturnable<List<RecipeHolder<MineralMix>>> callback)
    {
        callback.setReturnValue(callback.getReturnValue().stream().filter(Objects::nonNull).toList());
    }

    @ModifyExpressionValue(method = "lambda$getCoresampleInfo$0",
            at = @At(value = "FIELD",
                    target = "Lblusunrize/immersiveengineering/api/excavator/ExcavatorHandler;mineralVeinYield:I",
                    ordinal = 0))
    private static int tfie$scaledSampleYield(int base, @Local(argsOnly = true) CoresampleItem.VeinSample sample)
    {
        return Math.max(sample.depletion(), Deposits.yield(sample.mineral()));
    }
}
