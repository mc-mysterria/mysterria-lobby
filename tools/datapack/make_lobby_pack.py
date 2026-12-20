"""Build the mysterria_lobby datapack: one dialog per pathway plus the guide's dialog. Usage: make_lobby_pack.py LANG_PROPERTIES OUT_ZIP"""
import json, math, os, sys, zipfile

# id, display name, colour, one-line theme
PATHWAYS = [
    ('fool', 'Fool', '#B9B2C8', 'Divination, marionettes and misdirection. A puppeteer who wins before the fight begins.'),
    ('error', 'Error', '#8FA8FF', 'Theft and deception. Steals abilities, fates and even time, then turns them on their owner.'),
    ('door', 'Door', '#C9A2FF', 'Doors, journeys and recorded spells. The fastest traveller, copying what it witnesses.'),
    ('visionary', 'Visionary', '#7FD8F0', 'Minds, hypnosis and the sea of the subconscious. Controls a fight by controlling heads.'),
    ('sun', 'Sun', '#FFD45A', 'Holy light, purification and blessings. The bane of the undead and the brightest support.'),
    ('tyrant', 'Tyrant', '#3FA7E0', 'Storms, lightning and the sea. Raw elemental destruction.'),
    ('tower', 'White Tower', '#EDEDED', 'Ratiocination, analysis and perfect recall. Learns and imitates what it understands.'),
    ('hanged', 'Hanged Man', '#B0614F', 'Shadows, flesh and forbidden secrets. Corruption that wears enemies down.'),
    ('darkness', 'Darkness', '#6B6FA8', 'Night, dreams and sleep. Hides in the dark and lays the world to rest.'),
    ('death', 'Death', '#9FB59A', 'The underworld, spirits and the dead. Commands corpses and walks between worlds.'),
    ('giant', 'Twilight Giant', '#F0A050', 'Weapons, armour and the light of dawn. The warrior who does not fall.'),
    ('priest', 'Priest', '#E0503C', 'War, fire and conspiracy. A hunter turned general who sets battlefields ablaze.'),
    ('demoness', 'Demoness', '#F08FC8', 'Charm, plague and calamity. Frost and despair for anyone who stands against her.'),
    ('fortune', 'Wheel of Fortune', '#5FD08A', 'Luck and fate. Bends the odds for allies and brings misfortune on foes.'),
    ('hermit', 'Hermit', '#A88CE0', 'Mysticism, symbols and hidden knowledge. Spells built from what others cannot see.'),
    ('paragon', 'Paragon', '#D98C4A', 'Invention and craft. Knowledge turned into devices and machines.'),
    ('mother', 'Mother', '#7CC46A', 'Planting, life and harvest. Grows, heals and makes nature fight.'),
    ('moon', 'Moon', '#C0283C', 'Potions, blood and the crimson moon. A hunter that thrives at night.'),
    ('abyss', 'Abyss', '#A8202A', 'Desire, curses and corruption. A devil that feeds on the darkness in others.'),
    ('chained', 'Chained', '#9A9A9A', 'Curses, transformation and restraint. Becomes the monster it keeps in chains.'),
    ('emperor', 'Black Emperor', '#5A5A6E', 'Laws, loopholes and order. Twists the rules and bribes power itself.'),
    ('justiciar', 'Justiciar', '#F0E6B4', 'Order, judgement and prohibition. Lays down laws enemies must obey.'),
]
GREY, GOLD = '#9A93AB', '#E8C873'


def lang(path):
    out = {}
    for line in open(path, encoding='utf-8'):
        if '=' in line and not line.startswith('#'):
            k, v = line.rstrip('\n').split('=', 1)
            out[k] = v.replace('\\:', ':')
    return out


def pathway_dialog(pid, name, colour, theme, seqs):
    ladder = []
    for n in range(9, -1, -1):
        ladder += [{'text': f'{n}  ', 'color': GREY}, {'text': seqs[n], 'color': colour if n == 0 else 'white'}]
        if n:
            ladder.append({'text': '\n'})
    return {
        'type': 'minecraft:notice',
        'title': {'text': f'{name} Pathway', 'color': colour, 'bold': True},
        'body': [
            {'type': 'minecraft:item', 'item': {'id': 'minecraft:paper', 'components': {'minecraft:item_model': f'circleofimagination:{pid}/uniqueness'}},
             'show_decoration': False, 'show_tooltip': False, 'width': 32, 'height': 32},
            {'type': 'minecraft:plain_message', 'width': 280, 'contents': {'text': theme, 'color': 'white'}},
            {'type': 'minecraft:plain_message', 'width': 280, 'contents': [{'text': 'Sequences\n', 'color': GOLD}] + ladder},
            {'type': 'minecraft:plain_message', 'width': 280,
             'contents': {'text': 'Every Beyonder starts at Sequence 9. Choose your pathway on Main.', 'color': GREY, 'italic': True}},
        ],
        'action': {'label': {'text': 'Close'}},
        'pause': False,
        'can_close_with_escape': True,
    }


