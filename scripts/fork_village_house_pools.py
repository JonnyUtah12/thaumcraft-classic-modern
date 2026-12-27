#!/usr/bin/env python3
"""Fork the ten vanilla village houses template pools into the mod datapack
at the SAME ids and append the thaumcraft wizard-tower + banker-house
elements (TC-M5-05c-fu1-impl, t_eba4ae68, ROUTE A per the fu1 ruling).

Load semantics (measured, docs/architecture/worldgen-village-pieces.md §2):
a same-id datapack file REPLACES the vanilla pool wholesale — top-most pack
wins, one registration per id (RegistryDataLoader:220-241,
FileToIdConverter:30-31) — so each fork re-declares every vanilla entry
verbatim and appends exactly two elements at the original's literal
PieceWeights: wizard tower 15 (VillageWizardManager.java:45-46), banker
house 25 (VillageBankerManager.java:38-39). The semantic shift (piece-pool
weight -> per-slot element weight) is recorded as BD-176.

Usage: python3 scripts/fork_village_house_pools.py [vanilla-resources.jar]
The jar is the 1.21.1 datapack resources jar (stripClient resourcesOutput in
the neoformruntime cache, or any jar carrying data/minecraft/worldgen/...).
"""
import json
import sys
import zipfile
from pathlib import Path

JAR = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(
    "/home/aaron/.gradle/caches/neoformruntime/intermediate_results/"
    "stripClient_2d7e78755d8b28f5d42c07f6d2b44b7f333acb44_resourcesOutput.jar")

OUT_ROOT = Path("src/main/resources/data/minecraft/worldgen/template_pool/village")

# Measured vanilla element counts / weight-sums (fu1 analysis §2 table;
# re-asserted against the jar on every run — a vanilla drift must fail loudly).
MEASURED = {
    "plains/houses": (37, 87),
    "desert/houses": (29, 72),
    "savanna/houses": (32, 81),
    "snowy/houses": (31, 68),
    "taiga/houses": (28, 76),
    "plains/zombie/houses": (36, 83),
    "desert/zombie/houses": (29, 68),
    "savanna/zombie/houses": (32, 72),
    "snowy/zombie/houses": (31, 65),
    "taiga/zombie/houses": (27, 74),
}

# The original's literal PieceWeights — VillageWizardManager.java:45-46
# (PieceWeight(ComponentWizardTower.class, 15, ...)) and
# VillageBankerManager.java:38-39 (PieceWeight(ComponentBankerHome.class, 25, ...)).
TC_ELEMENTS = [
    ("thaumcraft:village/wizard_tower", 15),
    ("thaumcraft:village/banker_home", 25),
]


def tc_element(location: str, weight: int) -> dict:
    # Key order mirrors the vanilla entries (element_type/location/processors/
    # projection, then weight). single_pool_element (not legacy_*): our .nbt
    # templates are modern axis-aligned templates; the jigsaw rotates them.
    return {
        "element": {
            "element_type": "minecraft:single_pool_element",
            "location": location,
            "processors": "minecraft:empty",
            "projection": "rigid",
        },
        "weight": weight,
    }


def main() -> None:
    zf = zipfile.ZipFile(JAR)
    for pool, (n_elems, w_sum) in MEASURED.items():
        src = f"data/minecraft/worldgen/template_pool/village/{pool}.json"
        data = json.loads(zf.read(src).decode("utf-8"))
        els = data["elements"]
        got = (len(els), sum(e["weight"] for e in els))
        if got != (n_elems, w_sum):
            sys.exit(f"{pool}: measured drift {got} != expected {(n_elems, w_sum)}")
        for loc, w in TC_ELEMENTS:
            els.append(tc_element(loc, w))
        out = OUT_ROOT / f"{pool}.json"
        out.parent.mkdir(parents=True, exist_ok=True)
        out.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")
        print(f"{out}: {n_elems} vanilla entries (weight-sum {w_sum}) + wizard 15 + banker 25")


if __name__ == "__main__":
    main()
