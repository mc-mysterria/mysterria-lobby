"""The lobby's menus: a night-indigo board in an amethyst frame with gilt corners, a brass sign above it with the
menu's name, three 3x3 picture cards on rows 0-2 and a rail with one socket for Back/Close on row 3.

Writes the backgrounds, the hotbar and button icons into mysterria-resources (MYSTERRIA_RESOURCES overrides
the sibling checkout) and prints the glyph entries and title strings for guis/*.yml. Previews go to %TEMP%/lobby-gui.
The lobby is English-only, so card labels and sign text are baked into the art.
"""
import glob, os, pathlib, sys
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
ROWS = 4
CARDS = (0, 3, 6)
EXIT = 31


def art(name):
    return Image.open(ROOT / 'tools' / 'gui' / 'art' / f'{name}.png').convert('RGBA')


def crop(name, cx, cy, w=48, h=48):
    """A w x h window of a library scene centred on (cx, cy) of the source."""
    im = art(name)
    x, y = max(0, min(im.width - w, cx - w // 2)), max(0, min(im.height - h, cy - h // 2))
    return im.crop((x, y, x + w, y + h))


def card(g, top, picture, label):
    x, y, _, _ = cell(top)
    r = (x + 1, y + 1, 52, 52)
    g.shade((r[0] + 1, r[1] + 52, 51, 1), .55)
    g.box(r, GILT, 'flat')
    g.paste(picture, x + 3, y + 3)
    g.shade((x + 3, y + 3, 48, 1), .7)
    w = font().width(label) + 7
    badge = (x + 1 + (52 - w) // 2, y + 40, w, 11)
    g.shade((badge[0] + 1, badge[1] + 11, w - 2, 1), .5)
    g.box(badge, VELVET, 'flat')
    g.text(badge[0] + 4, badge[1] + 2, label, TEXT, shadow=VELVET[O])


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


def window(text, cards):
    g = Gui(rows=ROWS, seed=19)
    board = (-6, -1, 188, 23 + 18 * ROWS)
    inner = g.frame(board, VELVET, 'flat', t=6, speckle=.06)
    g.panel(inner, NIGHT, 'night')
    for top, (picture, label) in zip(CARDS, cards):
        card(g, top, picture, label)
    y = 17 + 18 * (ROWS - 1)
    g.box((5, y + 1, 166, 18), VELVET, 'flat', speckle=.05)
    g.box(cell(EXIT), GILT, 'flat', raised=False)
    g.well(grow(cell(EXIT), -2), NIGHT)
    g.brackets(board, GILT)
    sign(g, text)
    g.outline()
    return g


def finish(g, name, items, hover, tooltip):
    geo = g.save(os.path.join(PACK, 'assets', NS, 'textures', 'gui', f'{name}.png'))
    print(g.glyph_yml(f'lobby_{name}', f'{NS}:gui/{name}'))
    print(f'  title: "{g.title(f"lobby_{name}")}"\n')
    PREVIEWS.mkdir(parents=True, exist_ok=True)
    print(g.preview(str(PREVIEWS / f'{name}.png'), items, hover=hover, tooltip=tooltip))
    return geo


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


def pixel_map(rows):
    im = Image.new('RGBA', (16, 16))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c in EYE_COLOURS:
                im.putpixel((x, y), tuple(int(EYE_COLOURS[c][i:i + 2], 16) for i in (1, 3, 5)) + (255,))
    return im


back = write_item(NS, 'gui/back', item_icon('back', GILT), pack=PACK)
close = write_item(NS, 'gui/close', item_icon('close', GILT), pack=PACK)
write_item(NS, 'hotbar/selector', art('compass_rose'), pack=PACK)
write_item(NS, 'hotbar/guide', art('emp_enchant'), pack=PACK)
for key, rows in EYES.items():
    write_item(NS, f'hotbar/{key}', pixel_map(rows), pack=PACK)

blank = Image.new('RGBA', (16, 16))
selector = window('Server Selector', [(crop('fool', 48, 30), 'Mysteries'),
                                      (crop('giant', 48, 34), 'BedWars'),
                                      (crop('justiciar', 48, 30), 'Duels')])
finish(selector, 'selector', {**{s: blank for s in range(27)}, EXIT: item_icon('back', GILT)}, 13,
       ['#C0A8E0|Mythical BedWars', '#9370BB|A random pathway, a bed to defend.', '', '#7EC8E3|Click to play'])

guide = window('Server Guide', [(crop('visionary', 48, 40), 'Rules'),
                                (crop('fortune_table', 96, 34), 'Discord'),
                                (crop('door', 48, 26), 'Servers')])
finish(guide, 'guide', {**{s: blank for s in range(27)}, EXIT: item_icon('close', GILT)}, 31,
       ['#C0A8E0|Close'])
