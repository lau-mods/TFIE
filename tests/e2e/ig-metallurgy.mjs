import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';
import { captureJeiRecipes } from './open-jei-recipes.mjs';
import { hasFirmaLife, hasImmersiveGeology } from './ig-runtime.mjs';

const { scenario, command, camera, screenshot } = await import(process.env.HARNESS_E2E_LIB);

// AC-F031-007 shows the adopted IG foundry, liquid smelting and Foundry alloy values in JEI.
await scenario(async ({ clients }) => {
  const client = clients[0];
  const options = resolve(process.env.MCT_HOME, 'clients', client, 'minecraft', 'options.txt');
  if (!/^lang:en_us$/m.test(readFileSync(options, 'utf8'))) {
    throw new Error(`${options} must set lang:en_us; set MCT_CLIENT_LANGUAGE=en_us in the ${client} client environment`);
  }

  if (!hasImmersiveGeology(client) || !hasFirmaLife(client)) {
    // AC-F031-007 is verified only in the FirmaLife plus IG configuration required by F-032.
    console.log(`AC-F031-007 skipped: ${client} does not load the FirmaLife plus Immersive Geology configuration`);
    return;
  }

  command(client, 'gamemode creative');
  command(client, 'fill -12 100 -8 12 100 12 minecraft:smooth_quartz');

  await captureJeiRecipes(client, [
    [0, 'immersivegeology:foundry'],
    [1, 'immersivegeology:foundry'],
    [2, 'immersivegeology:bulk_blast_furnace'],
    [3, 'tfc:metal/ingot/copper'],
    [4, 'tfcm:metal/gear/copper'],
    [5, 'tfc:metal/ingot/pig_iron'],
  ], [
    { slot: 0, key: 'r', acId: 'AC-F031-007', label: 'ig-foundry-cast-recipes' },
    { slot: 1, key: 'r', tab: 1, acId: 'AC-F031-007', label: 'ig-foundry-alloy-unit-recipes' },
    { slot: 2, key: 'r', acId: 'AC-F031-007', label: 'ig-liquid-smelting-recipes' },
    { slot: 3, key: 'u', tab: 2, acId: 'AC-F031-007', label: 'copper-ingot-100mb-cast' },
    { slot: 4, key: 'u', tab: 2, acId: 'AC-F031-007', label: 'copper-gear-400mb-cast' },
    { slot: 5, key: 'u', tab: 2, acId: 'AC-F031-007', label: 'pig-iron-ingot-only-cast' },
  ]);

  // The IG Foundry multiblock consumes the casts and alloys shown above; the GameTests cover
  // its processing, while this scene shows the machine at the same scale as the JEI screens.
  command(client, 'place template immersivegeology:multiblocks/foundry -4 101 -2 none none 1 0');
  command(client, 'gamemode spectator');
  await camera(client, { x: 0.5, y: 107, z: 10, yaw: 180, pitch: 24 });
  await new Promise(resolve => setTimeout(resolve, 2_000));
  screenshot(client, 'AC-F031-007', 'foundry-template');
});
