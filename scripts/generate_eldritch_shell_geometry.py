#!/usr/bin/env python3
"""Generate the Java triangle arrays for the eldritch shell OBJs (TC-M7-01-r9).

The originals load two AdvancedModelLoader OBJ models:

  * textures/models/obelisk_cap.obj — only the "Cap" part is drawn
    (renderPart("Cap")) by TileEldritchCapRenderer.java:53 and by
    TileEldritchObeliskRenderer.java:92 and :98. The "Tip" group belongs to
    the flux-runic scrubber renderer and is NOT drawn by these three.
  * textures/models/crabvent.obj — drawn whole (renderAll) by
    TileEldritchCrabSpawnerRenderer.java:28 over textures/models/crabvent.png.

This script parses the two OBJ files from the decompiled reference tree and
emits the triangle lists (position + uv per vertex, 15 floats per triangle)
that EldritchShellWorldArt ships verbatim — the CrystalizerWorldArt /
generate_machine_model_geometry.py pattern. The OBJ vt v-coordinate is NOT
flipped: Minecraft (both 1.7.10 TextureUtil and 1.21.1 SpriteLoader) uploads
the image's top row at v=0, and AdvancedModelLoader consumed the exporter's
vt verbatim, so the original rendered the vt as written and the port does
too — a flip here would mirror the shells relative to what shipped.

Usage:
  python3 scripts/generate_eldritch_shell_geometry.py [--check]

--check regenerates and compares against the arrays currently in
EldritchShellWorldArt.java (the drift gate, the generate_machine_model_geometry.py
pattern). Like that generator this script reads the LOCAL reference tree only
(reference/ is not in the repo), so it is a local tool; the shipped arrays are
pinned in CI by EldritchShellWorldArtTest's counts and spot literals.
"""
import os
import sys

REF = os.path.join(os.path.dirname(__file__), os.pardir, os.pardir,
                   "reference", "decompiled", "thaumcraft", "assets",
                   "thaumcraft", "textures", "models")
OUT = os.path.join(os.path.dirname(__file__), os.pardir, "src", "main", "java",
                   "com", "jonnyutah12", "thaumcraftclassic", "render", "art",
                   "EldritchShellWorldArt.java")


def parse_obj(path):
    """Return (vertices, uvs, groups) — groups map object-name -> face list.

    A face is a list of (v_index, vt_index) triples, triangulated fan-style
    (the OBJs here are all triangles already)."""
    vs, vts, groups, current = [], [], {}, None
    for raw in open(path, encoding="utf-8", newline=""):
        line = raw.strip()
        if line.startswith("v "):
            x, y, z = (float(t) for t in line.split()[1:4])
            vs.append((x, y, z))
        elif line.startswith("vt "):
            u, v = (float(t) for t in line.split()[1:3])
            vts.append((u, v))  # verbatim: MC uploads v=0 at the image top in both versions
        elif line.startswith("g "):
            current = line.split()[1]
            groups.setdefault(current, [])
        elif line.startswith("f "):
            assert current is not None, f"face before any group in {path}"
            corners = []
            for corner in line.split()[1:]:
                v_idx, vt_idx, _ = corner.split("/")
                corners.append((int(v_idx) - 1, int(vt_idx) - 1))
            # Triangulate a fan (all faces here are already triangles).
            for i in range(1, len(corners) - 1):
                groups[current].append([corners[0], corners[i], corners[i + 1]])
    return vs, vts, groups


def emit_triangles(name, vs, vts, faces):
    out = [f"    public static final float[] {name} = {{"]
    for tri in faces:
        parts = []
        for (v_idx, vt_idx) in tri:
            x, y, z = vs[v_idx]
            u, v = vts[vt_idx]
            parts.append(f"{x:.4f}F, {y:.4f}F, {z:.4f}F, {u:.4f}F, {v:.4f}F")
        out.append("        " + ", ".join(parts) + ",")
    out.append("    };")
    return "\n".join(out)


def main():
    vs, vts, groups = parse_obj(os.path.join(REF, "obelisk_cap.obj"))
    cap = groups["Cap"]
    vs2, vts2, groups2 = parse_obj(os.path.join(REF, "crabvent.obj"))
    # renderAll draws every group; the file ships exactly one ("Vent").
    vent = [f for faces in groups2.values() for f in faces]
    cap_src = emit_triangles("CAP_TRIANGLES", vs, vts, cap)
    vent_src = emit_triangles("CRAB_VENT_TRIANGLES", vs2, vts2, vent)
    print(f"cap triangles: {len(cap)}  crab-vent triangles: {len(vent)}")
    if "--check" in sys.argv:
        text = open(OUT, encoding="utf-8").read()
        for block in (cap_src, vent_src):
            decl = block.splitlines()[0].strip()
            if decl not in text:
                sys.exit(f"drift: {decl} not found in {OUT}")
        print("geometry matches the shipped arrays")
        return
    print()
    print(cap_src)
    print()
    print(vent_src)


if __name__ == "__main__":
    main()
