#!/usr/bin/env python3
"""Draws Pixflow's launcher, splash, notification and TV art into app/src/pixflow/res.

That folder is a resource overlay (see the end of app/build.gradle.kts): a file here replaces the
file of the same name in app/src/main/res, so Flow's own art stays untouched and never conflicts on
a merge. Run it again after changing a colour or the grid:

    python3 scripts/pixel/make_icons.py [--preview out.png]

The preview needs Pillow.
"""
import sys
from pathlib import Path

RES = Path(__file__).resolve().parents[2] / "app/src/pixflow/res"
GRID = 96  # art pixels across the 108dp adaptive canvas, so launchers show 64: the grid of 128bitPlay's logo
UNIT = 108 / GRID
COLS, ROWS = 48, 36  # the play block, centred on the canvas
LEFT, TOP = (GRID - COLS) // 2, (GRID - ROWS) // 2

NAVY, RED, ORANGE, PURPLE, WHITE = "#0B0B16", "#FF5D5D", "#FF9F1C", "#A78BFA", "#FFFFFF"

# name: background, background specks, block, its lightest tone, its darkest tone, sparkle, small sparkle
VARIANTS = {
    "red": (NAVY, "#1F1F3D", RED, "#FFEBCF", "#5A0A2C", ORANGE, PURPLE),
    "light": ("#F4F1FF", "#DED7F7", RED, "#FFEBCF", "#5A0A2C", ORANGE, PURPLE),
    "play": ("#3B2A6B", "#4D3988", ORANGE, "#FFF3D0", "#6B2400", RED, PURPLE),
    "amoled": ("#000000", "#101018", "#3A3A66", "#C9C9F2", "#0A0A18", ORANGE, PURPLE),
    "mono": (WHITE, "#E6E6EC", "#6A6A80", "#F2F2F8", "#191924", "#6A6A80", "#8E8EA8"),
    "ghost": (NAVY, "#1F1F3D", None, None, None, WHITE, WHITE),
    "dynamic": ("#E9E3FF", "#D8CEFA", "#8B6BEA", "#F1EBFF", "#24105F", "#7C5CE0", "#7C5CE0"),
    "sky": ("#CFE6FF", "#B5D6FA", "#3F8BFA", "#E2F3FF", "#0A2461", ORANGE, PURPLE),
    "mint": ("#C9F5DF", "#AEE8CB", "#2BBB80", "#E3FFE9", "#053B2B", ORANGE, PURPLE),
    "sunny": ("#FFD166", "#FFC03D", "#F2542D", "#FFE9C2", "#5E1206", PURPLE, WHITE),
    "night": (NAVY, "#1F1F3D", PURPLE, "#F4ECFF", "#2C1470", ORANGE, RED),
    "clapper": ("#FFF1DC", "#F5DDBA", "#E8352F", "#FFE3C2", "#4A0717", NAVY, ORANGE),
    "clapper_dark": ("#17171F", "#26262F", "#4A4A5C", "#E9E9F2", "#0B0B12", RED, WHITE),
    "neon": ("#0A0420", "#1E0E4A", "#FF2FA0", "#FFD1F0", "#3D0560", "#2DE2FF", "#F9F871"),
    "aurora": ("#06122B", "#0F2A4A", "#20C9A6", "#D6FFF0", "#1B1464", "#8A62FF", "#7CF5C4"),
    "mallow": ("#FFE3EF", "#FFCFE2", "#FF8FB8", "#FFF5FA", "#8A2452", "#7EC8F2", WHITE),
    "wafer": ("#F8E2C0", "#EDCD9E", "#D08A45", "#FFF0D2", "#5A2A0C", RED, "#8A4B20"),
    "baklava": ("#2F5D3A", "#3E7349", "#E0A02E", "#FFF1B8", "#6B3405", "#B7E36B", WHITE),
    "gummy": ("#D8FFC9", "#BDF5A8", "#E5173F", "#FFC4CC", "#56000F", "#35B34A", "#FFB000"),
    "donut": ("#FFD9E8", "#FFC2DA", "#C17936", "#FFE7C4", "#4F2408", "#FF5FA2", "#4FB8A8"),
    "cane": ("#1F6B3A", "#2B8049", "#F2F2F7", WHITE, "#A3152B", "#FF4D5E", WHITE),
    "telly": ("#F2A541", "#E6932B", "#3E7C8C", "#DDF6F2", "#10303D", "#FFF1C9", RED),
    "mixtape": ("#4B2E83", "#5D3D9C", "#F2C94C", "#FFF8D6", "#6B3A05", "#2DE2C4", RED),
    "bauhaus": ("#F3E9D2", "#E4D6B6", "#1F4FA3", "#D5E4FF", "#0A1C4A", "#E23A2E", "#F2B705"),
    "tide": ("#FF9F6B", "#FFB27F", "#1B5C9E", "#CFEBFF", "#0B1F44", "#FFE08A", WHITE),
}

