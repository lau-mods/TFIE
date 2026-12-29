package net.claustra01.tfie.gametest.ig;

import blusunrize.immersiveengineering.api.crafting.MetalPressRecipe;
import blusunrize.immersiveengineering.api.multiblocks.TemplateMultiblock;
import blusunrize.immersiveengineering.api.multiblocks.blocks.env.IMultiblockBEHelperMaster;
import blusunrize.immersiveengineering.api.multiblocks.blocks.logic.IMultiblockBE;
import blusunrize.immersiveengineering.api.multiblocks.blocks.logic.IMultiblockState;
import blusunrize.immersiveengineering.common.blocks.multiblocks.ArcFurnaceMultiblock;
import blusunrize.immersiveengineering.common.blocks.multiblocks.CrusherMultiblock;
import blusunrize.immersiveengineering.common.blocks.multiblocks.MetalPressMultiblock;
import blusunrize.immersiveengineering.common.blocks.multiblocks.logic.CrusherLogic;
import blusunrize.immersiveengineering.common.blocks.multiblocks.logic.MetalPressLogic;
import blusunrize.immersiveengineering.common.blocks.multiblocks.logic.arcfurnace.ArcFurnaceLogic;
import com.igteam.immersivegeology.common.block.multiblocks.logic.BloomeryLogic;
import com.igteam.immersivegeology.common.block.multiblocks.recipe.BloomeryFuel;
import com.igteam.immersivegeology.common.block.multiblocks.recipe.BloomeryRecipe;
import net.claustra01.tfie.TFIE;
import net.claustra01.tfie.compat.ig.IGCatalog;
import net.dries007.tfc.common.component.heat.HeatCapability;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

@GameTestHolder(TFIE.MOD_ID)
@PrefixGameTestTemplate(false)
public final class IGMachineGameTests
{
    private static final String TEMPLATE = "gametest/empty_platform";

    private IGMachineGameTests()
    {
    }

    private record BloomeryBatch(String ore, String ingot, int time)
    {
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID)
    public static void ig_bloomery_pellet_recipes(GameTestHelper helper)
    {
        List<BloomeryBatch> batches = List.of(
                new BloomeryBatch("native_copper", "tfc:metal/ingot/copper", 200),
                new BloomeryBatch("malachite", "tfc:metal/ingot/copper", 200),
                new BloomeryBatch("tetrahedrite", "tfc:metal/ingot/copper", 200),
                new BloomeryBatch("cassiterite", "tfc:metal/ingot/tin", 400),
                new BloomeryBatch("sphalerite", "tfc:metal/ingot/zinc", 400),
                new BloomeryBatch("garnierite", "tfc:metal/ingot/nickel", 400),
                new BloomeryBatch("native_gold", "tfc:metal/ingot/gold", 200),
                new BloomeryBatch("native_silver", "tfc:metal/ingot/silver", 200),
                new BloomeryBatch("bismuthinite", "tfc:metal/ingot/bismuth", 200),
                new BloomeryBatch("galena", "tfcm:metal/ingot/lead", 200),
                new BloomeryBatch("stibnite", "tfcm:metal/ingot/antimony", 400));
        Level level = helper.getLevel();
        if(!ModList.get().isLoaded(IGCatalog.MOD_ID))
        {
            for(BloomeryBatch batch : batches)
                helper.assertTrue(level.getRecipeManager().byKey(bloomeryRecipeId(batch.ore())).isEmpty(),
                        "Bloomery recipes must require Immersive Geology");
            helper.succeed();
            return;
        }

        helper.assertTrue(BloomeryFuel.RECIPES.getRecipes(level).size() == 4
                        && BloomeryFuel.getBloomeryFuelTime(level, item("immersiveengineering:coal_coke")) == 2400
                        && BloomeryFuel.getBloomeryFuelTime(level, item("minecraft:charcoal")) == 1600
                        && BloomeryFuel.getBloomeryFuelTime(level, item("tfc:ore/bituminous_coal")) == 1600
                        && BloomeryFuel.getBloomeryFuelTime(level, item("tfc:ore/lignite")) == 1200,
                "Crude Bloomery must accept exactly the four TFIE fuels");

        FormedMachine<BloomeryLogic.State> machine = formIg(helper, "bloomery", new BlockPos(1, 2, 1));
        IItemHandlerModifiable inventory = machine.state().getInventory(0);
        for(BloomeryBatch batch : batches)
        {
            ItemStack input = item("tfcm:ore_processing/pellet/" + batch.ore());
            BloomeryRecipe recipe = BloomeryRecipe.findRecipe(level, input);
            helper.assertTrue(recipe != null && level.getRecipeManager().byKey(bloomeryRecipeId(batch.ore()))
                            .orElseThrow().value() == recipe && recipe.time == batch.time()
                            && recipe.input.getCount() == 1,
                    "Crude Bloomery must select the one-Pellet recipe for " + batch.ore());
            helper.assertTrue(inventory.insertItem(0, input, false).isEmpty(),
                    "Crude Bloomery must accept " + batch.ore());
            inventory.insertItem(1, item("immersiveengineering:coal_coke"), false);
            for(int tick = 0; tick <= batch.time() + 2; tick++)
                machine.helper().tickServer();
            ItemStack result = inventory.extractItem(2, 1, false);
            helper.assertTrue(result.is(item(batch.ingot()).getItem()) && result.getCount() == 1
                            && HeatCapability.getTemperature(result) == 0
                            && inventory.getStackInSlot(0).isEmpty() && inventory.getStackInSlot(2).isEmpty(),
                    "Crude Bloomery must produce one " + batch.ingot());
        }
        clearArea(helper, machine.origin(), machine.size());
        helper.succeed();
    }

