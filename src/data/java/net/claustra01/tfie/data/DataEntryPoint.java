package net.claustra01.tfie.data;

import net.claustra01.tfie.TFIE;
import net.claustra01.tfie.compat.ig.IGCatalog;
import net.claustra01.tfie.data.recipes.AnvilRecipes;
import net.claustra01.tfie.data.recipes.AlloySmelterRecipes;
import net.claustra01.tfie.data.recipes.ArcFurnaceRecipes;
import net.claustra01.tfie.data.recipes.BarrelRecipes;
import net.claustra01.tfie.data.recipes.BlueprintRecipes;
import net.claustra01.tfie.data.recipes.BlastFurnaceRecipes;
import net.claustra01.tfie.data.recipes.ChiselRecipes;
import net.claustra01.tfie.data.recipes.CokeOvenRecipes;
import net.claustra01.tfie.data.recipes.CraftingRecipes;
import net.claustra01.tfie.data.recipes.ClocheFertilizerRecipes;
import net.claustra01.tfie.data.recipes.ClocheRecipes;
import net.claustra01.tfie.data.recipes.CrusherRecipes;
import net.claustra01.tfie.data.recipes.FermenterRecipes;
import net.claustra01.tfie.data.recipes.HeatRecipes;
import net.claustra01.tfie.data.recipes.IECraftingRecipes;
import net.claustra01.tfie.data.recipes.MetalPressRecipes;
import net.claustra01.tfie.data.recipes.MixerRecipes;
import net.claustra01.tfie.data.recipes.RecipeOverrides;
import net.claustra01.tfie.data.recipes.RefineryRecipes;
import net.claustra01.tfie.data.recipes.SawmillRecipes;
import net.claustra01.tfie.data.recipes.SqueezerRecipes;
import net.claustra01.tfie.data.ig.IGMetallurgyRecipes;
import net.claustra01.tfie.data.ig.IGBloomeryRecipes;
import net.claustra01.tfie.data.ig.IGPelletizerRecipes;
import net.claustra01.tfie.data.ig.IGRegistrationCatalog;
import net.claustra01.tfie.data.providers.BuiltinBlockTags;
import net.claustra01.tfie.data.providers.BuiltinClimateRanges;
import net.claustra01.tfie.data.providers.BuiltinFuels;
import net.claustra01.tfie.data.providers.BuiltinFertilizers;
import net.claustra01.tfie.data.providers.BuiltinFluidTags;
import net.claustra01.tfie.data.providers.BuiltinItemHeat;
import net.claustra01.tfie.data.providers.BuiltinItemSizes;
import net.claustra01.tfie.data.providers.BuiltinItemTags;
import net.claustra01.tfie.data.providers.HempLootTables;
import net.claustra01.tfie.data.providers.HempPlacedFeatureTags;
import net.claustra01.tfie.data.providers.HempWorldgenProvider;
import net.claustra01.tfie.data.providers.IGItemSizeDefinitions;
import net.claustra01.tfie.data.providers.ItemSizeDefinitions;
import net.claustra01.tfie.data.providers.ItemSizeTags;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import java.util.concurrent.CompletableFuture;
import java.util.List;

