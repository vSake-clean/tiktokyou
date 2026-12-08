#!/usr/bin/env python3
"""Generate every SakeTok logo and launcher icon file from src/branding/saketok_logo.png.

The source is the purple-to-pink note on a transparent background. The script traces
its outline into vector path data (marching squares, then Douglas-Peucker) and writes:

  mod UI (src/assets)
    mod_icons/ic_hub_logo_bg.png, ic_hub_logo_fg.png   settings header, circle style: white disc + note
    mod_icons/ic_hub_logo_note.png                      settings header: note alone (outline added at runtime)
    mod_icons/ic_startup_logo.png, ic_mod_logo.png      startup dialog / small logo
    mod_icons/ic_saketok.png                            default accent chip (white, 96 px)
    ic_mod_logo_status.png                              notification small icon (white)
  TikTok settings row (src/res/drawable)
    ttmod_settings_icon.png                             grey note, 36 px
  launcher icons
    default application icon  res/a/apn.xml, res/a/apo.xml, res/h/ic_launcher_monochrome.xml
                              (dark background, gradient note)        -> src/res_compiled
    "TikTok"   cheese slot    original TikTok icon from the vanilla APK -> src/res_compiled
    "White"    parody slot    white background, gradient note           -> src/res_compiled
    "Mono"     nostalgic slot white background, black note              -> src/res_compiled
    "Purple"   graffiti slot  purple waves, white note (PNG layers)     -> src/res/drawable

Compiled XML goes to src/res_compiled/<path inside the APK>; tools/patch_apk.py copies those
files over the APK entries of the same name. The gradient of the vector note is a clip-path
filled with narrow colour stripes, because an inline <gradient> would need a new resource id.

Usage: python3 tools/make_icons.py [--vanilla <vanilla.apk>] [--preview out.png]
"""
import argparse
import math
import pathlib
import sys
import zipfile

from PIL import Image, ImageDraw

PROJECT = pathlib.Path(__file__).resolve().parent.parent
sys.path.insert(0, str(PROJECT / "tools"))
import axml  # noqa: E402

SRC = PROJECT / "src" / "branding" / "saketok_logo.png"
ASSETS = PROJECT / "src" / "assets"
RES = PROJECT / "src" / "res" / "drawable"
COMPILED = PROJECT / "src" / "res_compiled"

DARK_BG = 0xFF140F1F
WHITE = 0xFFFFFFFF
BLACK = 0xFF121212


# --- source logo ---------------------------------------------------------------------------

def load_logo():
    """The note (RGBA, transparent background), cropped to its bounding box."""
    im = Image.open(SRC).convert("RGBA")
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

def gradient_stops(logo, bins=24):
    """Average colour of the logo along its bottom-left -> top-right diagonal."""
    w, h = logo.size
    acc = [[0, 0, 0, 0] for _ in range(bins)]
    px = logo.load()
    for y in range(0, h, 2):
        for x in range(0, w, 2):
            r, g, b, a = px[x, y]
            if a < 250:
                continue
            t = (x / w + (1 - y / h)) / 2
            i = min(bins - 1, int(t * bins))
            acc[i][0] += r
            acc[i][1] += g
            acc[i][2] += b
            acc[i][3] += 1
    stops = []
    for i, (r, g, b, n) in enumerate(acc):
        if n:
            stops.append(((i + 0.5) / bins, (r / n, g / n, b / n)))
    return stops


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


def note_vector(loops, color=None, stops=None, stripes=40):
    d = path_data(loops)
    if stops is None:
        return axml.build(axml.vector(108, 108, [axml.path(color, d)]))
    xs = [x for l in loops for x, _ in l]
    ys = [y for l in loops for _, y in l]
    x0, x1, y0, y1 = min(xs), max(xs), min(ys), max(ys)
    # t = position along bottom-left -> top-right, same as gradient_stops
    children = [axml.clip_path(d)]
    for i in range(stripes):
        t0, t1 = i / stripes, min(1.0, (i + 1.6) / stripes)
        poly = []
        for t in (t0, t1):
            # line of constant t: (x - x0)/(x1 - x0) + (y1 - y)/(y1 - y0) = 2t
            pts = []
            for x in (x0 - 2, x1 + 2):
                u = 2 * t - (x - x0) / (x1 - x0)
                pts.append((x, y1 - u * (y1 - y0)))
            poly += pts if t == t0 else pts[::-1]
        c = color_at(stops, (t0 + t1) / 2)
        children.append(axml.path(argb(c), "M" + " L".join(f"{x:.2f},{y:.2f}" for x, y in poly) + "Z"))
    return axml.build(axml.vector(108, 108, [axml.group(children)]))


# --- raster --------------------------------------------------------------------------------