GUIDE = {
    'type': 'minecraft:notice',
    'title': {'text': 'Welcome to Mysterria', 'color': GOLD, 'bold': True},
    'body': [
        {'type': 'minecraft:plain_message', 'width': 300, 'contents': [
            {'text': 'Play: ', 'color': GOLD}, {'text': 'the star in your hotbar opens the server selector.\n\n', 'color': 'white'},
            {'text': 'Explore: ', 'color': GOLD}, {'text': 'you can fly here. The islands above hold the 22 pathways; ', 'color': 'white'},
            {'text': 'click a Beyonder to learn about theirs.\n\n', 'color': 'white'},
            {'text': 'Rules and links: ', 'color': GOLD}, {'text': 'the book in your hotbar.', 'color': 'white'},
        ]},
    ],
    'action': {'label': {'text': 'Close'}},
    'pause': False,
    'can_close_with_escape': True,
}


SPIN_TICKS = 40
RING_CENTRE, RING_RADIUS, RING_Y = (0.5, 0.5), 10, 17.0  # above spawn, under the Abyss/Chained island


def place_artifacts():
    lines = ['kill @e[type=item_display,tag=lobby_artifact]']
    for i, (pid, *_rest) in enumerate(PATHWAYS):
        a = 2 * math.pi * i / len(PATHWAYS)
        x = round(RING_CENTRE[0] + RING_RADIUS * math.cos(a), 2)
        z = round(RING_CENTRE[1] + RING_RADIUS * math.sin(a), 2)
        nbt = ('{Tags:["lobby_artifact"],teleport_duration:%d,billboard:"fixed",brightness:{sky:15,block:15},Rotation:[%d.0f,0.0f],'
               'transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[1.6f,1.6f,1.6f]},'
               'item:{id:"minecraft:paper",count:1,components:{"minecraft:item_model":"circleofimagination:%s/uniqueness"}}}') % (
            SPIN_TICKS, (i * 37) % 360, pid)
        lines.append(f'summon item_display {x} {RING_Y} {z} {nbt}')
    return '\n'.join(lines) + '\n'


def hunt_kit():
    heads = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'hunt_heads.json')))
    lines = []
    for pid, name, colour, _ in PATHWAYS:
        lines.append('give @s player_head[profile={properties:[{name:"textures",value:"%s"}]},item_name={text:"%s Characteristic",color:"%s"}]'
                     % (heads[pid], name, colour))
    return '\n'.join(lines) + '\n'


def main(lang_path, out_zip):
    words = lang(lang_path)
    with zipfile.ZipFile(out_zip, 'w', zipfile.ZIP_DEFLATED) as z:
        z.writestr('pack.mcmeta', json.dumps({'pack': {'min_format': [129, 0], 'max_format': [129, 0],
                                                       'description': 'Mysterria lobby: pathway and guide dialogs'}}, indent=2))
        for pid, name, colour, theme in PATHWAYS:
            seqs = {n: words[f'{pid}.sequences.{n}'] for n in range(10)}
            z.writestr(f'data/mysterria/dialog/pathway/{pid}.json', json.dumps(pathway_dialog(pid, name, colour, theme, seqs), indent=2, ensure_ascii=False))
        z.writestr('data/mysterria/dialog/guide.json', json.dumps(GUIDE, indent=2, ensure_ascii=False))
        z.writestr('data/mysterria/function/artifacts/place.mcfunction', place_artifacts())
        # each turn is a 90 degree teleport the client smooths over teleport_duration ticks
        z.writestr('data/mysterria/function/artifacts/spin.mcfunction',
                   f'execute as @e[type=item_display,tag=lobby_artifact] at @s run tp @s ~ ~ ~ ~90 ~\n'
                   f'schedule function mysterria:artifacts/spin {SPIN_TICKS}t replace\n')
        z.writestr('data/mysterria/function/load.mcfunction', f'schedule function mysterria:artifacts/spin {SPIN_TICKS}t replace\n')
        z.writestr('data/minecraft/tags/function/load.json', json.dumps({'values': ['mysterria:load']}))
        z.writestr('data/mysterria/function/hunt/kit.mcfunction', hunt_kit())
    assert len(PATHWAYS) == 22
    print('wrote', out_zip, len(PATHWAYS) + 1, 'dialogs')


if __name__ == '__main__':
    main(*sys.argv[1:])