# Every launcher alias's mipmap, and the variant it shows. No alias may be dropped (AppIcons.kt).
MIPMAPS = {
    "ic_launcher": "red",
    "ic_launcher_flow_light": "light",
    "ic_launcher_flow_play": "play",
    "ic_launcher_amoled": "amoled",
    "ic_launcher_monochrome": "mono",
    "ic_launcher_ghost": "ghost",
    "ic_launcher_dynamic": "dynamic",
    "ic_launcher_material_sky": "sky",
    "ic_launcher_material_mint": "mint",
    "ic_launcher_expressive_scallop": "red",
    "ic_launcher_expressive_segmented": "red",
    "ic_launcher_expressive_play": "sunny",
    "ic_launcher_expressive_sky": "sky",
    "ic_launcher_expressive_mint": "mint",
    "ic_launcher_expressive_cookie": "night",
    "ic_launcher_expressive_oval": "red",
    "ic_launcher_expressive_pill": "red",
}

# Flow's art icons are its letter drawn fourteen ways; here each is the block in those colours. They have no round twin.
ART = ("clapper", "clapper_dark", "neon", "aurora", "mallow", "wafer", "baklava",
       "gummy", "donut", "cane", "telly", "mixtape", "bauhaus", "tide")
MIPMAPS.update({f"ic_launcher_{name}": name for name in ART})

# Drawables of Flow's that the app also reads directly, and the variant that replaces them.
FOREGROUNDS = {
    "ic_launcher_foreground": "red",
    "ic_splash_logo": "red",
    "ic_flow_logo": "red",
    "ic_fg_flow_play": "play",
    "ic_launcher_dynamic_foreground": "dynamic",
    "splash_icon_amoled_inset": "amoled",
    "splash_icon_monochrome_inset": "mono",
    "splash_icon_ghost_inset": "ghost",
    **{f"splash_icon_expressive_{k}": MIPMAPS[f"ic_launcher_expressive_{k}"]
       for k in ("scallop", "segmented", "play", "sky", "mint", "cookie", "oval", "pill")},
    **{f"splash_icon_{name}": name for name in ART},
}

LETTERS = {
    "P": ["11110", "10001", "10001", "11110", "10000", "10000", "10000"],
    "I": ["11111", "00100", "00100", "00100", "00100", "00100", "11111"],
    "X": ["10001", "10001", "01010", "00100", "01010", "10001", "10001"],
    "F": ["11111", "10000", "10000", "11110", "10000", "10000", "10000"],
    "L": ["10000", "10000", "10000", "10000", "10000", "10000", "11111"],
    "O": ["01110", "10001", "10001", "10001", "10001", "10001", "01110"],
    "W": ["10001", "10001", "10001", "10101", "10101", "11011", "10001"],
}


def rounded(x0, y0, width, height, corner):
    """A rectangle whose corners step in by [corner] pixels, row by row."""
    return {
        (x0 + x, y0 + y)
        for y in range(height)
        for inset in [corner[min(y, height - 1 - y)] if min(y, height - 1 - y) < len(corner) else 0]
        for x in range(inset, width - inset)
    }


def triangle(x0, y0, rows, width):
    steps = (rows - 1) // 2
    return {(x0 + x, y0 + y) for y in range(rows) for x in range(1 + round((width - 1) * min(y, rows - 1 - y) / steps))}


def shifted(cells, dx, dy):
    return {(x + dx, y + dy) for x, y in cells}


def grown(cells, by):
    ring = [(dx, dy) for dx in range(-by, by + 1) for dy in range(-by, by + 1) if abs(dx) + abs(dy) <= by + 1]
    return {(x + dx, y + dy) for x, y in cells for dx, dy in ring}


def star(x, y, arm):
    """A sparkle: a cross with a fuller middle, as beside 128bitPlay's P."""
    return {(x + i, y) for i in range(-arm, arm + 1)} | {(x, y + i) for i in range(-arm, arm + 1)} | (
        {(x + i, y + j) for i in (-1, 0, 1) for j in (-1, 0, 1)} if arm > 2 else set())


def block_cells():
    return rounded(0, 0, COLS, ROWS, [5, 3, 2, 1, 1])


def play_cells():
    """The flat play mark of the one-colour versions, larger than the one on the screen."""
    return triangle(18, 9, 18, 15)


