package net.claustra01.tfie.mixin.excavator;

import blusunrize.immersiveengineering.api.excavator.ExcavatorHandler;
import blusunrize.immersiveengineering.api.excavator.MineralVein;
import com.google.common.collect.Collections2;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.claustra01.tfie.common.excavator.Deposits;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Collection;

@Mixin(value = ExcavatorHandler.class, remap = false)
public abstract class ExcavatorHandlerMixin
{
    // Keep dormant veins in IESaveData, outside saturation, crossover and villager queries.
    @ModifyExpressionValue(method = {"generatePotentialVein", "findVeinsForVillager",
            "getMineralWorldInfo(Lnet/minecraft/world/level/Level;Lnet/minecraft/server/level/ColumnPos;)Lblusunrize/immersiveengineering/api/excavator/MineralWorldInfo;"},
            at = @At(value = "INVOKE", target = "Lcom/google/common/collect/Multimap;get(Ljava/lang/Object;)Ljava/util/Collection;"))
    private static Collection<MineralVein> tfie$active(Collection<MineralVein> veins, Level level)
    {
        return Collections2.filter(veins, vein -> Deposits.active(level.dimension().location(), vein.getMineralName()));
    }
}
