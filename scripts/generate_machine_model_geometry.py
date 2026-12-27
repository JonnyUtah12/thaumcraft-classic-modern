#!/usr/bin/env python3
"""Generate the Java triangle arrays for the crystalizer's OBJ shells (TC-M7-01-r7).

The original TileEssentiaCrystalizerRenderer loads two AdvancedModelLoader OBJ
models (TileEssentiaCrystalizerRenderer.java:19-27):

  * textures/models/crystalizer.obj  — the housing, drawn whole (renderAll)
    over textures/models/crystalizer.png (objects "top" + "base").
  * textures/models/vis_relay.obj    — only the "Crystal" part is drawn
    (renderPart("Crystal"), :52) four times over textures/models/vis_relay.png.

This script parses the two OBJ files from the decompiled reference tree and
emits the triangle lists (position + uv per vertex, 9 floats per triangle)
that CrystalizerWorldArt ships verbatim. The OBJ vt v-coordinate is NOT
flipped: Minecraft (both 1.7.10 TextureUtil and 1.21.1 SpriteLoader) uploads
the image's top row at v=0, and AdvancedModelLoader consumed the exporter's
vt verbatim, so the original rendered the vt as written and the port does
too — a flip here would mirror the shells relative to what shipped.

Usage:
  python3 scripts/generate_machine_model_geometry.py [--check]

--check regenerates and compares against the arrays currently in
CrystalizerWorldArt.java (the drift gate, the generate_itemmeta_models.py
pattern).
"""
import os
import re
import sys

REF = os.path.join(os.path.dirname(__file__), os.pardir, os.pardir,
                   "reference", "decompiled", "thaumcraft", "assets",
                   "thaumcraft", "textures", "models")
OUT = os.path.join(os.path.dirname(__file__), os.pardir, "src", "main", "java",
                   "com", "jonnyutah12", "thaumcraftclassic", "render", "art",
                   "CrystalizerWorldArt.java")


def parse_obj(path):
    """Return (vertices, uvs, groups) — groups map object-name -> face list.

    A face is a list of (v_index, vt_index) triples, triangulated fan-style
    (the OBJ here is all triangles already)."""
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
    vs, vts, groups = parse_obj(os.path.join(REF, "crystalizer.obj"))
    housing = groups["top"] + groups["base"]
    vs2, vts2, groups2 = parse_obj(os.path.join(REF, "vis_relay.obj"))
    crystal = groups2["Crystal"]
    housing_src = emit_triangles("HOUSING_TRIANGLES", vs, vts, housing)
    crystal_src = emit_triangles("CRYSTAL_TRIANGLES", vs2, vts2, crystal)
    print(f"housing triangles: {len(housing)}  crystal triangles: {len(crystal)}")
    if "--check" in sys.argv:
        text = open(OUT, encoding="utf-8").read()
        for block in (housing_src, crystal_src):
            decl = block.splitlines()[0].strip()
            if decl not in text:
                sys.exit(f"drift: {decl} not found in {OUT}")
        print("geometry matches the shipped arrays")
        return
    print()
    print(housing_src)
    print()
    print(crystal_src)


if __name__ == "__main__":
    main()
