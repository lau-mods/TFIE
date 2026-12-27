package net.claustra01.tfie.mixin.excavator;

import blusunrize.immersiveengineering.common.blocks.multiblocks.logic.BucketWheelLogic;
import net.claustra01.tfie.common.excavator.BucketDrops;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Mixin(value = BucketWheelLogic.State.class, remap = false)
public abstract class BucketWheelStateMixin implements BucketDrops
{
    @Unique private final Map<Integer, List<ItemStack>> tfie$extra = new HashMap<>();

    @Override
    public Map<Integer, List<ItemStack>> tfie$extraDrops()
    {
        return tfie$extra;
    }

    @Inject(method = "writeSaveNBT", at = @At("TAIL"))
    private void tfie$save(CompoundTag nbt, HolderLookup.Provider provider, CallbackInfo callback)
    {
        if(tfie$extra.isEmpty())
            return;
        CompoundTag extra = new CompoundTag();
        tfie$extra.forEach((bucket, stacks) ->
        {
            ListTag list = new ListTag();
            stacks.forEach(stack -> list.add(stack.save(provider)));
            extra.put(bucket.toString(), list);
        });
        nbt.put("tfie:extra_drops", extra);
    }

    @Inject(method = "readSaveNBT", at = @At("TAIL"))
    private void tfie$load(CompoundTag nbt, HolderLookup.Provider provider, CallbackInfo callback)
    {
        tfie$extra.clear();
        CompoundTag extra = nbt.getCompound("tfie:extra_drops");
        for(String key : extra.getAllKeys())
        {
            var stacks = new ArrayList<ItemStack>();
            for(Tag stack : extra.getList(key, Tag.TAG_COMPOUND))
                ItemStack.parse(provider, stack).ifPresent(stacks::add);
            tfie$extra.put(Integer.parseInt(key), stacks);
        }
    }
}
