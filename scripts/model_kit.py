"""The drill and dock models. Each box face gets its own painted patch in an atlas: bevelled edges, grain, rivets and trim."""
import math
import random

from PIL import Image, ImageDraw

PPU = 4  # texture pixels per model unit: four times the detail of a 16x16 block
FACES = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}

# base color, grain, edge style ("bevel", "soft" or None), rivets
MATERIALS = {
    "metal": ((58, 61, 70), 5, "bevel", True),
    "trim": ((104, 109, 122), 5, "bevel", True),
    "steel": ((142, 148, 160), 6, "bevel", False),
    "flat": ((54, 57, 66), 4, None, False),
    "dark": ((38, 40, 48), 3, "bevel", False),
    "black": ((20, 21, 27), 2, "soft", False),
    "bronze": ((86, 66, 56), 6, "bevel", True),
    "copper": ((200, 108, 64), 9, "bevel", False),
    "gold": ((226, 176, 58), 9, "bevel", False),
    "grip": ((48, 40, 38), 4, "soft", False),
    "hazard": ((232, 184, 56), 5, "bevel", False),
    "vent": ((66, 69, 78), 4, "bevel", False),
    "cyan": ((132, 236, 255), 8, "soft", False),
    "red": ((250, 62, 96), 10, "soft", False),
    "lamp": ((255, 96, 70), 8, "soft", False),
    "glass": ((196, 236, 246), 0, None, False),
    "hot": ((255, 150, 80), 10, "soft", False),
    "crimson": ((255, 36, 84), 12, "soft", False),
    "violet": ((172, 92, 255), 10, "soft", False),
    "sun": ((255, 204, 64), 10, "soft", False),
    "frost": ((158, 206, 255), 6, "bevel", False),
    "white": ((230, 236, 246), 4, "soft", False),
    "ember": ((255, 126, 32), 16, "soft", False),
    # the cells of battery pack tiers II to IV, matching their icons
    "cell_2": ((110, 255, 110), 8, "soft", False),
    "cell_3": ((205, 130, 255), 8, "soft", False),
    "cell_4": ((255, 90, 80), 8, "soft", False),
    "off": ((44, 58, 66), 3, "soft", False),
}


def box(start, end, material="metal", glows=False, rotate=None):
    return {"from": start, "to": end, "material": material, "glows": glows, "rotate": rotate}


def shade(color, amount):
    return tuple(max(0, min(255, int(c + amount))) for c in color[:3])


