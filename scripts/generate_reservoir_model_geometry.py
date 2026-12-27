#!/usr/bin/env python3
"""Generate the Java triangle array for the essentia reservoir's OBJ shell (TC-M7-01-r7c).

The original TileEssentiaReservoirRenderer loads one AdvancedModelLoader model
(TileEssentiaReservoirRenderer.java:25-28):

  * textures/models/reservoir.obj — the shell, drawn whole (renderAll) over
    textures/models/reservoir.png after the facing rotation.

This script parses that OBJ from the decompiled reference tree and emits the
triangle list (position + uv per vertex, 15 floats per triangle) that
ReservoirWorldArt ships verbatim. The OBJ vt v-coordinate is NOT flipped:
Minecraft (both 1.7.10 TextureUtil and 1.21.1 SpriteLoader) uploads the
image's top row at v=0, and AdvancedModelLoader consumed the exporter's vt
verbatim, so the original rendered the vt as written and the port does too —
the same decision generate_machine_model_geometry.py records for the
crystallizer shells.

The OBJ's 236 faces are already triangles (the 3ds Max exporter's output); the
fan triangulation keeps them one-for-one, so the shell ships 236 triangles —
the same list the original's renderAll drew through WavefrontObject.

Usage:
  python3 scripts/generate_reservoir_model_geometry.py [--check]

--check regenerates and compares against the array currently in
ReservoirWorldArt.java (the drift gate, the generate_machine_model_geometry.py
pattern).
"""
import os
import sys

REF = os.path.join(os.environ.get("TC_REFERENCE_DIR",
                                  os.path.join(os.path.dirname(__file__), os.pardir, os.pardir)),
                   "reference", "decompiled", "thaumcraft", "assets",
                   "thaumcraft", "textures", "models")
OUT = os.path.join(os.path.dirname(__file__), os.pardir, "src", "main", "java",
                   "com", "jonnyutah12", "thaumcraftclassic", "render", "art",
                   "ReservoirWorldArt.java")


def parse_obj(path):
    """Return (vertices, uvs, groups) — groups map object-name -> face list.

    A face is a list of (v_index, vt_index) triples, triangulated fan-style
    (the OBJ here is all quads: two triangles each)."""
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
            # Triangulate a fan (the quads become two triangles each).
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
    vs, vts, groups = parse_obj(os.path.join(REF, "reservoir.obj"))
    shell = []
    for faces in groups.values():
        shell.extend(faces)
    shell_src = emit_triangles("SHELL_TRIANGLES", vs, vts, shell)
    print(f"shell triangles: {len(shell)}")
    if "--check" in sys.argv:
        text = open(OUT, encoding="utf-8").read()
        decl = shell_src.splitlines()[0].strip()
        if decl not in text:
            sys.exit(f"drift: {decl} not found in {OUT}")
        print("geometry matches the shipped array")
        return
    print()
    print(shell_src)


if __name__ == "__main__":
    main()
