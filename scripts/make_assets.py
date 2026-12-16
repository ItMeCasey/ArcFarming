"""Writes the models, textures, blockstates, item definitions, lang, recipes, loot tables and tags.

python scripts/make_assets.py
"""
import json
import sys
import zipfile
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
import model_kit as kit
from model_kit import box, octagon, ring

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "neoforge-26.3/src/main/resources"
MOD = "arcfarming"
ASSETS = RES / "assets" / MOD
DATA = RES / "data" / MOD

kit.MATERIALS.update({
    "soil": ((112, 74, 44), 12, "soft", False),
    "leaf": ((96, 196, 84), 12, "soft", False),
    "water": ((66, 170, 226), 8, "soft", False),
    "bio": ((86, 222, 150), 14, "soft", False),
    "milk": ((236, 240, 236), 4, "soft", False),
})


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8", newline="\n")


def glow(on, material="cyan"):
    return (material, True) if on else ("off", False)


def plinth():
    e = [box([0.25, 0, 0.25], [15.75, 0.5, 15.75], "black"), box([0, 0.5, 0], [16, 1.6, 16], "metal"),
         box([0.6, 1.55, 0.6], [15.4, 2.02, 15.4], "dark")]
    for x in (0, 13.6):
        for z in (0, 13.6):
            e.append(box([x, 1.6, z], [x + 2.4, 2.3, z + 2.4], "trim"))
    return e


def body(on, top, screen="cyan"):
    """Body, cap, framed front screen, copper ribs on the sides and a vent with contacts behind."""
    e = plinth()
    e += [box([1, 2, 1], [15, top, 15], "metal"), box([0.8, top, 0.8], [15.2, top + 0.8, 15.2], "trim")]
    hi = top - 1.4
    e += [box([3.6, 3.4, 0.75], [12.4, hi, 1], "black"),
          box([3, hi, 0.4], [13, hi + 0.8, 1], "trim"), box([3, 2.6, 0.4], [13, 3.4, 1], "trim"),
          box([3, 3.4, 0.4], [3.6, hi, 1], "trim"), box([12.4, 3.4, 0.4], [13, hi, 1], "trim")]
    m, g = glow(on, screen)
    mid = (3.4 + hi) / 2
    e += [box([4.6, mid - 0.6, 0.5], [9.6, mid + 0.6, 0.75], m, g), box([10.4, mid - 0.6, 0.5], [11.4, mid + 0.6, 0.75], m, g)]
    for i in range(9):
        z = 2.4 + i * 1.25
        for x0, x1 in ((0.15, 1.0), (15.0, 15.85)):
            e.append(box([x0, 3.4, z], [x1, top - 1, z + 0.7], "copper"))
    for x0, x1 in ((0.05, 1.0), (15.0, 15.95)):
        e += [box([x0, 2.6, 1.6], [x1, 3.4, 14], "trim"), box([x0, top - 1, 1.6], [x1, top - 0.2, 14], "trim")]
    e.append(box([4, 3.2, 15], [12, top - 1.2, 15.25], "vent"))
    for x in (2.2, 13.0):
        e.append(box([x, 4, 15], [x + 0.8, 5.2, 15.2], "gold"))
    return e


def corners(y0, y1, material="steel", inset=2.6):
    far = 16 - inset - 0.9
    return [box([x, y0, z], [x + 0.9, y1, z + 0.9], material) for x in (inset, far) for z in (inset, far)]


