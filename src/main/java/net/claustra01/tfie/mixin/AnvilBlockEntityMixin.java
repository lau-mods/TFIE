package net.claustra01.tfie.mixin;

import blusunrize.immersiveengineering.common.register.IEItems;
import net.dries007.tfc.common.blockentities.AnvilBlockEntity;
import net.dries007.tfc.common.component.forge.ForgeStep;
import net.dries007.tfc.common.recipes.AnvilRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(AnvilBlockEntity.class)
public abstract class AnvilBlockEntityMixin
{
    @Unique
    private static final ResourceLocation TFIE_HIGH_CARBON_STEEL =
            ResourceLocation.fromNamespaceAndPath("tfc", "anvil/metal/ingot/high_carbon_steel");

    @Redirect(method = "work", at = @At(value = "INVOKE", target =
            "Lnet/dries007/tfc/common/recipes/AnvilRecipe;checkComplete" +
                    "(Lnet/dries007/tfc/common/recipes/AnvilRecipe$Inventory;)Z"))
    private boolean tfie$giveHighCarbonSteelSlag(AnvilRecipe recipe, AnvilRecipe.Inventory inventory,
                                                  ServerPlayer player, ForgeStep step)
    {
        boolean complete = recipe.checkComplete(inventory);
        if(complete && TFIE_HIGH_CARBON_STEEL.equals(AnvilRecipe.getId(recipe)))
        {
            ItemStack slag = new ItemStack(IEItems.Ingredients.SLAG.get());
            if(!player.getInventory().add(slag))
            {
                BlockPos pos = ((AnvilBlockEntity)(Object)this).getBlockPos();
                Containers.dropItemStack(player.level(), pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, slag);
            }
        }
        return complete;
    }
}
