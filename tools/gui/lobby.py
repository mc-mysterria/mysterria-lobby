"""The lobby's menus: a night-indigo board in an amethyst frame with gilt corners, a brass sign above it with the
menu's name, and gilt-framed picture cards. Both menus are full windows: three 3x3 cards on the chest rows and one
9x4 card over the player inventory, which the plugin empties while the menu is open. No exit button: Esc closes.

Server Selector: BedWars / Duels / Beta, and Magic (the main server) below with CoI's Fool sigil.
Server Guide: Rules / Discord / Website, and Servers below (opens the selector).
Pictures are vanilla item textures and the Fool sigil at 2x, plus a 16px bed and speech bubble drawn here in the
same style -- no generated art. Tooltip styles are CoI's card frame recoloured.

Writes the backgrounds, tooltip sprites and hotbar icons into mysterria-resources (MYSTERRIA_RESOURCES overrides
the sibling checkout) and prints the glyph entries and title strings for guis/*.yml. Previews go to %TEMP%/lobby-gui.
"""
import glob, math, os, pathlib, sys
sys.path.insert(0, os.environ.get('GUIKIT') or max(glob.glob(str(pathlib.Path.home() / '.claude/plugins/cache/mysterria-skills/custom-gui/*/skills/custom-gui/scripts')), key=os.path.getmtime))
from guikit import *

ROOT = pathlib.Path(__file__).resolve().parents[2]
RESOURCES = pathlib.Path(os.environ.get('MYSTERRIA_RESOURCES', ROOT.parent / 'mysterria-resources'))
PACK = str(RESOURCES / 'pack')
NS = 'lobby'
PREVIEWS = pathlib.Path(os.environ.get('TEMP', '.')) / 'lobby-gui'
TEXT = '#f0e3b8'
NIGHT = ramp('#04050a', '#080a14', '#10132a', '#1a1d3d', '#272a55', '#3a3d72')
VELVET = ramp('#0b0714', '#1c1033', '#2e1a52', '#432870', '#5f3c96', '#8462bf')
GILT = ramp('#1f1606', '#4a3610', '#7a5a18', '#b8860b', '#c8b273', '#ecdfae')
WINE = ramp('#12040a', '#2a0a16', '#45121f', '#64192a', '#8a2a36', '#b5494a')
STEEL = ramp('#050a14', '#0c1628', '#15253f', '#203759', '#2f4d78', '#4a6d9c')
UMBER = ramp('#0f0905', '#21150b', '#352312', '#4a321a', '#644727', '#86623a')
FOOL = ramp('#0c0a10', '#1d1922', '#2f2836', '#463c52', '#736480', '#cdbbdb')
MOSS = ramp('#03100e', '#082019', '#0e3328', '#164838', '#22624a', '#3a8564')
INK = (16, 8, 24, 255)


def hexc(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5)) + (255,)


# ---------------------------------------------------------------- sprite helpers
def sprite(rows, colours):
    """An ASCII map -> RGBA image. '.' is transparent, every other char a key of colours."""
    im = Image.new('RGBA', (max(map(len, rows)), len(rows)))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != '.':
                im.putpixel((x, y), colours[c])
    return im


def outlined(im, c=INK):
    """1px outline on the four sides of every opaque pixel (selective, so diagonals stay thin)."""
    w, h = im.size
    out = Image.new('RGBA', (w + 2, h + 2))
    a = im.getchannel('A').load()
    for y in range(-1, h + 1):
        for x in range(-1, w + 1):
            inside = 0 <= x < w and 0 <= y < h and a[x, y]
            if not inside and any(0 <= x + dx < w and 0 <= y + dy < h and a[x + dx, y + dy]
                                  for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                out.putpixel((x + 1, y + 1), c)
    out.alpha_composite(im, (1, 1))
    return out


def backdrop(w, h, rp, cx, cy, seed, spread=6.5):
    """Dark vignette with a dithered glow behind the emblem and a few stars -- the card's sky."""
    import random
    rng = random.Random(seed)
    im = Image.new('RGBA', (w, h))
    tones = (rp[B], rp[S], rp[D], rp[O])
    for y in range(h):
        for x in range(w):
            d = math.hypot((x - cx) / 1.15, y - cy) / spread
            i, frac = min(3, int(d)), d - int(d)
            if i < 3 and frac > .6 and (x + y) % 2:
                i += 1
            im.putpixel((x, y), tones[i])
    for _ in range(w * h // 70):
        x, y = rng.randrange(w), rng.randrange(h)
        if math.hypot(x - cx, y - cy) > 17:
            im.putpixel((x, y), rp[L] if rng.random() < .7 else rp[H])
    return im


def sparkle(im, x, y, c, big=False):
    for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)) + (((2, 0), (-2, 0), (0, 2), (0, -2)) if big else ()):
        if 0 <= x + dx < im.width and 0 <= y + dy < im.height:
            im.putpixel((x + dx, y + dy), c)