def planter(on):
    """A seed tray with sprouts on an Arc body."""
    e = body(on, 10)
    e += [box([2.2, 10.8, 2.2], [13.8, 11.4, 13.8], "soil"),
          box([1.6, 10.8, 1.6], [14.4, 12.4, 2.2], "trim"), box([1.6, 10.8, 13.8], [14.4, 12.4, 14.4], "trim"),
          box([1.6, 10.8, 2.2], [2.2, 12.4, 13.8], "trim"), box([13.8, 10.8, 2.2], [14.4, 12.4, 13.8], "trim")]
    for x, z, h in ((4, 4, 2.4), (10.8, 5, 3.2), (5.5, 10.5, 3.4), (10, 10, 2.2)):
        e += [box([x, 11.4, z], [x + 0.5, 11.4 + h, z + 0.5], "leaf"), box([x - 0.9, 11.4 + h, z - 0.1], [x + 1.4, 11.9 + h, z + 0.6], "leaf")]
    m, g = glow(on)
    e.append(box([7.4, 11.4, 7.4], [8.6, 12.2, 8.6], m, g))
    return e


def harvester(on):
    """A scanner head caged on top of an Arc body."""
    e = body(on, 10)
    e += ring(10.8, 11.4, 4.6, "trim")
    m, g = glow(on)
    e.append(box([6, 11.4, 6], [10, 14.4, 10], m, g))
    e += corners(11.4, 14.6, inset=4.4)
    e += ring(14.6, 15.4, 4.4, "metal") + ring(15.4, 16, 2.4, "trim")
    return e


def rancher(on):
    """An Arc body with a milk tank and an antenna."""
    e = body(on, 10)
    m, g = glow(on)
    e += ring(10.8, 14.2, 3.2, "milk") + ring(11.6, 12.2, 3.35, "copper") + ring(14.2, 15, 3.5, "trim")
    e += [box([7.6, 15, 7.6], [8.4, 15.7, 8.4], "steel"), box([7.2, 15.7, 7.2], [8.8, 16, 8.8], m, g)]
    return e


def breeder(on):
    """A feed hopper with a heart lamp."""
    e = body(on, 9)
    e += [box([3, 9.8, 3], [13, 11.4, 13], "bronze"), box([2, 11.4, 2], [14, 13.6, 14], "metal"),
          box([1.5, 13.6, 1.5], [14.5, 14.4, 14.5], "trim"), box([3, 14.4, 3], [13, 14.6, 13], "black")]
    m, g = glow(on)
    e += [box([6, 12.6, 1.7], [7.6, 13.4, 2], m, g), box([8.4, 12.6, 1.7], [10, 13.4, 2], m, g),
          box([6.6, 11.8, 1.7], [9.4, 12.6, 2], m, g)]
    return e


def mob_separator(on):
    """A four-prong projector with a caged core."""
    e = body(on, 8)
    m, g = glow(on)
    e += [box([4, 8.8, 4], [12, 9.6, 12], "dark"), box([6.2, 10.4, 6.2], [9.8, 14, 9.8], m, g)]
    for x in (2.6, 11.4):
        for z in (2.6, 11.4):
            e += [box([x, 9.6, z], [x + 2, 13.4, z + 2], "bronze"), box([x + 0.4, 13.4, z + 0.4], [x + 1.6, 14.6, z + 1.6], "trim")]
    e.append(box([5.6, 14, 5.6], [10.4, 14.8, 10.4], "trim"))
    return e


def hydro_pylon(on):
    """A water column held between a base and a misting head."""
    e = plinth()
    e += [box([2.5, 2, 2.5], [13.5, 4.6, 13.5], "metal"), box([2.2, 4.6, 2.2], [13.8, 5.3, 13.8], "trim")]
    e += [box([5.4, 3, 2.25], [10.6, 3.8, 2.5], *glow(on))]
    e += ring(5.3, 12, 2.3, "water" if on else "off") + corners(5.3, 12, inset=3.6)
    e += ring(7.6, 8.1, 2.9, "copper") + ring(9.4, 9.9, 2.9, "copper")
    e += [box([2.8, 12, 2.8], [13.2, 14.4, 13.2], "metal"), box([2.5, 14.4, 2.5], [13.5, 15.1, 13.5], "trim"),
          box([5.6, 15.1, 5.6], [10.4, 15.8, 10.4], *glow(on))]
    return e


