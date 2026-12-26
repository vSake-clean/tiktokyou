#!/usr/bin/env python3
"""Generate every SakeTok logo and launcher icon file from src/branding.

Sources: saketok_mark.svg / .png (the logo since v1.2: an S that is a music note, white on transparent; the .png
is the .svg rendered at 2048 px) and saketok_logo.png (the older purple-to-pink note, still offered as an option).
The script traces their outlines into vector path data (marching squares, then Douglas-Peucker) and writes:

  mod UI (src/assets)
    mod_icons/ic_hub_tile.png, ic_hub_mark.png, ic_hub_neon.png   settings header: app tile, plain mark, neon mark
    mod_icons/ic_hub_logo_note.png, ic_hub_logo_bg.png, _fg.png   settings header: the older note, two styles
    mod_icons/ic_startup_logo.png, ic_mod_logo.png                startup dialog / small logo
    mod_icons/ic_saketok.png                                      default accent chip (white, 96 px)
    ic_mod_logo_status.png                                        notification small icon (white)
  TikTok settings row (src/res/drawable)
    ttmod_settings_icon.png and .xml (src/res_compiled)           grey mark
  launcher icons
    "SakeTok"  default        res/a/apn.xml, res/a/apo.xml, res/h/ic_launcher_monochrome.xml
                              (violet-to-pink gradient, white mark)       -> src/res_compiled
    "TikTok"   cheese slot    original TikTok icon from the vanilla APK   -> src/res_compiled
    "Neon"     metal slot     black, white mark with violet and pink edge -> src/res/drawable
    "White"    parody slot    white background, gradient mark             -> src/res_compiled
    "Black & white" nostalgic slot   white background, black mark         -> src/res_compiled
    "Old logo" graffiti slot  purple waves, the older note in white       -> src/res/drawable

Compiled XML goes to src/res_compiled/<path inside the APK>; tools/patch_apk.py copies those
files over the APK entries of the same name. Gradients in vector icons are narrow colour stripes,
because an inline <gradient> would need a new resource id.

Usage: python3 tools/make_icons.py [--vanilla <vanilla.apk>] [--preview out.png]
"""
import argparse
import math
import pathlib
import sys
import zipfile

from PIL import Image, ImageDraw, ImageFilter

PROJECT = pathlib.Path(__file__).resolve().parent.parent
sys.path.insert(0, str(PROJECT / "tools"))
import axml  # noqa: E402

NOTE = PROJECT / "src" / "branding" / "saketok_logo.png"
MARK = PROJECT / "src" / "branding" / "saketok_mark.png"
ASSETS = PROJECT / "src" / "assets"
RES = PROJECT / "src" / "res" / "drawable"
COMPILED = PROJECT / "src" / "res_compiled"

# violet, magenta, pink: top left to bottom right
BRAND = [(0.0, (0x5A, 0x1B, 0xFF)), (0.48, (0xB3, 0x1B, 0xF0)), (1.0, (0xFF, 0x4C, 0x86))]
ON_WHITE = [(0.0, (0x6A, 0x24, 0xFF)), (0.5, (0xC0, 0x20, 0xF0)), (1.0, (0xFF, 0x4F, 0x8B))]
SHADOW = (0x2A, 0x00, 0x70)
NEON_BG = (0x0E, 0x0A, 0x17, 255)
NEON = ((0x7C, 0x2B, 0xFF, 255), (0xFF, 0x3D, 0x92, 255))
# launcher icons: height of the mark in the 108 dp canvas (72 dp of it are visible)
MARK_DP = 48
# the settings row draws it at a fixed size
ROW_ICON = 36
WHITE = 0xFFFFFFFF
BLACK = 0xFF121212


# --- source logo ---------------------------------------------------------------------------

def load_logo(path):
    """A logo (RGBA, transparent background), cropped to its bounding box."""
    im = Image.open(path).convert("RGBA")
    return im.crop(im.getchannel("A").point(lambda v: 255 if v > 8 else 0).getbbox())


