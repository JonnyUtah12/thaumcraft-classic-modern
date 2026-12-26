#!/usr/bin/env python3
"""Replay the original procedural village pieces into .nbt structure templates
(TC-M5-05c-fu1-impl, t_eba4ae68, ROUTE A per the fu1 ruling comment 842).

Parses the literal-coordinate setBlock calls of the decompiled
ComponentWizardTower / ComponentBankerHome generate methods and emits
src/main/resources/data/thaumcraft/structure/village/{wizard_tower,
banker_home}.nbt. Loops, random-metadata rolls and the two-variant branch
are the hand-ported tail (same split as scripts/extract_mound_structure.py:
the table is parsed, the tail is cited and fixed to one canonical roll).

Canonical choices for the original's per-placement randomness (BD-176):
  * banker isTallHouse=true  -> ceiling log fill at y=4 (the true branch);
  * banker tablePosition=1   -> cobblestone_wall + stone_pressure_plate at x=1;
  * tower ladder meta var4   -> facing=west (mounted on the east wall x=5);
  * tower trapdoor meta var4 -> facing=north half=bottom (closed floor hatch);
  * step metas (random 0..2) -> facing=south (rise toward the door);
  * conditional torches outside the bb and the y=-1 foundation fills
    (outside the bb -> no-ops) are not representable in a template: skipped.

Modern additions the original could not have (BD-176): a building_entrance
jigsaw block in front of each door (the jigsaw connection contract), the
embedded profession villager (the func_74888_b hook's successor), the
banker bb widened 1 in z for the jigsaw cell, and the tower chest's
LootTable tag pointing at thaumcraft:chests/wizard_tower.

Usage: python3 scripts/extract_village_house_templates.py [reference-decompiled-world-dir]
"""
import gzip
import io
import re
import struct
import sys
from pathlib import Path

WORLD = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(
    "../reference/decompiled/thaumcraft/thaumcraft/common/lib/world")
OUT = Path("src/main/resources/data/thaumcraft/structure/village")

DATA_VERSION = 3955  # measured from a shipped 1.21.1 village template

# SRG field -> modern blockstate. Meta semantics per reference/mcp-mappings/
# fields_1.7.10_mcp_stable_11.csv + the mound script's enumFacing convention
# (stairs 0 east, 1 west, 2 south, 3 north; ladder 0 north, 1 south, 2 west,
# 3 east; door EnumFacing.getHorizontal 0 south, 1 west, 2 north, 3 east).
def _stairs(meta):
    return f"minecraft:cobblestone_stairs[facing={('east','west','south','north')[meta]},half=bottom,shape=straight,waterlogged=false]"

def _ladder(meta):
    return f"minecraft:ladder[facing={('north','south','west','east')[meta]},waterlogged=false]"

FIELDS = {
    "field_150350_a": lambda m: "minecraft:air",
    "field_150344_f": lambda m: "minecraft:oak_planks",
    "field_150346_d": lambda m: "minecraft:dirt",
    "field_150347_e": lambda m: "minecraft:mossy_cobblestone" if m == 3 else "minecraft:cobblestone",
    "field_150364_r": lambda m: "minecraft:oak_log[axis=y]",
    "field_150410_aZ": lambda m: "minecraft:glass_pane",
    "field_150411_aY": lambda m: "minecraft:iron_bars",
    "field_150415_aT": lambda m: "minecraft:oak_trapdoor[facing=north,half=bottom,open=false,waterlogged=false]",
    "field_150426_aN": lambda m: "minecraft:glowstone",
    "field_150446_ar": _stairs,
    "field_150456_au": lambda m: "minecraft:stone_pressure_plate",
    "field_150463_bK": lambda m: "minecraft:cobblestone_wall[east=none,north=none,south=none,up=true,waterlogged=false,west=none]",
    "field_150466_ao": lambda m: "minecraft:oak_door[facing=south,half=lower,hinge=left,open=false]",
    "field_150468_ap": _ladder,
}

