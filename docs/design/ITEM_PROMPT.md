# Item texture prompt (Nano Banana 3)

Attach `02_arc_farming_chips_32x32_sheet.png` and `04_arc_farming_machines_isometric.png` from the asset pack as style references.

```
Create a sprite sheet of Minecraft item textures for a sci-fi farming mod. Match the style and palette of the attached reference images.

These will be cut out and used as real in-game textures, so follow the layout exactly:
- Square 2048x2048 image, divided into a 4x4 grid of 512x512 cells. No visible grid lines.
- One item per cell, centered. Each item is true 32x32 pixel art scaled up 16x with nearest neighbor: every art pixel is a perfect 16x16 square, aligned to the grid. No anti-aliasing, no blur, no gradients, no glow spilling outside the sprite.
- Fully transparent background (PNG with alpha). No background color, no checkerboard pattern drawn in, no shadows outside the sprites.
- Flat front-facing inventory sprites, like vanilla Minecraft items. No perspective, no scenes, no text, no labels, no numbers.
- 1px dark outline (#181a21), light from the top left, beveled shading.

Palette: gunmetal #3a3d46, steel trim #686d7a, light steel #8e94a0, dark recess #26282f, copper #c86c40, gold #e2b03a, glowing cyan #00d2ff with #c8faff highlights, bio green #56de96 with #d2ffe6 highlights, cream pages #e8e0c8.

Items, left to right, top row first:

Row 1
1. Arc Livestock Wand: diagonal from bottom-left to top-right. Gunmetal shaft, copper grip rings, steel prongs caging a glowing cyan crystal at the tip.
2. Empty Bio-Fuel Canister: upright gunmetal canister, copper cap, two steel bands, a dark empty glass window in the middle.
3. Bio-Fuel Canister: identical to #2, but the window is full of glowing bio green fuel with a few light bubbles.
4. Arc Fertilizer Pellet: a tight cluster of three faceted bio green pellets with cyan flecks.

Row 2
5. Replant Chip: square dark teal circuit chip with a gunmetal border and gold pins on all four sides. Center symbol: a cyan sprout inside a cyan circular arrow.
6. Magnet Chip: identical chip body and pins to #5. Center symbol: a cyan horseshoe magnet.
7. Arc Farming Guide: closed Minecraft book, gunmetal cover, steel corner guards, copper clasp, cream page edges, a cyan sprout emblem on the cover.
8. Leave empty (transparent).

Rows 3 and 4: empty (transparent).
```
