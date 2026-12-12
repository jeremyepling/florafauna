"""FloraFauna Field Garden layout. Plot origins are the northwest floor corners."""
import json
from pathlib import Path

WORLD = "FloraFauna Field Garden"
# Every template has an entrance at (2, 1, 0), facing its field guide at (2, 1, 1).
# Leave at least eight blocks between the intake anchor and any unrelated container.
PLOTS = {
    "recovery": (-17, -35, "Husk recovery"),
    "frenchie": (7, -35, "Frenchie pen"),
    "hammer": (-17, -67, "Hammer"),
    "tool_actions": (7, -67, "Tool actions"),
    "transport": (27, 6, "Mob transport"),
    "barrier": (27, -21, "Mob barrier"),
    "long_route": (56, 6, "Long route"),
    "barrier_pens": (56, -21, "Barrier pens"),
    "item_input": (-17, 22, "Item intake"),
    "pods": (7, 22, "Mining pods"),
    "anchor_bench": (-21, 54, "Anchor bench"),
    "iron_garden": (7, 54, "Iron garden"),
    "creeper_fear": (-38, 6, "Creeper pen"),
    "blaze_fear": (-38, -21, "Blaze pen"),
    "enderman_fear": (-68, -21, "Enderman pen"),
}
DIRECTIONS = [
    ("North", "Recovery", "cyan", ["recovery", "frenchie", "hammer", "tool_actions"]),
    ("East", "Transport", "orange", ["transport", "barrier", "long_route", "barrier_pens"]),
    ("South", "Storage", "lime", ["item_input", "pods", "anchor_bench", "iron_garden"]),
    ("West", "Creatures", "purple", ["creeper_fear", "blaze_fear", "enderman_fear"]),
]


def sign(x, z, lines, rotation=0):
    text = json.dumps(lines, ensure_ascii=False)
    side = '{messages:' + text + ',has_glowing_text:1b,color:"white"}'
    return f'setblock {x} 64 {z} spruce_sign[rotation={rotation}]{{front_text:{side},back_text:{side}}}'


def button(x, z, function):
    return [
        f'setblock {x} 64 {z} command_block{{Command:"execute as @p[distance=..5] run function garden:{function}",TrackOutput:0b}}',
        f'setblock {x} 65 {z} stone_button[face=floor]',
    ]


def paths():
    for direction, name, color, plots in DIRECTIONS:
        vertical = direction in ("North", "South")
        step = -1 if direction in ("North", "West") else 1
        end = {"North": 71, "South": 56, "East": 61, "West": 72}[direction]

        def point(distance, side):
            return (side, step * distance) if vertical else (step * distance, side)

        for side in (-1, 0, 1):
            x, z = point(11, side)
            u, w = point(end, side)
            surface = f"{color}_terracotta" if side == 0 else "tuff_bricks"
            yield f"fill {x} 63 {z} {u} 63 {w} {surface}"
        for dist in range(13, end, 8):
            x, z = point(dist, 0)
            yield f"setblock {x} 63 {z} sea_lantern"
            for side in [-2, 2]:
                x, z = point(dist, side)
                yield f"setblock {x} 64 {z} flowering_azalea"
        x, z = point(11, 2)
        yield sign(x, z, [direction.upper(), name, "Press button", "for first stop"], 0 if vertical else 4)
        x, z = point(11, 3)
        yield from button(x, z, plots[0])
        for key in plots:
            x, z, label = PLOTS[key]
            # Join each entrance to its avenue. Approach northern exhibits from the side.
            if vertical:
                yield f"fill 0 63 {z-2} {x+1 if x < 0 else x+3} 63 {z-1} mud_bricks"
                yield f"fill 0 64 {z-2} {x+1 if x < 0 else x+3} 64 {z-1} air"
            else:
                lane = x - 3 if z < 0 else x + 2
                yield f"fill {lane} 63 0 {lane+1} 63 {z-1} mud_bricks"
                yield f"fill {lane} 64 0 {lane+1} 64 {z-1} air"
                yield f"fill {lane} 63 {z-2} {x+3} 63 {z-1} mud_bricks"
            yield f"setblock {x+2} 63 {z-2} {color}_concrete"
            yield f"setblock {x+3} 63 {z-2} sea_lantern"
            yield sign(x, z-3, [label, "Guide ahead", "Button to", "return home"], 8)
            yield from button(x+1, z-3, "home")
            yield f"place template florafauna:plots/{key} {x} 63 {z}"