    private static ResourceLocation bloomeryRecipeId(String ore)
    {
        return ResourceLocation.fromNamespaceAndPath(TFIE.MOD_ID, "bloomery/pellet/" + ore);
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID)
    public static void ig_pelletizer_tfcm_recipes(GameTestHelper helper)
    {
        Level level = helper.getLevel();
        List<String> added = List.of("beryl", "molybdenite", "vanadinite");
        if(!ModList.get().isLoaded(IGCatalog.MOD_ID))
        {
            for(String ore : added)
                helper.assertTrue(level.getRecipeManager()
                                .byKey(ResourceLocation.fromNamespaceAndPath(TFIE.MOD_ID, "pelletizer/" + ore))
                                .isEmpty(),
                        "Pelletizer recipes must require Immersive Geology: " + ore);
            helper.succeed();
            return;
        }
        helper.assertTrue(level.getRecipeManager()
                        .byKey(ResourceLocation.fromNamespaceAndPath(TFIE.MOD_ID, "pelletizer/carobbiite"))
                        .isEmpty(),
                "Removed carobbiite Pelletizer recipe must not exist");
        for(String ore : added)
            helper.assertTrue(level.getRecipeManager()
                            .byKey(ResourceLocation.fromNamespaceAndPath(TFIE.MOD_ID, "pelletizer/" + ore))
                            .isPresent(),
                    "TFCM 2.8.1 Pelletizer recipe must be loaded: " + ore);
        long count = level.getRecipeManager().getRecipes().stream()
                .filter(holder -> holder.id().getNamespace().equals(TFIE.MOD_ID)
                        && holder.id().getPath().startsWith("pelletizer/"))
                .count();
        long expected = net.claustra01.tfie.gametest.GameTestConfig.disabledMaterials() ? 37 : 38;
        helper.assertTrue(count == expected,
                "Expected " + expected + " TFIE Pelletizer recipes, found " + count);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID, timeoutTicks = 400)
    public static void ig_retained_processing_routes(GameTestHelper helper)
    {
        if(!ModList.get().isLoaded(IGCatalog.MOD_ID))
        {
            helper.succeed();
            return;
        }
        Level level = helper.getLevel();

        FormedMachine<CrusherLogic.State> crusher = form(helper, new CrusherMultiblock(),
                new BlockPos(1, 2, 1), new BlockPos(2, 1, 2), CrusherLogic.MASTER_OFFSET);
        runCrusher(helper, crusher, "immersivegeology:crusher/copper_normal_ore_to_dirty_crushed",
                item("immersivegeology:normal_ore_copper"), item("immersivegeology:dirty_crushed_ore_copper"));
        runCrusher(helper, crusher, "immersivegeology:crushing/crush_crushed_ore_copper_to_coppergrit",
                item("immersivegeology:crushed_ore_copper"), item("immersiveengineering:dust_copper"));
        clearArea(helper, crusher.origin(), crusher.size());

        FormedMachine<?> wash = formIg(helper, "gravity_separator", new BlockPos(1, 2, 1));
        runGravitySeparator(helper, wash.state(), item("immersivegeology:dirty_crushed_ore_copper"));
        clearArea(helper, wash.origin(), wash.size());

        FormedMachine<?> chemical = formIg(helper, "chemical_reactor", new BlockPos(1, 2, 1));
        runChemicalReactor(helper, chemical);
        clearArea(helper, chemical.origin(), chemical.size());

        FormedMachine<ArcFurnaceLogic.State> arc = form(helper, new ArcFurnaceMultiblock(),
                new BlockPos(1, 2, 1), new BlockPos(2, 0, 4), new BlockPos(2, 1, 2));
        runTerminalArc(helper, arc);
        clearArea(helper, arc.origin(), arc.size());
        helper.succeed();
    }