def alpha_grid(logo, scale):
    """Alpha values (0..1) of the logo resized by `scale`, padded by one empty pixel."""
    a = logo.getchannel("A")
    a = a.resize((max(1, round(a.width * scale)), max(1, round(a.height * scale))), Image.LANCZOS)
    w, h = a.size
    data = a.load()
    grid = [[0.0] * (w + 2) for _ in range(h + 2)]
    for y in range(h):
        row = grid[y + 1]
        for x in range(w):
            row[x + 1] = data[x, y] / 255.0
    return grid, w + 2, h + 2


# --- tracing -------------------------------------------------------------------------------

# corner bits: tl=8 tr=4 br=2 bl=1; segments keep the inside on the right (screen coordinates)
CASES = {1: [("L", "B")], 2: [("B", "R")], 3: [("L", "R")], 4: [("R", "T")], 5: [("L", "B"), ("R", "T")],
         6: [("B", "T")], 7: [("L", "T")], 8: [("T", "L")], 9: [("T", "B")], 10: [("T", "L"), ("B", "R")],
         11: [("T", "R")], 12: [("R", "L")], 13: [("R", "B")], 14: [("B", "L")]}


def trace(grid, w, h, level=0.5):
    def edge_point(x, y, side):
        if side == "T":
            a0, a1, key, p0, p1 = grid[y][x], grid[y][x + 1], (2 * x + 1, 2 * y), (x, y), (x + 1, y)
        elif side == "B":
            a0, a1, key, p0, p1 = grid[y + 1][x], grid[y + 1][x + 1], (2 * x + 1, 2 * y + 2), (x, y + 1), (x + 1, y + 1)
        elif side == "L":
            a0, a1, key, p0, p1 = grid[y][x], grid[y + 1][x], (2 * x, 2 * y + 1), (x, y), (x, y + 1)
        else:
            a0, a1, key, p0, p1 = grid[y][x + 1], grid[y + 1][x + 1], (2 * x + 2, 2 * y + 1), (x + 1, y), (x + 1, y + 1)
        t = 0.5 if a1 == a0 else (level - a0) / (a1 - a0)
        t = max(0.0, min(1.0, t))
        return key, (p0[0] + (p1[0] - p0[0]) * t, p0[1] + (p1[1] - p0[1]) * t)

    nxt, pos = {}, {}
    for y in range(h - 1):
        for x in range(w - 1):
            c = ((grid[y][x] >= level) << 3) | ((grid[y][x + 1] >= level) << 2) | \
                ((grid[y + 1][x + 1] >= level) << 1) | (grid[y + 1][x] >= level)
            for s0, s1 in CASES.get(c, ()):
                k0, q0 = edge_point(x, y, s0)
                k1, q1 = edge_point(x, y, s1)
                nxt[k0] = k1
                pos[k0], pos[k1] = q0, q1
    loops = []
    while nxt:
        start, _ = nxt.popitem()
        loop, k = [pos[start]], _
        while k != start and k in nxt:
            loop.append(pos[k])
            k = nxt.pop(k)
        if len(loop) > 8:
            loops.append(loop)
    return loops


def simplify(points, eps):
    """Douglas-Peucker on a closed loop."""
    def rdp(pts):
        if len(pts) < 3:
            return pts
        (x0, y0), (x1, y1) = pts[0], pts[-1]
        dx, dy = x1 - x0, y1 - y0
        n = math.hypot(dx, dy) or 1e-9
        best, bi = -1.0, 0
        for i in range(1, len(pts) - 1):
            d = abs(dy * (pts[i][0] - x0) - dx * (pts[i][1] - y0)) / n
            if d > best:
                best, bi = d, i
        if best <= eps:
            return [pts[0], pts[-1]]
        return rdp(pts[:bi + 1])[:-1] + rdp(pts[bi:])

    far = max(range(len(points)), key=lambda i: math.dist(points[0], points[i]))
    a = rdp(points[:far + 1])
    b = rdp(points[far:] + [points[0]])
    return a[:-1] + b[:-1]


