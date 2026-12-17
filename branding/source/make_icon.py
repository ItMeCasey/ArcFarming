"""The logo: one of the mod's own models as the game shows it, rendered large and set on the studio's night tile.

Run from the repository root after scripts/make_assets.py: python branding/source/make_icon.py
Writes branding/icon/icon_<size>.png, icon.svg, the jar's logo, and the model pictures the banners use.
"""
import json
import math
from pathlib import Path

from PIL import Image, ImageChops, ImageFilter

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "neoforge-26.3/src/main/resources/assets/arcfarming"
OUT = ROOT / "branding/icon"

# Corners of each face as (top left, top right, bottom left), picking the low (0) or high (1) end of x, y, z.
FACES = {
    "north": ((1, 1, 0), (0, 1, 0), (1, 0, 0)), "south": ((0, 1, 1), (1, 1, 1), (0, 0, 1)),
    "west": ((0, 1, 0), (0, 1, 1), (0, 0, 0)), "east": ((1, 1, 1), (1, 1, 0), (1, 0, 1)),
    "up": ((0, 1, 0), (1, 1, 0), (0, 1, 1)), "down": ((0, 0, 1), (1, 0, 1), (0, 0, 0)),
}
LIGHT = (-0.35, 0.75, 0.56)


def turn(point, axis, degrees):
    c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
    p = list(point)
    i, j = [(1, 2), (2, 0), (0, 1)][axis]
    p[i], p[j] = c * point[i] - s * point[j], s * point[i] + c * point[j]
    return p


def render(size, path, texture, turned=None):
    model = json.loads((ASSETS / path).read_text(encoding="utf-8"))
    atlas = Image.open(ASSETS / texture).convert("RGBA")
    rx, ry, rz = turned or model["display"]["gui"]["rotation"]

    def view(p):
        return turn(turn(turn(p, 2, rz), 1, ry), 0, rx)

    quads = []
    for element in model["elements"]:
        ends = (element["from"], element["to"])
        own = element.get("rotation")
        for name, face in element["faces"].items():
            points = []
            for corner in FACES[name]:
                p = [ends[corner[k]][k] for k in range(3)]
                if own:
                    o = own["origin"]
                    p = turn([p[k] - o[k] for k in range(3)], "xyz".index(own["axis"]), own["angle"])
                    p = [p[k] + o[k] for k in range(3)]
                points.append(view([v - 8 for v in p]))
            tl, tr, bl = points
            across, down = [tr[k] - tl[k] for k in range(3)], [bl[k] - tl[k] for k in range(3)]
            normal = [down[1] * across[2] - down[2] * across[1], down[2] * across[0] - down[0] * across[2],
                      down[0] * across[1] - down[1] * across[0]]
            length = math.sqrt(sum(v * v for v in normal)) or 1.0
            normal = [v / length for v in normal]
            if normal[2] > 1e-6:
                shade = 0.62 + 0.45 * max(0.0, sum(normal[k] * LIGHT[k] for k in range(3)))
                quads.append((tl, across, down, face["uv"], shade))

    corners = [(tl[0] + a * across[0] + b * down[0], tl[1] + a * across[1] + b * down[1])
               for tl, across, down, _, _ in quads for a in (0, 1) for b in (0, 1)]
    xs, ys = [c[0] for c in corners], [c[1] for c in corners]
    scale = size / max(max(xs) - min(xs), max(ys) - min(ys))
    left, top = size / 2 - scale * (max(xs) + min(xs)) / 2, size / 2 + scale * (max(ys) + min(ys)) / 2

    image = Image.new("RGBA", (size, size))
    out, texels = image.load(), atlas.load()
    depth = [[-1e9] * size for _ in range(size)]
    glass = []
    for tl, across, down, uv, shade in quads:
        ox, oy = left + scale * tl[0], top - scale * tl[1]
        ax, ay, bx, by = scale * across[0], -scale * across[1], scale * down[0], -scale * down[1]
        det = ax * by - ay * bx
        if abs(det) < 1e-9:
            continue
        px = [ox, ox + ax, ox + bx, ox + ax + bx]
        py = [oy, oy + ay, oy + by, oy + ay + by]
        for y in range(max(0, int(min(py))), min(size, int(max(py)) + 2)):
            for x in range(max(0, int(min(px))), min(size, int(max(px)) + 2)):
                dx, dy = x + 0.5 - ox, y + 0.5 - oy
                a, b = (dx * by - dy * bx) / det, (dy * ax - dx * ay) / det
                if not (-0.001 <= a <= 1.001 and -0.001 <= b <= 1.001):
                    continue
                z = tl[2] + a * across[2] + b * down[2]
                if z <= depth[y][x]:
                    continue
                u = (uv[0] + (uv[2] - uv[0]) * min(max(a, 0.001), 0.999)) / 16 * atlas.width
                v = (uv[1] + (uv[3] - uv[1]) * min(max(b, 0.001), 0.999)) / 16 * atlas.height
                r, g, bl_, alpha = texels[min(atlas.width - 1, int(u)), min(atlas.height - 1, int(v))]
                color = (min(255, int(r * shade)), min(255, int(g * shade)), min(255, int(bl_ * shade)))
                if alpha == 255:
                    depth[y][x] = z
                    out[x, y] = color + (255,)
                elif alpha:
                    glass.append((z, x, y, color, alpha / 255))
    # the see-through parts, farthest first, over whatever is solid behind them
    for z, x, y, color, share in sorted(glass):
        if z > depth[y][x]:
            under = out[x, y]
            out[x, y] = tuple(int(color[k] * share + under[k] * (1 - share)) for k in range(3)) + (
                int(255 * share + under[3] * (1 - share)),)
    return image


