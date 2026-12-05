#!/usr/bin/env python3
"""BD-17's named deferral, shipped: blockstates + block models for the nine blocks
SPINE-4's census never saw (t_9c1b6920).

SPINE-4 (t_4f36e7d7) shipped blockstates for the 29 registered blocks its census
saw; ``origin/main`` registered nine more afterwards — ``blockcustomplant``,
``blockeldritch``, ``blockeldritchnothing``, ``blockfluiddeath``, ``blockfluidpure``,
``blockportaleldritch``, ``blocktaint``, ``blocktaintfibres``, ``blocktube`` — and
those rendered the missing-model cube in world, which is what BD-17's deferral
records and ``BlockStateCoverageGameTest.BLOCKSTATE_ART_DEFERRAL`` lists.

D-004: 4.2.3.5 ships no model or blockstate file to copy (``reference/assets``
carries textures/lang/sounds/shader only), so every document below is
port-authored from the original's own code. Every sprite named is a published
row of ``docs/asset-mapping.csv`` (D-005); no PNG is committed.

Where each shape and sprite comes from
======================================
All paths under ``reference/decompiled/thaumcraft/thaumcraft/``.

``common/blocks/BlockTaint.java:53-55`` (``registerBlockIcons``, SRG
``func_149651_a``) and ``:58-79`` (``getIcon``, SRG ``func_149691_a``, and the
connected hook ``func_149673_e``)
    metadata 0 → ``taint_crust``, 1 → ``taint_soil``, 2 → ``fleshblock``, on every
    face. ``client/renderers/block/BlockTaintRenderer.java:30-33`` draws the
    **full cube** (``setBlockBounds(0,0,0,1,1,1)`` + ``renderStandardBlock``) for
    metas 0..2, so a ``cube_all`` per meta is the original's geometry; its
    neighbour-driven overlay pass (``:35-64``, ``getOverlayBlockTexture``) and the
    grass-colouriser tint (``BlockTaint.java:81-95``, SRG ``func_149635_D`` /
    ``func_149720_d``) are live-data art and stay BD-58 (the row for block
    appearance a static blockstate model cannot express).

``common/blocks/BlockTaintFibres.java:52-59`` + ``:117-119``
    ``icon[meta]`` on every face: 0 ``taint_fibres``, 1 ``taintgrass1``,
    2 ``taintgrass2``, 3 ``taint_spore_stalk_1``, 4 ``taint_spore_stalk_2``.
    ``client/renderers/block/BlockTaintFibreRenderer.java:99`` draws metas 1
    and 2 as **crossed squares** (SRG ``func_147765_a``, vanilla's plant cross
    spanning the full cell); ``:104`` draws metas 3 and 4 with the standard
    block renderer (SRG ``func_147746_l`` = ``renderStandardBlock``), which
    draws inside the block's OWN bounds — and those bounds come from
    ``BlockTaintFibres.java:298-335`` (SRG ``func_149719_a``,
    ``setBlockBoundsBasedOnState``): meta != 0 is ``setBlockBounds(0.2, 0,
    0.2, 0.8, 0.8, 0.8)`` (:335), so the static model is that 0.6 x 0.8 x 0.6
    bush box (3.2..12.8 x 0..12.8 in 1/16 units), the same bounds the port's
    ``BlockTaintFibres.BUSH`` shape carries. Meta 0 is drawn on the sides of
    adjacent solid blocks (``:33-52``, ``:54-88``) or not at all when no side
    is solid (``:107-112``, a zero-size box); its self-contained shape is the
    block's own fallback bounds,
    ``BlockTaintFibres.java:333`` ``setBlockBounds(0, 0, 0, 1, f, 1)`` with
    ``f = 0.0625`` — a 1/16 bottom plate. The per-side plate orientation and
    the ``taint_over_1..3`` overlay remain live-data art (BD-58).

``common/blocks/BlockCustomPlant.java:45-55`` + ``:58-64`` + ``:41``
    6 metas: 0 ``greatwoodsapling``, 1 ``silverwoodsapling``, 2 ``shimmerleaf``,
    3 ``cinderpearl``, 4 ``purifier_seed``, 5 ``manashroom``.
    The original ships NO renderer for this block — ``BlockCustomPlant.java``
    has no ``renderWorldBlock`` override and no ``func_147765_a`` /
    ``func_147746_l`` call (grep count 0) — so the default block renderer
    draws every face of the bounds box: ``setBlockBounds(0.5-0.4, 0, 0.5-0.4,
    0.5+0.4, 0.8, 0.5+0.4)`` = x/z 0.1..0.9, y 0..0.8 (``:43``,
    ``var3 = 0.4F`` at ``:41``) = 1.6..14.4 x 0..12.8 in 1/16 units, the same
    bounds the port's ``BlockCustomPlant.SHAPE`` carries. The ``getIcon``
    branch that answers ``blank`` for meta 4's **bottom** face (``:58-61``)
    is the evidence that the bottom face IS drawn — a cross renderer would
    never reach that branch — so the meta-4 model omits its down face (the
    original's transparent icon is an invisible bottom) and the other five
    metas carry their icon on all six faces. ``iconLeaves``/``iconStalk``
    (``purifier_leaves`` / ``purifier_stalk``, ``:52-53``) drive the purifier's
    tile renderer (``hasTileEntity`` is meta 4, ``:70-72``): that stack is
    BD-58.

``common/blocks/BlockEldritch.java:54-65`` + ``:68-85``
    ``getIcon`` per metadata: 4 ``es_i_1``, 5 ``es_i_2``, 6 ``deco_1``, **7
    ``deco_3``** (``insIcon[4]``), **8 ``deco_2``** (``insIcon[3]``), 9
    ``blockCosmeticSolid.getIcon(side, 14)`` → ``BlockCosmeticSolid.java:101``
    ``icon[25]`` = ``crust`` (registered at ``BlockCosmeticSolid.java:105``), 10
    ``es_5``, and every other metadata (0,1,2,3) the default ``obsidiantile``.
    ``client/renderers/block/BlockEldritchRenderer.java:10-19`` draws metas 4, 5
    and 6 as an inset box ``W2..W14`` (2..14/16, ``BlockRenderer.java:12,:25``),
    ``:68-73`` draws metas 7..10 as a full cube. The port registers the original's
    metadata range 0..10 (``EldritchRealmValues.ELDRITCH_VARIANT_COUNT = 11``), so
    metadata 11 has no state here. The live-data branches stay BD-58: the lock's
    facing side (``BlockEldritch.java:87-94`` → ``deco_2``/``deco_3``), the trap's
    hash-picked ``es_5..es_8`` (``:95-101``), and the sparkles.
    ``:105-108`` (``func_149666_a``) puts **only metadata 4** in the creative tab,
    so the item model parents the v4 model.

``common/blocks/BlockEldritchNothing.java:22-38``
    one icon, ``blank``, on every face; the box is the full cell
    (``setBlockBounds(0,0,0,1,1,1)`` at ``:26``) while the selection box is inset
    0.125 (``:70-72``). The port registers variants 0/1 (hidden/exposed), both
    drawing ``blank``, so one model serves both keys.

``common/blocks/BlockEldritchPortal.java:29-36``
    one icon, ``blank``, on every face; no metadata (the port registers no
    property) → one blockstate key, the empty key.

``common/blocks/BlockFluidDeath.java:26-31`` and ``BlockFluidPure.java:26-31``
    both register ``iconStill`` and ``iconFlow`` as the **same** sprite
    (``fluiddeath`` / ``fluidpure``) and hand it to the fluid
    (``FLUIDDEATH.setIcons(still, flow)``). 1.21.1 renders a fluid's faces from
    the ``FluidType``'s sprites, not from the blockstate model: vanilla's own
    ``assets/minecraft/blockstates/water.json`` is one empty-key variant naming
    ``minecraft:block/water``, and that model is
    ``{"textures": {"particle": "block/water_still"}}`` — a document with no
    geometry at all. The models below mirror that shape (``parent:
    minecraft:block/air`` supplies the "declares no geometry by design" answer the
    coverage probe asks for) and name the original's published sprite for the
    particle. The fluid's own sprite source is a renderer lane, recorded in BD-17.

``common/blocks/BlockTube.java:66-76`` + ``:78-80``
    ``getIcon`` answers ``pipe_buffer`` for metadata 4, ``pipe_restrict`` for
    metadata 5 and ``pipe_1`` for every other metadata; ``pipe_2``, ``pipe_3``,
    ``pipe_filter``, ``pipe_filter_core``, ``pipe_oneway`` and ``pipe_valve`` are
    drawn by the renderer, not by ``getIcon``.
    ``client/renderers/block/BlockTubeRenderer.java`` composes the stacks
    (``BlockRenderer.Wn`` = ``n/16``, ``BlockRenderer.java:11-26``):
    ``:16-20`` the conduit column ``W7,0,W7 .. W9,1,W9`` (7..9 × 0..16) with
    ``icon[meta==5 ? 6 : 0]`` for metas 0,1,3,5,6; ``:22-26`` the one-way shell
    ``W7-0.001 .. W9+0.001`` at y 0.1..0.9 (6.999..9.001, 1.6..14.4) with
    ``pipe_oneway`` for meta 6; ``:28-32`` the core cube ``W7-0.03125 ..
    W9+0.03125`` (6.5..9.5) with ``pipe_3`` for metas 0, 5, 6; ``:34-36`` the
    valve cube ``W6..W10`` (6..10) with ``pipe_2`` for meta 1; ``:56-62`` the
    filter shells ``W6-0.03125 .. W10+0.03125`` (5.5..10.5) with ``pipe_filter``
    then ``pipe_filter_core`` for meta 3; ``:64-71`` the buffer cube ``W4..W12``
    (4..12) plus the column, both ``pipe_buffer``, for meta 4. Metas 2 and 7 are
    drawn **only** by their tile renderers (``:43-47`` ``TileCentrifuge``,
    ``:73-77`` ``TileEssentiaCrystalizer``): the static model ships the conduit
    column the block's own bounds describe and the TER stack stays BD-58.
    ``BlockTube.java:107-159`` (``func_149633_g``) and ``:161-176``
    (``func_149719_a``) are the collision boxes (0.25..0.75 for meta 4, full cube
    for meta 7, 0.25,0,0.25..0.75,1,0.75 for meta 2) and the per-connection
    expansions (``:123-146``) — live tile data, BD-58.

Writes (never hand-edit these; re-run this script):
  src/main/resources/assets/thaumcraft/blockstates/<the nine ids>.json
  src/main/resources/assets/thaumcraft/models/block/<id>_v<meta>.json (+ _blank,
      _fluid)
  src/main/resources/assets/thaumcraft/models/item/<the six ids with a registered
      item>.json  — switched from the flat ``minecraft:item/generated`` stand-in
      to the 3D ``thaumcraft:block/<model>`` form, which is what a 1.7.10 block
      item showed.

``--check`` verifies every file on disk equals what this script writes (the
idempotence gate used by the card's docs). ``--annotate-csv`` appends this card's
provenance note to the ``docs/asset-mapping.csv`` rows for the sprites the shipped
models name; it is guarded, byte-level (the file is CRLF) and idempotent.
"""

