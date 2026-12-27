package net.claustra01.tfie.common.excavator;

import blusunrize.immersiveengineering.api.crafting.IERecipeTypes;
import blusunrize.immersiveengineering.api.excavator.ExcavatorHandler;
import blusunrize.immersiveengineering.api.excavator.MineralMix;
import com.mojang.datafixers.util.Pair;
import io.netty.buffer.ByteBuf;
import net.claustra01.tfcm.config.TFCMConfig;
import net.claustra01.tfcm.worldgen.WorldgenDefinition.WeightedBlock;
import net.claustra01.tfie.TFIE;
import net.claustra01.tfie.config.TFIEConfig;
import net.claustra01.tfie.mixin.excavator.VeinDisplaySyncAccessor;
import net.dries007.tfc.util.collections.Weighted;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public final class Deposits
{
    public record Candidates(Set<RecipeHolder<MineralMix>> mixes, Weighted<Integer> indices) {}

    private record Meta(String name, double yieldScale)
    {
        private static final StreamCodec<ByteBuf, Meta> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Meta::name,
                ByteBufCodecs.DOUBLE, Meta::yieldScale,
                Meta::new);
    }

    private record Names(Map<ResourceLocation, Meta> entries) implements CustomPacketPayload
    {
        private static final Type<Names> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TFIE.MOD_ID, "vein_names"));

        @Override
        public Type<Names> type()
        {
            return TYPE;
        }
    }

    private static boolean enabled;
    private static final Map<ResourceLocation, Candidates> DIMENSIONS = new HashMap<>();
    private static Map<ResourceLocation, Meta> metadata = Map.of();

    private Deposits() {}

    public static void register(IEventBus bus)
    {
        bus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1").playToClient(Names.TYPE,
                StreamCodec.composite(ByteBufCodecs.map(HashMap::new, ResourceLocation.STREAM_CODEC,
                        Meta.STREAM_CODEC), Names::entries, Names::new),
                (payload, context) -> metadata = payload.entries()));
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) ->
                event.getRelevantPlayers().forEach(player -> PacketDistributor.sendToPlayer(player, new Names(metadata))));
        NeoForge.EVENT_BUS.addListener(Deposits::start);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (TagsUpdatedEvent event) ->
        {
            if(enabled && event.getUpdateCause() == TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD)
                replace(ServerLifecycleHooks.getCurrentServer());
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) ->
        {
            enabled = false;
            DIMENSIONS.clear();
            metadata = Map.of();
        });
    }

    private static void start(ServerAboutToStartEvent event)
    {
        DIMENSIONS.clear();
        metadata = Map.of();
        enabled = TFIEConfig.REPLACE_MINERAL_DEPOSITS.get();
        if(!enabled)
            return;
        int minimum = TFIEConfig.MINIMUM_VEIN_SIZE.get();
        Map<ResourceLocation, Meta> entries = new HashMap<>();
        VeinDisplaySyncAccessor.tfie$definitions(event.getServer()).forEach((dimension, definition) ->
        {
            Set<RecipeHolder<MineralMix>> mixes = new LinkedHashSet<>();
            var weights = new ArrayList<Pair<Integer, Double>>();
            for(var vein : definition.veins())
            {
                int size = vein.type().equals("tfc:pipe_vein") ? vein.radius() : vein.size();
                if(size < minimum || vein.blocksByRock().isEmpty()
                        || vein.blocksByRock().values().stream().flatMap(java.util.List::stream)
                        .anyMatch(Deposits::disabled))
                    continue;
                // YAML IDs are arbitrary strings. Keep them lossless in IE's ResourceLocation save field.
                ResourceLocation id = ResourceLocation.fromNamespaceAndPath(TFIE.MOD_ID,
                        "excavator/"+dimension.replace(':', '/')+"/"+HexFormat.of().formatHex(
                                vein.id().getBytes(StandardCharsets.UTF_8)));
                entries.put(id, new Meta(vein.name(), vein.density() * (size / 60.0D)));
                weights.add(Pair.of(mixes.size(), 1D/vein.rarity()));
                mixes.add(new RecipeHolder<>(id, new VeinMix(vein)));
            }
            DIMENSIONS.put(ResourceLocation.parse(dimension),
                    new Candidates(Collections.unmodifiableSet(mixes), new Weighted<>(weights)));
        });
        metadata = Map.copyOf(entries);
        replace(event.getServer());
    }

    private static boolean disabled(WeightedBlock block)
    {
        String path = ResourceLocation.parse(block.block()).getPath();
        if(path.startsWith("ore/"))
            path = path.split("/")[1].replaceFirst("^(poor|normal|rich)_", "");
        return !TFCMConfig.isOreEnabled(path);
    }

    private static void replace(MinecraftServer server)
    {
        var manager = server.getRecipeManager();
        var recipes = new ArrayList<RecipeHolder<?>>(manager.getOrderedRecipes());
        recipes.removeIf(recipe -> recipe.value().getType() == IERecipeTypes.MINERAL_MIX.get());
        DIMENSIONS.values().forEach(dimension -> recipes.addAll(dimension.mixes()));
        manager.replaceRecipes(recipes);
        ExcavatorHandler.resetCache();
    }

    public static boolean enabled()
    {
        return enabled;
    }

    public static Candidates candidates(ResourceLocation dimension)
    {
        return DIMENSIONS.get(dimension);
    }

    public static boolean active(ResourceLocation dimension, ResourceLocation id)
    {
        if(!enabled)
            return !id.getNamespace().equals(TFIE.MOD_ID) || !id.getPath().startsWith("excavator/");
        String path = id.getPath();
        return metadata.containsKey(id) && path.substring(0, path.lastIndexOf('/')).equals(
                "excavator/"+dimension.toString().replace(':', '/'));
    }

    public static String translation(ResourceLocation id)
    {
        Meta meta = metadata.get(id);
        return meta == null ? null : meta.name();
    }

    public static int yield(ResourceLocation id)
    {
        int base = ExcavatorHandler.mineralVeinYield;
        if(base <= 0)
            return 0;
        Meta meta = metadata.get(id);
        if(meta == null)
            return base;
        return Math.max(1, (int)Math.round(base * meta.yieldScale()));
    }
}
