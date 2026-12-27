package net.claustra01.tfie;

import com.mojang.logging.LogUtils;
import net.claustra01.tfie.common.ModBlockEntities;
import net.claustra01.tfie.common.ModBlocks;
import net.claustra01.tfie.common.ModCreativeTabs;
import net.claustra01.tfie.common.ModDataComponents;
import net.claustra01.tfie.common.ModItems;
import net.claustra01.tfie.common.condition.TFIEConditions;
import net.claustra01.tfie.common.excavator.Deposits;
import net.claustra01.tfie.common.recipes.ModRecipes;
import net.claustra01.tfie.config.TFIEConfig;
import net.claustra01.tfie.util.CrucibleHeater;
import net.claustra01.tfie.util.HerbicideEffects;
import net.claustra01.tfie.util.IECrop;
import net.dries007.tfc.util.BlockItemPlacement;
import net.dries007.tfc.util.InteractionManager;
import net.claustra01.tfie.util.ModClocheRenderFunctions;
import net.dries007.tfc.common.blockentities.TFCBlockEntities;
import net.minecraft.gametest.framework.GlobalTestReporter;
import net.minecraft.gametest.framework.JUnitLikeTestReporter;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.fml.ModList;
import net.claustra01.tfie.util.EmptyRecipe;
import org.slf4j.Logger;

import javax.xml.parsers.ParserConfigurationException;
import java.io.File;

@Mod(TFIE.MOD_ID)
public final class TFIE
{
    public static final String MOD_ID = "tfie";
    public static final Logger LOGGER = LogUtils.getLogger();

    public TFIE(IEventBus modEventBus, ModContainer modContainer)
    {
        modContainer.registerConfig(ModConfig.Type.SERVER, TFIEConfig.SPEC);
        ModDataComponents.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModItems.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
        ModRecipes.register(modEventBus);
        Deposits.register(modEventBus);
        TFIEConditions.register(modEventBus);
        ModClocheRenderFunctions.register();
        NeoForge.EVENT_BUS.addListener(TFIE::applyIgConfigDefaults);
        if(ModList.get().isLoaded("immersivegeology"))
            modEventBus.addListener(TFIE::addCryolitePack);
        modEventBus.addListener(this::registerRecipes);
        modEventBus.addListener(this::setup);
        modEventBus.addListener(this::registerCapabilities);
        String reportPath = System.getProperty("tfie.gametest.report");
        if(reportPath != null)
        {
            File report = new File(reportPath);
            File parent = report.getParentFile();
            if(parent != null)
                parent.mkdirs();
            try
            {
                GlobalTestReporter.replaceWith(new JUnitLikeTestReporter(report));
            }
            catch(ParserConfigurationException exception)
            {
                throw new IllegalStateException("Unable to create the GameTest report", exception);
            }
        }
    }

    private static void addCryolitePack(AddPackFindersEvent event)
    {
        // A failed condition on a same-ID override would hide TFCM's original when IG is absent.
        event.addPackFinders(ResourceLocation.fromNamespaceAndPath(MOD_ID, "datapacks/ig_cryolite"),
                PackType.SERVER_DATA, Component.literal("TFIE Cryolite"), PackSource.BUILT_IN, true, Pack.Position.TOP);
    }

    private static void applyIgConfigDefaults(ServerAboutToStartEvent event)
    {
        if(!ModList.get().isLoaded("immersivegeology"))
            return;
        try
        {
            Class.forName("net.claustra01.tfie.compat.ig.IGConfigDefaults")
                    .getMethod("apply").invoke(null);
        }
        catch(ReflectiveOperationException exception)
        {
            throw new IllegalStateException(
                    "Unable to apply Immersive Geology config defaults", exception);
        }
    }

    private void setup(FMLCommonSetupEvent event)
    {
        event.enqueueWork(() ->
        {
            InteractionManager.registerBlock(new BlockItemPlacement(IECrop.seed(), ModBlocks.HEMP_CROP));
            ModClocheRenderFunctions.initializeSoils();
            HerbicideEffects.register();
        });
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event)
    {
        event.registerBlockEntity(
                blusunrize.immersiveengineering.api.tool.ExternalHeaterHandler.CAPABILITY,
                TFCBlockEntities.CRUCIBLE.get(), (crucible, side) -> new CrucibleHeater(crucible));
    }

    private void registerRecipes(RegisterEvent event)
    {
        event.register(Registries.RECIPE_TYPE, EmptyRecipe.ID, () -> EmptyRecipe.TYPE);
        event.register(Registries.RECIPE_SERIALIZER, EmptyRecipe.ID, () -> EmptyRecipe.SERIALIZER);
    }

}