# ---------------------------------------------------------------- emblems
def question():
    ICONS['big_question'] = [
        "..#####..",
        ".#######.",
        "###...###",
        "###...###",
        ".....####",
        "....####.",
        "...####..",
        "...###...",
        "...###...",
        ".........",
        "...###...",
        "...###...",
    ]
    return item_icon('big_question', GREEN)


def gamepad():
    return sprite([
        "................",
        "................",
        "................",
        "...oooo..oooo...",
        "..oLLLLooLLLLo..",
        ".oLBBBBBBBBBBBo.",
        ".oLBdBBBBBBrBSo.",
        "oLBdddBBBBgBcBSo",
        "oLBBdBBkkBByBBSo",
        "oLBBBBBBBBBBBBSo",
        "oLBBBSSSSSSBBBSo",
        "oLBBSooooooSBBSo",
        ".oBSo......oSSo.",
        "..oo........oo..",
        "................",
        "................",
    ], {
        'o': INK, 'L': VELVET[H], 'B': VELVET[L], 'S': VELVET[S], 'd': hexc('#1c1426'), 'k': VELVET[D],
        'r': hexc('#e0524a'), 'g': hexc('#62c85a'), 'c': hexc('#5aa8e6'), 'y': hexc('#f0cc55'),
    })


EYE_COLOURS = {'o': '#1c1033', 'w': '#d4c0f0', 's': '#9370bb', 'i': '#7ec8e3', 'p': '#0b0714', 'l': '#8b52b8'}
EYES = {
    'players_shown': [
        "................",
        "................",
        "................",
        "................",
        ".....oooooo.....",
        "...oowwwwwwoo...",
        "..owwwiiiiwwwo..",
        ".owwwiippiiwwso.",
        ".owwwiippiiwsso.",
        "..osssiiiissso..",
        "...oosssssssoo..",
        ".....oooooo.....",
        "................",
        "................",
        "................",
        "................",
    ],
    'players_hidden': [
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        ".o............o.",
        "..oo........oo..",
        "...lloooooooll..",
        "....llllllll....",
        "...o..o..o..o...",
        "..o...o..o...o..",
        "................",
        "................",
        "................",
        "................",
    ],
}