def path_data(loops):
    out = []
    for loop in loops:
        out.append("M" + " L".join(f"{x:.2f},{y:.2f}" for x, y in loop) + "Z")
    return "".join(out)


def note_loops(logo, height, center):
    """Vector outline of the note, `height` viewport units tall, bbox centred on `center`."""
    trace_px = 500
    scale = trace_px / logo.height
    grid, w, h = alpha_grid(logo, scale)
    loops = [simplify(l, 0.35) for l in trace(grid, w, h)]
    s = height / (h - 2)
    ox = center[0] - (w - 2) * s / 2
    oy = center[1] - (h - 2) * s / 2
    return [[(ox + (x - 1) * s, oy + (y - 1) * s) for x, y in loop] for loop in loops]


# --- colours -------------------------------------------------------------------------------

def color_at(stops, t):
    if t <= stops[0][0]:
        return stops[0][1]
    for (p0, c0), (p1, c1) in zip(stops, stops[1:]):
        if t <= p1:
            u = (t - p0) / (p1 - p0)
            return tuple(c0[k] + (c1[k] - c0[k]) * u for k in range(3))
    return stops[-1][1]


def argb(c):
    r, g, b = (max(0, min(255, round(v))) for v in c)
    return 0xFF000000 | (r << 16) | (g << 8) | b


# --- vector icons --------------------------------------------------------------------------

def solid(color):
    return axml.build(axml.vector(108, 108, [axml.path(color, "M0,0H108V108H0Z")]))


def shape(loops, color):
    return axml.path(color, path_data(loops))


def stripes(stops, x0, y0, x1, y1, count):
    """Colour stripes across a box, from its top left to its bottom right corner; each overlaps the next."""
    out = []
    w, h = x1 - x0, y1 - y0
    for i in range(count):
        t0, t1 = i / count, min(1.0, (i + 1.6) / count)
        poly = []
        for t in (t0, t1):
            # line of constant t: (x - x0)/w + (y - y0)/h = 2t
            pts = [(x, y0 + (2 * t - (x - x0) / w) * h) for x in (x0 - 2, x1 + 2)]
            poly += pts if t == t0 else pts[::-1]
        c = color_at(stops, (i + 0.5) / count)
        out.append(axml.path(argb(c), "M" + " L".join(f"{x:.2f},{y:.2f}" for x, y in poly) + "Z"))
    return out


def gradient_background(stops, count=72):
    """The gradient runs over the visible 72 dp; the first and last colour fill the rest."""
    edge = [axml.path(argb(stops[0][1]), "M0,0H108V108H0Z"), axml.path(argb(stops[-1][1]), "M108,34V108H34Z")]
    return axml.build(axml.vector(108, 108, edge + stripes(stops, 18, 18, 90, 90, count)))


def gradient_mark(loops, stops, count=48):
    xs = [x for l in loops for x, _ in l]
    ys = [y for l in loops for _, y in l]
    children = [axml.clip_path(path_data(loops))] + stripes(stops, min(xs), min(ys), max(xs), max(ys), count)
    return axml.build(axml.vector(108, 108, [axml.group(children)]))


def moved(loops, dx, dy):
    return [[(x + dx, y + dy) for x, y in loop] for loop in loops]


# --- raster --------------------------------------------------------------------------------

