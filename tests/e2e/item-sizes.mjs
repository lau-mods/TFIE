import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';
import { hasImmersiveGeology } from './ig-runtime.mjs';

const { scenario, command, camera, screenshot, waitFor, mct } = await import(process.env.HARNESS_E2E_LIB);

const sleep = milliseconds => new Promise(resolve => setTimeout(resolve, milliseconds));

// AC-F030-005 shows the effective TFC weight and size for representative IE/IG items and the
// matching crate storage decision. Items are addressed by ID so the same scenario runs with and
// without Immersive Geology.
await scenario(async ({ clients }) => {
  const client = clients[0];
  const options = resolve(process.env.MCT_HOME, 'clients', client, 'minecraft', 'options.txt');
  if (!/^lang:en_us$/m.test(readFileSync(options, 'utf8'))) {
    throw new Error('The item size review requires the client language to be en_us');
  }

  command(client, 'gamemode creative');
  command(client, 'clear @s');
  command(client, 'fill -12 100 -8 12 100 12 minecraft:smooth_quartz');

  const openInventory = async () => {
    await mct(client, 'input', 'key', 'press', 'e');
    await mct(client, 'gui', 'wait-open', '--timeout', '10');
    const layout = await mct(client, 'gui', 'layout');
    const hotbar = layout.slots.slice(-9);
    if (hotbar.length !== 9) throw new Error('The player hotbar is unavailable');
    return hotbar;
  };

  const hover = async (position, label) => {
    await mct(client, 'input', 'mouse-move', String(position.centerX), String(position.centerY));
    await sleep(400);
    screenshot(client, 'AC-F030-005', label);
  };

  const showItems = async (items, prefix) => {
    command(client, 'clear @s');
    for (const [slot, item] of items.entries()) {
      command(client, `item replace entity @s hotbar.${slot} with ${item[0]}`);
    }
    const hotbar = await openInventory();
    for (const [slot, item] of items.entries()) {
      await hover(hotbar[slot], `${prefix}-${item[2]}`);
    }
    await mct(client, 'input', 'key', 'press', 'escape');
  };

  // Plate, ingot, wire, nugget, dust, sheetmetal, storage block, mold and machine are separate
  // shape/use categories; the values match the classification table and TFC tooltip display.
  await showItems([
    ['immersiveengineering:plate_steel', 'plate', 'normal-medium'],
    ['immersiveengineering:ingot_steel', 'ingot', 'large-medium'],
    ['immersiveengineering:wire_steel', 'wire', 'small-light'],
    ['immersiveengineering:nugget_steel', 'nugget', 'tiny-very-light'],
    ['immersiveengineering:dust_steel', 'dust', 'very-small-very-light'],
    ['immersiveengineering:sheetmetal_steel', 'sheetmetal', 'small-light'],
    ['immersiveengineering:storage_steel', 'storage-block', 'huge-light'],
    ['immersiveengineering:mold_plate', 'ie-mold', 'normal-medium'],
    ['immersiveengineering:coke_oven', 'machine', 'normal-medium'],
  ], 'ie');

  const extra = [
    ['tfie:mold_sheet', 'sheet-mold-stack-one', 'normal-medium'],
    ['immersiveengineering:hemp_fabric', 'resource', 'very-small-very-light'],
    ['immersiveengineering:jerrycan', 'container', 'normal-medium'],
  ];
  if (hasImmersiveGeology(client)) {
    extra.push(
      ['immersivegeology:plate_titanium', 'ig-plate', 'normal-medium'],
      ['immersivegeology:grit_titanium', 'ig-grit', 'very-small-very-light'],
      ['immersivegeology:powder_hematite', 'ig-powder', 'very-small-very-light'],
      ['immersivegeology:storage_block_titanium', 'ig-storage-block', 'huge-light'],
      ['immersivegeology:sheetmetal_block_titanium', 'ig-sheetmetal', 'small-light'],
    );
  }
  await showItems(extra, 'common');

  // The crate uses the effective TFC size: a normal plate enters, a huge storage block is
  // rejected and stays in the player inventory. The screenshots show both tooltip values.
  command(client, 'clear @s');
  command(client, 'setblock 0 101 0 immersiveengineering:crate');
  command(client, 'item replace entity @s hotbar.0 with immersiveengineering:plate_steel');
  command(client, 'item replace entity @s hotbar.1 with immersiveengineering:storage_steel');
  await waitFor(() => mct(client, 'block', 'get', '0', '101', '0'),
    block => block.type === 'immersiveengineering:crate', 5_000);
  await camera(client, { x: 0.5, y: 101, z: 3.5, yaw: 180, pitch: 20 });
  await mct(client, 'block', 'interact', '0', '101', '0');
  await mct(client, 'gui', 'wait-open', '--timeout', '10');

  const snapshot = await mct(client, 'gui', 'snapshot');
  const slots = snapshot.slots ?? [];
  const source = id => slots.find(slot => JSON.stringify(slot.item ?? {}).includes(id));
  const plateSource = source('immersiveengineering:plate_steel');
  const storageSource = source('immersiveengineering:storage_steel');
  if (!plateSource || !storageSource) throw new Error('The crate samples are unavailable in the inventory');

  await mct(client, 'gui', 'click', String(plateSource.slot), '--button', 'shift-left');
  await sleep(300);
  await mct(client, 'gui', 'click', String(storageSource.slot), '--button', 'shift-left');
  await sleep(300);

  const stored = await mct(client, 'gui', 'snapshot');
  const storedSlots = stored.slots ?? [];
  const plateSlots = storedSlots.filter(slot =>
    JSON.stringify(slot.item ?? {}).includes('immersiveengineering:plate_steel'));
  const storageSlots = storedSlots.filter(slot =>
    JSON.stringify(slot.item ?? {}).includes('immersiveengineering:storage_steel'));
  if (plateSlots.length !== 1 || plateSlots[0].slot === plateSource.slot) {
    throw new Error('The normal plate was not stored in the crate');
  }
  if (storageSlots.length !== 1 || storageSlots[0].slot !== storageSource.slot) {
    throw new Error('The huge storage block was not rejected by the crate');
  }

  const layout = await mct(client, 'gui', 'layout');
  const layoutSlot = index => layout.slots.find(slot => slot.slot === index) ?? layout.slots[index];
  const platePosition = layoutSlot(plateSlots[0].slot);
  if (platePosition) await hover(platePosition, 'crate-accepted-normal-plate');
  const storagePosition = layoutSlot(storageSource.slot);
  if (storagePosition) await hover(storagePosition, 'crate-rejected-huge-storage-block-remains-in-inventory');
  await mct(client, 'input', 'key', 'press', 'escape');
});
