import { formMultiblock, interactWithBlock } from './interact-with-block.mjs';

const { scenario, command, camera, screenshot, waitFor, mct } = await import(process.env.HARNESS_E2E_LIB);

const sleep = milliseconds => new Promise(resolve => setTimeout(resolve, milliseconds));

await scenario(async ({ clients }) => {
  const client = clients[0];
  const configuration = process.env.TFIE_E2E_EXPECTED_MOD ?? 'minimal';

  command(client, 'gamemode creative');
  command(client, 'clear @s');
  command(client, 'fill -2 100 -2 3 100 4 minecraft:smooth_stone');
  command(client, 'place template immersiveengineering:multiblocks/alloy_smelter 0 101 0 none none 1 0');
  command(client, 'item replace entity @s hotbar.0 with immersiveengineering:hammer');
  await mct(client, 'inventory', 'hotbar', '0');
  await formMultiblock(client, camera, mct, waitFor, [1, 102, 1], 1, [0, 101, 1],
    'immersiveengineering:alloy_smelter');
  for (const [slot, item] of [
    [0, 'tfie:treated_wood_lumber'],
    [1, 'tfie:mold_sheet'],
    [2, 'tfie:arc_furnace_blueprint[tfie:arc_furnace_mode=1]'],
    [3, 'tfie:drillhead_black_steel'],
    [4, 'tfie:drillhead_titanium'],
    [5, 'tfie:drillhead_tungsten_steel'],
    [6, 'immersiveengineering:heavy_engineering'],
    [7, 'immersiveengineering:light_engineering'],
    [8, 'immersiveengineering:steel_scaffolding_standard'],
  ]) command(client, `item replace entity @s hotbar.${slot} with ${item}`);
  await mct(client, 'inventory', 'hotbar', '0');
  command(client, 'setblock 0 103 8 minecraft:barrier');
  await waitFor(() => mct(client, 'block', 'get', '0', '103', '8'),
    block => block.type === 'minecraft:barrier', 5_000);
  await camera(client, { x: 0.5, y: 104, z: 8.5, yaw: 180, pitch: 28 });
  await sleep(500);
  screenshot(client, 'AC-F029-001', 'formed-tfie-alloy-kiln-and-held-item');
  await interactWithBlock(client, camera, mct, [0, 101, 1], 1);
  await mct(client, 'gui', 'wait-open', '--timeout', '10');
  screenshot(client, 'AC-F029-001', 'tfie-alloy-kiln-screen-and-items');
  await mct(client, 'input', 'key', 'press', 'escape');

  const optionalItems = [['tfie:treated_wood_lumber', 0]];
  if (configuration === 'firmalife' || configuration === 'all') {
    optionalItems.push(['firmalife:food/raw_honey', 1], ['firmalife:metal/ingot/chromium', 2]);
  }
  if (configuration === 'advancedtfctech' || configuration === 'all') {
    optionalItems.push(['tfc:metal/block/steel', 3], ['immersiveengineering:light_engineering', 4]);
  }
  if (configuration === 'afc' || configuration === 'all') {
    optionalItems.push(['afc:wood/lumber/hevea', 5], ['afc:wood/lumber/fig', 6]);
  }
  if (configuration === 'tfcoverdims' || configuration === 'all') {
    optionalItems.push(['tfcoverdims:wood/lumber/crimson', 7], ['tfcoverdims:wood/lumber/warped', 8]);
  }
  command(client, 'clear @s');
  for (const [item, slot] of optionalItems) {
    command(client, `item replace entity @s hotbar.${slot} with ${item}`);
  }
  await mct(client, 'input', 'key', 'press', 'e');
  await mct(client, 'gui', 'wait-open', '--timeout', '10');
  screenshot(client, 'AC-F029-002', `${configuration}-conditional-integrations`);
  await mct(client, 'input', 'key', 'press', 'escape');

  command(client, 'clear @s');
  for (const [slot, item] of [
    [0, 'tfie:arc_furnace_blueprint[tfie:arc_furnace_mode=1]'],
    [1, 'tfie:arc_furnace_blueprint[tfie:arc_furnace_mode=3]'],
    [2, 'tfie:arc_furnace_blueprint[tfie:arc_furnace_mode=8]'],
    [3, 'tfc:metal/ingot/brass'],
    [4, 'tfc:metal/ingot/bismuth_bronze'],
    [5, 'tfcm:ore_processing/briquet/magnetite'],
    [6, 'tfc:metal/ingot/cast_iron'],
    [7, 'immersiveengineering:insulating_glass'],
  ]) command(client, `item replace entity @s hotbar.${slot} with ${item}`);
  await mct(client, 'input', 'key', 'press', 'e');
  await mct(client, 'gui', 'wait-open', '--timeout', '10');
  const arcLayout = await mct(client, 'gui', 'layout');
  const arcHotbar = arcLayout.slots.slice(-9);
  if (arcHotbar[1]) {
    await mct(client, 'input', 'mouse-move', String(arcHotbar[1].centerX), String(arcHotbar[1].centerY));
    await sleep(500);
  }
  screenshot(client, 'AC-F029-004', 'arc-modes-basic-processing-and-output-capacity');
  await mct(client, 'input', 'key', 'press', 'escape');

  command(client, 'clear @s');
  for (const [slot, item] of [
    [0, 'immersiveengineering:coal_coke 4'],
    [1, 'immersiveengineering:slag'],
    [2, 'immersiveengineering:plantoil_bucket'],
    [3, 'tfie:treated_wood_lumber 3'],
    [4, 'immersiveengineering:craftingtable'],
    [5, 'immersiveengineering:blueprint[immersiveengineering:blueprint="components"]'],
    [6, 'immersiveengineering:fluorescent_tube'],
    [7, 'minecraft:bucket'],
  ]) command(client, `item replace entity @s hotbar.${slot} with ${item}`);
  await mct(client, 'input', 'key', 'press', 'e');
  await mct(client, 'gui', 'wait-open', '--timeout', '10');
  screenshot(client, 'AC-F029-005', 'adopted-legacy-differences-and-standard-materials');
  await mct(client, 'input', 'key', 'press', 'escape');
});
