package net.claustra01.tfie.mixin.excavator;

import net.claustra01.tfcm.worldgen.VeinDisplaySync;
import net.claustra01.tfcm.worldgen.WorldgenDefinition.Dimension;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.Map;

@Mixin(value = VeinDisplaySync.class, remap = false)
public interface VeinDisplaySyncAccessor
{
    @Invoker("definitions")
    static Map<String, Dimension> tfie$definitions(MinecraftServer server)
    {
        throw new AssertionError();
    }
}
