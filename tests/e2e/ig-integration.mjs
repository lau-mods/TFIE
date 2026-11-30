import { captureJeiRecipes } from './open-jei-recipes.mjs';
import { hasImmersiveGeology } from './ig-runtime.mjs';

const { scenario, command, camera, screenshot } = await import(process.env.HARNESS_E2E_LIB);

// AC-F032-009 displays the adopted IG integration for the client's active configuration.
await scenario(async ({ clients }) => {
  const client = clients[0];
  const ig = hasImmersiveGeology(client);
  command(client, 'gamemode creative');
  command(client, 'fill -12 100 -8 12 100 12 minecraft:smooth_quartz');

  if (!ig) {
    // The harness may run without Immersive Geology. AC-F032-009 then shows the
    // TFIE-owned Arc display in that configuration.
    await captureJeiRecipes(client, [
      [0, 'tfc:metal/ingot/brass'],
      [1, 'tfcm:ore_processing/briquet/native_copper'],
    ], [
      { slot: 0, key: 'r', tab: 2, acId: 'AC-F032-009', label: 'ig-absent-tfie-owned-brass-arc-recipe' },
      { slot: 1, key: 'u', tab: 2, acId: 'AC-F032-009', label: 'ig-absent-tfie-owned-briquet-basic-processing' },
    ]);
    return;
  }

  // The JEI views separate the TFIE-owned Stainless Steel Arc route, the retained IG
  // chemical-terminal Arc route, and the remaining IG Metal Press display.
  await captureJeiRecipes(client, [
    [0, 'firmalife:metal/ingot/stainless_steel'],
    [1, 'immersivegeology:metal_oxide_aluminum'],
    [2, 'immersivegeology:powder_alumina'],
    [3, 'immersivegeology:metal_oxide_vanadium'],
    [4, 'immersivegeology:ingot_titanium'],
    [5, 'immersivegeology:ingot_hastelloy'],
  ], [
    { slot: 0, key: 'r', tab: 2, acId: 'AC-F032-009', label: 'stainless-steel-mode-3-arc-recipe' },
    { slot: 1, key: 'r', tab: 2, acId: 'AC-F032-009', label: 'ig-aluminium-oxide-basic-arc-recipe' },
    { slot: 2, key: 'r', tab: 2, acId: 'AC-F032-009', label: 'ig-alumina-basic-arc-recipe' },
    { slot: 3, key: 'r', tab: 2, acId: 'AC-F032-009', label: 'ig-vanadium-terminal-arc-recipe' },
    { slot: 4, key: 'u', tab: 2, acId: 'AC-F032-009', label: 'titanium-metal-press-uses-tfie-route' },
    { slot: 5, key: 'u', tab: 1, acId: 'AC-F032-009', label: 'ig-hastelloy-non-liquid-alloy-display' },
  ]);

  // The transformed IG templates show the adopted TFC/TFCM/FirmaLife structural materials.
  command(client, 'place template immersivegeology:multiblocks/foundry -8 101 -4 none none 1 0');
  command(client, 'place template immersivegeology:multiblocks/centrifuge 1 101 -2 none none 1 0');
  command(client, 'place template immersivegeology:multiblocks/steam_turbine 8 101 -5 none none 1 0');
  command(client, 'gamemode spectator');
  await camera(client, { x: 0.5, y: 109, z: 14, yaw: 180, pitch: 28 });
  await new Promise(resolve => setTimeout(resolve, 2_000));
  screenshot(client, 'AC-F032-009', 'ig-multiblock-structural-materials');
});