@EventBusSubscriber(modid = TFIE.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class DataEntryPoint
{
    private DataEntryPoint()
    {
    }

    @SubscribeEvent
    public static void gatherData(GatherDataEvent event)
    {
        event.createProvider(LangProvider::new);
        event.createProvider(output -> new TFIEItemModelProvider(output, event.getExistingFileHelper()));
        event.createProvider(output -> new TFIEBlockStateProvider(output, event.getExistingFileHelper()));
        event.createProvider(GameTestStructureProvider::new);
        event.createProvider(output -> new LootTableProvider(output, HempLootTables.TABLES,
                List.of(new LootTableProvider.SubProviderEntry(ignored -> new HempLootTables(),
                        LootContextParamSets.BLOCK)), event.getLookupProvider()));
        event.createProvider(BuiltinClimateRanges::new);
        HempWorldgenProvider worldgen = event.createProvider(HempWorldgenProvider::new);
        event.createProvider(output -> new HempPlacedFeatureTags(output, worldgen.getRegistryProvider(),
                event.getExistingFileHelper()));
        event.createProvider(output -> new BuiltinBlockTags(output, event.getLookupProvider(),
                event.getExistingFileHelper()));
        event.createProvider(output -> named("TFIE sawmill recipes",
                new SawmillRecipes(output, event.getLookupProvider())));
        event.createProvider(output -> named("TFIE barrel recipes",
                new BarrelRecipes(output, event.getLookupProvider())));
        event.createProvider(output -> named("TFIE squeezer recipes",
                new SqueezerRecipes(output, event.getLookupProvider())));
        event.createProvider(output -> named("TFIE fermenter recipes",
                new FermenterRecipes(output, event.getLookupProvider())));
        event.createProvider(output -> named("TFIE coke oven recipes",
                new CokeOvenRecipes(output, event.getLookupProvider())));
        event.createProvider(output -> named("TFIE crusher recipes",
                new CrusherRecipes(output, event.getLookupProvider())));
        event.createProvider(output -> named("TFIE chisel recipes",
                new ChiselRecipes(output, event.getLookupProvider())));
        event.createProvider(output -> named("TFIE heating recipes",
                new HeatRecipes(output, event.getLookupProvider())));
        event.createProvider(output -> named("TFIE mixer recipes",
                new MixerRecipes(output, event.getLookupProvider())));
        event.createProvider(output -> named("TFIE refinery recipes",
                new RefineryRecipes(output, event.getLookupProvider())));
        event.createProvider(output -> named("TFIE anvil recipes",
                new AnvilRecipes(output, event.getLookupProvider())));
        event.createProvider(output -> named("TFIE crafting recipes",
                new CraftingRecipes(output, event.getLookupProvider())));
        event.createProvider(output -> named("TFIE IE crafting recipes",
                new IECraftingRecipes(output, event.getLookupProvider())));
        event.createProvider(output -> named("TFIE recipe overrides",
                new RecipeOverrides(output, event.getLookupProvider())));
        event.createProvider(output -> named("TFIE metal press recipes",
                new MetalPressRecipes(output, event.getLookupProvider())));
        event.createProvider(output -> named("TFIE arc furnace recipes",
                new ArcFurnaceRecipes(output, event.getLookupProvider())));
        event.createProvider(output -> named("TFIE blast furnace recipes",
                new BlastFurnaceRecipes(output, event.getLookupProvider())));
        event.createProvider(output -> named("TFIE alloy smelter recipes",
                new AlloySmelterRecipes(output, event.getLookupProvider())));
        event.createProvider(output -> named("TFIE blueprint recipes",
                new BlueprintRecipes(output, event.getLookupProvider())));
        event.createProvider(output -> named("TFIE cloche recipes",
                new ClocheRecipes(output, event.getLookupProvider())));
        event.createProvider(output -> named("TFIE cloche fertilizer recipes",
                new ClocheFertilizerRecipes(output, event.getLookupProvider())));
        event.createProvider(output -> new BuiltinItemTags(output, event.getLookupProvider(),
                event.getExistingFileHelper()));
        event.createProvider(output -> new ItemSizeTags(output, event.getLookupProvider(),
                event.getExistingFileHelper()));
        event.createProvider(BuiltinFuels::new);
        event.createProvider(BuiltinFertilizers::new);
        event.createProvider(BuiltinItemHeat::new);
        event.createProvider(BuiltinItemSizes::new);
        event.createProvider(ItemSizeDefinitions::new);
        event.createProvider(IGItemSizeDefinitions::new);
        event.createProvider(output -> new BuiltinFluidTags(output, event.getLookupProvider(),
                event.getExistingFileHelper()));
        event.createProvider(output -> named("TFIE IG registration catalog",
                new IGRegistrationCatalog(output)));
        event.createProvider(output -> named("TFIE IG metallurgy recipes",
                new IGMetallurgyRecipes(output)));
        if(ModList.get().isLoaded(IGCatalog.MOD_ID))
        {
            event.createProvider(output -> named("TFIE IG bloomery recipes",
                    new IGBloomeryRecipes(output, event.getLookupProvider())));
            event.createProvider(output -> named("TFIE IG pelletizer recipes",
                    new IGPelletizerRecipes(output)));
        }
    }

    private static DataProvider named(String name, DataProvider provider)
    {
        return new DataProvider()
        {
            @Override
            public CompletableFuture<?> run(CachedOutput output)
            {
                return provider.run(output);
            }

            @Override
            public String getName()
            {
                return name;
            }
        };
    }
}