def place(logo, canvas, height_frac, center=(0.5, 0.5), tint=None):
    """Logo scaled to height_frac of a square canvas; tint replaces its colour (alpha kept)."""
    img = Image.new("RGBA", (canvas, canvas), (0, 0, 0, 0))
    hgt = round(canvas * height_frac)
    wid = round(logo.width * hgt / logo.height)
    lg = logo.resize((wid, hgt), Image.LANCZOS)
    if tint is not None:
        solid_img = Image.new("RGBA", lg.size, tint)
        solid_img.putalpha(lg.getchannel("A"))
        lg = solid_img
    img.alpha_composite(lg, (round(canvas * center[0] - wid / 2), round(canvas * center[1] - hgt / 2)))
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

    logo = load_logo()
    white = (255, 255, 255, 255)

    # mod UI
    write(ASSETS / "mod_icons" / "ic_hub_logo_bg.png", disc(512))
    write(ASSETS / "mod_icons" / "ic_hub_logo_fg.png", place(logo, 512, 0.52, (0.48, 0.5)))
    write(ASSETS / "mod_icons" / "ic_hub_logo_note.png", place(logo, 512, 0.80, (0.48, 0.5)))
    start = disc(256)
    start.alpha_composite(place(logo, 256, 0.52, (0.48, 0.5)))
    write(ASSETS / "mod_icons" / "ic_startup_logo.png", start)
    write(ASSETS / "mod_icons" / "ic_mod_logo.png", place(logo, 36, 0.86, tint=white))
    write(ASSETS / "mod_icons" / "ic_saketok.png", place(logo, 96, 0.86, tint=white))
    write(ASSETS / "ic_mod_logo_status.png", place(logo, 96, 0.86, tint=white))
    write(RES / "ttmod_settings_icon.png", place(logo, 36, 0.80, tint=(168, 168, 168, 255)))

    # launcher icons, vector layers (108 dp viewport, note inside the 66 dp safe zone)
    loops = note_loops(logo, 44, (53.0, 54.0))
    stops = gradient_stops(logo)
    fg_gradient = note_vector(loops, stops=stops)
    mono = note_vector(loops, color=WHITE)
    write(COMPILED / "res" / "a" / "apn.xml", solid(DARK_BG))
    write(COMPILED / "res" / "a" / "apo.xml", fg_gradient)
    write(COMPILED / "res" / "h" / "ic_launcher_monochrome.xml", mono)
    slot = COMPILED / "res" / "drawable"
    write(slot / "ttmod_launcher_parody_background.xml", solid(WHITE))
    write(slot / "ttmod_launcher_parody_foreground.xml", fg_gradient)
    write(slot / "ttmod_launcher_parody_monochrome.xml", mono)
    write(slot / "ttmod_launcher_nostalgic_background.xml", solid(WHITE))
    write(slot / "ttmod_launcher_nostalgic_foreground.xml", note_vector(loops, color=BLACK))
    write(slot / "ttmod_launcher_nostalgic_monochrome.xml", mono)
    if args.vanilla and args.vanilla.is_file():
        with zipfile.ZipFile(args.vanilla) as z:
            write(slot / "ttmod_launcher_cheese_background.xml", z.read("res/a/apn.xml"))
            write(slot / "ttmod_launcher_cheese_foreground.xml", z.read("res/a/apo.xml"))
        write(slot / "ttmod_launcher_cheese_monochrome.xml", mono)
    else:
        print("WARNING: no vanilla APK, the 'TikTok' icon option was not written")

    # "Purple" option, PNG layers (512 px = 108 dp)
    write(RES / "ttmod_launcher_graffiti_background.png", purple_waves(512))
    write(RES / "ttmod_launcher_graffiti_foreground.png", place(logo, 512, 44 / 108, (53 / 108, 0.5), tint=white))
    write(RES / "ttmod_launcher_graffiti_monochrome.png", place(logo, 432, 44 / 108, (53 / 108, 0.5), tint=white))
    print(f"icons written ({sum(len(l) for l in loops)} outline points, {len(stops)} gradient stops)")
    if args.preview:
        preview(args.preview, logo)
    return 0


def preview(out, logo):
    """Launcher icons as a launcher shows them (circle mask), rendered from the PNG layers only."""
    from PIL import ImageFont
    size = 180
    tiles = []
    stops = gradient_stops(logo)

    def grad_note(canvas):
        n = place(logo, canvas, 44 / 108, (53 / 108, 0.5))
        return n

    def icon(bg, fg):
        im = Image.new("RGBA", (size, size), bg) if isinstance(bg, tuple) else bg.resize((size, size))
        im.alpha_composite(fg)
        m = Image.new("L", (size, size), 0)
        ImageDraw.Draw(m).ellipse([0, 0, size - 1, size - 1], fill=255)
        o = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        o.paste(im, (0, 0), m)
        return o

    tiles.append(("SakeTok", icon((0x14, 0x0F, 0x1F, 255), grad_note(size))))
    tiles.append(("Biała", icon((255, 255, 255, 255), grad_note(size))))
    tiles.append(("Fioletowa", icon(Image.open(RES / "ttmod_launcher_graffiti_background.png"),
                                    Image.open(RES / "ttmod_launcher_graffiti_foreground.png").resize((size, size)))))
    tiles.append(("Biało-czarna", icon((255, 255, 255, 255), place(logo, size, 44 / 108, (53 / 108, 0.5), tint=(18, 18, 18, 255)))))
    sheet = Image.new("RGBA", (len(tiles) * 220 + 20, 260), (28, 28, 32, 255))
    d = ImageDraw.Draw(sheet)
    try:
        f = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 20)
    except OSError:
        f = ImageFont.load_default()
    for i, (name, im) in enumerate(tiles):
        sheet.alpha_composite(im, (20 + i * 220, 20))
        d.text((20 + i * 220 + 90 - d.textlength(name, font=f) / 2, 215), name, font=f, fill="white")
    sheet.convert("RGB").save(out)
    print(f"preview: {out}")


if __name__ == "__main__":
    raise SystemExit(main())
