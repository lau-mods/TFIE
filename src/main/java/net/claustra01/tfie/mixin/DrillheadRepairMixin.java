package net.claustra01.tfie.mixin;

import blusunrize.immersiveengineering.common.EventHandler;
import blusunrize.immersiveengineering.common.register.IEItems;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = EventHandler.class, remap = false)
public abstract class DrillheadRepairMixin
{
    @Unique
    private static final TagKey<Item> TFIE_WROUGHT_IRON = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("c", "ingots/wrought_iron"));
    @Unique
    private static final TagKey<Item> TFIE_CAST_IRON = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("c", "ingots/cast_iron"));

    @ModifyExpressionValue(method = "onAnvilChange", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/Item;isValidRepairItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean tfie$checkIronHeadMaterial(boolean valid, AnvilUpdateEvent event)
    {
        if(!event.getLeft().is(IEItems.Tools.DRILLHEAD_IRON.get()))
            return valid;

        ItemStack material = event.getRight();
        if(material.is(TFIE_WROUGHT_IRON))
            return true;
        // Prevent vanilla anvil fallback for iron ingots accepted by the original head.
        if(material.is(Tags.Items.INGOTS_IRON) || material.is(TFIE_CAST_IRON))
            event.setCanceled(true);
        return false;
    }
}