def bio_reactor(on):
    """A caged tank of glowing biomass."""
    e = plinth()
    e += [box([1.4, 2, 1.4], [14.6, 4, 14.6], "metal"), box([1.1, 4, 1.1], [14.9, 4.7, 14.9], "trim"),
          box([3.2, 4.7, 3.2], [12.8, 11.6, 12.8], "bio" if on else "off", on)]
    e += corners(4.7, 11.6, "trim", inset=1.8)
    for x in (5.6, 9.5):
        e += [box([x, 4.7, 2.3], [x + 0.9, 11.6, 3.0], "steel"), box([x, 4.7, 13], [x + 0.9, 11.6, 13.7], "steel"),
              box([2.3, 4.7, x], [3.0, 11.6, x + 0.9], "steel"), box([13, 4.7, x], [13.7, 11.6, x + 0.9], "steel")]
    e += [box([1.1, 11.6, 1.1], [14.9, 13.8, 14.9], "metal"), box([0.8, 13.8, 0.8], [15.2, 14.6, 15.2], "trim"),
          box([5, 14.6, 5], [11, 15.6, 11], "vent"), box([6, 12.3, 0.85], [10, 13.1, 1.1], *glow(on))]
    return e


def drone_dock(on):
    """A low landing pad with a lit ring and four corner beacons."""
    e = plinth()
    e += [box([1, 2, 1], [15, 4.6, 15], "metal"), box([0.8, 4.6, 0.8], [15.2, 5.3, 15.2], "trim"),
          box([4, 3, 0.75], [12, 3.8, 1], *glow(on))]
    m, g = glow(on)
    e += ring(5.3, 5.55, 5.6, m, g) + ring(5.24, 5.8, 4.5, "dark")
    for x in (1.2, 12.8):
        for z in (1.2, 12.8):
            e += [box([x, 5.27, z], [x + 2, 7, z + 2], "trim"), box([x + 0.5, 7, z + 0.5], [x + 1.5, 7.5, z + 1.5], m, g)]
    for z in (6.5, 8.8):
        e += [box([0.75, 2.8, z], [1, 3.8, z + 0.7], "copper"), box([15, 2.8, z], [15.25, 3.8, z + 0.7], "copper")]
    return e


def fence_emitter(on):
    """A slim post with a caged coil and a lamp cap."""
    e = [box([3.2, 0, 3.2], [12.8, 0.5, 12.8], "black"), box([3, 0.5, 3], [13, 2.2, 13], "metal"),
         box([3.6, 2.2, 3.6], [12.4, 3, 12.4], "trim"), box([6.2, 3, 6.2], [9.8, 12.6, 9.8], "cyan", True)]
    e += corners(3, 12.6, inset=4.4)
    e += ring(5.4, 5.9, 3, "copper") + ring(7.4, 7.9, 3, "copper") + ring(9.4, 9.9, 3, "copper")
    e += [box([3.6, 12.6, 3.6], [12.4, 14.6, 12.4], "metal"), box([3.3, 14.6, 3.3], [12.7, 15.3, 12.7], "trim"),
          box([6, 15.3, 6], [10, 16, 10], "cyan", True)]
    return e


def drone():
    """A boxy quad drone with a visor and a cargo basket."""
    e = [box([4.5, 6, 4], [11.5, 11.5, 12], "metal"), box([4.2, 11.5, 3.7], [11.8, 12.2, 12.3], "trim"),
         box([5.2, 8, 3.6], [10.8, 10, 4], "cyan", True), box([7.6, 12.2, 9], [8.4, 15, 9.8], "steel"),
         box([7.5, 15, 8.9], [8.5, 15.8, 9.9], "cyan", True)]
    for x0, x1, a0, a1 in ((0, 4, 2.5, 4.5), (12, 16, 11.5, 13.5)):
        e += [box([a0, 8.2, 7.4], [a1, 9, 8.6], "steel"), box([x0, 7.6, 6], [x1, 9.6, 10], "trim"),
              box([x0 + 0.5, 9.6, 6.5], [x1 - 0.5, 9.9, 9.5], "cyan", True), box([x0 + 0.5, 7.3, 6.5], [x1 - 0.5, 7.6, 9.5], "cyan", True)]
    e += [box([5.5, 3.55, 6], [6, 6, 6.5], "steel"), box([10, 3.55, 9.5], [10.5, 6, 10], "steel"),
          box([4.8, 0.5, 4.8], [11.2, 3.5, 11.2], "bronze"), box([4.5, 3.5, 4.5], [11.5, 4.1, 11.5], "copper")]
    return e