    public static void runOverriddenAluminaArc(GameTestHelper helper)
    {
        FormedMachine<ArcFurnaceLogic.State> arc = form(helper, new ArcFurnaceMultiblock(),
                new BlockPos(1, 2, 1), new BlockPos(2, 0, 4), new BlockPos(2, 1, 2));
        ArcFurnaceLogic.State state = arc.state();
        state.getEnergy().receiveEnergy(ArcFurnaceLogic.ENERGY_CAPACITY, false);
        state.getInventory().setStackInSlot(0, firstInTag("c:powders/alumina"));
        state.getInventory().setStackInSlot(12, firstInTag("c:dusts/coal_coke"));
        state.getInventory().setStackInSlot(13, firstInTag("c:powders/cryolite"));
        for(int slot = 23; slot <= 25; slot++)
            state.getInventory().setStackInSlot(slot, item("immersiveengineering:graphite_electrode"));
        for(int tick = 0; tick < 250; tick++)
            arc.helper().tickServer();
        ItemStack output = state.getInventory().getStackInSlot(16);
        helper.assertTrue(output.is(item("tfcm:metal/ingot/aluminum").getItem())
                        && output.getCount() == 2,
                "The reloaded datapack Arc process must produce the overridden two ingots");
        clearArea(helper, arc.origin(), arc.size());
    }

    @GameTest(template = TEMPLATE, templateNamespace = TFIE.MOD_ID, timeoutTicks = 400)
    public static void ig_metal_press_non_overlap_process(GameTestHelper helper)
    {
        if(!ModList.get().isLoaded(IGCatalog.MOD_ID))
        {
            helper.succeed();
            return;
        }
        FormedMachine<MetalPressLogic.State> press = form(helper, new MetalPressMultiblock(),
                new BlockPos(1, 2, 1), new BlockPos(1, 1, 0), new BlockPos(1, 1, 0));
        MetalPressLogic.State state = press.state();
        state.mold = item("immersiveengineering:mold_plate");
        state.getEnergy().receiveEnergy(16_000, false);
        IItemHandler input = itemCapability(helper, press.origin().offset(0, 1, 0));
        ItemStack ingot = firstInTag("c:ingots/tungsten_carbide");
        ResourceLocation igRecipe = ResourceLocation.parse(
                "immersivegeology:metal_press/ingot_to_plate_tungsten_carbide");
        helper.assertTrue(helper.getLevel().getRecipeManager().byKey(igRecipe).isPresent(),
                "The non-overlapping IG Metal Press route must stay loaded");
        RecipeHolderHolder selected = findMetalPress(helper, state.mold, ingot);
        helper.assertTrue(selected != null,
                "The formed Metal Press must select a recipe for the non-overlapping IG input");
        helper.assertTrue(input.insertItem(0, ingot.copy(), false).isEmpty(),
                "The formed Metal Press must accept the non-overlapping IG input");
        for(int tick = 0; tick < 65; tick++)
            press.helper().tickServer();
        helper.assertTrue(dropped(helper, press.origin(), TagKey.create(Registries.ITEM,
                        ResourceLocation.parse("c:plates/tungsten_carbide")), 1),
                "The non-overlapping IG Metal Press control must produce one plate");
        clearArea(helper, press.origin(), press.size());
        helper.succeed();
    }