from __future__ import annotations

import hashlib
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src" / "main" / "resources" / "assets" / "thaumcraft"
MODELS = ASSETS / "models" / "block"
ITEM_MODELS = ASSETS / "models" / "item"
BLOCKSTATES = ASSETS / "blockstates"
ASSET_CSV = ROOT / "docs" / "asset-mapping.csv"

NS = "thaumcraft"
CARD = "t_9c1b6920"

# The nine ids BD-17 deferred and this card ships, in the order the deferral
# list names them.
DEFERRED_IDS = [
    "blockcustomplant", "blockeldritch", "blockeldritchnothing", "blockfluiddeath",
    "blockfluidpure", "blockportaleldritch", "blocktaint", "blocktaintfibres", "blocktube",
]


def sprite(name: str) -> str:
    return f"{NS}:block/{name}"


# --------------------------------------------------------------------- shapes

def cube_all(name: str) -> dict:
    """One sprite on all six faces, the vanilla parent the coverage probe knows."""
    return {"parent": "minecraft:block/cube_all", "textures": {"all": sprite(name)}}


def fluid_model(name: str) -> dict:
    """Vanilla water.json's shape: a particle sprite and no geometry (the fluid's
    faces come from the FluidType's sprites, not from this document)."""
    return {"parent": "minecraft:block/air", "textures": {"particle": sprite(name)}}