MACHINES = {f.__name__: f for f in (planter, harvester, rancher, breeder, mob_separator, hydro_pylon, bio_reactor, drone_dock)}
FACING = {"north": {}, "east": {"y": 90}, "south": {"y": 180}, "west": {"y": 270}}


def item_def(name, model):
    write(ASSETS / f"items/{name}.json", {"model": {"type": "minecraft:model", "model": model}})


def models():
    (ASSETS / "textures/block").mkdir(parents=True, exist_ok=True)
    for name, build in MACHINES.items():
        atlas, baked = kit.bake({name: build(False), name + "_lit": build(True)})
        atlas.save(ASSETS / f"textures/block/{name}.png")
        tex = f"{MOD}:block/{name}"
        for key, elements in baked.items():
            write(ASSETS / f"models/block/{key}.json", {"parent": "minecraft:block/block", "textures": {"atlas": tex, "particle": tex}, "elements": elements})
        write(ASSETS / f"blockstates/{name}.json", {"variants": {
            f"facing={f},lit={l}": {"model": f"{MOD}:block/{name}{'_lit' if l == 'true' else ''}", **turn}
            for f, turn in FACING.items() for l in ("false", "true")}})
        item_def(name, f"{MOD}:block/{name}")
    atlas, baked = kit.bake({"fence_emitter": fence_emitter(True)})
    atlas.save(ASSETS / "textures/block/fence_emitter.png")
    tex = f"{MOD}:block/fence_emitter"
    write(ASSETS / "models/block/fence_emitter.json", {"parent": "minecraft:block/block", "textures": {"atlas": tex, "particle": tex}, "elements": baked["fence_emitter"]})
    write(ASSETS / "blockstates/fence_emitter.json", {"variants": {"": {"model": f"{MOD}:block/fence_emitter"}}})
    item_def("fence_emitter", f"{MOD}:block/fence_emitter")

    atlas, baked = kit.bake({"drone": drone()})
    atlas.save(ASSETS / "textures/block/harvester_drone.png")
    tex = f"{MOD}:block/harvester_drone"
    write(ASSETS / "models/item/harvester_drone.json", {"parent": "minecraft:block/block", "textures": {"atlas": tex, "particle": tex}, "elements": baked["drone"]})
    item_def("harvester_drone", f"{MOD}:item/harvester_drone")

    barrier = Image.new("RGBA", (16, 16), (0, 210, 255, 46))
    for y in range(0, 16, 3):
        for x in range(16):
            barrier.putpixel((x, y), (150, 240, 255, 84))
    barrier.save(ASSETS / "textures/block/arc_barrier.png")
    write(ASSETS / "models/block/arc_barrier.json", {"parent": "minecraft:block/cube_all", "textures": {"all": {"sprite": f"{MOD}:block/arc_barrier", "force_translucent": True}}})
    write(ASSETS / "blockstates/arc_barrier.json", {"variants": {"": {"model": f"{MOD}:block/arc_barrier"}}})


K = (24, 26, 33, 255)