FILL = re.compile(
    r"func_151549_a\([^,]+, [^,]+, (\d+), (\d+), (\d+), (\d+), (\d+), (\d+), "
    r"Blocks\.(field_\w+), Blocks\.field_\w+, false\);")
SINGLE = re.compile(
    r"func_151550_a\([^,]+, Blocks\.(field_\w+), (\d+), (\d+), (\d+), (\d+), [^)]+\);")


def parse_calls(src, skip):
    """(x1,y1,z1,x2,y2,z2,state) fills + (x,y,z,state) singles in source order."""
    out = []
    for m in FILL.finditer(src):
        x1, y1, z1, x2, y2, z2 = map(int, m.groups()[:6])
        field = m.group(7)
        if any(s(x1, y1, z1, x2, y2, z2, field) for s in skip):
            continue
        out.append(("fill", x1, y1, z1, x2, y2, z2, FIELDS[field](0)))
    for m in SINGLE.finditer(src):
        field, meta, x, y, z = m.group(1), int(m.group(2)), *map(int, m.groups()[2:6])
        out.append(("set", x, y, z, FIELDS[field](meta)))
    return out


def apply(entries, grid, bb):
    def put(x, y, z, state):
        x1, y1, z1, x2, y2, z2 = bb
        if x1 <= x <= x2 and y1 <= y <= y2 and z1 <= z <= z2:
            grid[(x, y, z)] = state  # later writes win, like the original
    for e in entries:
        if e[0] == "set":
            _, x, y, z, st = e
            put(x, y, z, st)
        else:
            _, x1, y1, z1, x2, y2, z2, st = e
            for y in range(y1, y2 + 1):
                for x in range(x1, x2 + 1):
                    for z in range(z1, z2 + 1):
                        put(x, y, z, st)


def jigsaw(name, target, final_state):
    return ("jigsaw", {"name": name, "target": target, "pool": "minecraft:empty",
                       "joint": "aligned", "final_state": final_state,
                       "id": "minecraft:jigsaw"})


def villager(profession):
    return ("entity", {"id": "minecraft:villager",
                       "VillagerData": {"profession": profession,
                                        "type": "minecraft:plains", "level": 1},
                       "Motion": [0.0, 0.0, 0.0], "OnGround": 1})


def build_tower():
    src = (WORLD / "ComponentWizardTower.java").read_text()
    bb = (0, 0, 0, 5, 12, 5)  # func_78889_a(..., 5, 12, 5) inclusive
    grid = {}
    apply(parse_calls(src, skip=[lambda *a: a[6] == "field_150446_ar"]), grid, bb)
    # --- hand-ported tail (each entry cited) ---
    tail = []
    for y in range(1, 10):  # ladder column: var4 roll fixed west (ComponentWizardTower.java:96-99)
        tail.append(("set", 4, y, 3, FIELDS["field_150468_ap"](2)))
    tail.append(("set", 4, 10, 3, FIELDS["field_150415_aT"](0)))   # trapdoor :101 var4 roll fixed
    tail.append(("set", 3, 1, 1, FIELDS["field_150466_ao"](0)))    # door :112 meta 0
    for x in range(0, 5):                 # y=12 air clear :118-123 (var6 0..4; var5 clipped to 0..5)
        for z in range(0, 6):
            tail.append(("set", x, 12, z, "minecraft:air"))
    apply(tail, grid, bb)
    # loot chest :105-106 (4-9 items, towerChestContents -> thaumcraft:chests/wizard_tower)
    grid[(2, 6, 2)] = ("chest", {})
    # the conditional step at (3,0,0) :107-109 becomes the modern entrance jigsaw
    grid[(3, 0, 0)] = jigsaw("minecraft:building_entrance", "minecraft:building_entrance", _stairs(2))
    entities = [("entity_at", 3, 1, 3, villager("thaumcraft:wizard")[1])]
    return bb, grid, entities