def box_element(lo: list[float], hi: list[float], tex: str, *, shade: bool = True) -> dict:
    """A cube element at 1/16 scale; every face carries the FULL sprite.

    The original's renderers — ``renderStandardBlock`` (``func_147746_l``) and
    ``BlockRenderer.drawFaces`` — map each face's icon across the whole face
    regardless of the box's bounds, so every face reads ``[0, 0, 16, 16]``.
    SPINE-4's candle-stem convention (the face reads the sprite region matching
    the box's footprint) exists because the candle sprite lays its stem out
    inside the sheet; none of the sprites in this family do, so a footprint uv
    here would crop the plant/bush/tube art instead of drawing it.
    """
    uv = [0.0, 0.0, 16.0, 16.0]
    faces = {
        "down": {"uv": list(uv), "texture": f"#{tex}"},
        "up": {"uv": list(uv), "texture": f"#{tex}"},
        "north": {"uv": list(uv), "texture": f"#{tex}"},
        "south": {"uv": list(uv), "texture": f"#{tex}"},
        "west": {"uv": list(uv), "texture": f"#{tex}"},
        "east": {"uv": list(uv), "texture": f"#{tex}"},
    }
    element = {"from": lo, "to": hi, "faces": faces}
    if not shade:
        element["shade"] = False
    return element