    private static void runCrusher(GameTestHelper helper, FormedMachine<CrusherLogic.State> crusher,
                                   String recipeId, ItemStack input, ItemStack expected)
    {
        CrusherLogic.State state = crusher.state();
        state.getEnergy().receiveEnergy(Integer.MAX_VALUE, false);
        IItemHandler handler = itemCapability(helper, crusher.origin().offset(2, 2, 1));
        clearDropped(helper, crusher.origin());
        helper.assertTrue(handler.insertItem(0, input.copy(), false).isEmpty()
                        && !state.getProcessQueue().isEmpty()
                        && state.getProcessQueue().getFirst().getRecipeId().equals(
                        ResourceLocation.parse(recipeId)),
                "The formed Crusher must start " + recipeId);
        for(int tick = 0; tick < 60; tick++)
            crusher.helper().tickServer();
        helper.assertTrue(dropped(helper, crusher.origin(), expected, expected.getCount()),
                "The formed Crusher must finish " + recipeId + " with " + expected);
    }

    private static void runGravitySeparator(GameTestHelper helper, Object state, ItemStack input)
    {
        try
        {
            Object process = Class.forName(
                            "com.igteam.immersivegeology.common.block.multiblocks.logic.helper.SeparatorProcess")
                    .getConstructor(ItemStack.class).newInstance(input.copy());
            List<Object> queue = queue(state, "separatorProcessesQueue");
            queue.add(process);
            FluidTank tank = (FluidTank)field(state, "tank");
            tank.fill(new FluidStack(BuiltInRegistries.FLUID.get(
                    ResourceLocation.parse("minecraft:water")), 1_000), IFluidHandler.FluidAction.EXECUTE);
            Method step = process.getClass().getMethod("processStep", Level.class, FluidTank.class);
            for(int tick = 0; tick < 100; tick++)
                step.invoke(process, helper.getLevel(), tank);
            Method finished = process.getClass().getMethod("isProcessFinished");
            Method output = process.getClass().getMethod("getCurrentOutput");
            helper.assertTrue((boolean)finished.invoke(process)
                            && ((ItemStack)output.invoke(process)).is(
                            item("immersivegeology:crushed_ore_copper").getItem()),
                    "The formed Gravity Separator must finish the retained wash route");
        }
        catch(ReflectiveOperationException exception)
        {
            throw new IllegalStateException("Unable to run the IG Gravity Separator", exception);
        }
    }

    private static void runChemicalReactor(GameTestHelper helper, FormedMachine<?> chemical)
    {
        try
        {
            Object state = chemical.state();
            Object tanks = field(state, "tanks");
            FluidStack acid = new FluidStack(BuiltInRegistries.FLUID.getTag(
                    TagKey.create(Registries.FLUID, ResourceLocation.parse("c:hydrochloric_acid")))
                    .orElseThrow().stream().findFirst().orElseThrow().value(), 1_000);
            for(String tankName : List.of("leftInput", "rightInput", "backInput"))
            {
                FluidTank tank = (FluidTank)tanks.getClass().getMethod(tankName).invoke(tanks);
                tank.fill(acid, IFluidHandler.FluidAction.EXECUTE);
            }
            ((net.neoforged.neoforge.energy.IEnergyStorage)field(state, "energy"))
                    .receiveEnergy(Integer.MAX_VALUE, false);
            IItemHandler inventory = (IItemHandler)field(state, "inventory");
            Object processor = privateField(state, "processor");
            Method queueSize = processor.getClass().getMethod("getQueueSize");
            ItemStack input = item("immersivegeology:crushed_ore_copper");
            for(int slot = 0; slot < inventory.getSlots(); slot++)
            {
                inventory.insertItem(slot, input.copy(), false);
                chemical.helper().tickServer();
                if((int)queueSize.invoke(processor) > 0)
                    break;
                inventory.extractItem(slot, 1, false);
            }
            for(int tick = 0; tick < 250; tick++)
                chemical.helper().tickServer();
            FluidTank output = (FluidTank)tanks.getClass().getMethod("output").invoke(tanks);
            FluidStack result = output.getFluid();
            helper.assertTrue(result.getFluid().isSame(BuiltInRegistries.FLUID.get(
                            ResourceLocation.parse("immersivegeology:slurry_hydrochloric_acid_copper")))
                            && result.getAmount() == 216,
                    "The formed Chemical Reactor must finish the retained leach route");
        }
        catch(ReflectiveOperationException exception)
        {
            throw new IllegalStateException("Unable to run the IG Chemical Reactor", exception);
        }
    }