def build_banker():
    src = (WORLD / "ComponentBankerHome.java").read_text()
    # tall variant: skip the else-branch ceiling fill (y1==5 log fill, :52-56)
    skip = [lambda x1, y1, z1, x2, y2, z2, f: f == "field_150364_r" and y1 == 5]
    calls = parse_calls(src, skip)
    bb = (0, 0, 0, 4, 6, 6)  # original 0..4 x, 0..6 y, 0..5 z, widened +1 z for the entrance cell
    grid = {}
    # z-shift +1 (jigsaw cell at z=-1 in original coords)
    shifted = []
    for e in calls:
        if e[0] == "fill":
            _, x1, y1, z1, x2, y2, z2, st = e
            shifted.append(("fill", x1, y1, z1 + 1, x2, y2, z2 + 1, st))
        else:
            _, x, y, z, st = e
            shifted.append(("set", x, y, z + 1, st))
    apply(shifted, grid, bb)
    tail = []
    tail.append(("set", 1, 1, 4, FIELDS["field_150463_bK"](0)))   # table: tablePosition=1 (:92-95 roll fixed)
    tail.append(("set", 1, 2, 4, FIELDS["field_150456_au"](0)))   # pressure plate on the wall table
    tail.append(("set", 1, 1, 1, FIELDS["field_150466_ao"](0)))   # door :98-100 (air cells :96-97 parsed)
    for x in range(0, 4):                 # y=6 air clear :105-110 (j 0..3, i 0..4 -> z 1..5 shifted)
        for z in range(1, 6):
            tail.append(("set", x, 6, z, "minecraft:air"))
    apply(tail, grid, bb)
    grid[(1, 0, 0)] = jigsaw("minecraft:building_entrance", "minecraft:building_entrance", _stairs(2))
    entities = [("entity_at", 2, 1, 3, villager("thaumcraft:banker")[1])]
    return bb, grid, entities


# ---------- NBT writer (minimal, gzip, named root) ----------
TAG_BYTE, TAG_SHORT, TAG_INT, TAG_LONG, TAG_FLOAT, TAG_DOUBLE, TAG_BYTEARR, \
TAG_STRING, TAG_LIST, TAG_COMPOUND, TAG_INTARR, TAG_LONGARR = 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12


def _tag(v):
    """Auto-tag raw python values (dicts/lists/str/int/float) recursively."""
    if isinstance(v, tuple):
        return v
    if isinstance(v, dict):
        return (TAG_COMPOUND, {k: _tag(x) for k, x in v.items()})
    if isinstance(v, bool):
        return (TAG_BYTE, int(v))
    if isinstance(v, str):
        return (TAG_STRING, v)
    if isinstance(v, float):
        return (TAG_DOUBLE, v)
    if isinstance(v, int):
        return (TAG_INT, v)
    if isinstance(v, list):
        et = TAG_DOUBLE if any(isinstance(x, float) for x in v) else TAG_INT
        return (TAG_LIST, (et, list(v)))
    raise ValueError(v)


def _w(out, t, v):
    if t == TAG_BYTE: out.write(struct.pack("b", v))
    elif t == TAG_INT: out.write(struct.pack(">i", v))
    elif t == TAG_LONG: out.write(struct.pack(">q", v))
    elif t == TAG_FLOAT: out.write(struct.pack(">f", v))
    elif t == TAG_DOUBLE: out.write(struct.pack(">d", v))
    elif t == TAG_STRING:
        b = v.encode(); out.write(struct.pack(">h", len(b))); out.write(b)
    elif t == TAG_LIST:
        et, items = v
        out.write(bytes([et])); out.write(struct.pack(">i", len(items)))
        for it in items: _w(out, et, it)
    elif t == TAG_COMPOUND:
        for k, (t2, v2) in ((k, _tag(x)) for k, x in v.items()):
            out.write(bytes([t2])); _w(out, TAG_STRING, k); _w(out, t2, v2)
        out.write(bytes([0]))  # TAG_End
    elif t == TAG_INTARR:
        out.write(struct.pack(">i", len(v)))
        for x in v: out.write(struct.pack(">i", x))
    elif t == TAG_LONGARR:
        out.write(struct.pack(">i", len(v)))
        for x in v: out.write(struct.pack(">q", x))
    else: raise ValueError(t)