def patch(material, width, height, rng):
    base, grain, edge, rivets = MATERIALS[material]
    image = Image.new("RGBA", (width, height))
    for y in range(height):
        for x in range(width):
            image.putpixel((x, y), shade(base, rng.randint(-grain, grain)) + (255,))
    d = ImageDraw.Draw(image)
    if material == "glass":
        d.rectangle([0, 0, width - 1, height - 1], fill=base + (46,), outline=base + (190,))
        for offset in (width // 5, width // 5 + 3):
            d.line([offset, height - 2, offset + height, 1], fill=(255, 255, 255, 120))
        return image
    if material == "hazard":
        for y in range(height):
            for x in range(width):
                if (x + y) // 5 % 2:
                    image.putpixel((x, y), shade((34, 32, 30), rng.randint(-3, 3)) + (255,))
    if material == "vent" and height > 7:
        for x in range(3, width - 3, 4):
            d.rectangle([x, 3, x + 1, height - 4], fill=(18, 19, 24, 255))
            d.line([x + 2, 3, x + 2, height - 4], fill=shade(base, 34) + (255,))
    if material in ("cyan", "lamp", "red", "cell_2", "cell_3", "cell_4") and min(width, height) >= 3:
        inset = min(width, height) // 4
        d.rectangle([inset, inset, width - 1 - inset, height - 1 - inset], fill=shade(base, 70) + (255,))
    if material == "red" and height >= 3:
        x, y = 0, height // 2
        while x < width:
            nx, ny = x + rng.randint(2, 4), max(1, min(height - 2, y + rng.randint(-3, 3)))
            d.line([x, y, nx, ny], fill=(255, 224, 232, 255))
            x, y = nx, ny
    if material == "copper" and min(width, height) >= 6:
        d.line([1, height // 2, width - 2, height // 2], fill=shade(base, 34) + (255,))
    if edge and width > 2 and height > 2:
        strength = 1.0 if edge == "bevel" else 0.5
        d.line([1, 1, width - 2, 1], fill=shade(base, 40 * strength) + (255,))
        d.line([1, 1, 1, height - 2], fill=shade(base, 26 * strength) + (255,))
        d.line([1, height - 2, width - 2, height - 2], fill=shade(base, -26 * strength) + (255,))
        d.line([width - 2, 1, width - 2, height - 2], fill=shade(base, -18 * strength) + (255,))
        d.rectangle([0, 0, width - 1, height - 1], outline=shade(base, -46 * strength) + (255,))
    if rivets and width >= 16 and height >= 16:
        for x in (4, width - 6):
            for y in (4, height - 6):
                d.rectangle([x, y, x + 1, y + 1], fill=shade(base, -36) + (255,))
                d.point((x, y), fill=shade(base, 62) + (255,))
    # a few scratches and stains, so large plates are not flat
    for _ in range(width * height // 180 if material in ("metal", "trim", "bronze", "flat") else 0):
        x, y = rng.randint(2, max(2, width - 3)), rng.randint(2, max(2, height - 3))
        if x < width and y < height:
            stain = (16, 4, -8) if material == "bronze" or rng.random() < 0.35 else (18, 18, 18)
            image.putpixel((x, y), tuple(max(0, min(255, c + s)) for c, s in zip(base, stain)) + (255,))
    return image


def face_size(element, face):
    a, b = FACES[face]
    return tuple(max(1, int(math.ceil((element["to"][i] - element["from"][i]) * PPU - 1e-6))) for i in (a, b))


def bake(models):
    """Paints one atlas for all the given element lists. Returns the atlas and, per model, the elements as model JSON."""
    # faces with the same material and size share a patch
    keys = sorted({(e["material"], *face_size(e, f)) for elements in models.values() for e in elements for f in FACES},
                  key=lambda k: (-k[2], -k[1], k[0]))
    size = 64
    while True:
        spots, x, y, row = {}, 0, 0, 0
        for key in keys:
            _, w, h = key
            if x + w > size:
                x, y, row = 0, y + row, 0
            spots[key] = (x, y)
            x, row = x + w, max(row, h)
        if y + row <= size and max(k[1] for k in keys) <= size:
            break
        size *= 2
    atlas = Image.new("RGBA", (size, size))
    for key, spot in spots.items():
        material, w, h = key
        atlas.paste(patch(material, w, h, random.Random(f"{material}{w}x{h}")), spot)
    unit = 16 / size
    result = {}
    for name, elements in models.items():
        out = []
        for e in elements:
            faces = {}
            for f in FACES:
                w, h = face_size(e, f)
                x, y = spots[(e["material"], w, h)]
                faces[f] = {"uv": [x * unit, y * unit, (x + w) * unit, (y + h) * unit], "texture": "#atlas"}
            element = {"from": [round(v, 3) for v in e["from"]], "to": [round(v, 3) for v in e["to"]], "faces": faces}
            if e["glows"]:
                element["light_emission"] = 15
            if e["rotate"]:
                element["rotation"] = e["rotate"]
            out.append(element)
        result[name] = out
    return atlas, result


def octagon(z0, z1, radius, material, glows=False):
    """Two crossed slabs, which read as a rounded collar around the barrel axis."""
    cut = radius * 0.3
    return [box([8 - radius, 8 - radius + cut, z0], [8 + radius, 8 + radius - cut, z1], material, glows),
            box([8 - radius + cut, 8 - radius, z0 + 0.02], [8 + radius - cut, 8 + radius, z1 - 0.02], material, glows)]


def ring(y0, y1, radius, material, glows=False):
    """octagon() turned upright: a rounded collar around the vertical axis."""
    out = []
    for e in octagon(y0, y1, radius, material, glows):
        a, b = e["from"], e["to"]
        out.append(box([a[0], a[2], a[1]], [b[0], b[2], b[1]], material, glows))
    return out