def icon(name, paint):
    img = Image.new("RGBA", (16, 16))
    paint(img)
    (ASSETS / "textures/item").mkdir(parents=True, exist_ok=True)
    img.save(ASSETS / f"textures/item/{name}.png")
    parent = "minecraft:item/handheld" if name == "livestock_wand" else "minecraft:item/generated"
    write(ASSETS / f"models/item/{name}.json", {"parent": parent, "textures": {"layer0": f"{MOD}:item/{name}"}})
    item_def(name, f"{MOD}:item/{name}")


def rect(img, x0, y0, x1, y1, color):
    for x in range(x0, x1 + 1):
        for y in range(y0, y1 + 1):
            img.putpixel((x, y), color)


def wand(img):
    for i in range(10):
        img.putpixel((2 + i, 14 - i), (104, 109, 122, 255))
        img.putpixel((3 + i, 14 - i), (58, 61, 70, 255))
    rect(img, 4, 11, 5, 12, (200, 108, 64, 255))
    rect(img, 10, 1, 14, 5, K)
    rect(img, 11, 2, 13, 4, (0, 210, 255, 255))
    img.putpixel((12, 3), (200, 250, 255, 255))


def canister(full):
    def paint(img):
        rect(img, 4, 2, 11, 14, K)
        rect(img, 5, 3, 10, 13, (104, 109, 122, 255))
        rect(img, 6, 5, 9, 11, (86, 222, 150, 255) if full else (38, 40, 48, 255))
        if full:
            rect(img, 7, 6, 7, 8, (210, 255, 230, 255))
        rect(img, 6, 0, 9, 1, (200, 108, 64, 255))
    return paint


def pellet(img):
    for x, y in ((3, 8), (8, 9), (6, 3)):
        rect(img, x, y, x + 4, y + 4, (40, 70, 40, 255))
        rect(img, x + 1, y + 1, x + 3, y + 3, (86, 222, 150, 255))
        img.putpixel((x + 1, y + 1), (210, 255, 230, 255))


def chip(mark):
    def paint(img):
        rect(img, 2, 2, 13, 13, (0, 0, 0, 0))
        for i in range(4, 12, 2):
            for x, y in ((i, 1), (i, 14), (1, i), (14, i)):
                img.putpixel((x, y), (226, 176, 58, 255))
        rect(img, 2, 2, 13, 13, K)
        rect(img, 3, 3, 12, 12, (38, 70, 78, 255))
        for x, y in mark:
            img.putpixel((x, y), (0, 210, 255, 255))
    return paint


REPLANT = [(6, 5), (7, 5), (8, 5), (9, 5), (10, 6), (10, 7), (5, 8), (5, 9), (6, 10), (7, 10), (8, 10), (9, 10), (9, 4), (6, 11), (10, 9), (5, 6)]
MAGNET = [(5, y) for y in range(5, 11)] + [(10, y) for y in range(5, 11)] + [(x, 10) for x in range(5, 11)] + [(6, 9), (9, 9), (6, 5), (9, 5)]


def guide_book():
    """The vanilla written book with its cover shifted to gunmetal and its accents to cyan."""
    jar = next((ROOT / "neoforge-26.3/build/moddev/artifacts").glob("*-merged.jar"))
    with zipfile.ZipFile(jar) as z, z.open("assets/minecraft/textures/item/written_book.png") as f:
        src = Image.open(f).convert("RGBA")

    def paint(img):
        for x in range(16):
            for y in range(16):
                r, g, b, a = src.getpixel((x, y))
                if not a:
                    continue
                lum = (r * 3 + g * 6 + b) / 10
                if max(r, g, b) - min(r, g, b) > 110:
                    t = lum / 255
                    c = (int(20 + 120 * t), int(170 + 80 * t), 255)
                elif lum > 185:
                    c = (r, g, b)
                else:
                    c = (int(lum * 0.62), int(lum * 0.68), int(lum * 0.82))
                img.putpixel((x, y), (*c, a))
    icon("guide_book", paint)