def place(logo, canvas, height_frac, center=(0.5, 0.5), tint=None):
    """Logo scaled to height_frac of a square canvas; tint replaces its colour (alpha kept)."""
    img = Image.new("RGBA", (canvas, canvas), (0, 0, 0, 0))
    hgt = round(canvas * height_frac)
    wid = round(logo.width * hgt / logo.height)
    lg = logo.resize((wid, hgt), Image.LANCZOS)
    if tint is not None:
        solid_img = Image.new("RGBA", lg.size, tint)
        opacity = tint[3] if len(tint) > 3 else 255
        solid_img.putalpha(lg.getchannel("A").point(lambda v: v * opacity // 255))
        lg = solid_img
    img.alpha_composite(lg, (round(canvas * center[0] - wid / 2), round(canvas * center[1] - hgt / 2)))
    return img


def gradient(size, stops):
    """Diagonal gradient, top left to bottom right."""
    img = Image.new("RGB", (size, size))
    px = img.load()
    row = [tuple(round(v) for v in color_at(stops, i / (2 * size - 2))) for i in range(2 * size - 1)]
    for y in range(size):
        for x in range(size):
            px[x, y] = row[x + y]
    return img.convert("RGBA")


def neon(logo, canvas, height_frac):
    """White mark between a violet copy (up left) and a pink one (down right)."""
    d = 0.031 * height_frac
    img = place(logo, canvas, height_frac, (0.5 - d, 0.5 - d * 0.75), NEON[0])
    img.alpha_composite(place(logo, canvas, height_frac, (0.5 + d, 0.5 + d * 0.75), NEON[1]))
    img.alpha_composite(place(logo, canvas, height_frac, tint=(255, 255, 255, 255)))
    return img


def tile(logo, canvas):
    """The app icon as a rounded tile with a light rim and a soft shadow, for the settings header."""
    pad = round(canvas * 0.07)
    size = canvas - 2 * pad
    ss = 4
    mask = Image.new("L", (size * ss, size * ss), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, size * ss - 1, size * ss - 1], radius=size * ss * 0.28, fill=255)
    mask = mask.resize((size, size), Image.LANCZOS)
    face = gradient(size, BRAND)
    glow = Image.new("L", (size, size), 0)
    ImageDraw.Draw(glow).ellipse([-size * 0.35, -size * 0.45, size * 0.75, size * 0.6], fill=60)
    face.paste((255, 255, 255, 255), (0, 0), glow.filter(ImageFilter.GaussianBlur(size * 0.12)))
    face.alpha_composite(place(logo, size, 0.62, (0.512, 0.52), SHADOW + (60,)))
    face.alpha_composite(place(logo, size, 0.62, tint=(255, 255, 255, 255)))
    rim = Image.new("RGBA", (size * ss, size * ss), (255, 255, 255, 0))
    ImageDraw.Draw(rim).rounded_rectangle([0, 0, size * ss - 1, size * ss - 1], radius=size * ss * 0.28,
                                          outline=(255, 255, 255, 80), width=round(size * ss * 0.012))
    face.alpha_composite(rim.resize((size, size), Image.LANCZOS))
    img = Image.new("RGBA", (canvas, canvas), (0, 0, 0, 0))
    shade = Image.new("L", (canvas, canvas), 0)
    shade.paste(mask.point(lambda v: v * 90 // 255), (pad, pad + round(canvas * 0.02)))
    img.putalpha(shade.filter(ImageFilter.GaussianBlur(canvas * 0.02)))
    face.putalpha(mask)
    img.alpha_composite(face, (pad, pad))
    return img


def disc(canvas, color=(255, 255, 255, 255), frac=0.96):
    ss = 4
    big = Image.new("RGBA", (canvas * ss, canvas * ss), (0, 0, 0, 0))
    r = canvas * ss * frac / 2
    c = canvas * ss / 2
    ImageDraw.Draw(big).ellipse([c - r, c - r, c + r, c + r], fill=color)
    return big.resize((canvas, canvas), Image.LANCZOS)


def purple_waves(size):
    """Static purple background with soft waves (same palette as the settings header)."""
    stops = [(0.0, (0x1E, 0x08, 0x4A)), (0.5, (0x3A, 0x0E, 0x8C)), (1.0, (0x5B, 0x12, 0xC0))]
    bands = [(0.45, 0.25, 0.06, 1.4, 0.4, 0.35, (0x8A, 0x12, 0xFB), 0.45),
             (0.62, -0.25, 0.05, 1.1, 2.2, 0.25, (0xB0, 0x4D, 0xFF), 0.40),
             (0.80, 0.18, 0.04, 0.9, 3.4, 0.20, (0xD9, 0x6B, 0xFF), 0.30)]
    img = Image.new("RGB", (size, size))
    px = img.load()
    for y in range(size):
        yy = y / size
        base = color_at([(p, c) for p, c in stops], yy)
        for x in range(size):
            xx = x / size
            c = list(base)
            for b, tilt, amp, length, ph, depth, col, al in bands:
                e = b + tilt * (xx - 0.5) + amp * math.sin(2 * math.pi * xx / length + ph)
                if yy >= e:
                    a = al * (1 - min(1.0, (yy - e) / depth) * 0.85)
                    c = [c[k] * (1 - a) + col[k] * a for k in range(3)]
            px[x, y] = tuple(round(v) for v in c)
    return img.convert("RGBA")


# --- main ----------------------------------------------------------------------------------

def write(path: pathlib.Path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    if isinstance(data, Image.Image):
        data.save(path, optimize=True)
    else:
        path.write_bytes(data)


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--vanilla", type=pathlib.Path,
                    default=next(PROJECT.glob("com.zhiliaoapp.musically_*.apk"), None),
                    help="vanilla TikTok APK, source of the original icon for the 'TikTok' option")
    ap.add_argument("--preview", type=pathlib.Path)
    args = ap.parse_args()

    logo = load_logo(MARK)
    old = load_logo(NOTE)
    white = (255, 255, 255, 255)

    # mod UI
    icons = ASSETS / "mod_icons"
    header = tile(logo, 384)
    write(icons / "ic_hub_tile.png", header)
    write(icons / "ic_hub_mark.png", place(logo, 384, 0.84, tint=white))
    write(icons / "ic_hub_neon.png", neon(logo, 384, 0.80))
    write(icons / "ic_hub_logo_bg.png", disc(512))
    write(icons / "ic_hub_logo_fg.png", place(old, 512, 0.52, (0.48, 0.5)))
    write(icons / "ic_hub_logo_note.png", place(old, 512, 0.80, (0.48, 0.5)))
    write(icons / "ic_startup_logo.png", header.resize((256, 256), Image.LANCZOS))
    write(icons / "ic_mod_logo.png", place(logo, 36, 0.92, tint=white))
    write(icons / "ic_saketok.png", place(logo, 96, 0.90, tint=white))
    write(ASSETS / "ic_mod_logo_status.png", place(logo, 96, 0.92, tint=white))
    write(RES / "ttmod_settings_icon.png", place(logo, ROW_ICON, 0.86, tint=(168, 168, 168, 255)))

    # same size as the .png it replaces, but sharp on every screen (tools/patch_apk.py points the resource at it)
    write(COMPILED / "res" / "drawable" / "ttmod_settings_icon.xml", axml.build(axml.vector(
        ROW_ICON, ROW_ICON, [shape(note_loops(logo, 0.86 * ROW_ICON, (ROW_ICON / 2, ROW_ICON / 2)), 0xFFA8A8A8)])))

    # launcher icons, vector layers (108 dp canvas, the mark stays inside the 66 dp safe zone)
    loops = note_loops(logo, MARK_DP, (54.0, 54.0))
    on_white = gradient_mark(loops, ON_WHITE)
    mono = axml.build(axml.vector(108, 108, [shape(loops, WHITE)]))
    write(COMPILED / "res" / "a" / "apn.xml", gradient_background(BRAND))
    write(COMPILED / "res" / "a" / "apo.xml", axml.build(axml.vector(108, 108, [
        shape(moved(loops, 0.9, 1.5), 0x38000000 | (SHADOW[0] << 16) | (SHADOW[1] << 8) | SHADOW[2]),
        shape(loops, WHITE)])))
    write(COMPILED / "res" / "h" / "ic_launcher_monochrome.xml", mono)
    slot = COMPILED / "res" / "drawable"
    write(slot / "ttmod_launcher_parody_background.xml", solid(WHITE))
    write(slot / "ttmod_launcher_parody_foreground.xml", on_white)
    write(slot / "ttmod_launcher_parody_monochrome.xml", mono)
    write(slot / "ttmod_launcher_nostalgic_background.xml", solid(WHITE))
    write(slot / "ttmod_launcher_nostalgic_foreground.xml", axml.build(axml.vector(108, 108, [shape(loops, BLACK)])))
    write(slot / "ttmod_launcher_nostalgic_monochrome.xml", mono)
    if args.vanilla and args.vanilla.is_file():
        with zipfile.ZipFile(args.vanilla) as z:
            write(slot / "ttmod_launcher_cheese_background.xml", z.read("res/a/apn.xml"))
            write(slot / "ttmod_launcher_cheese_foreground.xml", z.read("res/a/apo.xml"))
        write(slot / "ttmod_launcher_cheese_monochrome.xml", mono)
    else:
        print("WARNING: no vanilla APK, the 'TikTok' icon option was not written")

    # "Neon", PNG layers (432 px = 108 dp); its monochrome layer is a vector in the APK
    write(RES / "ttmod_launcher_metal_background.png", Image.new("RGBA", (432, 432), NEON_BG))
    write(RES / "ttmod_launcher_metal_foreground.png", neon(logo, 432, MARK_DP / 108))
    write(slot / "ttmod_launcher_metal_monochrome.xml", mono)

    # "Old logo", PNG layers (512 px = 108 dp)
    write(RES / "ttmod_launcher_graffiti_background.png", purple_waves(512))
    write(RES / "ttmod_launcher_graffiti_foreground.png", place(old, 512, 44 / 108, (53 / 108, 0.5), tint=white))
    write(RES / "ttmod_launcher_graffiti_monochrome.png", place(old, 432, 44 / 108, (53 / 108, 0.5), tint=white))
    print(f"icons written ({sum(len(l) for l in loops)} outline points)")
    if args.preview:
        preview(args.preview, logo)
    return 0


def preview(out, logo):
    """Launcher icons as a launcher shows them (circle mask, 72 of 108 dp), drawn from the same shapes."""
    size = 270
    old = Image.open(RES / "ttmod_launcher_graffiti_background.png").resize((size, size))
    old.alpha_composite(Image.open(RES / "ttmod_launcher_graffiti_foreground.png").resize((size, size)))
    k = MARK_DP / 108
    default = gradient(size, [(0.167, BRAND[0][1]), (0.487, BRAND[1][1]), (0.833, BRAND[2][1])])
    default.alpha_composite(place(logo, size, k, (0.508, 0.514), SHADOW + (56,)))
    default.alpha_composite(place(logo, size, k, tint=(255, 255, 255, 255)))
    dark = Image.new("RGBA", (size, size), NEON_BG)
    dark.alpha_composite(neon(logo, size, k))
    light = Image.new("RGBA", (size, size), (255, 255, 255, 255))
    colour = gradient(size, [(0.28, ON_WHITE[0][1]), (0.5, ON_WHITE[1][1]), (0.72, ON_WHITE[2][1])])
    colour.putalpha(place(logo, size, k).getchannel("A"))
    light.alpha_composite(colour)
    plain = Image.new("RGBA", (size, size), (255, 255, 255, 255))
    plain.alpha_composite(place(logo, size, k, tint=(18, 18, 18, 255)))
    sheet = Image.new("RGBA", (5 * 200 + 20, 220), (28, 28, 32, 255))
    mask = Image.new("L", (720, 720), 0)
    ImageDraw.Draw(mask).ellipse([0, 0, 719, 719], fill=255)
    for i, im in enumerate((default, dark, light, plain, old)):
        sheet.paste(im.crop((45, 45, 225, 225)), (20 + i * 200, 20), mask.resize((180, 180), Image.LANCZOS))
    sheet.convert("RGB").save(out)
    print(f"preview: {out}")


if __name__ == "__main__":
    raise SystemExit(main())