def mix(a, b, amount):
    a, b = ([int(c[i:i + 2], 16) for i in (1, 3, 5)] for c in (a, b))
    return "#" + "".join(f"{round(x + (y - x) * amount):02X}" for x, y in zip(a, b))


def logo(variant):
    """
    The full-colour mark as [(colour, cells)] to paint in order, on the block's own grid. It is shaded the way
    128bitPlay's logo is: a dark outline with a drop shadow, a two-pixel bevel lit from the top left, three
    bands of colour with diagonal dither in the lower ones, a gloss dash, and a play mark on a sunken screen.
    """
    _, _, base, pale, deep, spark, small = VARIANTS[variant]
    block = block_cells()
    accents = [
        (spark, star(38, -7, 3)),
        (WHITE if spark != WHITE else PURPLE, {(38, -7)}),
        (small, star(15, 43, 2)),
    ]
    if base is None:
        rim = block - rounded(2, 2, COLS - 4, ROWS - 4, [4, 2, 1, 1])
        return [(WHITE, rim | play_cells())] + accents
    light, upper, low = mix(base, pale, 0.45), mix(base, pale, 0.18), mix(base, deep, 0.16)
    dark, darkest, highlight = mix(base, deep, 0.36), mix(base, deep, 0.62), mix(base, pale, 0.82)
    outline = mix(deep, "#000000", 0.72)

    lit1 = block - (shifted(block, 1, 0) & shifted(block, 0, 1))
    lit2 = block - (shifted(block, 2, 0) & shifted(block, 0, 2)) - lit1
    dim1 = block - (shifted(block, -1, 0) & shifted(block, 0, -1)) - lit1 - lit2
    dim2 = block - (shifted(block, -2, 0) & shifted(block, 0, -2)) - lit1 - lit2 - dim1
    top = {c for c in block if c[1] < 11}
    foot = {c for c in block if c[1] >= 29}
    dither = {c for c in block if 21 <= c[1] < 29 and (c[0] + c[1]) % 4 == 0}
    foot_dither = {c for c in foot if (c[0] + c[1]) % 4 == 0}

    screen = rounded(13, 8, 22, 20, [3, 2, 1])
    rim = grown(screen, 2)
    rim_dim = {c for c in rim - screen if (c[0] + 2, c[1]) in rim and (c[0], c[1] + 2) in rim}
    rim_inner = {c for c in rim_dim if c in grown(screen, 1)}
    rim_lit = rim - screen - rim_dim
    glass = mix(deep, "#000000", 0.45)
    shade = screen - (shifted(screen, 2, 0) & shifted(screen, 0, 2))
    glow = screen - (shifted(screen, -1, 0) & shifted(screen, 0, -1)) - shade

    mark = triangle(20, 11, 14, 11)
    mark_lit = mark - (shifted(mark, 1, 0) & shifted(mark, 0, 1))
    mark_dim = mark - shifted(mark, 0, -1) - mark_lit
    return [
        (mix(outline, base, 0.16), shifted(grown(block, 2), 0, 2)),
        (outline, grown(block, 2)),
        (base, block), (upper, top), (low, dither | foot), (dark, foot_dither | dim2),
        (darkest, dim1), (light, lit2), (highlight, lit1),
        (highlight, {(x, 4) for x in range(6, 12)}),
        (dark, rim_dim), (darkest, rim_inner), (light, rim_lit), (highlight, rim_lit & grown(screen, 1)),
        (glass, screen), (outline, shade), (mix(glass, base, 0.14), glow),
        ("#FFE6C7", mark), ("#E8C9A0", mark_dim), (WHITE, mark_lit),
    ] + accents


def contours(cells):
    """The outlines of [cells], clockwise, holes the other way round, so a path fills them without seams."""
    edges = {}
    for x, y in cells:
        for (dx, dy), start, end in (
            ((0, -1), (x, y), (x + 1, y)), ((1, 0), (x + 1, y), (x + 1, y + 1)),
            ((0, 1), (x + 1, y + 1), (x, y + 1)), ((-1, 0), (x, y + 1), (x, y)),
        ):
            if (x + dx, y + dy) not in cells:
                edges.setdefault(start, []).append(end)
    out = []
    while edges:
        first = at = min(edges)
        loop, heading = [], None
        while True:
            ends = edges[at]
            # Where two cells touch at a corner only, turn right and keep them apart.
            right = heading and (at[0] - heading[1], at[1] + heading[0])
            end = right if right in ends else ends[0]
            ends.remove(end)
            if not ends:
                del edges[at]
            step = (end[0] - at[0], end[1] - at[1])
            if step != heading:
                loop.append(at)
            heading, at = step, end
            if at == first:
                break
        out.append(loop)
    return out


