"""The lobby's menus: a light grey board with a name plate (after a vanilla-style teleport menu) and dark-rimmed
picture cards: a small scene (sky gradient over a strip of a vanilla block texture), the picture, and a light name band
as wide as the card along its bottom edge; the big card carries its name in big type instead. Both menus are full
windows: three 3x3 cards on the chest rows, one 9x4 card over the player inventory, which the plugin empties while
the menu is open. Esc closes.

Server Selector: Magic (CoI's Fool sigil) on top as the main mode; BedWars, Duels, Beta below. Server Guide: Rules, Discord, Website; Servers below.
Packs (/packs, opened by mysterria-transitions): Base and Sharp side by side, the same effect at the detail each one has.
Pictures are vanilla item textures at 2x and the Fool sigil, plus a 16px bed and speech bubble drawn here in the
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
VELVET = ramp('#0b0714', '#1c1033', '#2e1a52', '#432870', '#5f3c96', '#8462bf')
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


# ---------------------------------------------------------------- banners: light board, one wide banner per row pair
LIGHT = ramp('#1e1e1e', '#555555', '#8b8b8b', '#c6c6c6', '#dbdbdb', '#ffffff')
DARK_TEXT = hexc('#3f3f3f')
ROWS = 3
LOWER = 9 * ROWS  # first slot of the player-inventory area in guis/*.yml


def tile(name, w, h):
    """A vanilla block texture tiled over w x h, starting at its top row."""
    t = jar_image(f'assets/minecraft/textures/block/{name}.png').convert('RGBA').crop((0, 0, 16, 16))
    if name == 'grass_block_top':  # grey in the jar: the game tints it by biome; this is the plains green
        t = Image.eval(t.convert('RGB'), lambda v: v).convert('RGBA')
        px = t.load()
        for y in range(16):
            for x in range(16):
                r, g_, b_, a = px[x, y]
                px[x, y] = (r * 0x7c // 255, g_ * 0xbd // 255, b_ * 0x6b // 255, a)
    im = Image.new('RGBA', (w, h))
    for x in range(0, w, 16):
        for y in range(0, h, 16):
            im.alpha_composite(t, (x, y))
    return im


def sky(w, h, top, bottom, seed, stars=0):
    """A vertical gradient in four dithered bands, optionally with stars."""
    import random
    rng = random.Random(seed)
    im = Image.new('RGBA', (w, h))
    tones = [lerp(hexc(top), hexc(bottom), i / 3) for i in range(4)]
    for y in range(h):
        t = y / max(1, h - 1) * 3
        i = min(3, int(t))
        for x in range(w):
            k = i + 1 if i < 3 and t - i > .5 and (x + y) % 2 else i
            im.putpixel((x, y), tones[k])
    for _ in range(stars):
        im.putpixel((rng.randrange(w), rng.randrange(h * 2 // 3)), (255, 255, 255, 255) if rng.random() < .3 else tones[0][:3] + (255,) if False else lerp(tones[0], (255, 255, 255, 255), .6))
    return im


def rivet(g, x, y):
    g.rect((x, y, 2, 2), LIGHT[L])
    g.px(x, y, LIGHT[H])
    g.px(x + 1, y + 1, LIGHT[S])


def scene(top, bottom, ground, seed, stars=0, ground_h=6):
    def draw(w, h):
        im = sky(w, h, top, bottom, seed, stars)
        if ground:
            im.alpha_composite(tile(ground, w, ground_h), (0, h - ground_h))
            im.paste((0, 0, 0, 255), (0, h - ground_h - 1, w, h - ground_h))
            Image.Image.paste(im, lerp(tile(ground, 1, 1).getpixel((0, 0)), (0, 0, 0, 255), .55), (0, h - ground_h - 1, w, h - ground_h))
        return im
    return draw


def plate(g, text):
    """The light name plate over the board's top edge, dark caps like a vanilla title."""
    w = font().width(text) + 22
    r = (88 - w // 2, -16, w, 15)
    g.box(r, LIGHT, 'flat')
    for rx in (r[0] + 4, r[0] + w - 6):
        rivet(g, rx, r[1] + 6)
    g.text(88 - (font().width(text) - 1) // 2, r[1] + 4, text, DARK_TEXT)


def fool_sigil():
    """The Fool sigil at its native 32px: a 2-row banner has 32px of picture height."""
    return Image.open(RESOURCES / 'pack' / 'assets' / 'coi' / 'textures' / 'item' / 'gui' / 'sigil_large' / 'fool.png').convert('RGBA')


def label_image(text, scale):
    """A name in big type: the game font at `scale`, glyphs set 1px tighter, white to light grey, dark outline and
    a soft shadow -- the teleport-menu banner look."""
    f = font()
    im = Image.new('RGBA', (f.width(text) * scale + 4, 10 * scale))
    x = 2
    for ch in text:
        g1 = Image.new('RGBA', (f.width(ch) + 1, 10))
        adv = f.draw(g1, 0, 1, ch, (255, 255, 255, 255))
        im.alpha_composite(g1.resize((g1.width * scale, 10 * scale), Image.NEAREST), (x, 0))
        x += adv * scale - 1
    px = im.load()
    for y in range(im.height):
        c = lerp((255, 255, 255, 255), hexc('#d6d0dc'), y / (im.height - 1))
        for x_ in range(im.width):
            if px[x_, y][3]:
                px[x_, y] = c
    im = outlined(im.crop(im.getbbox()), (30, 24, 36, 255))
    out = Image.new('RGBA', (im.width + 1, im.height + 1))
    shadow = Image.new('RGBA', im.size, (0, 0, 0, 255))
    shadow.putalpha(Image.eval(im.getchannel('A'), lambda a: 255 if a else 0))
    out.alpha_composite(shadow, (1, 1))
    out.alpha_composite(im, (0, 0))
    return out


def card(g, rect, scene, picture, text, lift=6):
    """A dark-rimmed card over rect: its scene with the picture centred above the ground strip, and a light name band
    as wide as the card along its bottom edge, so every card's label is the same size."""
    x, y, w, h = rect
    band = (x, y + h - 9, w, 14)
    g.shade((x + 1, band[1] + band[3], w - 1, 1), .6)
    g.rect(rect, LIGHT[O])
    iw, ih = w - 2, band[1] - y - 1
    art = scene(iw, ih)
    art.alpha_composite(picture, ((iw - picture.width) // 2, (ih - lift - picture.height) // 2))
    g.paste(art, x + 1, y + 1)
    g.rect((x + 1, y + 1, iw, 1), lerp(art.getpixel((0, 0)), (255, 255, 255, 255), .35))
    for rx, ry in ((x + 2, y + 2), (x + w - 4, y + 2)):
        rivet(g, rx, ry)
    g.box(band, LIGHT, 'flat')
    g.text(x + w // 2 - (font().width(text) - 1) // 2, band[1] + 3, text, DARK_TEXT)


def big_card(g, rect, scene, left, right, text, bleed):
    """The wide card: `left` and `right` at its ends (cut by the rim when bleed > 0, inset when < 0) and the name in
    the middle in the biggest type that fits between them."""
    x, y, w, h = rect
    g.shade((x + 1, y + h, w - 1, 1), .6)
    g.rect(rect, LIGHT[O])
    iw, ih = w - 2, h - 2
    art = scene(iw, ih)
    art.alpha_composite(left, (-bleed, (ih - left.height) // 2))
    art.alpha_composite(right, (iw - right.width + bleed, (ih - right.height) // 2))
    room = iw - (left.width - bleed) - (right.width - bleed) - 4
    lab = next(l for l in (label_image(text, s_) for s_ in (3, 2, 1)) if l.width <= room)
    art.alpha_composite(lab, ((iw - lab.width) // 2, (ih - lab.height) // 2))
    g.paste(art, x + 1, y + 1)
    g.rect((x + 1, y + 1, iw, 1), lerp(art.getpixel((iw // 2, 0)), (255, 255, 255, 255), .35))
    for rx, ry in ((x + 2, y + 2), (x + w - 4, y + 2), (x + 2, y + h - 4), (x + w - 4, y + h - 4)):
        rivet(g, rx, ry)


def row_card(g, rect, scene, pics, text, gap=6):
    """The wide card with several pictures in a row along the top and the name in big type below them."""
    x, y, w, h = rect
    g.shade((x + 1, y + h, w - 1, 1), .6)
    g.rect(rect, LIGHT[O])
    iw, ih = w - 2, h - 2
    art = scene(iw, ih)
    px = (iw - sum(p.width for p in pics) - gap * (len(pics) - 1)) // 2
    for p in pics:
        art.alpha_composite(p, (px, 6 + (32 - p.height) // 2))
        px += p.width + gap
    lab = next(l for l in (label_image(text, s_) for s_ in (3, 2, 1)) if l.width <= iw - 12)
    art.alpha_composite(lab, ((iw - lab.width) // 2, 42 + (ih - 6 - 42 - lab.height) // 2))
    g.paste(art, x + 1, y + 1)
    g.rect((x + 1, y + 1, iw, 1), lerp(art.getpixel((iw // 2, 0)), (255, 255, 255, 255), .35))
    for rx, ry in ((x + 2, y + 2), (x + w - 4, y + 2), (x + 2, y + h - 4), (x + w - 4, y + h - 4)):
        rivet(g, rx, ry)


def board(seed, title, cards, big, big_on_top=False):
    """Three 3x3 cards on the chest rows, one 9x4 card over the player inventory, on a light board; big_on_top swaps
    them: the 9x4 card over the chest rows and the first lower row, the 3x3 cards over the rest and the hotbar."""
    g = Gui(rows=ROWS, seed=seed)
    x, y, w, h = full_board(ROWS)
    b = (x, y, w, h)
    g.box(b, LIGHT, 'flat')
    for rx, ry in ((b[0] + 3, b[1] + 3), (b[0] + b[2] - 5, b[1] + 3), (b[0] + 3, b[1] + b[3] - 5), (b[0] + b[2] - 5, b[1] + b[3] - 5)):
        rivet(g, rx, ry)
    small, wide = (LOWER + 9, 0) if big_on_top else (0, LOWER)
    for top, args in zip((0, 3, 6), cards):
        card(g, block(small + top, 3, 3, ROWS), *args)
    (row_card if isinstance(big[1], list) else big_card)(g, block(wide, 9, 4, ROWS), *big)
    plate(g, title)
    return g, b


def selector():
    return board(19, 'SERVER SELECTOR', (
        (scene('#5a1c22', '#d8664f', 'red_wool', 3, ground_h=5), bed16(), 'BedWars'),
        (scene('#1c2c48', '#6f8fbf', 'stone_bricks', 5), vanilla('iron_sword'), 'Duels'),
        (scene('#0f3d36', '#4fae94', 'prismarine_bricks', 7), vanilla('experience_bottle'), 'Beta'),
    ), (scene('#2a1f45', '#7c62a8', 'amethyst_block', 31, stars=40), x2(fool_sigil()), x2(fool_sigil()).transpose(Image.FLIP_LEFT_RIGHT), 'MAGIC', 34), big_on_top=True)


def guide():
    return board(23, 'SERVER GUIDE', (
        (scene('#3a2616', '#a87a4a', 'bookshelf', 11, ground_h=8), vanilla('writable_book'), 'Rules'),
        (scene('#2a2f78', '#7d86e8', None, 13, stars=10), bubble16(), 'Discord'),
        (scene('#1f4f8a', '#8cc4ef', 'grass_block_top', 17, ground_h=5), vanilla('globe_banner_pattern'), 'Website'),
    ), (scene('#1c2c48', '#6f8fbf', 'stone_bricks', 29, stars=20), [bed16(), vanilla('iron_sword'), vanilla('experience_bottle'), fool_sigil()], 'SERVERS'))


def tall_card(g, rect, scene, picture, text, lines):
    """A card over a whole column of the window: picture on top, the name in big type and a few words below it."""
    x, y, w, h = rect
    g.shade((x + 1, y + h, w - 1, 1), .6)
    g.rect(rect, LIGHT[O])
    iw, ih = w - 2, h - 2
    art = scene(iw, ih)
    art.alpha_composite(picture, ((iw - picture.width) // 2, 5))
    lab = label_image(text, 2)
    art.alpha_composite(lab, ((iw - lab.width) // 2, 74))
    for i, line in enumerate(lines):
        font().draw(art, (iw - font().width(line) + 1) // 2, 97 + 10 * i, line, (255, 255, 255, 255), shadow=(30, 24, 36, 255))
    g.paste(art, x + 1, y + 1)
    g.rect((x + 1, y + 1, iw, 1), lerp(art.getpixel((iw // 2, 0)), (255, 255, 255, 255), .35))
    for rx, ry in ((x + 2, y + 2), (x + w - 4, y + 2), (x + 2, y + h - 4), (x + w - 4, y + h - 4)):
        rivet(g, rx, ry)


def packs():
    g = Gui(rows=ROWS, seed=37)
    x, y, w, h = full_board(ROWS)
    g.box((x, y, w, h), LIGHT, 'flat')
    for rx, ry in ((x + 3, y + 3), (x + w - 5, y + 3), (x + 3, y + h - 5), (x + w - 5, y + h - 5)):
        rivet(g, rx, ry)
    circle = Image.open(RESOURCES / 'pack/external_packs/MysterriaSwords/assets/swordsproto/textures/item/fx_circle_violet.png').convert('RGBA')
    fine = circle.resize((64, 64), Image.BOX)
    tall_card(g, block(0, 4, 7, ROWS), scene('#1c2c48', '#6f8fbf', 'stone_bricks', 5), x2(fine.resize((32, 32), Image.BOX)), 'BASE',
              ('Lighter and', 'a bit softer'))
    tall_card(g, block(5, 4, 7, ROWS), scene('#2a1f45', '#7c62a8', 'amethyst_block', 31, stars=40), fine, 'SHARP',
              ('Full detail,', 'strong PCs'))
    plate(g, 'CHOOSE YOUR PACK')
    return g


def x2(im):
    return im.resize((im.width * 2, im.height * 2), Image.NEAREST)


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


def finish(g, name):
    g.outline()
    geo = g.save(os.path.join(PACK, 'assets', NS, 'textures', 'gui', f'{name}.png'))
    print(g.glyph_yml(f'lobby_{name}', f'{NS}:gui/{name}'))
    print(f'  title: "<white>{g.title(f"lobby_{name}")}</white>"\n')
    PREVIEWS.mkdir(parents=True, exist_ok=True)
    return geo


write_item(NS, 'hotbar/guide', question(), pack=PACK)
write_item(NS, 'hotbar/selector', gamepad(), pack=PACK)
for key, rows in EYES.items():
    write_item(NS, f'hotbar/{key}', sprite(rows, {k: hexc(v) for k, v in EYE_COLOURS.items()}), pack=PACK)


tooltip_styles()
g, b = selector()
finish(g, 'selector')
preview_selector(g, 13, ['#E0D0EC|Magic', '#A896C4|The world of Beyonders.', '#A896C4|Climb the Sequences.', '', '#7EC8E3|Click to travel'],
                 'magic', PREVIEWS / 'selector_magic.png')
preview_selector(g, LOWER + 22, ['#9CC0EF|Duels', '#8A9BB8|One on one.', '#8A9BB8|Prove your skill.', '', '#7EC8E3|Click to play'],
                 'duels', PREVIEWS / 'selector_duels.png')

g, b = guide()
finish(g, 'guide')
preview_selector(g, LOWER + 22, ['#ECDFAE|Servers', '#C8B273|Magic, BedWars,', '#C8B273|Duels and Beta.', '', '#7EC8E3|Click to choose'],
                 'menu', PREVIEWS / 'guide_servers.png')

g = packs()
finish(g, 'packs')
preview_selector(g, 2, ['#9CC0EF|Base', '#8A9BB8|Every effect, a little softer.', '#8A9BB8|Needs much less graphics memory.', '', '#80FF80|You use this one'],
                 'duels', PREVIEWS / 'packs_base.png')
preview_selector(g, LOWER + 6, ['#E0D0EC|Sharp', '#A896C4|Every effect in full detail.', '#A896C4|For a good graphics card.', '', '#7EC8E3|Click to use Sharp'],
                 'magic', PREVIEWS / 'packs_sharp.png')

PREVIEWS.mkdir(parents=True, exist_ok=True)
sheet = Image.new('RGBA', (4 * 18, 18), (60, 60, 60, 255))
for i, n in enumerate(('guide', 'selector', 'players_shown', 'players_hidden')):
    sheet.alpha_composite(Image.open(os.path.join(PACK, 'assets', NS, 'textures', 'item', 'hotbar', f'{n}.png')), (1 + 18 * i, 1))
sheet.resize((sheet.width * 8, sheet.height * 8), Image.NEAREST).save(PREVIEWS / 'hotbar.png')