    private static void runTerminalArc(GameTestHelper helper, FormedMachine<ArcFurnaceLogic.State> arc)
    {
        ArcFurnaceLogic.State state = arc.state();
        state.getEnergy().receiveEnergy(ArcFurnaceLogic.ENERGY_CAPACITY, false);
        state.getInventory().setStackInSlot(0, item("immersivegeology:metal_oxide_vanadium"));
        state.getInventory().setStackInSlot(12, firstInTag("c:grits/magnesium"));
        state.getInventory().setStackInSlot(13, firstInTag("c:metal_oxide/magnesium"));
        for(int slot = 23; slot <= 25; slot++)
            state.getInventory().setStackInSlot(slot, item("immersiveengineering:graphite_electrode"));
        for(int tick = 0; tick < 250; tick++)
            arc.helper().tickServer();
        ItemStack output = state.getInventory().getStackInSlot(16);
        helper.assertTrue(output.is(item("tfcm:metal/ingot/vanadium").getItem())
                        && output.getCount() == 1,
                "The formed Arc must finish the TFIE-owned terminal route with a TFCM ingot");
    }

    private static RecipeHolderHolder findMetalPress(GameTestHelper helper, ItemStack mold, ItemStack input)
    {
        var holder = MetalPressRecipe.findRecipe(mold, input, helper.getLevel());
        return holder == null ? null : new RecipeHolderHolder(holder.id(),
                holder.value().getTotalProcessEnergy(), holder.value().getTotalProcessTime());
    }

    private record RecipeHolderHolder(ResourceLocation id, int energy, int time)
    {
    }

