import { readdirSync } from 'node:fs';
import { resolve } from 'node:path';

// The harness starts one pre-built client per run, so the loaded IG state is read from that
// client's mods directory instead of being assumed from the scenario.
export function hasImmersiveGeology(client)
{
  if (!process.env.MCT_HOME) return false;
  const mods = resolve(process.env.MCT_HOME, 'clients', client, 'minecraft', 'mods');
  try
  {
    return readdirSync(mods).some(file => /^immersivegeology.*\.jar$/i.test(file));
  }
  catch
  {
    return false;
  }
}
