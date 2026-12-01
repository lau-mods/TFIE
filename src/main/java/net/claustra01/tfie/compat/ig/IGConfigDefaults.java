package net.claustra01.tfie.compat.ig;

import com.igteam.immersivegeology.common.config.IGServerConfig;
import net.claustra01.tfie.TFIE;

/**
 * Forces the pinned IG world-generation settings into the TFIE default state. This class is only
 * loaded when IG is present; the base game never links it.
 */
public final class IGConfigDefaults
{
    private IGConfigDefaults()
    {
    }

    public static void apply()
    {
        boolean changed = false;
        if(!IGServerConfig.disable_mineral_generation.get())
        {
            IGServerConfig.disable_mineral_generation.set(true);
            IGServerConfig.disable_mineral_generation.save();
            changed = true;
        }
        for(IGServerConfig.Ores.OreConfig ore : IGServerConfig.ORES.ores.values())
        {
            if(ore.canSpawn.get())
            {
                ore.canSpawn.set(false);
                ore.canSpawn.save();
                changed = true;
            }
        }
        for(IGServerConfig.Evaporates.EvaporateConfig evaporate
                : IGServerConfig.EVAPORITES.evaporates.values())
        {
            if(!evaporate.disabled.get())
            {
                evaporate.disabled.set(true);
                evaporate.disabled.save();
                changed = true;
            }
        }
        if(changed)
            TFIE.LOGGER.info("Disabled Immersive Geology mineral generation for the TFIE default setup");
    }
}