PAGES = [
    "Arc Farming\n\nEvery machine works in a square with the machine at its center. Feed it FE and it starts.",
    "Power\n\nAny FE source works. The Bio-Reactor and Arc Driller's Arc Generator both make FE.",
    "Chips\n\nEach machine has three chip slots. Arc Driller's Range, Speed and Fortune chips fit; a stack of chips is one tier a chip, up to 5.",
    "Arc Planter\n\nPlants seeds, saplings and other plants from its slots on any spot in its field where they can grow.",
    "Arc Harvester\n\nBreaks mature crops and fells whole trees. Leaves placed by a player are left alone.\n\nA Replant Chip puts the seed straight back.",
    "Arc Hydro-Pylon\n\nKeeps farmland wet and slowly tills dirt. Give it water buckets or pipe water in.",
    "Arc Rancher\n\nShears sheep, milks cows into its tank, collects eggs and scutes and brushes armadillos.",
    "Arc Breeder\n\nFeeds pairs of animals from its slots until the Pen Cap set in its screen is reached.",
    "Arc Mob Separator\n\nMoves baby animals out of its field. Sneak-click it with the Livestock Wand, then sneak-click the block they should go to.",
    "Arc Bio-Reactor\n\nBurns compostable items into FE, or refines them into Bio-Fuel. The Mode button switches. Empty canisters fill in fuel mode and burn in FE mode.",
    "Drone Dock\n\nFlies a drone that collects drops in its field and unloads into an inventory next to the dock.",
    "Arc Fence Emitter\n\nPosts in a straight line, up to 16 blocks apart, link with a barrier. You walk through it. Animals and monsters do not.",
    "Livestock Wand\n\nSneak-click a machine to inspect it. Sneak-click a Harvester and then a Planter to link them: seeds go back and the same crop is replanted.",
    "Extras\n\nA Magnet Chip pulls drops in the field into the machine.\n\nFertilizer Pellets in a Harvester or Hydro-Pylon speed up growing plants.",
]

NAMES = {
    "planter": "Arc Planter", "harvester": "Arc Harvester", "rancher": "Arc Rancher", "breeder": "Arc Breeder",
    "mob_separator": "Arc Mob Separator", "hydro_pylon": "Arc Hydro-Pylon", "bio_reactor": "Arc Bio-Reactor",
    "drone_dock": "Arc Docking Pad", "fence_emitter": "Arc Fence Emitter", "arc_barrier": "Arc Barrier",
}
ITEMS = {
    "livestock_wand": "Arc Livestock Wand", "empty_bio_fuel_canister": "Empty Bio-Fuel Canister", "bio_fuel_canister": "Bio-Fuel Canister",
    "fertilizer_pellet": "Arc Fertilizer Pellet", "replant_upgrade": "Replant Chip", "magnet_upgrade": "Magnet Chip",
    "guide_book": "Arc Farming Guide", "harvester_drone": "Arc Harvester Drone",
}


def lang():
    out = {f"block.{MOD}.{k}": v for k, v in NAMES.items()} | {f"item.{MOD}.{k}": v for k, v in ITEMS.items()}
    out |= {f"book.{MOD}.page.{i + 1}": p for i, p in enumerate(PAGES)}
    out |= {
        "itemGroup.arcfarming": "Arc Farming", "gui.arcfarming.energy": "Energy", "gui.arcfarming.fluid": "Tank",
        "gui.arcfarming.grid": "Grid", "gui.arcfarming.mode": "Mode", "gui.arcfarming.mode.fe": "FE", "gui.arcfarming.mode.fuel": "Bio-Fuel",
        "gui.arcfarming.cap": "Pen Cap: %s",
        "message.arcfarming.linked": "Linked", "message.arcfarming.drop_point": "Drop point: %s %s %s",
        "message.arcfarming.animals": "  Animals: %s", "message.arcfarming.crops": "  Mature: %s / %s",
        "fluid.arcfarming.bio_fuel": "Bio-Fuel", "fluid_type.arcfarming.bio_fuel": "Bio-Fuel", "block.arcfarming.bio_fuel": "Bio-Fuel",
    }
    out |= json.loads((ROOT / "scripts/lang_compat.json").read_text(encoding="utf-8"))
    write(ASSETS / "lang/en_us.json", out)


