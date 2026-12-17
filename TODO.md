# TODO

From Casey's playtest. All done 2026-12-16, waiting for Casey to check them in game.

## All machines
1. Let the player move where the work area is (fundamental change).
2. All bars (energy, and tank where there is one) render to the left of the GUI; move them inside.
3. Replace the "Grid" button with a slide switch with a label (Barely Core `SlideSwitch`).
13. Every empty upgrade slot shows a tooltip saying what chip it takes.
14. Add a settings panel to every machine with sided input/output (Barely Core has a `SideConfig` widget), plus labeled slide switches for grid view, mute (new) and effects off. The grid switch from #3 and the Planter effect toggle from #5 live here.
16. In every GUI, align the upgrade slots window with the top of the GUI and add more padding between it and the main GUI.

## Planter
4. Make the internal inventory a 3x3 grid, where each slot controls what is planted in the matching ninth of the field.
5. Field effect is always on. Show it only while planting, with a toggle in the GUI to turn it off.
6. Replace the generic green plants on top of the Planter with a grid showing the actual crops, drawn with Barely Core's overlays (`BlockOverlays`).

## Hydro-Pylon
7. Field effect is always on. Show it only while watering.

## Harvester
8. Replace the circular effect with a harvesting effect on the blocks being harvested.

## Drone
9. Remodel the drone with much more detail so it matches the mockup (`docs/design/arc_farming_asset_pack.zip`, images 05 and 06).

## Fence
10. Make the posts 2 blocks high.
11. Change the barrier effect to a flowing, thin, vertical ribbon.
12. Shift + right-click a side face of a fence post to turn off the fence on that side.

## Mob Separator
15. The electrical arc goes under the terrain when it is active; keep it above ground.

## Dropped
- Planter Water augment and hoe slot (the Hydro-Pylon already covers this).

## Next list (not started)

- [ ] Hydration Station: till a bit slower (it is near instant now), balanced against grid size and speed chip. Tilled ground must never revert to dirt.
- [ ] Drone Dock: the grid only appears while the drone is flying.
- [ ] Grid is off by default on every machine.
- [ ] Grid draws as one outline around the whole covered area, no per-block cells.
- [ ] Drone Dock: no arc effect on the base.
- [ ] Fence: the north face is dimmer than the other views.
- [ ] Breeder: rename "Pen Cap" to "Pen Capacity".
- [ ] Mob Separator: with the grid on, show the landing zone (drop point) as a green grid.
