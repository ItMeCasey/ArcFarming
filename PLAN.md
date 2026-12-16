# Arc Farming

Automated farming and ranching machines for the Arc Series.

- Mod id: `arcfarming`
- First target: NeoForge 26.3, on Barely Core. Other loaders and versions are ported after the first release, when asked.
- License: MIT

## What it does
Centralized farming and ranching automation for the Arc Series. One machine sits at the center of its field or paddock and tends crops or animals, with soft cyan holographic effects. Source spec and concept art: `%USERPROFILE%\Downloads\arc_farming_asset_pack.zip` (`ARC_FARMING_DESIGN_SPEC.md` plus 16 images); copy it into `docs/design/` when the folder exists.

## Content
- Arc Planter: 40 FE/op, 100k FE, 18 seed slots. Seeds, saplings, spores, stems.
- Arc Harvester: 60 FE/op, 100k FE, 27 slots. Mature crops; whole trees (all connected logs and natural leaves, player-placed leaves left alone).
- Arc Rancher: 80 FE/op, 150k FE, 18 slots + 8,000 mB. Shears sheep, milks cows and mooshrooms, collects eggs and scutes.
- Arc Breeder / Feeder: 50 FE/op, 80k FE, 18 food slots. Feeds until the Pen Cap set in its screen is reached.
- Arc Mob Separator: 30 FE/entity, 50k FE. Glides babies to a drop point set with the wand.
- Arc Hydro-Pylon: 20 FE/t active, 60k FE, 16,000 mB water, 9x9 to 17x17. Hydrates farmland, slowly tills dirt.
- Arc Bio-Reactor: 18 input slots, 12,000 mB, 250k FE. Mode button: FE mode (40 FE/t) or Fuel mode (Bio-Fuel fluid).
- Arc Harvester Drone and Docking Pad: real flying entity, 9 slots, 15 FE/t flight, 40k FE. Invulnerable; returns to an item if the dock is broken.
- Arc Fence Emitter: 5 FE/t per span, 25k FE. Posts auto-link to the nearest post in each straight direction up to 16 blocks. Players pass; livestock and hostiles are deflected.
- Items: Arc Livestock Wand, Bio-Fuel Canister (1,000 mB, 120k FE), Arc Fertilizer Pellet, Replant Chip, Magnet Chip.
- Guide book: vanilla book retextured for Arc Farming. Craftable, and given to every player once on first join. Covers every machine, chip and the wand.

## How it plays
- Mid game recipes: iron, copper, redstone and one diamond or amethyst per machine; posts and wand cheaper. All datapack JSON.
- Power is standard FE from any mod, the Bio-Reactor or Arc Driller's generator.
- Upgrades use Arc Driller's chip system: its Range, Speed and Fortune chips, all 5 tiers. Range: 3x3 base, then 7, 9, 11, 13, 15 (ranch machines start at 5x5, breeder and separator cap at 11x11, pylon goes 9x9 to 17x17). Replant and Magnet are new chips registered in that system. 3 chip slots per machine; how they are fitted follows Arc Driller's machine pattern.
- Wand: shift-click a machine to inspect bounds, mob counts, crop maturity, fluids. Links a Harvester to a Planter: harvested seeds and saplings move to the Planter, which replants the same crop in the same spot. Sets the Separator drop point.
- Field grid shows while the machine is powered and working, and for all machines while the wand is held. Off switch in each screen.
- Edges: no power or full output pauses the machine and nothing is voided. Unloaded chunks pause. Breaking a machine drops its contents and chips. Breeder never culls animals over the cap.
- FE costs, ranges and pen cap limits are in the config through BarelyCoreConfigs.

## First iteration
Everything in the spec and in Content above, on NeoForge 26.3, including BEI/JEI/REI/EMI where builds exist, SMWTI/Jade info, ModJS global and KubeJS support.

## Later
- Ports to other versions and loaders (including 26.4) after the first release, when Casey asks.

## Dependencies
- Barely Core: required.
- Arc Effects: required (grids, scan waves, mist, beams, barrier).
- Arc Driller: required (FE chips and augment system); Arc Farming is an addon of it.
- Recipe viewers, SMWTI, Jade, ModJS, KubeJS: optional.

## Look
- Models and textures with the `minecraft-model-style` skill, following the concept art (gunmetal, cyan `#00D2FF` cores).
- Effects: planter seedling circles, harvester planar scan wave, pylon mist and sparkles, rancher scan ring, cyan breeder hearts, separator tether beam, dock halo, translucent fence barrier.
- Sounds: hums, chimes and mist sounds generated with ElevenLabs as options on a listening page; Casey picks.

## Questions asked
- Q: Public or private repo? A: Public.
- Q: 26.3 or 26.4 for the first iteration? A: 26.3.
- Q: What does it build on? A: Arc Effects, required.
- Q: Guide book? A: Yes, craftable and given on first join.
- Q: What is in the first version? A: Everything in the spec.
- Q: Own chips or Arc Driller's system? A: Arc Driller's system.
- Q: How do fence posts connect? A: Auto in a line, up to 16 blocks.
- Q: Where does the Separator send babies? A: A drop point set with the wand.
- Q: How do the machines read Arc Driller's 5 chip tiers? A: All 5.
- Q: What does the Harvester cut of a tree? A: The whole tree.
- Q: How does the Bio-Reactor choose FE or fuel? A: A mode button.
- Q: How real is the drone? A: A real flying entity that cannot be killed.
- Q: How hard to craft? A: Mid game.
- Q: When does the field grid show? A: While running, and with the wand.
- Q: What does linking Harvester and Planter do? A: Seeds go back and the same crop is replanted in the same spot.
- Q: Where do sounds come from? A: Generated, Casey picks.

## Compatibility (required for the first release)

- [ ] BEI, JEI, REI, EMI (whatever this Minecraft version and loader has), or "adds no items, blocks, fluids or recipes"
- [ ] SMWTI or Jade, or "adds no blocks or entities"
- [ ] ModJS global, then the KubeJS bridge and datapack JSON
