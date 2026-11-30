import { hasImmersiveGeology } from './ig-runtime.mjs';

const { scenario, command, camera, screenshot } = await import(process.env.HARNESS_E2E_LIB);

// AC-F032-001 starts the client with the required configuration and, when the runtime
// provides it, the pinned Immersive Geology registration. The dedicated-server GameTest
// covers the IG-absent and IG-present boundaries separately.
await scenario(async ({ clients }) => {
  const client = clients[0];
  const ig = hasImmersiveGeology(client);
  command(client, 'gamemode creative');
  command(client, 'clear @s');
  command(client, 'fill -3 100 -3 3 100 3 minecraft:smooth_stone');
  command(client, 'setblock 0 101 0 immersiveengineering:craftingtable');
  command(client, 'item replace entity @s hotbar.0 with tfie:treated_wood_lumber');
  command(client, `item replace entity @s hotbar.1 with ${ig
    ? 'immersivegeology:ingot_vanadium'
    : 'tfie:tool_head/ie_hammer'}`);
  await camera(client, { x: 0.5, y: 102.6, z: 3.5, yaw: 180, pitch: 20 });
  await new Promise(resolve => setTimeout(resolve, 1_500));
  screenshot(client, 'AC-F032-001', ig ? 'ig-present-client-startup' : 'ig-absent-client-startup');
});