def C(**kw): return (TAG_COMPOUND, kw)
def S(s): return (TAG_STRING, s)
def B(b): return (TAG_BYTE, b)
def I(i): return (TAG_INT, i)
def F(x): return (TAG_FLOAT, x)
def D(x): return (TAG_DOUBLE, x)
def IA(xs): return (TAG_LIST, (TAG_INT, list(xs)))  # vanilla stores size/pos as LIST of IntTag (StructureTemplate.load reads getList(key, 3))
def DA(xs): return (TAG_LIST, (TAG_DOUBLE, list(xs)))


def palette_entry(p):
    out = {"Name": S(p["Name"])}
    if "Properties" in p:
        out["Properties"] = C(**{k: S(v) for k, v in p["Properties"].items()})
    return out


def emit(path, bb, grid, entities):
    x1, y1, z1, x2, y2, z2 = bb
    size = (x2 - x1 + 1, y2 - y1 + 1, z2 - z1 + 1)
    palette, index = [], {}
    blocks = []
    for (x, y, z), val in sorted(grid.items(), key=lambda e: (e[0][1], e[0][0], e[0][2])):
        if isinstance(val, tuple) and val[0] == "jigsaw":
            state = "minecraft:jigsaw[orientation=north_up]"
            nbt = val[1]
        elif isinstance(val, tuple) and val[0] == "chest":
            state = "minecraft:chest"
            nbt = {"LootTable": "thaumcraft:chests/wizard_tower"}
        else:
            state, nbt = val, None
        if state not in index:
            index[state] = len(palette)
            name, _, props = state.partition("[")
            entry = {"Name": name}
            if props:
                entry["Properties"] = dict(p.split("=") for p in props.rstrip("]").split(","))
            palette.append(entry)
        comp = {"pos": IA([x, y, z]), "state": I(index[state])}
        if nbt is not None:
            comp["nbt"] = nbt
        blocks.append(comp)
    ents = []
    for _, x, y, z, nbt in entities:
        nbt = dict(nbt)
        nbt["Pos"] = DA([x + 0.5, float(y), z + 0.5])
        ents.append({"pos": DA([x + 0.5, float(y), z + 0.5]),
                     "blockPos": IA([x, y, z]),
                     "nbt": nbt})
    root = {
        "size": IA(size),
        "entities": (TAG_LIST, (TAG_COMPOUND, ents)),
        "blocks": (TAG_LIST, (TAG_COMPOUND, blocks)),
        "palette": (TAG_LIST, (TAG_COMPOUND, [palette_entry(p) for p in palette])),
        "DataVersion": I(DATA_VERSION),
    }
    buf = io.BytesIO()
    buf.write(bytes([TAG_COMPOUND]))
    _w(buf, TAG_STRING, "")
    _w(buf, TAG_COMPOUND, root)
    path.parent.mkdir(parents=True, exist_ok=True)
    with gzip.open(path, "wb") as f:
        f.write(buf.getvalue())
    return size, len(blocks), len(ents)


def main():
    for name, builder in (("wizard_tower.nbt", build_tower), ("banker_home.nbt", build_banker)):
        bb, grid, ents = builder()
        size, nb, ne = emit(OUT / name, bb, grid, ents)
        states = {}
        for v in grid.values():
            k = v[0] if isinstance(v, tuple) else v
            states[k] = states.get(k, 0) + 1
        print(f"{name}: size={size} blocks={nb} entities={ne}")
        for k in sorted(states):
            print(f"   {states[k]:4d} x {k}")


if __name__ == "__main__":
    main()
