package net.claustra01.tfie.util;

import blusunrize.immersiveengineering.api.tool.ExternalHeaterHandler.IExternalHeatable;
import net.claustra01.tfie.config.TFIEConfig;
import net.claustra01.tfie.mixin.accessor.CrucibleBlockEntityAccessor;
import net.dries007.tfc.common.blockentities.CrucibleBlockEntity;

public record CrucibleHeater(CrucibleBlockEntity crucible) implements IExternalHeatable
{
    @Override
    public int doHeatTick(int energyAvailable, boolean redstone)
    {
        CrucibleBlockEntityAccessor accessor = (CrucibleBlockEntityAccessor)crucible;
        int energyCost = TFIEConfig.CRUCIBLE_EXTERNAL_HEATER_FE_PER_TICK.getAsInt();
        boolean heating = !redstone && energyAvailable >= energyCost;
        accessor.tfie$setTargetTemperature(heating ? TFIEConfig.CRUCIBLE_EXTERNAL_HEATER_TEMPERATURE.getAsInt() : 0);
        if(heating)
            accessor.tfie$setTargetTemperatureStabilityTicks(5);
        crucible.markForSync();
        return heating ? energyCost : 0;
    }
}