def stacked(*layers: tuple[list[float], list[float], str, bool]) -> dict:
    """A model of stacked boxes, in the order the original's renderer draws them."""
    textures: dict[str, str] = {}
    elements: list[dict] = []
    for index, (lo, hi, name, shade) in enumerate(layers):
        key = f"tex{index}"
        textures[key] = sprite(name)
        elements.append(box_element(lo, hi, key, shade=shade))
    return {"textures": textures, "elements": elements}


def cuboid(name: str, lo: list[float], hi: list[float], *, skip_faces: tuple[str, ...] = ()) -> dict:
    """One textured box at the given 1/16 bounds — the default block renderer's
    shape for a block that ships no renderer of its own."""
    element = box_element(lo, hi, "tex0")
    for face in skip_faces:
        del element["faces"][face]
    return {"textures": {"tex0": sprite(name)}, "elements": [element]}


def cross_model(lo: float, hi: float, top: float, name: str) -> dict:
    """Vanilla's two-quad 45° cross (``models/block/cross.json``), scaled to the
    original's own box: the quads span ``lo..hi`` on their running axis and
    ``0..top`` in height, and carry the full sprite uv."""
    quad = {
        "rotation": {"origin": [8.0, top / 2.0, 8.0], "axis": "y", "angle": 45, "rescale": True},
        "shade": False,
    }
    first = {"from": [lo, 0.0, 8.0], "to": [hi, top, 8.0]}
    first.update(quad)
    first["faces"] = {
        "north": {"uv": [0.0, 0.0, 16.0, 16.0], "texture": "#cross"},
        "south": {"uv": [0.0, 0.0, 16.0, 16.0], "texture": "#cross"},
    }
    second = {"from": [8.0, 0.0, lo], "to": [8.0, top, hi]}
    second.update(quad)
    second["faces"] = {
        "west": {"uv": [0.0, 0.0, 16.0, 16.0], "texture": "#cross"},
        "east": {"uv": [0.0, 0.0, 16.0, 16.0], "texture": "#cross"},
    }
    return {
        "ambientocclusion": False,
        "textures": {"cross": sprite(name)},
        "elements": [first, second],
    }


# --------------------------------------------------------------------- content
#
# Per id: {state key -> model file name}, plus the per-model sprite list in the
# order the original draws them (the probe's expected face set).

PLANT_ICONS = [
    "greatwoodsapling",  # BlockCustomPlant.java:46
    "silverwoodsapling",  # :47
    "shimmerleaf",        # :48
    "cinderpearl",        # :49
    "purifier_seed",      # :50
    "manashroom",         # :51
]

# BlockEldritch.java:68-85 — getIcon per metadata (the port registers 0..10).
ELDRITCH_ICONS = {
    0: "obsidiantile", 1: "obsidiantile", 2: "obsidiantile", 3: "obsidiantile",
    4: "es_i_1", 5: "es_i_2", 6: "deco_1", 7: "deco_3", 8: "deco_2",
    9: "crust",        # BlockCosmeticSolid.java:101 → icon[25], registered :105
    10: "es_5",
}