    private static boolean dropped(GameTestHelper helper, BlockPos origin, ItemStack expected, int count)
    {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(origin).inflate(8)).stream()
                .map(ItemEntity::getItem)
                .anyMatch(stack -> ItemStack.isSameItemSameComponents(stack, expected)
                        && stack.getCount() >= count);
    }

    private static boolean dropped(GameTestHelper helper, BlockPos origin, TagKey<net.minecraft.world.item.Item> tag,
                                   int count)
    {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(origin).inflate(8)).stream()
                .map(ItemEntity::getItem)
                .anyMatch(stack -> stack.is(tag) && stack.getCount() >= count);
    }

    private static void clearDropped(GameTestHelper helper, BlockPos origin)
    {
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(origin).inflate(8))
                .forEach(ItemEntity::discard);
    }

    private static IItemHandler itemCapability(GameTestHelper helper, BlockPos position)
    {
        IItemHandler capability = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, position, null);
        if(capability != null)
            return capability;
        for(Direction side : Direction.values())
        {
            capability = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, position, side);
            if(capability != null)
                return capability;
        }
        throw new IllegalStateException("No item capability at " + position);
    }

    public static ItemStack firstInTag(String tag)
    {
        return BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, ResourceLocation.parse(tag)))
                .flatMap(values -> values.stream().findFirst())
                .map(value -> new ItemStack(value.value())).orElse(ItemStack.EMPTY);
    }

    public static ItemStack item(String id)
    {
        return item(ResourceLocation.parse(id));
    }

    public static ItemStack item(ResourceLocation id)
    {
        return BuiltInRegistries.ITEM.get(id).getDefaultInstance();
    }

    private static <S extends IMultiblockState> FormedMachine<S> form(GameTestHelper helper,
            TemplateMultiblock multiblock, BlockPos origin, BlockPos trigger, BlockPos master)
    {
        return form(helper, multiblock, origin, trigger, master, false);
    }

    public static <S extends IMultiblockState> FormedMachine<S> formIg(GameTestHelper helper,
            String name, BlockPos origin)
    {
        TemplateMultiblock multiblock = igTemplate(name);
        return form(helper, multiblock, origin, multiblock.getTriggerOffset(),
                multiblock.getMasterFromOriginOffset(), true);
    }

    @SuppressWarnings("unchecked")
    private static <S extends IMultiblockState> FormedMachine<S> form(GameTestHelper helper,
            TemplateMultiblock multiblock, BlockPos origin, BlockPos trigger, BlockPos master,
            boolean igItem)
    {
        BlockPos absoluteOrigin = helper.absolutePos(origin);
        clearArea(helper, absoluteOrigin, multiblock.getSize(helper.getLevel()));
        StructureTemplate template = helper.getLevel().getStructureManager()
                .get(multiblock.getTemplateLocation()).orElseThrow();
        template.placeInWorld(helper.getLevel(), absoluteOrigin, absoluteOrigin,
                new StructurePlaceSettings(), helper.getLevel().getRandom(), Block.UPDATE_ALL);
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        if(igItem)
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(igFormationItem()));
        helper.assertTrue(multiblock.createStructure(helper.getLevel(), absoluteOrigin.offset(trigger),
                        Direction.SOUTH, player),
                multiblock.getTemplateLocation() + " did not form for the IG processing GameTest");
        BlockPos masterPos = absoluteOrigin.offset(master);
        BlockEntity blockEntity = helper.getLevel().getBlockEntity(masterPos);
        helper.assertTrue(blockEntity instanceof IMultiblockBE<?>,
                multiblock.getTemplateLocation() + " did not create a master block entity");
        IMultiblockBE<S> formed = (IMultiblockBE<S>)blockEntity;
        IMultiblockBEHelperMaster<S> helperMaster = (IMultiblockBEHelperMaster<S>)formed.getHelper();
        return new FormedMachine<>(helperMaster.getState(), helperMaster, absoluteOrigin, masterPos,
                multiblock.getSize(helper.getLevel()));
    }

    public static TemplateMultiblock igTemplate(String name)
    {
        try
        {
            Class<?> holder = Class.forName(
                    "com.igteam.immersivegeology.core.registration.IGRegistrationHolder");
            Field field = holder.getField("MB_TEMPLATE_MAP");
            Map<?, ?> templates = (Map<?, ?>)field.get(null);
            Object value = templates.get(name);
            if(value instanceof TemplateMultiblock template)
                return template;
            for(Object candidate : templates.values())
                if(candidate instanceof TemplateMultiblock template
                        && template.getTemplateLocation().getPath().endsWith("/" + name))
                    return template;
            throw new IllegalStateException("Missing IG multiblock template " + name);
        }
        catch(ReflectiveOperationException exception)
        {
            throw new IllegalStateException("Unable to read the IG multiblock templates", exception);
        }
    }

    public static net.minecraft.world.item.Item igFormationItem()
    {
        return BuiltInRegistries.ITEM.stream()
                .filter(item -> item.getClass().getName()
                        .equals("com.igteam.immersivegeology.common.item.IGMBFormationItem"))
                .findFirst().orElseThrow();
    }

    public static void clearArea(GameTestHelper helper, BlockPos origin, net.minecraft.core.Vec3i size)
    {
        for(BlockPos position : BlockPos.betweenClosed(origin.offset(-2, 0, -2),
                origin.offset(size.getX() + 2, size.getY() + 2, size.getZ() + 2)))
            helper.getLevel().setBlock(position, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
    }

    private static Object field(Object target, String name) throws ReflectiveOperationException
    {
        Field field = target.getClass().getField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    private static Object privateField(Object target, String name) throws ReflectiveOperationException
    {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    @SuppressWarnings("unchecked")
    private static <T> List<T> queue(Object target, String name) throws ReflectiveOperationException
    {
        return (List<T>)field(target, name);
    }

    public record FormedMachine<S extends IMultiblockState>(S state,
                                                              IMultiblockBEHelperMaster<S> helper,
                                                              BlockPos origin, BlockPos master,
                                                              net.minecraft.core.Vec3i size)
    {
    }
}