def tile(size):
    """The studio's night tile with stepped corners and a cyan glow toward the muzzle."""
    n = 32
    small = Image.new("RGBA", (n, n))
    for y in range(n):
        for x in range(n):
            cx, cy = min(max(x, 3.5), n - 4.5), min(max(y, 3.5), n - 4.5)
            if math.hypot(x - cx, y - cy) > 4:
                continue
            glow = max(0.0, 1.0 - math.hypot(x - 22, y - 9) / 17)
            small.putpixel((x, y), tuple(int(a + (b - a) * glow) for a, b in zip((24, 22, 38), (34, 74, 104))) + (255,))
    edge = small.copy()
    for y in range(n):
        for x in range(n):
            if small.getpixel((x, y))[3] and any(not (0 <= x + dx < n and 0 <= y + dy < n) or not small.getpixel((x + dx, y + dy))[3]
                                                 for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                edge.putpixel((x, y), (58, 54, 88, 255) if y < n // 2 else (46, 42, 70, 255))
    return edge.resize((size, size), Image.NEAREST)


MODELS = {
    "drone": ("models/item/harvester_drone.json", "textures/block/harvester_drone.png", (32, 215, 0)),
    **{n: (f"models/block/{n}_lit.json", f"textures/block/{n}.png", (30, 215, 0))
       for n in ("planter", "harvester", "hydro_pylon", "breeder", "bio_reactor")},
}


def main():
    import base64
    import io
    OUT.mkdir(parents=True, exist_ok=True)
    for name, (model, texture, turned) in MODELS.items():
        art = render(1024 if name == "drone" else 512, model, texture, turned)
        art = art.crop(art.getbbox())
        art.save(OUT / f"{name}.png", optimize=True)
    art = Image.open(OUT / "drone.png").convert("RGBA")
    art.thumbnail((860, 860), Image.LANCZOS)
    icon = tile(1024)
    at = ((1024 - art.width) // 2, (1024 - art.height) // 2)
    mask = Image.new("L", (1024, 1024))
    mask.paste(art.getchannel("A"), at)
    rim = mask.filter(ImageFilter.MaxFilter(17))
    icon.paste(Image.new("RGBA", icon.size, (8, 7, 14, 255)), (0, 0), ImageChops.multiply(rim, icon.getchannel("A")))
    icon.alpha_composite(art, at)
    for size in (32, 64, 128, 256, 512, 1024):
        icon.resize((size, size), Image.LANCZOS).save(OUT / f"icon_{size}.png", optimize=True)
    data = io.BytesIO()
    icon.resize((512, 512), Image.LANCZOS).save(data, "PNG", optimize=True)
    (OUT / "icon.svg").write_text('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512"><image width="512" height="512" href="data:image/png;base64,'
                                  + base64.b64encode(data.getvalue()).decode() + '"/></svg>\n', encoding="utf-8")
    (ROOT / "neoforge-26.3/src/main/resources/arcfarming_logo.png").write_bytes(data.getvalue())
    print("wrote", OUT)


if __name__ == "__main__":
    main()