# BlockTubeRenderer.java — the stacked boxes per metadata, in draw order.
W = 1.0  # one 1/16 unit
TUBE_LAYERS: dict[int, list[tuple[list[float], list[float], str, bool]]] = {
    # :16-20 column + :28-32 core cube (pipe_3)
    0: [([7 * W, 0.0, 7 * W], [9 * W, 16.0, 9 * W], "pipe_1", True),
        ([6.5, 6.5, 6.5], [9.5, 9.5, 9.5], "pipe_3", True)],
    # :16-20 column + :34-36 valve cube
    1: [([7 * W, 0.0, 7 * W], [9 * W, 16.0, 9 * W], "pipe_1", True),
        ([6 * W, 6 * W, 6 * W], [10 * W, 10 * W, 10 * W], "pipe_2", True)],
    # :43-47 TileCentrifuge only — the block's own column, the TER stack is BD-58
    2: [([7 * W, 0.0, 7 * W], [9 * W, 16.0, 9 * W], "pipe_1", True)],
    # :16-20 column + :56-62 filter then filter-core shells
    3: [([7 * W, 0.0, 7 * W], [9 * W, 16.0, 9 * W], "pipe_1", True),
        ([5.5, 5.5, 5.5], [10.5, 10.5, 10.5], "pipe_filter", False),
        ([5.5, 5.5, 5.5], [10.5, 10.5, 10.5], "pipe_filter_core", False)],
    # :64-71 buffer cube + column, both pipe_buffer
    4: [([4 * W, 4 * W, 4 * W], [12 * W, 12 * W, 12 * W], "pipe_buffer", False),
        ([7 * W, 0.0, 7 * W], [9 * W, 16.0, 9 * W], "pipe_buffer", False)],
    # :16-20 column (pipe_restrict for meta 5) + :28-32 core cube
    5: [([7 * W, 0.0, 7 * W], [9 * W, 16.0, 9 * W], "pipe_restrict", True),
        ([6.5, 6.5, 6.5], [9.5, 9.5, 9.5], "pipe_3", True)],
    # :16-20 column + :28-32 core cube + :22-26 one-way shell
    6: [([7 * W, 0.0, 7 * W], [9 * W, 16.0, 9 * W], "pipe_1", True),
        ([6.5, 6.5, 6.5], [9.5, 9.5, 9.5], "pipe_3", True),
        ([6.999, 1.6, 6.999], [9.001, 14.4, 9.001], "pipe_oneway", True)],
    # :73-77 TileEssentiaCrystalizer only — the block's own column, TER is BD-58
    7: [([7 * W, 0.0, 7 * W], [9 * W, 16.0, 9 * W], "pipe_1", True)],
}


