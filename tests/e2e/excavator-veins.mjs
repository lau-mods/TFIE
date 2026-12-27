import { formMultiblock } from './interact-with-block.mjs';

const { scenario, command, camera, screenshot, waitFor, mct } = await import(process.env.HARNESS_E2E_LIB);

const sleep = milliseconds => new Promise(resolve => setTimeout(resolve, milliseconds));

await scenario(async ({ clients }) => {
  const client = clients[0];
  const baseX = 200;
  const baseY = 102;
  const baseZ = 200;
  // Offset the vein center from the wheel center (201, 203) by 14 blocks (radius 20)
  // so distance-based failure yields both Graphite ore and Loose Rock junk (~51% / ~49%).
  const deposit = { x: baseX + 15, z: baseZ + 3 };
  const veinName = 'tfc:vein/graphite';
  const veinId = `tfie:excavator/minecraft/overworld/${Buffer.from(veinName, 'utf8').toString('hex')}`;
  const looseRocks = ['gneiss', 'marble', 'quartzite', 'schist'].map(rock => `tfc:rock/loose/${rock}`);

  command(client, 'gamemode creative');
  command(client, 'clear @s');
  command(client, 'kill @e[type=minecraft:item]');
  command(client, 'weather clear');
  command(client, 'time set noon');
  await camera(client, { x: baseX + 4, y: baseY + 8, z: baseZ + 12, yaw: 135, pitch: 30 });
  command(client, `fill ${baseX - 6} 100 ${baseZ - 10} ${baseX + 22} 100 ${baseZ + 18} minecraft:smooth_stone`);
  command(client, `fill ${baseX - 6} 101 ${baseZ - 10} ${baseX + 22} 118 ${baseZ + 18} minecraft:air`);
  await mct(client, 'chat', 'command', 'gamerule sendCommandFeedback true');
  await mct(client, 'chat', 'command', `ie mineral put "${veinId}" 20 ${deposit.x} ${deposit.z}`);
  await sleep(500);

  // Build and run a Core Sample Drill next to the staged vein.
  const drillX = baseX + 12;
  const drillY = 101;
  const drillZ = baseZ + 3;
  command(client, `setblock ${drillX} ${drillY} ${drillZ} immersiveengineering:sample_drill[facing=north,multiblockslave=false]`);
  command(client, `setblock ${drillX} ${drillY + 1} ${drillZ} immersiveengineering:sample_drill[facing=north,multiblockslave=true]`);
  command(client, `setblock ${drillX} ${drillY + 2} ${drillZ} immersiveengineering:sample_drill[facing=north,multiblockslave=true]`);
  command(client, `data merge block ${drillX} ${drillY + 1} ${drillZ} {dummy:1}`);
  command(client, `data merge block ${drillX} ${drillY + 2} ${drillZ} {dummy:2}`);
  command(client, `setblock ${drillX + 1} ${drillY} ${drillZ} immersiveengineering:capacitor_creative`);
  await camera(client, { x: drillX + 0.5, y: drillY, z: drillZ + 3.5, yaw: 180, pitch: 20 });
  await sleep(1500);
  for (let click = 0; click < 3; click++) {
    await mct(client, 'block', 'interact', String(drillX), String(drillY), String(drillZ));
    await sleep(500);
  }

  await mct(client, 'chat', 'clear');
  let sampleFinished = false;
  for (let attempt = 0; attempt < 40; attempt++) {
    await mct(client, 'chat', 'command', `data get block ${drillX} ${drillY} ${drillZ} sample`);
    await sleep(300);
    const last = JSON.stringify(await mct(client, 'chat', 'last'));
    if (last.includes('immersiveengineering:coresample')) {
      sampleFinished = true;
      break;
    }
    await sleep(400);
  }
  if (!sampleFinished) throw new Error('The Core Sample Drill did not finish sampling');

  await mct(client, 'block', 'interact', String(drillX), String(drillY), String(drillZ));
  await sleep(500);
  command(client, 'tp @e[type=minecraft:item,nbt={Item:{id:"immersiveengineering:coresample"}}] @s');
  await sleep(2000);

  await mct(client, 'input', 'key', 'press', 'e');
  await mct(client, 'gui', 'wait-open', '--timeout', '10');
  const sampleSnapshot = await mct(client, 'gui', 'snapshot');
  const sampleSlot = sampleSnapshot.slots.find(slot =>
    JSON.stringify(slot.item ?? {}).includes('immersiveengineering:coresample'));
  if (!sampleSlot) throw new Error('The extracted Core Sample was not picked up');
  const sampleLayout = await mct(client, 'gui', 'layout');
  const samplePosition = sampleLayout.slots.find(slot => slot.slot === sampleSlot.slot)
    ?? sampleLayout.slots[sampleSlot.slot];
  if (!samplePosition) throw new Error('The Core Sample slot position is unavailable');
  await mct(client, 'input', 'mouse-move', String(samplePosition.centerX), String(samplePosition.centerY));
  await sleep(1000);
  screenshot(client, 'AC-F033-006', 'core-sample-translated-vein-name');
  await mct(client, 'input', 'key', 'press', 'escape');
  command(client, 'clear @s');

  // Form the Excavator and its aligned Bucket Wheel, place an output chest, then power the Excavator.
  command(client, `place template immersiveengineering:multiblocks/excavator_full ${baseX} ${baseY} ${baseZ} none none 1 0`);
  await sleep(1000);
  command(client, 'item replace entity @s hotbar.0 with immersiveengineering:hammer');
  await mct(client, 'inventory', 'hotbar', '0');
  const excavatorMaster = [baseX + 1, baseY + 3, baseZ + 7];
  const wheelCenter = [baseX + 1, baseY + 3, baseZ + 3];
  const outputChest = [baseX + 1, baseY + 3, baseZ + 8];
  await formMultiblock(client, camera, mct, waitFor, excavatorMaster, 1, excavatorMaster,
    'immersiveengineering:excavator');
  const wheel = await waitFor(() => mct(client, 'block', 'get', ...wheelCenter.map(String)),
    block => block.type === 'immersiveengineering:bucket_wheel', 5_000);
  if (wheel?.type !== 'immersiveengineering:bucket_wheel') {
    throw new Error(`immersiveengineering:bucket_wheel did not form at ${wheelCenter.join(' ')}`);
  }

  command(client, `setblock ${outputChest.join(' ')} minecraft:chest`);
  command(client, `fill ${baseX - 1} ${baseY + 2} ${baseZ + 6} ${baseX - 1} ${baseY + 4} ${baseZ + 6} immersiveengineering:capacitor_creative`);
  command(client, `fill ${baseX + 3} ${baseY + 2} ${baseZ + 6} ${baseX + 3} ${baseY + 4} ${baseZ + 6} immersiveengineering:capacitor_creative`);

  await camera(client, { x: baseX + 12, y: baseY + 6, z: baseZ + 12, yaw: 135, pitch: 5 });

  const readChestItems = async () => {
    await mct(client, 'chat', 'clear');
    await mct(client, 'chat', 'command', `data get block ${outputChest.join(' ')} Items`);
    await sleep(300);
    return JSON.stringify(await mct(client, 'chat', 'last'));
  };

  let successSeen = false;
  let junkSeen = false;
  for (let attempt = 0; attempt < 150 && !(successSeen && junkSeen); attempt++) {
    const itemsText = await readChestItems();
    if (!successSeen && itemsText.includes('tfc:ore/graphite')) successSeen = true;
    if (!junkSeen && looseRocks.some(rock => itemsText.includes(rock))) junkSeen = true;
    if (!(successSeen && junkSeen)) await sleep(700);
  }
  if (!successSeen) throw new Error('The Excavator did not output a successful Graphite drop');
  if (!junkSeen) throw new Error('The Excavator did not output a failed Loose Rock drop');

  const readVoltmeter = async () => {
    await camera(client, { x: baseX + 1.5, y: baseY + 4, z: baseZ + 10.5, yaw: 180, pitch: 25 });
    await sleep(250);
    await mct(client, 'chat', 'clear');
    await mct(client, 'block', 'interact', String(excavatorMaster[0]), String(excavatorMaster[1]),
      String(excavatorMaster[2]));
    const message = await waitFor(() => mct(client, 'chat', 'last'),
      value => JSON.stringify(value).includes('Energy Stored'), 5_000);
    const match = JSON.stringify(message).match(/Energy Stored:\s*(\d+)\s*\/\s*(\d+)/);
    if (!match) throw new Error(`The voltmeter did not report stored energy: ${JSON.stringify(message)}`);
    return Number(match[1]);
  };

  command(client, 'item replace entity @s hotbar.0 with immersiveengineering:voltmeter');
  await mct(client, 'inventory', 'hotbar', '0');
  const poweredEnergy = await readVoltmeter();
  if (poweredEnergy <= 0) throw new Error(`The Excavator was not powered: ${poweredEnergy}`);

  await mct(client, 'chat', 'command', `ie mineral get ${deposit.x} ${deposit.z}`);
  const mineralMessage = await waitFor(() => mct(client, 'chat', 'last'),
    value => JSON.stringify(value).includes('Graphite'), 5_000);
  const mineralText = JSON.stringify(mineralMessage);
  const yieldMatch = mineralText.match(/Expected Yield:\s*(\d+)/);
  if (!yieldMatch) throw new Error(`The mineral report omitted the expected yield: ${mineralText}`);
  if (Number(yieldMatch[1]) <= 0 || Number(yieldMatch[1]) >= 5120) {
    throw new Error(`The scaled reserve (5120) was not depleted properly: ${mineralText}`);
  }
  await camera(client, { x: baseX + 12, y: baseY + 6, z: baseZ + 12, yaw: 135, pitch: 5 });
  await sleep(300);
  screenshot(client, 'AC-F033-006', 'translated-vein-fe-reserve-and-mining-outputs');

  // Inspect the output chest GUI to show both Graphite ore and Loose Rock junk.
  await camera(client, { x: outputChest[0] + 0.5, y: outputChest[1] - 1, z: baseZ + 11.5, yaw: 180, pitch: 15 });
  await sleep(300);
  await mct(client, 'block', 'interact', String(outputChest[0]), String(outputChest[1]), String(outputChest[2]));
  await mct(client, 'gui', 'wait-open', '--timeout', '10');
  const outputSnapshot = await mct(client, 'gui', 'snapshot');
  const outputItems = outputSnapshot.slots.map(slot => JSON.stringify(slot.item ?? {})).join('\n');
  if (!outputItems.includes('tfc:ore/graphite')) throw new Error('The Graphite output is missing from the chest');
  const seenRocks = looseRocks.filter(rock => outputItems.includes(rock));
  if (seenRocks.length !== 1) {
    throw new Error(`Expected exactly 1 fixed Loose Rock type in the chest, found: ${JSON.stringify(seenRocks)}`);
  }
  screenshot(client, 'AC-F033-006', 'success-graphite-and-failure-loose-rock-outputs');
  await mct(client, 'input', 'key', 'press', 'escape');

  // Exhaust the vein, confirm no new items are mined while powered, then remove power and verify drained FE.
  // IE registers setDepletion's upper bound before its server config loads; /reload re-registers it with 38400.
  await mct(client, 'chat', 'clear');
  await mct(client, 'chat', 'command', 'reload');
  await sleep(6000);
  await mct(client, 'chat', 'clear');
  await mct(client, 'chat', 'command', `ie mineral setDepletion 5120 ${deposit.x} ${deposit.z}`);
  await sleep(300);
  await mct(client, 'chat', 'command', `ie mineral get ${deposit.x} ${deposit.z}`);
  const setExhausted = await waitFor(() => mct(client, 'chat', 'last'),
    value => JSON.stringify(value).includes('Expected Yield: 0'), 5_000);
  if (!JSON.stringify(setExhausted).includes('Expected Yield: 0')) {
    throw new Error(`setDepletion 38400 did not exhaust the vein: ${JSON.stringify(setExhausted)}`);
  }
  // Wait over one half-rotation (180 ticks = 9s at speed 1.0) so already-filled buckets finish dumping.
  await sleep(11000);
  command(client, `setblock ${outputChest.join(' ')} minecraft:air`);
  await sleep(200);
  command(client, `setblock ${outputChest.join(' ')} minecraft:chest`);
  await sleep(5000);
  const afterExhaustItems = await readChestItems();
  if (afterExhaustItems.includes('tfc:ore/graphite')
      || looseRocks.some(rock => afterExhaustItems.includes(rock))) {
    throw new Error(`The exhausted vein still produced items: ${afterExhaustItems}`);
  }

  command(client, `fill ${baseX - 1} ${baseY + 2} ${baseZ + 6} ${baseX - 1} ${baseY + 4} ${baseZ + 6} minecraft:air`);
  command(client, `fill ${baseX + 3} ${baseY + 2} ${baseZ + 6} ${baseX + 3} ${baseY + 4} ${baseZ + 6} minecraft:air`);
  await mct(client, 'inventory', 'hotbar', '0');
  let drainedEnergy = -1;
  for (let attempt = 0; attempt < 20; attempt++) {
    drainedEnergy = await readVoltmeter();
    // IE Excavator consumes 4096 FE/tick from a 64000 FE buffer and stops once < 4096 remains (2560 FE).
    if (drainedEnergy < 4096) break;
    await sleep(500);
  }
  if (drainedEnergy >= poweredEnergy || drainedEnergy >= 4096) {
    throw new Error(`The Excavator did not drain its internal buffer: ${drainedEnergy}`);
  }

  await mct(client, 'chat', 'command', `ie mineral get ${deposit.x} ${deposit.z}`);
  const exhaustedMessage = await waitFor(() => mct(client, 'chat', 'last'),
    value => JSON.stringify(value).includes('Expected Yield'), 5_000);
  const exhaustedText = JSON.stringify(exhaustedMessage);
  const exhaustedMatch = exhaustedText.match(/Expected Yield:\s*(\d+)/);
  if (!exhaustedMatch || Number(exhaustedMatch[1]) !== 0) {
    throw new Error(`The depleted vein still reports a reserve: ${exhaustedText}`);
  }
  await camera(client, { x: baseX + 12, y: baseY + 6, z: baseZ + 12, yaw: 135, pitch: 5 });
  await sleep(300);
  screenshot(client, 'AC-F033-006', 'exhausted-vein-zero-yield-and-drained-fe');
});