def num(value):
    return f"{value:.4f}".rstrip("0").rstrip(".")


def path(colour, cells, unit=1.0, dx=0.0, dy=0.0):
    data = ""
    for loop in contours(cells):
        data += f"M{num(dx + loop[0][0] * unit)},{num(dy + loop[0][1] * unit)}"
        for (x0, y0), (x1, y1) in zip(loop, loop[1:]):
            data += f"H{num(dx + x1 * unit)}" if y0 == y1 else f"V{num(dy + y1 * unit)}"
        data += "z"
    return f'    <path\n        android:fillColor="{colour}"\n        android:pathData="{data}" />\n'


def vector(paths, size, viewport):
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        "<!-- Drawn by scripts/pixel/make_icons.py. -->\n"
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        f'    android:width="{size[0]}dp"\n    android:height="{size[1]}dp"\n'
        f'    android:viewportWidth="{viewport[0]}"\n    android:viewportHeight="{viewport[1]}">\n'
        + "".join(paths)
        + "</vector>\n"
    )


# Splash colours, and the two splash styles that name a foreground shared with another icon.
VALUES = f"""<?xml version="1.0" encoding="utf-8"?>
<!-- Written by scripts/pixel/make_icons.py. -->
<resources>
    <color name="splash_background_dark">{NAVY}</color>
    <color name="icon_bg_dynamic">{VARIANTS["dynamic"][0]}</color>
    <color name="icon_bg_material_sky">{VARIANTS["sky"][0]}</color>
    <color name="icon_bg_material_mint">{VARIANTS["mint"][0]}</color>
""" + "".join(f"""    <style name="Theme.Flow.Starting.Material.{tint}" parent="Theme.SplashScreen.IconBackground">
        <item name="windowSplashScreenAnimatedIcon">@drawable/pix_icon_fg_{tint.lower()}</item>
        <item name="windowSplashScreenIconBackgroundColor">@color/icon_bg_material_{tint.lower()}</item>
        <item name="postSplashScreenTheme">@style/Theme.Flow</item>
    </style>
""" for tint in ("Sky", "Mint")) + "</resources>\n"

SPECKS = {(13, 12), (17, 9), (33, 13), (38, 20), (9, 24), (27, 38), (34, 36), (22, 39), (24, 10), (12, 34)}

def write(folder, name, text):
    target = RES / folder / f"{name}.xml"
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(text)


def foreground(variant):
    return vector([path(c, cells, UNIT, LEFT * UNIT, TOP * UNIT) for c, cells in logo(variant)], (108, 108), (108, 108))


def generate():
    # Only what this script drew before: the widget and control art beside it is drawn by hand.
    for old in RES.rglob("*.xml"):
        if "scripts/pixel/make_icons.py" in old.read_text():
            old.unlink()
    for name in sorted(set(MIPMAPS.values())):
        background, speck = VARIANTS[name][:2]
        write("drawable", f"pix_icon_bg_{name}", vector(
            [path(background, {(0, 0)}, 108), path(speck, SPECKS, UNIT * 2)], (108, 108), (108, 108)))
        write("drawable", f"pix_icon_fg_{name}", foreground(name))
    silhouette = block_cells() - play_cells()
    write("drawable", "pix_icon_monochrome", vector([path(WHITE, silhouette | star(38, -7, 3) | star(15, 43, 2), UNIT, LEFT * UNIT, TOP * UNIT)], (108, 108), (108, 108)))
    for mipmap, name in MIPMAPS.items():
        for suffix in ("",) if name in ART else ("", "_round"):
            write("mipmap-anydpi-v26", mipmap + suffix, (
                '<?xml version="1.0" encoding="utf-8"?>\n'
                "<!-- Drawn by scripts/pixel/make_icons.py. -->\n"
                '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
                f'    <background android:drawable="@drawable/pix_icon_bg_{name}" />\n'
                f'    <foreground android:drawable="@drawable/pix_icon_fg_{name}" />\n'
                '    <monochrome android:drawable="@drawable/pix_icon_monochrome" />\n'
                "</adaptive-icon>\n"))
    for drawable, name in FOREGROUNDS.items():
        write("drawable", drawable, foreground(name))
    write("values", "pixflow_icons", VALUES)
    write("values-night", "pixflow_icons", (
        '<?xml version="1.0" encoding="utf-8"?>\n<!-- Written by scripts/pixel/make_icons.py. -->\n<resources>\n'
        f'    <color name="splash_background">{NAVY}</color>\n</resources>\n'))
    write("drawable", "ic_notification_logo", vector([path("#FFFFFFFF", silhouette, 0.46, 0.96, 3.72)], (24, 24), (24, 24)))
    # The in-app badge is two layers, each tinted with a theme colour (FlowLogo.kt).
    write("drawable", "ic_flow_badge_shape", vector([path(RED, block_cells())], (48, 36), (COLS, ROWS)))
    write("drawable", "ic_flow_badge_glyph", vector([path(WHITE, play_cells())], (48, 36), (COLS, ROWS)))
    word = {(i * 6 + x, y) for i, letter in enumerate("PIXFLOW")
            for y, row in enumerate(LETTERS[letter]) for x, on in enumerate(row) if on == "1"}
    write("drawable-xhdpi", "tv_banner", vector(
        [f'    <path\n        android:fillColor="{NAVY}"\n        android:pathData="M0,0h320v180h-320z" />\n']
        + [path(c, cells, 2.25, 18, 49.5) for c, cells in logo("red")]
        + [path(mix(ORANGE, "#000000", 0.6), shifted(word, 0, 1), 4, 142, 76), path(ORANGE, word, 4, 142, 76)], (160, 90), (320, 180)))