def build() -> tuple[dict[str, dict], dict[str, dict]]:
    """Returns ({model path: document}, {blockstate path: document})."""
    models: dict[str, dict] = {}
    states: dict[str, dict] = {}

    def model(name: str, doc: dict) -> str:
        models[name] = doc
        return name

    # -- blocktaint: full cube per meta (BlockTaintRenderer.java:30-33)
    taint = {}
    for meta, icon in enumerate(["taint_crust", "taint_soil", "fleshblock"]):
        name = model(f"blocktaint_v{meta}", cube_all(icon))
        taint[f"variant={meta}"] = name
    states["blocktaint"] = taint

    # -- blocktaintfibres: plate / cross / cube per the renderer's branches
    fibres = {}
    plate = model("blocktaintfibres_v0",
                  stacked(([0.0, 0.0, 0.0], [16.0, 1.0, 16.0], "taint_fibres", True)))
    fibres["variant=0"] = plate
    for meta in (1, 2):
        icon = ["taint_fibres", "taintgrass1", "taintgrass2", "taint_spore_stalk_1",
                "taint_spore_stalk_2"][meta]
        fibres[f"variant={meta}"] = model(f"blocktaintfibres_v{meta}", cross_model(0.8, 15.2, 16.0, icon))
    for meta in (3, 4):
        icon = ["taint_fibres", "taintgrass1", "taintgrass2", "taint_spore_stalk_1",
                "taint_spore_stalk_2"][meta]
        # func_147746_l renders inside the block's own bounds, which
        # func_149719_a sets to 0.2..0.8 x 0..0.8 for every meta != 0
        # (BlockTaintFibres.java:335) — the port's BUSH shape agrees.
        fibres[f"variant={meta}"] = model(f"blocktaintfibres_v{meta}",
                                          cuboid(icon, [3.2, 0.0, 3.2], [12.8, 12.8, 12.8]))
    states["blocktaintfibres"] = fibres

    # -- blockcustomplant: the bounds cuboid the default renderer draws
    plants = {}
    for meta, icon in enumerate(PLANT_ICONS):
        # BlockCustomPlant.java:43 — x/z 0.1..0.9 (1.6..14.4/16), y 0..0.8
        # (0..12.8/16). Meta 4's bottom face is the original's blank icon
        # (:58-61), so the model omits the down face there — an omitted face
        # draws nothing, which is what a transparent icon draws.
        skip = ("down",) if meta == 4 else ()
        plants[f"variant={meta}"] = model(f"blockcustomplant_v{meta}",
                                          cuboid(icon, [1.6, 0.0, 1.6], [14.4, 12.8, 14.4],
                                                 skip_faces=skip))
    states["blockcustomplant"] = plants

    # -- blockeldritch: full cube, except the renderer's inset box for 4/5/6
    eldritch = {}
    for meta in range(0, 11):
        icon = ELDRITCH_ICONS[meta]
        if meta in (4, 5, 6):
            # BlockEldritchRenderer.java:10-19 — W2..W14 = 2..14/16, unshaded
            doc = stacked(([2 * W, 2 * W, 2 * W], [14 * W, 14 * W, 14 * W], icon, False))
        else:
            doc = cube_all(icon)
        eldritch[f"variant={meta}"] = model(f"blockeldritch_v{meta}", doc)
    states["blockeldritch"] = eldritch

    # -- blockeldritchnothing / blockportaleldritch: blank, full cell
    nothing = model("blockeldritchnothing_blank", cube_all("blank"))
    states["blockeldritchnothing"] = {"variant=0": nothing, "variant=1": nothing}
    portal = model("blockportaleldritch_blank", cube_all("blank"))
    states["blockportaleldritch"] = {"": portal}

    # -- the fluid carriers: vanilla water.json's shape
    states["blockfluiddeath"] = {"": model("blockfluiddeath_fluid", fluid_model("fluiddeath"))}
    states["blockfluidpure"] = {"": model("blockfluidpure_fluid", fluid_model("fluidpure"))}

    # -- blocktube: the renderer's stacked boxes per meta
    tubes = {}
    for meta, layers in sorted(TUBE_LAYERS.items()):
        tubes[f"variant={meta}"] = model(f"blocktube_v{meta}", stacked(*layers))
    states["blocktube"] = tubes

    return models, states


def block_item_models() -> dict[str, str]:
    """The six ids among the nine that have a registered item (CatalogTaint /
    CatalogEldritchRealm / CatalogEssentiaTransport); the fluid pair and the
    portal are blocks only, so they keep no item model.

    Each parents the model the original's creative-tab entry drew:
    ``BlockEldritch.java:105-108`` adds metadata 4 only; the other ids add their
    whole metadata range, so the port's registered default state is the tab entry
    (BlockTaint.java:41-45 metas 0..2, BlockTaintFibres/BlockCustomPlant metas
    0..4 / 0..5, BlockTube.java:83-91 metas 0..7).
    """
    models, states = build()
    return {
        "blockcustomplant": states["blockcustomplant"]["variant=0"],
        "blockeldritch": states["blockeldritch"]["variant=4"],
        "blockeldritchnothing": states["blockeldritchnothing"]["variant=0"],
        "blocktaint": states["blocktaint"]["variant=0"],
        "blocktaintfibres": states["blocktaintfibres"]["variant=0"],
        "blocktube": states["blocktube"]["variant=0"],
    }


def render(doc: dict) -> str:
    return json.dumps(doc, indent=2, sort_keys=False) + "\n"