def sounds():
    vanilla = {"planter": "block.amethyst_block.chime", "harvester": "block.beacon.power_select", "rancher": "block.amethyst_block.resonate",
               "breeder": "block.note_block.chime", "mob_separator": "block.beacon.activate", "hydro_pylon": "block.beacon.ambient",
               "bio_reactor": "block.brewing_stand.brew", "drone_dock": "block.note_block.bit", "fence": "block.beacon.ambient",
               "wand": "block.amethyst_block.hit"}
    if (ASSETS / "sounds.json").exists():
        return  # the sound chooser owns it from here
    write(ASSETS / "sounds.json", {k: {"sounds": [{"name": "minecraft:" + v, "type": "event"}]} for k, v in vanilla.items()})


def mc(x):
    return "minecraft:" + x


KEYS = {"I": mc("iron_ingot"), "C": mc("copper_ingot"), "R": mc("redstone"), "D": mc("diamond"), "A": mc("amethyst_shard"), "G": mc("glass"),
        "H": mc("iron_hoe"), "S": mc("shears"), "W": mc("wheat"), "L": mc("lead"), "B": mc("bucket"), "K": mc("composter"),
        "O": mc("hopper"), "F": mc("dirt"), "P": mc("piston"), "M": mc("bone_meal"), "E": mc("ender_pearl"), "N": mc("book")}


def shaped(name, pattern, count=1):
    used = {c for row in pattern for c in row if c != " "}
    write(DATA / f"recipe/{name}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern,
          "key": {c: KEYS[c] for c in sorted(used)}, "result": {"id": f"{MOD}:{name}", "count": count}})


def data():
    shaped("planter", ["IFI", "CAC", "IRI"])
    shaped("harvester", ["IHI", "CDC", "IRI"])
    shaped("rancher", ["ISI", "CDC", "IBI"])
    shaped("breeder", ["IWI", "CAC", "IRI"])
    shaped("mob_separator", ["ILI", "CAC", "IPI"])
    shaped("hydro_pylon", ["IBI", "GAG", "CRC"])
    shaped("bio_reactor", ["IKI", "GDG", "CRC"])
    shaped("drone_dock", ["IOI", "CDC", "IRI"])
    shaped("fence_emitter", ["A", "C", "I"], 4)
    shaped("livestock_wand", ["  A", " C ", "I  "])
    shaped("empty_bio_fuel_canister", [" C ", "IGI", " I "], 2)
    shaped("fertilizer_pellet", [" M ", "MWM", " M "], 4)
    shaped("replant_upgrade", ["CRC", "RWR", "CRC"])
    shaped("magnet_upgrade", ["CRC", "REI", "CRC"])
    write(DATA / "recipe/guide_book.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
          "ingredients": [mc("book"), mc("wheat_seeds"), mc("copper_ingot")], "result": {"id": f"{MOD}:guide_book", "count": 1}})
    blocks = list(MACHINES) + ["fence_emitter"]
    for name in blocks:
        write(DATA / f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1,
              "condition": {"type": "minecraft:survives_explosion"}, "entries": [{"type": "minecraft:item", "name": f"{MOD}:{name}"}]}],
              "random_sequence": f"{MOD}:blocks/{name}"})
    write(RES / "data/minecraft/tags/block/mineable/pickaxe.json", {"values": [f"{MOD}:{b}" for b in blocks]})


models()
icon("livestock_wand", wand)
icon("empty_bio_fuel_canister", canister(False))
icon("bio_fuel_canister", canister(True))
icon("fertilizer_pellet", pellet)
icon("replant_upgrade", chip(REPLANT))
icon("magnet_upgrade", chip(MAGNET))
guide_book()
lang()
sounds()
data()
print("ok")