def handbook():
    pages = [
        "FIELD GARDEN\n\nStart in Creative. The button opposite this book opens a clickable list of stops and game modes.\n\nUse /function garden:home to return here.",
        "YOUR FIRST BOND\n\nSelect Survival first. Break a Bloom on the left. Eat one pollen. Use the second with an oak plank and white wool at the table. Place the cocoon and choose Bind.",
        "LIVING MACHINES\n\nUse bone meal on a Threadroot on the right. Pick up the extra root to unlock recipes. Find materials in the right barrel.\n\nTry pollen + dandelion to grow your own.",
        "FOUR WALKS\n\nCyan north\nRecovery and tools\n\nOrange east\nTransport and pens\n\nLime south\nStorage and mining\n\nPurple west\nCreature behavior",
        "TEST IN SURVIVAL\n\nKeep Inventory is off. Stow your gear first. Take only the items a guide asks for.\n\nAt the barrier, sneak and mine with a pickaxe to recover its filter.",
        "RETRY A ROUTE\n\nPause a linked input just after it captures a cow. Save and quit. Reopen and reconnect it to the same output. Look for one bonded cow. Keep the exit clear.",
    ]
    book = {"title": {"raw": "Garden walks"}, "author": "FloraFauna", "resolved": True,
            "pages": [{"raw": {"text": page}} for page in pages]}
    return ('setblock -2 64 4 lectern[facing=south,has_book=true]{Book:{id:"minecraft:written_book",'
            'count:1,components:{"minecraft:written_book_content":' + json.dumps(book) + '}}}')


def write_pack(world):
    pack = world / "datapacks/field_garden"
    functions = pack / "data/garden/function"
    functions.mkdir(parents=True)
    (pack / "pack.mcmeta").write_text(json.dumps({"pack": {
        "description": "Field Garden travel and playtest controls",
        "min_format": [101, 1], "max_format": [101, 1]}}), encoding="utf8")

    def function(name, commands):
        (functions / (name + ".mcfunction")).write_text("\n".join(commands) + "\n", encoding="utf8")

    function("home", ["execute in minecraft:overworld run tp @s 0.5 64 5.5 180 0"])
    for mode in ("creative", "survival"):
        function(mode, ["gamemode " + mode + " @s"])
    for key, (x, z, _) in PLOTS.items():
        function(key, [f"execute in minecraft:overworld run tp @s {x+2.5} 64 {z+0.5} 0 17"])
    # This menu and the physical buttons are available in a packaged client too.
    choices = [("home", "Return home"), ("survival", "Survival"), ("creative", "Creative")]
    choices += [(key, label) for key, (_, _, label) in PLOTS.items()]
    function("menu", ["tellraw @s " + json.dumps({
        "text": "[ " + label + " ]", "color": "aqua" if index % 2 else "green",
        "click_event": {"action": "run_command", "command": "/function garden:" + key}
    }) for index, (key, label) in enumerate(choices)])
    garden = Path(__file__).with_name("garden.mcfunction").read_text(encoding="utf8").splitlines()
    function("build", [
        "gamerule minecraft:respawn_radius 0", "gamerule minecraft:spawn_mobs false",
        "gamerule minecraft:advance_weather false", "gamerule minecraft:advance_time false",
        "gamerule minecraft:keep_inventory false", "gamerule minecraft:command_block_output false",
        "gamerule minecraft:mob_griefing false", "time set noon", "weather clear",
        "setworldspawn 0 64 5 180 0",
        # Clearing the paths can knock flowers into the nearby mining anchors.
        "gamerule minecraft:block_drops false", *paths(), *garden,
        "kill @e[type=minecraft:item]", "gamerule minecraft:block_drops true",
        # The old recovery structure references symbiote_stew. Supply today's pollen.
        "item replace block -13 64 -34 container.0 with florafauna:symbiotic_pollen 1",
        "item replace block -12 64 -30 container.18 with florafauna:symbiotic_pollen 64",
        *button(-3, 11, "survival"), sign(-2, 11, ["SURVIVAL", "Items drop", "on death", "<- button"], 8),
        *button(-3, -11, "creative"), sign(-2, -11, ["CREATIVE", "Build and fly", "Button", "to switch"], 0),
        handbook(), *button(2, 4, "menu"),
        sign(2, 5, ["TRAVEL MENU", "Press button", "Choose a stop", "or game mode"], 4),
        sign(-2, 5, ["START HERE", "Read the book", "Use Survival", "for flowers"], 12),
    ])
    return functions