def main(argv: list[str]) -> int:
    check = "--check" in argv
    annotate = "--annotate-csv" in argv
    models, states = build()

    written = 0
    stale: list[str] = []
    for name, doc in sorted(models.items()):
        path = MODELS / f"{name}.json"
        text = render(doc)
        if check:
            if not path.exists() or path.read_text() != text:
                stale.append(str(path.relative_to(ROOT)))
            continue
        path.parent.mkdir(parents=True, exist_ok=True)
        if not path.exists() or path.read_text() != text:
            path.write_text(text)
            written += 1
    for block_id, variants in sorted(states.items()):
        path = BLOCKSTATES / f"{block_id}.json"
        text = render({"variants": {key: {"model": f"{NS}:block/{name}"}
                                    for key, name in sorted(variants.items())}})
        if check:
            if not path.exists() or path.read_text() != text:
                stale.append(str(path.relative_to(ROOT)))
            continue
        path.parent.mkdir(parents=True, exist_ok=True)
        if not path.exists() or path.read_text() != text:
            path.write_text(text)
            written += 1
    for item_id, name in sorted(block_item_models().items()):
        path = ITEM_MODELS / f"{item_id}.json"
        text = render({"parent": f"{NS}:block/{name}"})
        if check:
            if not path.exists() or path.read_text() != text:
                stale.append(str(path.relative_to(ROOT)))
            continue
        path.parent.mkdir(parents=True, exist_ok=True)
        if not path.exists() or path.read_text() != text:
            path.write_text(text)
            written += 1

    if check:
        if stale:
            print("STALE (re-run scripts/build_bd17_blockstates.py): " + ", ".join(stale))
            return 1
        print(f"bd17 blockstates/models current: {len(models)} models, "
              f"{len(states)} blockstates, {len(block_item_models())} item models")
        return 0

    print(f"wrote {written} file(s): {len(models)} block models over {len(states)} "
          f"blockstates, {len(block_item_models())} item models")

    if annotate:
        return annotate_csv()
    return 0


CSV_MARKER = f"blockstate/block models (BD-17 {CARD})"


def collect_sprites() -> set[str]:
    """Every ``thaumcraft:block/<name>`` sprite the generated models name — the
    D-005 set that must be published rows of ``docs/asset-mapping.csv``."""
    models, _states = build()
    names: set[str] = set()
    for doc in models.values():
        textures = doc.get("textures", {})
        for value in textures.values():
            if isinstance(value, str) and value.startswith(f"{NS}:block/"):
                names.add(value[len(f"{NS}:block/"):])
        for element in doc.get("elements", []):
            for face in element.get("faces", {}).values():
                value = face.get("texture", "")
                if value.startswith("#"):
                    resolved = textures.get(value[1:], "")
                    if isinstance(resolved, str) and resolved.startswith(f"{NS}:block/"):
                        names.add(resolved[len(f"{NS}:block/"):])
    return names


def annotate_csv() -> int:
    """Append this card's provenance to the ``notes`` of every published row a
    shipped model names.

    Byte-level and text-surgical: the file is uniformly CRLF and the ``notes``
    column is quoted only when it already contains a comma, so the append lands
    inside the quotes when they are there and after the last field when they are
    not. Re-serialising the row with ``csv.writer`` is what breaks it (the
    ``#``-comment header lines lose their shape), so it is not done here.
    """
    names = collect_sprites()
    raw = ASSET_CSV.read_bytes()
    crlf = raw.count(b"\r\n")
    lines = raw.split(b"\r\n")
    touched = 0
    for index, line in enumerate(lines):
        text = line.decode("utf-8")
        if not text.startswith("textures/blocks/"):
            continue
        leaf = text.split(",", 1)[0].rsplit("/", 1)[-1]
        sprite_name = leaf[:-4] if leaf.endswith(".png") else leaf
        if sprite_name not in names:
            continue
        if CSV_MARKER in text:
            continue
        addition = f" - ; {CSV_MARKER}: {leaf}"
        if text.endswith('"'):
            lines[index] = (text[:-1] + addition + '"').encode("utf-8")
        else:
            lines[index] = (text + addition).encode("utf-8")
        touched += 1
    rebuilt = b"\r\n".join(lines)
    after = rebuilt.count(b"\r\n")
    if after != crlf:
        print(f"ABORT: CRLF count moved {crlf} -> {after}; file untouched")
        return 1
    ASSET_CSV.write_bytes(rebuilt)
    print(f"asset-mapping.csv: {touched} row(s) annotated, CRLF count {crlf} unchanged")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
