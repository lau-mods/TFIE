package net.claustra01.tfie.mixin.excavator;

import blusunrize.immersiveengineering.api.excavator.MineralVein;
import blusunrize.immersiveengineering.common.util.commands.CommandMineral;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.claustra01.tfie.common.excavator.Deposits;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = CommandMineral.class, remap = false)
public abstract class CommandMineralMixin
{
    @ModifyExpressionValue(method = "getMineral(Lcom/mojang/brigadier/context/CommandContext;Lnet/minecraft/server/level/ColumnPos;)V",
            at = @At(value = "FIELD",
                    target = "Lblusunrize/immersiveengineering/api/excavator/ExcavatorHandler;mineralVeinYield:I",
                    ordinal = 1))
    private static int tfie$scaledYield(int base, @Local MineralVein vein)
    {
        return Math.max(vein.getDepletion(), Deposits.yield(vein.getMineralName()));
    }
}
