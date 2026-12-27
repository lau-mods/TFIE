package net.claustra01.tfie.mixin.excavator;

import blusunrize.immersiveengineering.api.excavator.ExcavatorHandler.MineralSelection;
import blusunrize.immersiveengineering.api.excavator.MineralMix;
import net.claustra01.tfie.common.excavator.Deposits;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

@Mixin(value = MineralSelection.class, remap = false)
public abstract class MineralSelectionMixin
{
    @Shadow @Final @Mutable private int totalWeight;
    @Shadow @Final @Mutable private Set<RecipeHolder<MineralMix>> validMinerals;
    @Unique private Deposits.Candidates tfie$candidates;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void tfie$dimension(Level level, Set<Holder<Biome>> biomes, CallbackInfo callback)
    {
        if(Deposits.enabled())
        {
            tfie$candidates = Deposits.candidates(level.dimension().location());
            validMinerals = tfie$candidates == null ? Set.of() : tfie$candidates.mixes();
            totalWeight = validMinerals.size();
        }
    }

    @Inject(method = "getRandomWeight", at = @At("HEAD"), cancellable = true)
    private void tfie$choose(RandomSource random, CallbackInfoReturnable<Integer> callback)
    {
        // IE subtracts one per mix, so a weighted index preserves fractional inverse rarities.
        if(tfie$candidates != null)
            callback.setReturnValue(tfie$candidates.indices().get(random.nextDouble()));
    }
}