# ---------------------------------------------------------------- composition
def sign(g, text):
    """The brass name sign hanging over the board's top edge, chains to the frame."""
    w = font().width(text) + 22
    r = (88 - w // 2, -19, w, 17)
    for cx in (r[0] + 6, r[0] + w - 7):
        g.rect((cx, -3, 1, 3), GILT[O])
    g.shade((r[0] + 1, r[1] + 17, w - 2, 1), .5)
    g.box(r, VELVET, 'flat')
    g.border(grow(r, -2), GILT[S])
    for rx in (r[0] + 4, r[0] + w - 6):
        g.rect((rx, r[1] + 7, 2, 2), GILT[O])
        g.px(rx, r[1] + 7, GILT[H])
    g.text(88 - (font().width(text) - 1) // 2, r[1] + 5, text, TEXT, shadow=VELVET[O])


# ---------------------------------------------------------------- the selector: a full window
def vanilla(name):
    """A vanilla item texture at 2x -- the density CoI shows its sigils at."""
    im = jar_image(f'assets/minecraft/textures/item/{name}.png').convert('RGBA')
    return im.resize((im.width * 2, im.height * 2), Image.NEAREST)


def bed16():
    """A 16x16 bed in the vanilla item style (no flat bed texture exists any more), shown at 2x like the rest."""
    return sprite([
        "................",
        "................",
        "................",
        "................",
        ".hh.............",
        "hHHh............",
        "hHHhhhhhhhhhhh..",
        "hHHPPPQRRRRRRSh.",
        "hHHPPPPRRRRRRRRh",
        "hHHpppprrrrrrrrh",
        "hHHppppkkkkkkkkh",
        "hHHwwwwwwwwwwwwh",
        "hhhhhhhhhhhhhhhh",
        ".hh.........hh..",
        ".hh.........hh..",
        "................",
    ], {
        'h': hexc('#3a2412'), 'H': hexc('#9a6a3e'), 'w': hexc('#6e4524'),
        'P': hexc('#e8e2ef'), 'Q': hexc('#ffffff'), 'p': hexc('#b7adc4'),
        'R': hexc('#c22b36'), 'S': hexc('#ec6a68'), 'r': hexc('#9e202c'), 'k': hexc('#ece6f2'),
    }).resize((32, 32), Image.NEAREST)


def fool_sigil():
    """The Fool pathway's sigil from CoI, at the 2x its own menus use."""
    im = Image.open(RESOURCES / 'pack' / 'assets' / 'coi' / 'textures' / 'item' / 'gui' / 'sigil_large' / 'fool.png').convert('RGBA')
    return im.resize((im.width * 2, im.height * 2), Image.NEAREST)


def plaque(g, cx, cy, text):
    """A name plaque centred on (cx, cy): straddles a card's bottom edge so the picture keeps its room."""
    w = font().width(text) + 9
    r = (cx - w // 2, cy - 6, w, 13)
    g.shade((r[0] + 1, r[1] + 13, w - 2, 1), .5)
    g.box(r, VELVET, 'flat')
    g.border(grow(r, -1), GILT[S])
    g.text(r[0] + 5, r[1] + 3, text, TEXT, shadow=VELVET[O])


def picture_card(g, rect, tint, picture, text, seed, spread=6.5):
    """A gilt-framed card over rect (a block's inner rect): the picture centred on its own sky, a plaque below."""
    x, y, w, h = rect
    g.shade((x + 1, y + h, w - 1, 1), .55)
    g.box(rect, GILT, 'flat')
    pw, ph = w - 4, h - 4
    sky = backdrop(pw, ph, tint, pw // 2, ph // 2 - 1, seed, spread)
    sky.alpha_composite(picture, ((pw - picture.width) // 2, (ph - picture.height) // 2 - 1))
    g.paste(sky, x + 2, y + 2)
    g.shade((x + 2, y + 2, pw, 1), .7)
    plaque(g, x + w // 2, y + h - 1, text)


ROWS = 3
LOWER = 9 * ROWS  # first slot of the player-inventory area in guis/server_selector.yml


def full_window(seed, cards, big):
    """Three 3x3 cards on the chest rows, one 9x4 card over the player inventory."""
    g = Gui(rows=ROWS, seed=seed)
    b = full_board(ROWS)
    inner = g.frame(b, VELVET, 'flat', t=6, speckle=.06)
    g.panel(inner, NIGHT, 'night')
    for top, (tint, pic, text, s) in zip((0, 3, 6), cards):
        picture_card(g, block(top, 3, 3, ROWS), tint, pic, text, s)
    tint, pic, text, s, spread = big
    picture_card(g, block(LOWER, 9, 4, ROWS), tint, pic, text, s, spread=spread)
    return g, b


def selector():
    return full_window(19, ((WINE, bed16(), 'BedWars', 3), (STEEL, vanilla('iron_sword'), 'Duels', 5),
                            (MOSS, vanilla('experience_bottle'), 'Beta', 7)),
                       (FOOL, fool_sigil(), 'Magic', 31, 15))


def bubble16():
    """A 16x16 speech bubble in Discord's blurple, at 2x."""
    return sprite([
        "................",
        "................",
        "...oooooooooo...",
        "..oLLLLLLLLLLo..",
        ".oLBBBBBBBBBBSo.",
        ".oLBBBBBBBBBBSo.",
        ".oLBddBddBddBSo.",
        ".oLBddBddBddBSo.",
        ".oLBBBBBBBBBBSo.",
        ".oLBBBBBBBBBBSo.",
        "..oSBBSSSSSSSo..",
        "...oBSoooooooo..",
        "...oSo..........",
        "..oSo...........",
        "..oo............",
        "................",
    ], {'o': hexc('#1e1f4a'), 'L': hexc('#8891f2'), 'B': hexc('#5865f2'), 'S': hexc('#3c45a5'),
        'd': hexc('#f2f3ff')}).resize((32, 32), Image.NEAREST)


def all_servers():
    """The four servers side by side, each at its own card's size: the selector in one picture."""
    pics = [bed16(), vanilla('iron_sword'), vanilla('experience_bottle'),
            Image.open(RESOURCES / 'pack' / 'assets' / 'coi' / 'textures' / 'item' / 'gui' / 'sigil_large' / 'fool.png').convert('RGBA')]
    gap = 5
    im = Image.new('RGBA', (sum(p.width for p in pics) + gap * (len(pics) - 1), 32))
    x = 0
    for p in pics:
        im.alpha_composite(p, (x, (32 - p.height) // 2))
        x += p.width + gap
    return im


def guide():
    return full_window(23, ((UMBER, vanilla('writable_book'), 'Rules', 11), (VELVET, bubble16(), 'Discord', 13),
                            (STEEL, vanilla('globe_banner_pattern'), 'Website', 17)),
                       (NIGHT, all_servers(), 'Servers', 29, 15))


# ---------------------------------------------------------------- tooltips: CoI's card frame, recoloured
TOOLTIPS = {  # name: (bright, mid, dark, background)
    'menu': ('#ecdfae', '#9c7a2a', '#4a3610', (18, 14, 30, 248)),
    'bedwars': ('#ef8a7a', '#8a2a36', '#45121f', (26, 10, 16, 248)),
    'duels': ('#9cc0ef', '#2f4d78', '#15253f', (10, 14, 26, 248)),
    'beta': ('#8fe3c9', '#22624a', '#0e3328', (6, 20, 16, 248)),
    'magic': ('#cdbbdb', '#736480', '#2f2836', (29, 25, 34, 248)),
}


def tooltip_styles():
    src = RESOURCES / 'pack' / 'assets' / 'coi' / 'textures' / 'gui' / 'sprites' / 'tooltip'
    frame = Image.open(src / 'card_fool_frame.png').convert('RGBA')
    shape = Image.open(src / 'card_fool_background.png').convert('RGBA').getchannel('A')
    out = pathlib.Path(PACK) / 'assets' / NS / 'textures' / 'gui' / 'sprites' / 'tooltip'
    out.mkdir(parents=True, exist_ok=True)
    coi = {(205, 187, 219): 0, (115, 100, 128): 1, (47, 40, 54): 2}
    for name, (bright, mid, dark, bg) in TOOLTIPS.items():
        cols = [hexc(bright), hexc(mid), hexc(dark)]
        im = frame.copy()
        px = im.load()
        for y in range(im.height):
            for x in range(im.width):
                k = coi.get(px[x, y][:3])
                if k is not None and px[x, y][3]:
                    px[x, y] = cols[k]
        im.save(out / f'{name}_frame.png')
        back = Image.new('RGBA', frame.size, bg)
        back.putalpha(Image.eval(shape, lambda a: bg[3] if a else 0))
        back.save(out / f'{name}_background.png')
        for part in ('frame', 'background'):
            (out / f'{name}_{part}.png.mcmeta').write_bytes((src / f'card_fool_{part}.png.mcmeta').read_bytes())


def tooltip_preview(scr, x, y, lines, style):
    """Draw a tooltip the way the client nine-slices a style (border 10, sprite drawn 12px around the text)."""
    f = font()
    w = max(f.width(t.split('|', 1)[-1]) for t in lines) - 1
    h = 8 + 10 * (len(lines) - 1) + (2 if len(lines) > 1 else 0)
    r = (x - 12, y - 12, w + 24, h + 24)
    d = pathlib.Path(PACK) / 'assets' / NS / 'textures' / 'gui' / 'sprites' / 'tooltip'
    for part in ('background', 'frame'):
        spr = Image.open(d / f'{style}_{part}.png').convert('RGBA')
        im = Image.new('RGBA', r[2:])
        b, sw, sh = 10, spr.width, spr.height
        for (sx0, sx1, dx0, dx1) in ((0, b, 0, b), (b, sw - b, b, r[2] - b), (sw - b, sw, r[2] - b, r[2])):
            for (sy0, sy1, dy0, dy1) in ((0, b, 0, b), (b, sh - b, b, r[3] - b), (sh - b, sh, r[3] - b, r[3])):
                if dx1 > dx0 and dy1 > dy0:
                    im.alpha_composite(spr.crop((sx0, sy0, sx1, sy1)).resize((dx1 - dx0, dy1 - dy0), Image.NEAREST), (dx0, dy0))
        scr.alpha_composite(im, r[:2])
    ty = y
    for i, t in enumerate(lines):
        col, _, s = t.rpartition('|')
        if s:
            f.draw(scr, x, ty, s, hexc(col), shadow=shaded(hexc(col), .25))
        ty += 12 if i == 0 else 10


def preview_selector(g, hover, lines, style, path):
    g.preview(str(path), {s: Image.new('RGBA', (16, 16)) for s in range(LOWER + 36)}, hover=hover)
    scr = Image.open(path).convert('RGBA')
    scr = scr.resize((scr.width // 3, scr.height // 3), Image.NEAREST)
    L, T = (480 - 176) // 2, (270 - image_h(ROWS)) // 2
    x, y, _, _ = slot_rect(hover, ROWS)
    tooltip_preview(scr, L + x + 18 + 12, T + y - 12 + 12, lines, style)
    scr.resize((scr.width * 3, scr.height * 3), Image.NEAREST).save(path)


def finish(g, b, text, name, items, hover, tooltip):
    g.brackets(b, GILT)
    sign(g, text)
    g.outline()
    geo = g.save(os.path.join(PACK, 'assets', NS, 'textures', 'gui', f'{name}.png'))
    print(g.glyph_yml(f'lobby_{name}', f'{NS}:gui/{name}'))
    print(f'  title: "<white>{g.title(f"lobby_{name}")}</white>"\n')
    PREVIEWS.mkdir(parents=True, exist_ok=True)
    print(g.preview(str(PREVIEWS / f'{name}.png'), items, hover=hover, tooltip=tooltip))
    return geo


write_item(NS, 'hotbar/guide', question(), pack=PACK)
write_item(NS, 'hotbar/selector', gamepad(), pack=PACK)
for key, rows in EYES.items():
    write_item(NS, f'hotbar/{key}', sprite(rows, {k: hexc(v) for k, v in EYE_COLOURS.items()}), pack=PACK)


tooltip_styles()
g, b = selector()
finish(g, b, 'Server Selector', 'selector', {}, None, None)
for hover, style, lines in ((13, 'duels', ['#9CC0EF|Duels', '#8A9BB8|One opponent, one verdict.', '#8A9BB8|Prove your skill in 1v1 combat.', '', '#7EC8E3|Click to play']),
                            (LOWER + 22, 'magic', ['#E0D0EC|Magic', '#A896C4|The survival world of Beyonders.', '#A896C4|Choose a pathway, climb the Sequences.', '', '#7EC8E3|Click to travel'])):
    preview_selector(g, hover, lines, style, PREVIEWS / f'selector_{style}.png')

g, b = guide()
finish(g, b, 'Server Guide', 'guide', {}, None, None)
preview_selector(g, LOWER + 22, ['#ECDFAE|Server Selector', '#C8B273|Magic, BedWars, Duels and Beta.', '', '#7EC8E3|Click to open'],
                 'menu', PREVIEWS / 'guide_servers.png')

PREVIEWS.mkdir(parents=True, exist_ok=True)
sheet = Image.new('RGBA', (4 * 18, 18), (60, 60, 60, 255))
for i, n in enumerate(('guide', 'selector', 'players_shown', 'players_hidden')):
    sheet.alpha_composite(Image.open(os.path.join(PACK, 'assets', NS, 'textures', 'item', 'hotbar', f'{n}.png')), (1 + 18 * i, 1))
sheet.resize((sheet.width * 8, sheet.height * 8), Image.NEAREST).save(PREVIEWS / 'hotbar.png')