def preview(target):
    """Rasterises the written vectors (not the grid), under a circle and a rounded-square mask."""
    import re
    import xml.etree.ElementTree as ET
    from PIL import Image, ImageChops, ImageDraw

    ns = "{http://schemas.android.com/apk/res/android}"

    def draw(name, height, folder="drawable", tint=None):
        root = ET.parse(RES / folder / f"{name}.xml").getroot()
        vw, vh = (float(root.get(ns + k)) for k in ("viewportWidth", "viewportHeight"))
        scale = height * 4 / vh
        height *= 4
        image = Image.new("RGBA", (round(vw * scale), height))
        for node in root.iter("path"):
            mask = Image.new("1", image.size)
            for loop in node.get(ns + "pathData").rstrip("z").split("z"):
                x, y, points = 0.0, 0.0, []
                for op, a, b in re.findall(r"([MHVhv])([\d.-]+)(?:,([\d.-]+))?", loop):
                    a = float(a)
                    x, y = {"M": lambda: (a, float(b)), "H": lambda: (a, y), "V": lambda: (x, a),
                            "h": lambda: (x + a, y), "v": lambda: (x, y + a)}[op]()
                    points.append((x * scale - 0.5, y * scale - 0.5))
                one = Image.new("1", image.size)
                ImageDraw.Draw(one).polygon(points, fill=1)
                mask = ImageChops.logical_xor(mask, one)
            image.paste(tint or node.get(ns + "fillColor"), (0, 0), mask)
        return image.resize((image.width // 4, height // 4), Image.LANCZOS)

    size, crop = 768, 512  # launchers show the inner 72 of 108dp

    def icon(name, circle):
        full = Image.alpha_composite(draw(f"pix_icon_bg_{name}", size), draw(f"pix_icon_fg_{name}", size))
        edge = (size - crop) // 2
        shown = full.crop((edge, edge, edge + crop, edge + crop))
        mask = Image.new("L", (crop, crop))
        pen = ImageDraw.Draw(mask)
        pen.ellipse([0, 0, crop, crop], fill=255) if circle else pen.rounded_rectangle([0, 0, crop, crop], 110, fill=255)
        shown.putalpha(mask)
        return shown

    names = list(VARIANTS)
    sheet = Image.new("RGBA", (2300, 1540), "#8A8AA0")
    for spot, (circle, side) in enumerate(((True, 512), (False, 512), (True, 144), (True, 96), (True, 48))):
        art = icon("red", circle).resize((side, side), Image.LANCZOS)
        sheet.paste(art, (10 + [0, 530, 1060, 1230, 1350][spot], 10), art)
    for i, name in enumerate(names):
        art = icon(name, False).resize((195, 195), Image.LANCZOS)
        sheet.paste(art, (10 + i % 11 * 207, 540 + i // 11 * 207), art)
    x = 10
    for art in (draw("tv_banner", 540, "drawable-xhdpi"), draw("ic_notification_logo", 200), draw("ic_launcher_dynamic_foreground", 324),
                draw("pix_icon_monochrome", 324), draw("ic_flow_badge_shape", 150)):
        sheet.paste(art, (x, 1170), art)
        x += art.width + 20
    sheet.save(target)


if __name__ == "__main__":
    generate()
    if "--preview" in sys.argv:
        preview(sys.argv[sys.argv.index("--preview") + 1])
