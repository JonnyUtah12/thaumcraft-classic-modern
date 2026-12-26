#!/usr/bin/env python3
"""BD-17 (t_4822af29): derive the per-meta appearance expected-set artifact.

Parses the 4.2.3.5 decompiled tree (reference/decompiled/thaumcraft, verified
via mcmod.info version 1.7.10-4.2.3.5) and the original en_US.lang, and emits
src/main/java/.../gametest/PerMetaAppearanceExpectations.java — the single
source-of-truth expected set that PerMetaAppearanceGameTest (the BD-17 gate)
and the per-meta appearance / per-meta text fix cards read.

Rules this script upholds (the card's, verbatim):
  * every meta set is DERIVED from the original's code — never copied from a
    card body or a ledger row;
  * every family carries its `// file:line` citations, computed here from the
    parsed files so they stay correct when the tree shifts;
  * the gate reads the artifact — the meta lists live in the artifact and
    nowhere else.

Re-running this script against the same tree reproduces the artifact
byte-for-byte; `--check` re-derives and diffs the committed file (the drift
gate). Exit 0 = derived/verified, 1 = drift or a parse assertion failed.

Prior art cross-read (NOT the derivation input): origin/wt/t_f04c44fb @
675871a carries the lane's 21-family implementation table
(items/ItemMetaAppearance.java) + scripts/generate_itemmeta_models.py; the
fix cards (t_af3c986a / t_d9ff8c69 / t_3b8cd6dd / t_acdb5314) land that work
against this artifact.
"""

import argparse
import re
import sys
from pathlib import Path


def resolve_reference() -> Path:
    """Walk UP from the repo root for the reference tree (the worktree
    convention: .worktrees/<task>/../reference is the symlinked tree; the
    main checkout's ../reference is the real one)."""
    repo = Path(__file__).resolve().parent.parent
    for base in (repo, repo.parent, repo.parent.parent):
        cand = base / "reference" / "decompiled" / "thaumcraft"
        if (cand / "thaumcraft" / "common" / "items" / "ItemResource.java").exists():
            return cand
    raise SystemExit("reference/decompiled/thaumcraft not found walking up from " + str(repo))


class Src:
    """A decompiled source file with 1-based line lookup."""

    def __init__(self, ref: Path, rel: str):
        self.rel = rel
        self.name = rel.split("/")[-1]
        self.path = ref / rel
        self.text = self.path.read_text(encoding="utf-8")
        self.lines = self.text.splitlines()

    def line_of(self, needle: str, start: int = 1) -> int:
        for i in range(start - 1, len(self.lines)):
            if needle in self.lines[i]:
                return i + 1
        raise SystemExit(f"{self.rel}: needle not found: {needle!r}")

    def find(self, pattern: str, flags=0):
        return list(re.finditer(pattern, self.text, flags))

    def method_span(self, signature: str) -> tuple[int, int]:
        """1-based inclusive line span of a method body (brace-matched)."""
        start = self.line_of(signature)
        depth = 0
        for i in range(start - 1, len(self.lines)):
            depth += self.lines[i].count("{") - self.lines[i].count("}")
            if depth <= 0:
                return start, i + 1
        raise SystemExit(f"{self.rel}: unterminated method {signature!r}")

    def body(self, span: tuple[int, int]) -> str:
        return "\n".join(self.lines[span[0] - 1:span[1]])


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument("--check", action="store_true",
                    help="re-derive and diff the committed artifact; exit 1 on drift")
    ap.add_argument("--out", default=None, help="override the artifact path")
    args = ap.parse_args()

    ref = resolve_reference()

    # ---- version pin ----------------------------------------------------
    mcmod = (ref / "mcmod.info").read_text(encoding="utf-8")
    vm = re.search(r'"version":\s*"([^"]+)"', mcmod)
    ver = vm.group(1) if vm else ""
    if ver != "1.7.10-4.2.3.5":
        raise SystemExit(f"reference tree is {ver!r}, expected 1.7.10-4.2.3.5")

    items = Src(ref, "thaumcraft/common/items/ItemResource.java")
    shard = Src(ref, "thaumcraft/common/items/ItemShard.java")
    nugget = Src(ref, "thaumcraft/common/items/ItemNugget.java")
    essence = Src(ref, "thaumcraft/common/items/ItemEssence.java")
    opaque = Src(ref, "thaumcraft/common/blocks/BlockCosmeticOpaque.java")
    utilsfx = Src(ref, "thaumcraft/client/lib/UtilsFX.java")
    clientproxy = Src(ref, "thaumcraft/client/ClientProxy.java")
    jarfilled = Src(ref, "thaumcraft/common/blocks/ItemJarFilled.java")
    jarfilledr = Src(ref, "thaumcraft/client/renderers/tile/ItemJarFilledRenderer.java")
    trunkr = Src(ref, "thaumcraft/client/renderers/item/ItemTrunkSpawnerRenderer.java")
    thaumr = Src(ref, "thaumcraft/client/renderers/item/ItemThaumometerRenderer.java")
    workbenchr = Src(ref, "thaumcraft/client/renderers/tile/TileArcaneWorkbenchRenderer.java")
    blocktable = Src(ref, "thaumcraft/common/blocks/BlockTable.java")
    compass = Src(ref, "thaumcraft/common/items/ItemCompassStone.java")
    arcanedoor = Src(ref, "thaumcraft/common/blocks/ItemArcaneDoor.java")
    oreitem = Src(ref, "thaumcraft/common/blocks/BlockCustomOreItem.java")
    maglog = Src(ref, "thaumcraft/common/blocks/BlockMagicalLog.java")
    magleaves = Src(ref, "thaumcraft/common/blocks/BlockMagicalLeaves.java")
    lang = Src(ref, "assets/thaumcraft/lang/en_US.lang")

    # ---- ItemResource: 19 metas, distinct icon per meta ------------------
    res_icons = {int(m.group(1)): m.group(2)
                 for m in items.find(r'this\.icon\[(\d+)\] = ir\.func_94245_a\("thaumcraft:(\w+)"\)')}
    assert sorted(res_icons) == list(range(19)), f"ItemResource icons: {sorted(res_icons)}"
    assert len(set(res_icons.values())) == 19, "ItemResource icons not all distinct"
    res_icon_span = items.method_span("public void func_94581_a(IIconRegister ir)")
    res_overlay_line = items.line_of('this.iconOverlay = ir.func_94245_a("thaumcraft:label_over")')
    res_geticon = items.method_span("public IIcon func_77617_a(int par1)")
    assert "return this.icon[par1];" in items.body(res_geticon)
    res_passes_line = items.line_of("metadata == 13 ? 2 : 1")
    res_tint_line = items.line_of("stack.func_77960_j() == 13 && this.getAspects(stack) != null")
    res_geticon_pass_line = items.line_of("pass != 0 && this.getAspects(stack) != null ? this.iconOverlay")
    res_sub = items.method_span("public void func_150895_a(Item par1, CreativeTabs par2CreativeTabs, List par3List)")
    assert "a != 5" in items.body(res_sub), "ItemResource getSubItems must skip meta 5"
    res_name = items.method_span("public String func_77667_c(ItemStack par1ItemStack)")
    assert 'super.func_77658_a() + "." + par1ItemStack.func_77960_j()' in items.body(res_name)
    res_tab_line = items.line_of("this.func_77637_a(Thaumcraft.tabTC)")

    # ---- ItemShard: 7 metas, meta 6 balanced + ore tints -----------------
    sh_plain_line = shard.line_of('this.icon = ir.func_94245_a("thaumcraft:shard")')
    sh_balanced_line = shard.line_of('this.iconBalanced = ir.func_94245_a("thaumcraft:shard_balanced")')
    sh_geticon = shard.method_span("public IIcon func_77617_a(int par1)")
    assert "par1 == 6 ? this.iconBalanced : this.icon" in shard.body(sh_geticon)
    sh_tint_line = shard.line_of("BlockCustomOreItem.colors[stack.func_77960_j() + 1]")
    sh_sub = shard.method_span("public void func_150895_a(Item par1, CreativeTabs par2CreativeTabs, List par3List)")
    assert "a <= 6" in shard.body(sh_sub)
    sh_name_line = shard.line_of('super.func_77658_a() + "." + par1ItemStack.func_77960_j()')
    ore_colors_line = oreitem.line_of("public static final int[] colors")

    # ---- ItemNugget: 15 metas registered AT the meta index ---------------
    nug_icons = {int(m.group(1)): m.group(2)
                 for m in nugget.find(r'this\.icon\[(\d+)\] = ir\.func_94245_a\("thaumcraft:(\w+)"\)')}
    assert sorted(nug_icons) == [0, 1, 2, 3, 4, 5, 6, 7, 16, 17, 18, 19, 20, 21, 31], \
        f"ItemNugget icons: {sorted(nug_icons)}"
    assert len(set(nug_icons.values())) == 15, "ItemNugget icons not all distinct"
    nug_span = nugget.method_span("public void func_94581_a(IIconRegister ir)")
    nug_geticon = nugget.method_span("public IIcon func_77617_a(int meta)")
    assert "return this.icon[meta];" in nugget.body(nug_geticon)
    nug_sub = nugget.method_span("public void func_150895_a(Item par1, CreativeTabs par2CreativeTabs, List par3List)")
    nug_sub_metas = sorted({int(m.group(1)) for m in nugget.find(r'new ItemStack\(this, 1, (\d+)\)')
                            if nugget.line_of(m.group(0)) > nug_sub[0]})
    assert set(nug_sub_metas) == set(nug_icons), f"ItemNugget getSubItems {nug_sub_metas} != registerIcons"
    nug_name_line = nugget.line_of('super.func_77658_a() + "." + par1ItemStack.func_77960_j()')

    # ---- BlockCosmeticOpaque: 3 metas + 47 warded-glass frames -----------
    op_icons = opaque.method_span("public void func_149651_a(IIconRegister ir)")
    assert 'this.icon[0] = ir.func_94245_a("thaumcraft:amberblock")' in opaque.body(op_icons)
    op_warded_count_line = opaque.line_of("public static IIcon[] wardedGlassIcon = new IIcon[47]")
    op_warded_loop_line = opaque.line_of("for (int a = 0; a < 47; a++)")
    op_warded_reg_line = opaque.line_of('wardedGlassIcon[a] = ir.func_94245_a("thaumcraft:warded_glass_" + (a + 1))')
    op_sub = opaque.method_span("public void func_149666_a(Item par1, CreativeTabs par2CreativeTabs, List par3List)")
    op_sub_metas = sorted({int(m.group(1)) for m in opaque.find(r'new ItemStack\(par1, 1, (\d+)\)')
                           if opaque.line_of(m.group(0)) > op_sub[0]})
    assert op_sub_metas == [0, 1, 2], f"BlockCosmeticOpaque getSubItems: {op_sub_metas}"
    op_bitmatrix_line = opaque.line_of("wardedGlassIcon[UtilsFX.connectedTextureRefByID[idBuilder]]")
    ct_start = utilsfx.line_of("connectedTextureRefByID = new int[]{")
    ct_body = "\n".join(utilsfx.lines[ct_start - 1:])
    ct_body = ct_body[:ct_body.index("};")]
    ct_vals = [int(n) for n in re.findall(r"-?\d+", ct_body)]
    assert len(ct_vals) == 256, f"connectedTextureRefByID: {len(ct_vals)} entries"
    ct_distinct = len(set(ct_vals))
    assert ct_distinct == 47, f"connectedTextureRefByID distinct: {ct_distinct}"

    # ---- BlockMagicalLog / BlockMagicalLeaves: wood metas, per-meta faces ----
    ml_woodtype_line = maglog.line_of(
        'public static final String[] woodType = new String[]{"greatwood", "silverwood", "silverwoodknot"};')
    ml_icons = maglog.method_span("public void func_149651_a(IIconRegister ir)")
    assert 'this.tree_side[i] = ir.func_94245_a("thaumcraft:" + woodType[i] + "side");' in maglog.body(ml_icons)
    ml_top_line = maglog.line_of("return this.tree_top[par1 % this.tree_top.length];")
    ml_side_line = maglog.line_of("return this.tree_side[i % this.tree_side.length];")
    ml_knot_line = maglog.line_of(
        "return limitToValidMetadata(metadata) == 2 ? true : super.hasTileEntity(metadata);")
    mv_leaftype_line = magleaves.line_of(
        'public static final String[] leafType = new String[]{"greatwood", "silverwood"};')
    mv_icons = magleaves.method_span("public void func_149651_a(IIconRegister ir)")
    assert 'this.icon[2] = ir.func_94245_a("thaumcraft:silverwoodleaves");' in magleaves.body(mv_icons)
    mv_select_line = magleaves.line_of("return (par2 & 1) == 1 ? this.icon[idx + 2] : this.icon[idx];")

    # ---- ItemEssence: phial constant, overlay pass + per-aspect tint -----
    es_icons = essence.method_span("public void func_94581_a(IIconRegister ir)")
    assert 'this.icon = ir.func_94245_a("thaumcraft:phial")' in essence.body(es_icons)
    es_overlay_reg_line = essence.line_of('this.iconOverlay = ir.func_94245_a("thaumcraft:essence")')
    es_geticon = essence.method_span("public IIcon func_77617_a(int par1)")
    assert "return this.icon;" in essence.body(es_geticon)
    es_passes_line = essence.line_of("metadata == 0 ? 1 : 2")
    es_overlay_line = essence.line_of("par1 != 0 && par2 != 0 ? this.iconOverlay : this.icon")
    es_tint_line = essence.line_of("stack.func_77960_j() == 1 && this.getAspects(stack) != null")
    es_sub = essence.method_span("public void func_150895_a(Item par1, CreativeTabs par2CreativeTabs, List par3List)")
    assert "new ItemStack(this, 1, 0)" in essence.body(es_sub)
    assert "Aspect.aspects.values()" in essence.body(es_sub)

    # ---- the four custom-renderer items ----------------------------------
    cp_setup = clientproxy.method_span("private void setupItemRenderers()")
    cp_lines = clientproxy.body(cp_setup)
    cp_jar_line = clientproxy.line_of("registerItemRenderer(ConfigItems.itemJarFilled, new ItemJarFilledRenderer())")
    cp_thaum_line = clientproxy.line_of("registerItemRenderer(ConfigItems.itemThaumometer, new ItemThaumometerRenderer())")
    cp_trunk_line = clientproxy.line_of("registerItemRenderer(ConfigItems.itemTrunkSpawner, new ItemTrunkSpawnerRenderer())")
    assert "ArcaneWorkbench" not in cp_lines, "workbench unexpectedly has an item renderer registration"

    jr_render_line = jarfilledr.line_of("this.rb.func_147800_a(ConfigBlocks.blockJar, item.func_77960_j(), 1.0F)")
    jr_void_line = jarfilledr.line_of("tjf = new TileJarFillableVoid()")
    jf_icon_line = jarfilled.line_of('this.icon = ir.func_94245_a("thaumcraft:blank")')
    jf_name = jarfilled.method_span("public String func_77667_c(ItemStack stack)")
    assert 'stack.func_77960_j() == 3 ? super.func_77667_c(stack) + ".void"' in jarfilled.body(jf_name)

    tr_chest_line = trunkr.line_of("private ModelChest chest = new ModelChest()")
    tr_tex_line = trunkr.line_of('UtilsFX.bindTexture("textures/models/trunk.png")')
    th_obj_line = thaumr.line_of('new ResourceLocation("thaumcraft", "textures/models/scanner.obj")')
    th_png_line = thaumr.line_of('UtilsFX.bindTexture("textures/models/scanner.png")')
    th_screen_line = thaumr.line_of('"textures/models/scanscreen.png"')
    wb_tesr_line = workbenchr.line_of("public class TileArcaneWorkbenchRenderer extends TileEntitySpecialRenderer")
    wb_tex_line = workbenchr.line_of('UtilsFX.bindTexture("textures/models/worktable.png")')
    bt_icon_line = blocktable.line_of('this.icon = ir.func_94245_a("thaumcraft:woodplain")')
    bt_geticon = blocktable.method_span("public IIcon func_149691_a(int side, int meta)")
    assert "return this.icon;" in blocktable.body(bt_geticon)

    # ---- compass stone + arcane door -------------------------------------
    cs_icons = compass.method_span("public void func_94581_a(IIconRegister ir)")
    assert 'this.icon[0] = ir.func_94245_a("thaumcraft:sinister_stone")' in compass.body(cs_icons)
    cs_active_line = compass.line_of('this.icon[1] = ir.func_94245_a("thaumcraft:sinister_stone_active")')
    cs_geticon = compass.method_span("public IIcon func_77617_a(int par1)")
    assert "par1 == 1 ? this.icon[1]" in compass.body(cs_geticon)
    cs_state_line = compass.line_of("this.t = this.icon[1]")
    cs_sub = compass.method_span("public void func_150895_a(Item par1, CreativeTabs par2CreativeTabs, List par3List)")
    assert "new ItemStack(this, 1, 0)" in compass.body(cs_sub)
    ad_icon_line = arcanedoor.line_of('this.icon = ir.func_94245_a("thaumcraft:arcanedoor")')
    assert "func_77667_c" not in arcanedoor.text, "ItemArcaneDoor unexpectedly overrides the display name"

    # ---- original lang keys ----------------------------------------------
    res_lang = {int(m.group(1)): lang.line_of(m.group(0))
                for m in lang.find(r'^item\.ItemResource\.(\d+)\.name=', re.M)}
    assert sorted(res_lang) == list(range(19)), f"lang ItemResource keys: {sorted(res_lang)}"
    lang_jar_line = lang.line_of("item.BlockJarFilledItem.name=")
    lang_jar_void_line = lang.line_of("item.BlockJarFilledItem.void.name=")
    lang_door_line = lang.line_of("item.ItemArcaneDoor.name=")
    lang_compass_line = lang.line_of("item.ItemCompassStone.name=")
    jarblock_lang = {int(m.group(1)): lang.line_of(m.group(0))
                     for m in lang.find(r'^tile\.blockJar\.(\d+)\.name=', re.M)}
    assert sorted(jarblock_lang) == [0, 1, 2, 3], f"lang blockJar keys: {sorted(jarblock_lang)}"

    # ---- creative-tab behaviour (t_d9ff8c69): the metas the original's tab enumerates ----
    # 1.7.10 populates a tab through Item.getSubItems; a class without the
    # override falls to the Item default, which lists a single meta-0 stack.
    jaritem = Src(ref, "thaumcraft/common/blocks/BlockJarItem.java")
    jb_name = jaritem.method_span("public String func_77667_c(ItemStack par1ItemStack)")
    assert 'super.func_77658_a() + "." + par1ItemStack.func_77960_j()' in jaritem.body(jb_name), \
        "BlockJarItem's per-meta name mechanism changed"
    for src, fname in ((jarfilled, "ItemJarFilled"), (arcanedoor, "ItemArcaneDoor"),
                       (jaritem, "BlockJarItem")):
        assert "func_150895_a" not in src.text, f"{fname} unexpectedly overrides getSubItems"
    # ItemResource: parse the getSubItems loop bounds + the exclusion set.
    res_sub_body = items.body(res_sub)
    loop = re.search(r"for \(int a = (\d+); a <= (\d+); a\+\+\)", res_sub_body)
    assert loop, "ItemResource getSubItems loop not parsed"
    res_tab_lo, res_tab_hi = int(loop.group(1)), int(loop.group(2))
    res_tab_excl = {int(x) for x in re.findall(r"if \(a != (\d+)\)", res_sub_body)}
    assert (res_tab_lo, res_tab_hi) == (0, 18), f"ItemResource getSubItems range: {res_tab_lo}-{res_tab_hi}"
    assert res_tab_excl == {5}, f"ItemResource getSubItems exclusions: {res_tab_excl}"
    res_tab_metas = [a for a in range(res_tab_lo, res_tab_hi + 1) if a not in res_tab_excl]
    # ItemCompassStone: getSubItems lists meta 0 only.
    cs_tab_metas = sorted({int(x) for x in
                           re.findall(r"new ItemStack\(this, 1, (\d+)\)", compass.body(cs_sub))})
    assert cs_tab_metas == [0], f"ItemCompassStone getSubItems: {cs_tab_metas}"
    # The three families without a getSubItems override keep the 1.7.10 default:
    # one meta-0 stack in the tab.
    default_tab_metas = [0]

    # ---- emit -------------------------------------------------------------
    artifact = emit(
        ver=ver,
        res=res_icons, res_overlay_line=res_overlay_line, res_icon_span=res_icon_span,
        res_geticon=res_geticon, res_geticon_pass_line=res_geticon_pass_line,
        res_passes_line=res_passes_line, res_tint_line=res_tint_line, res_sub=res_sub,
        res_name=res_name, res_tab_line=res_tab_line, res_lang=res_lang,
        sh_plain_line=sh_plain_line, sh_balanced_line=sh_balanced_line, sh_geticon=sh_geticon,
        sh_tint_line=sh_tint_line, sh_sub=sh_sub, sh_name_line=sh_name_line,
        ore_colors_line=ore_colors_line,
        nug_icons=nug_icons, nug_span=nug_span, nug_geticon=nug_geticon, nug_sub=nug_sub,
        nug_name_line=nug_name_line,
        op_icons=op_icons, op_warded_loop_line=op_warded_loop_line,
        op_warded_reg_line=op_warded_reg_line, op_warded_count_line=op_warded_count_line,
        op_sub=op_sub, op_bitmatrix_line=op_bitmatrix_line,
        ct_line=ct_start, ct_distinct=ct_distinct,
        es_icons=es_icons, es_overlay_reg_line=es_overlay_reg_line, es_geticon=es_geticon,
        es_passes_line=es_passes_line, es_overlay_line=es_overlay_line, es_tint_line=es_tint_line,
        es_sub=es_sub,
        cp_setup=cp_setup, cp_jar_line=cp_jar_line, cp_thaum_line=cp_thaum_line,
        cp_trunk_line=cp_trunk_line,
        jr_render_line=jr_render_line, jr_void_line=jr_void_line, jf_icon_line=jf_icon_line,
        jf_name=jf_name,
        tr_tex_line=tr_tex_line, tr_chest_line=tr_chest_line, th_obj_line=th_obj_line,
        th_png_line=th_png_line, th_screen_line=th_screen_line,
        wb_tesr_line=wb_tesr_line, wb_tex_line=wb_tex_line, bt_icon_line=bt_icon_line,
        bt_geticon=bt_geticon,
        cs_active_line=cs_active_line, cs_geticon=cs_geticon, cs_state_line=cs_state_line,
        cs_sub=cs_sub, ad_icon_line=ad_icon_line,
        lang_jar_line=lang_jar_line, lang_jar_void_line=lang_jar_void_line,
        lang_door_line=lang_door_line, lang_compass_line=lang_compass_line,
        jarblock_lang=jarblock_lang,
        res_tab_metas=res_tab_metas, cs_tab_metas=cs_tab_metas,
        default_tab_metas=default_tab_metas, jb_name=jb_name,
        ml_woodtype_line=ml_woodtype_line, ml_icons=ml_icons, ml_top_line=ml_top_line,
        ml_side_line=ml_side_line, ml_knot_line=ml_knot_line,
        mv_leaftype_line=mv_leaftype_line, mv_icons=mv_icons, mv_select_line=mv_select_line,
    )

    repo = Path(__file__).resolve().parent.parent
    out = Path(args.out) if args.out else \
        repo / "src/main/java/com/jonnyutah12/thaumcraftclassic/gametest/PerMetaAppearanceExpectations.java"
    if args.check:
        if not out.exists():
            print(f"DRIFT: {out} does not exist")
            return 1
        committed = out.read_text(encoding="utf-8")
        if committed != artifact:
            print(f"DRIFT: {out} differs from the derivation")
            import difflib
            for line in list(difflib.unified_diff(committed.splitlines(), artifact.splitlines(),
                                                  "committed", "derived", lineterm=""))[:40]:
                print(line)
            return 1
        print(f"OK: {out} matches the derivation (reference {ver})")
        return 0
    out.write_text(artifact, encoding="utf-8")
    print(f"wrote {out} ({len(artifact)} bytes) from reference {ver} at {ref}")
    return 0


def emit(**R) -> str:
    """Render the artifact class. Deterministic: fixed order, no timestamps.

    Every citation interpolation below is FILENAME:line built here from an
    int line number, so no site can double a filename.
    """
    res_metas = ", ".join(str(m) for m in sorted(R["res"]))
    nug_metas = sorted(R["nug_icons"])

    def c(fname: str, line) -> str:
        return f"{fname}:{line}"

    def metas(*vals):
        return "metas(" + ", ".join(str(v) for v in vals) + ")"

    def span(t):
        return f"{t[0]}-{t[1]}"

    IR = "ItemResource.java"
    IS = "ItemShard.java"
    IN = "ItemNugget.java"
    IE = "ItemEssence.java"
    BO = "BlockCosmeticOpaque.java"
    ML = "BlockMagicalLog.java"
    MV = "BlockMagicalLeaves.java"
    UF = "UtilsFX.java"
    CP = "ClientProxy.java"
    JF = "ItemJarFilled.java"
    JR = "ItemJarFilledRenderer.java"
    TR = "ItemTrunkSpawnerRenderer.java"
    TH = "ItemThaumometerRenderer.java"
    WB = "TileArcaneWorkbenchRenderer.java"
    BT = "BlockTable.java"
    CS = "ItemCompassStone.java"
    AD = "ItemArcaneDoor.java"
    OC = "BlockCustomOreItem.java"
    BJI = "BlockJarItem.java"
    LG = "en_US.lang"

    res_lang_lines = ", ".join(f"{m} → {LG}:{R['res_lang'][m]}" for m in sorted(R["res_lang"]))

    families = f'''    public static final List<Family> APPEARANCE_FAMILIES = List.of(

        // itemresource — 19 metas, one distinct icon each (the mega-resource item).
        // registerIcons fills icon[0..18] at {IR}:{span(R["res_icon_span"])};
        // getIconFromDamage returns icon[meta] ({IR}:{span(R["res_geticon"])});
        // getSubItems lists every meta but 5 ({IR}:{span(R["res_sub"])}).
        // Meta 13 (jar label) draws TWO layers — label under label_over — and the
        // overlay pass is tinted by the stack's first aspect
        // (getRenderPasses {IR}:{R["res_passes_line"]}, overlay icon {IR}:{R["res_overlay_line"]},
        // overlay selection {IR}:{R["res_geticon_pass_line"]}, tint {IR}:{R["res_tint_line"]}).
        new Family("itemresource", "thaumcraft.common.items.ItemResource",
                Mechanism.ICON_PER_META, Expectation.DISTINCT_SPRITE_PER_META,
                {metas(*range(19))},
                "{c(IR, R['res_icon_span'][0])}-{R['res_icon_span'][1]} (registerIcons: 19 distinct sprites), "
                + "{c(IR, R['res_geticon'][0])}-{R['res_geticon'][1]} (getIconFromDamage: icon[meta]), "
                + "{c(IR, R['res_sub'][0])}-{R['res_sub'][1]} (getSubItems: all but meta 5), "
                + "{c(IR, R['res_overlay_line'])} (label_over overlay), {c(IR, R['res_passes_line'])} (meta 13 two passes), "
                + "{c(IR, R['res_tint_line'])} (meta 13 aspect tint)",
                "The original shows a distinct icon per meta; meta 13 additionally draws the aspect-tinted "
                + "label_over overlay (client pass). The port carries the meta on thaumcraft:item_meta "
                + "(ItemResource.META_COUNT = 19) and must resolve one distinct sprite selection per meta."),

        // itemshard — 7 metas; meta 6 is the balanced shard (a distinct sprite),
        // metas 0-5 share the plain shard sprite and carry the per-meta ore colour.
        // registerIcons: shard + shard_balanced ({IS}:{R["sh_plain_line"]}-{R["sh_balanced_line"]});
        // getIconFromDamage: meta 6 -> balanced ({IS}:{span(R["sh_geticon"])});
        // func_82790_a tints metas 0-5 with BlockCustomOreItem.colors[meta+1]
        // ({IS}:{R["sh_tint_line"]}; the colour array is {OC}:{R["ore_colors_line"]});
        // getSubItems lists 0-6 ({IS}:{span(R["sh_sub"])}).
        new Family("itemshard", "thaumcraft.common.items.ItemShard",
                Mechanism.ICON_PER_META, Expectation.BALANCED_VS_PLAIN,
                {metas(*range(7))},
                "{c(IS, R['sh_plain_line'])} (shard), {c(IS, R['sh_balanced_line'])} (shard_balanced), "
                + "{c(IS, R['sh_geticon'][0])}-{R['sh_geticon'][1]} (getIconFromDamage: meta 6 -> balanced), "
                + "{c(IS, R['sh_tint_line'])} (ore-colour tint for metas 0-5), "
                + "{c(OC, R['ore_colors_line'])} (the colours), "
                + "{c(IS, R['sh_sub'][0])}-{R['sh_sub'][1]} (getSubItems: 0-6)",
                "Meta 6 draws the distinct shard_balanced sprite; metas 0-5 share the shard sprite and are "
                + "tinted per meta with the ore-colour array (a client colour-handler half). The port carries "
                + "the meta on thaumcraft:item_meta (ItemShard.META_COUNT = 7)."),

        // itemnugget — 15 metas registered AT the meta index (nuggets 0-7,
        // clusters 16-21 and 31), so the domain is sparse; getIconFromDamage
        // returns icon[meta] and getSubItems lists exactly those 15.
        // registerIcons: {IN}:{span(R["nug_span"])};
        // getIconFromDamage: {IN}:{span(R["nug_geticon"])};
        // getSubItems: {IN}:{span(R["nug_sub"])}.
        new Family("itemnugget", "thaumcraft.common.items.ItemNugget",
                Mechanism.ICON_PER_META, Expectation.DISTINCT_SPRITE_PER_META,
                {metas(*nug_metas)},
                "{c(IN, R['nug_span'][0])}-{R['nug_span'][1]} (registerIcons: 15 sprites AT the meta index), "
                + "{c(IN, R['nug_geticon'][0])}-{R['nug_geticon'][1]} (getIconFromDamage: icon[meta]), "
                + "{c(IN, R['nug_sub'][0])}-{R['nug_sub'][1]} (getSubItems: the same 15)",
                "The original shows a distinct nugget/cluster icon per meta; the metas are sparse because "
                + "registerIcons registers at the meta index. The port carries the meta on thaumcraft:item_meta "
                + "(ItemNugget.VALID_METAS) and must resolve one distinct sprite selection per meta."),

        // blockcosmeticopaque — 3 block metas (0 amber block, 1 amber bricks,
        // 2 warded glass); the item is drawn by renderBlockAsItem, i.e. the
        // block's side-0 face per meta. The warded-glass face itself is a
        // 47-frame connected-texture selection driven by WORLD state (the
        // bit matrix), not by the stack's meta.
        // getSubItems lists 0,1,2 ({BO}:{span(R["op_sub"])});
        // registerIcons: amberblock/amberbrick/amberblock_top + the 47-frame loop
        // ({BO}:{span(R["op_icons"])}, loop {c(BO, R["op_warded_loop_line"])},
        // registration {c(BO, R["op_warded_reg_line"])}, array {c(BO, R["op_warded_count_line"])});
        // the world-state selection: {c(BO, R["op_bitmatrix_line"])} over {UF}:{R["ct_line"]}
        // (256 entries, {R["ct_distinct"]} distinct refs).
        new Family("blockcosmeticopaque", "thaumcraft.common.blocks.BlockCosmeticOpaque",
                Mechanism.BLOCK_VARIANT_SIDES, Expectation.DISTINCT_SPRITE_PER_META,
                {metas(0, 1, 2)},
                "{c(BO, R['op_sub'][0])}-{R['op_sub'][1]} (getSubItems: 0,1,2), "
                + "{c(BO, R['op_icons'][0])}-{R['op_icons'][1]} (registerIcons: amber + 47 warded frames), "
                + "{c(BO, R['op_warded_loop_line'])} (47-frame loop), {c(BO, R['op_warded_count_line'])} (IIcon[47]), "
                + "{c(BO, R['op_bitmatrix_line'])} (world-state frame selection), "
                + "{c(UF, R['ct_line'])} (connectedTextureRefByID: 256 entries, {R['ct_distinct']} distinct refs)",
                "Three metas, one side-0 face each. The warded-glass (meta 2) face is a 47-frame "
                + "connected-texture selection driven by world state, deferred client-side. NOTE: the card's "
                + "\\"16 warded-glass metas\\" does not derive from this class — 16 is BlockCosmeticSolid's "
                + "variant count (BlockVariantNames range(0, 15)); BlockCosmeticOpaque has 3 metas."),

        // blockmagicallog — 3 wood metas (0 greatwood, 1 silverwood, 2 the
        // silverwood knot); the item is drawn by renderBlockAsItem, i.e. the
        // block's face per meta: registerIcons allocates tree_side/tree_top AT
        // the woodType index and the face getters answer per meta. The knot
        // (meta 2) is the aura-node world state (TileNode), not item content.
        // woodType: {ML}:{R['ml_woodtype_line']};
        // arrays + registration: {ML}:{span(R['ml_icons'])};
        // per-meta faces: {c(ML, R['ml_top_line'])} / {c(ML, R['ml_side_line'])};
        // knot = TileNode: {c(ML, R['ml_knot_line'])}.
        new Family("blockmagicallog", "thaumcraft.common.blocks.BlockMagicalLog",
                Mechanism.BLOCK_VARIANT_SIDES, Expectation.DISTINCT_SPRITE_PER_META,
                {metas(0, 1, 2)},
                "{c(ML, R['ml_woodtype_line'])} (woodType: greatwood/silverwood/silverwoodknot), "
                + "{c(ML, R['ml_icons'][0])}-{R['ml_icons'][1]} (registerIcons: tree_side/tree_top per woodType), "
                + "{c(ML, R['ml_top_line'])} (top face per meta), {c(ML, R['ml_side_line'])} (side face per meta), "
                + "{c(ML, R['ml_knot_line'])} (meta 2 = knot, TileNode)",
                "The original draws one distinct block face per wood meta — registerIcons allocates the "
                + "silverwoodknot face at woodType index 2, so the knot meta carries its own icon too. The "
                + "port ships all three metas as the item family (the block's live meta domain is 0..2 and the "
                + "domain gate pins the artifact to it): greatwood base, silverwood and knot riding the "
                + "custom_model_data mirror (itemmeta/blockmagicallog_1/_2). Meta 2 remains the aura-node "
                + "world state (TileNode) in the world; the item sprite for it is still measured."),

        // blockmagicalleaves — 2 leaf metas (0 greatwood, 1 silverwood); the
        // item is drawn by renderBlockAsItem, i.e. the block's leaf face per
        // meta: registerIcons registers the four leaf faces and the face
        // selection keys on meta&1.
        // leafType: {MV}:{R['mv_leaftype_line']};
        // registration: {MV}:{span(R['mv_icons'])};
        // selection: {c(MV, R['mv_select_line'])}.
        new Family("blockmagicalleaves", "thaumcraft.common.blocks.BlockMagicalLeaves",
                Mechanism.BLOCK_VARIANT_SIDES, Expectation.DISTINCT_SPRITE_PER_META,
                {metas(0, 1)},
                "{c(MV, R['mv_leaftype_line'])} (leafType: greatwood/silverwood), "
                + "{c(MV, R['mv_icons'][0])}-{R['mv_icons'][1]} (registerIcons: 4 leaf faces), "
                + "{c(MV, R['mv_select_line'])} (face selection on meta&1)",
                "The original draws one distinct leaf face per wood meta. The port ships both metas as the "
                + "item family (BlockMagicalLeavesItem.tabMetas 0/1, silverwood riding the "
                + "custom_model_data mirror)."),

        // itemessence — the phial sprite never moves with the meta
        // (func_77617_a returns this.icon for every meta); the essence overlay
        // appears on the FILLED meta (a second render pass) and is tinted by
        // the stack's first aspect.
        // registerIcons: phial + essence ({IE}:{span(R["es_icons"])});
        // getIconFromDamage: constant ({IE}:{span(R["es_geticon"])});
        // getRenderPasses: meta 0 -> 1 pass, else 2 ({IE}:{R["es_passes_line"]});
        // overlay: {c(IE, R["es_overlay_line"])}; tint: {c(IE, R["es_tint_line"])};
        // getSubItems: meta 0 + meta 1 per aspect ({IE}:{span(R["es_sub"])}).
        new Family("itemessence", "thaumcraft.common.items.ItemEssence",
                Mechanism.TINTED_OVERLAY, Expectation.MODEL_CHAIN_RESOLVES,
                {metas(0, 1)},
                "{c(IE, R['es_icons'][0])}-{R['es_icons'][1]} (phial + essence overlay), "
                + "{c(IE, R['es_geticon'][0])}-{R['es_geticon'][1]} (getIconFromDamage: constant per meta), "
                + "{c(IE, R['es_passes_line'])} (getRenderPasses: filled -> 2 passes), "
                + "{c(IE, R['es_overlay_line'])} (overlay on the filled meta), "
                + "{c(IE, R['es_tint_line'])} (per-aspect tint), "
                + "{c(IE, R['es_sub'][0])}-{R['es_sub'][1]} (getSubItems: meta 0 + meta 1 per aspect)",
                "The identity is the aspect, not the meta: the overlay layer appears on the filled meta and "
                + "is tinted per aspect (a client colour-handler half, t_af3c986a). The port carries the meta "
                + "on thaumcraft:item_meta (ItemPhial.META_COUNT = 2) and the aspect on the essentia-container "
                + "component. Residual recorded: the port's model always draws the overlay layer, so an empty "
                + "phial draws the essence overlay the original never drew on meta 0."),

        // blockjarfilleditem — the original's item renderer draws the jar block
        // face (renderBlockAsItem(blockJar, meta, 1.0F)); the live contents are
        // the tile renderer's. Measured: no per-meta sprite change.
        // Registration: {CP}:{R["cp_jar_line"]}; draw: {JR}:{R["jr_render_line"]};
        // the void variant: {JR}:{R["jr_void_line"]}; the item's flat icon:
        // {JF}:{R["jf_icon_line"]}; the meta-3 name suffix: {JF}:{span(R["jf_name"])}.
        new Family("blockjarfilleditem", "thaumcraft.common.blocks.ItemJarFilled",
                Mechanism.RENDERER_DYNAMIC, Expectation.MODEL_CHAIN_RESOLVES,
                {metas(0, 3)},
                "{c(CP, R['cp_jar_line'])} (ItemJarFilledRenderer registration), "
                + "{c(JR, R['jr_render_line'])} (renderBlockAsItem(blockJar, meta, 1.0F)), "
                + "{c(JR, R['jr_void_line'])} (meta 3 -> TileJarFillableVoid), "
                + "{c(JF, R['jf_icon_line'])} (the flat blank icon), "
                + "{c(JF, R['jf_name'][0])}-{R['jf_name'][1]} (meta 3 -> .void name)",
                "The item's art is the jar-bottom face for every meta; the animated contents are the tile "
                + "renderer's (client half, t_acdb5314). The port carries the metas on thaumcraft:item_meta "
                + "(ItemJarFilled.VALID_METAS = {{0, 3}})."),

        // itemthaumometer — the original drew a live 3D scanner whose screen
        // tracked the nearest vis source; no static model expresses it.
        // Registration: {CP}:{R["cp_thaum_line"]}; model + textures:
        // {TH}:{R["th_obj_line"]} (scanner.obj), {c(TH, R["th_png_line"])} (scanner.png),
        // {c(TH, R["th_screen_line"])} (scanscreen.png).
        new Family("itemthaumometer", "thaumcraft.common.items.relics.ItemThaumometer",
                Mechanism.RENDERER_DYNAMIC, Expectation.MODEL_CHAIN_RESOLVES,
                {metas(0)},
                "{c(CP, R['cp_thaum_line'])} (ItemThaumometerRenderer registration), "
                + "{c(TH, R['th_obj_line'])} (scanner.obj), {c(TH, R['th_png_line'])} (scanner.png), "
                + "{c(TH, R['th_screen_line'])} (scanscreen.png)",
                "The dial tracked the nearest vis source live (client renderer half, t_acdb5314); the port "
                + "keeps the SPINE-3 compass chain. Single meta."),

        // trunkspawner — the original rendered a vanilla ModelChest over
        // textures/models/trunk.png. Registration: {CP}:{R["cp_trunk_line"]};
        // renderer: {c(TR, R["tr_chest_line"])} + {c(TR, R["tr_tex_line"])}.
        new Family("trunkspawner", "thaumcraft.common.entities.golems.ItemTrunkSpawner",
                Mechanism.RENDERER_DYNAMIC, Expectation.MODEL_CHAIN_RESOLVES,
                {metas(0)},
                "{c(CP, R['cp_trunk_line'])} (ItemTrunkSpawnerRenderer registration), "
                + "{c(TR, R['tr_chest_line'])} (ModelChest), {c(TR, R['tr_tex_line'])} (textures/models/trunk.png)",
                "The original drew a ModelChest over trunk.png (client renderer half, t_3b8cd6dd; the lane "
                + "prior art reproduces it as a box-element model over the same texture). Single meta."),

        // tilearcaneworkbench — the original registered NO item renderer for
        // it (setupItemRenderers, {CP}:{span(R["cp_setup"])});
        // the worktable model is the TILE renderer's in-world draw
        // ({WB}:{R["wb_tesr_line"]} extends TileEntitySpecialRenderer,
        // texture {c(WB, R["wb_tex_line"])}), and the item's face is BlockTable's single
        // woodplain icon ({BT}:{R["bt_icon_line"]},
        // func_149691_a returns it for every side/meta, {BT}:{span(R["bt_geticon"])}).
        new Family("tilearcaneworkbench", "thaumcraft.common.blocks.BlockArcaneWorkbench",
                Mechanism.RENDERER_DYNAMIC, Expectation.MODEL_CHAIN_RESOLVES,
                {metas(0)},
                "{c(CP, R['cp_setup'][0])}-{R['cp_setup'][1]} (setupItemRenderers: no workbench item renderer), "
                + "{c(WB, R['wb_tesr_line'])} (TileEntitySpecialRenderer), {c(WB, R['wb_tex_line'])} (textures/models/worktable.png), "
                + "{c(BT, R['bt_icon_line'])} (woodplain face), {c(BT, R['bt_geticon'][0])}-{R['bt_geticon'][1]} (one face for every side/meta)",
                "The workbench item is a BlockTable block item whose face is the single woodplain icon; the "
                + "animated worktable draw is the tile renderer's (client half, t_3b8cd6dd). Single meta.")
    );'''

    text_families = f'''    public static final List<TextFamily> TEXT_FAMILIES = List.of(

        // itemresource per-meta display names: func_77667_c returns
        // unlocalizedName + "." + meta ({IR}:{span(R["res_name"])}),
        // and the original ships item.ItemResource.<meta>.name for all 19 metas
        // ({res_lang_lines}). Tab: the constructor sets Thaumcraft.tabTC
        // ({IR}:{R["res_tab_line"]}) and getSubItems lists every meta but 5
        // ({IR}:{span(R["res_sub"])}).
        new TextFamily("itemresource", "item.ItemResource.<meta>.name",
                {metas(*range(19))}, "item.thaumcraft.itemresource.<meta>",
                "{c(IR, R['res_name'][0])}-{R['res_name'][1]} (func_77667_c), "
                + "{c(IR, R['res_tab_line'])} (tabTC), {c(IR, R['res_sub'][0])}-{R['res_sub'][1]} (getSubItems), "
                + "{c(LG, R['res_lang'][0])}-{R['res_lang'][18]} (the 19 keys)",
                "The port ships the per-meta getName override and all 19 keys. The BD-17 row's "
                + "\\"Resources/Construction/Equipment\\" tabs do not exist in the 4.2.3.5 tree — the "
                + "original lists every meta but 5 in its single tabTC; tabMetas IS that getSubItems "
                + "enumeration (every meta but 5).",
                {metas(*R["res_tab_metas"])}),

        // blockjarfilleditem per-meta name: func_77667_c appends ".void" on
        // meta 3 ({JF}:{span(R["jf_name"])}); the
        // original ships item.BlockJarFilledItem.name + .void.name
        // ({c(LG, R["lang_jar_line"])}, {c(LG, R["lang_jar_void_line"])}).
        new TextFamily("blockjarfilleditem", "item.BlockJarFilledItem[.void].name",
                {metas(0, 3)}, "item.thaumcraft.blockjarfilleditem[.void]",
                "{c(JF, R['jf_name'][0])}-{R['jf_name'][1]} (meta 3 -> .void), "
                + "{c(LG, R['lang_jar_line'])} + {c(LG, R['lang_jar_void_line'])} (the keys)",
                "The port ships the .void suffix in getName and both keys. No getSubItems override: "
                + "the 1.7.10 default lists one meta-0 stack, so tabMetas is that single default.",
                {metas(*R["default_tab_metas"])}),

        // itemarcanedoor: the original ships one name key, item.ItemArcaneDoor.name
        // ({c(LG, R["lang_door_line"])}); ItemArcaneDoor has no
        // func_77667_c override and one icon ({AD}:{R["ad_icon_line"]}).
        new TextFamily("itemarcanedoor", "item.ItemArcaneDoor.name",
                {metas(0)}, "block.thaumcraft.blockarcanedoor",
                "{c(LG, R['lang_door_line'])} (the key), "
                + "{c(AD, R['ad_icon_line'])} (one icon, no name override)",
                "Single-meta item; the port's label resolves through the block key (BlockItem). "
                + "No getSubItems override: the 1.7.10 default lists one meta-0 stack.",
                {metas(*R["default_tab_metas"])}),

        // itemcompassstone: the original ships one name key,
        // item.ItemCompassStone.name ({c(LG, R["lang_compass_line"])});
        // the ACTIVE icon (sinister_stone_active) is world-state driven, not
        // meta driven — getIconFromDamage picks icon[1] on meta 1 and the live
        // state icon otherwise ({CS}:{span(R["cs_geticon"])},
        // state set at {c(CS, R["cs_state_line"])}), and getSubItems lists only meta 0
        // ({CS}:{span(R["cs_sub"])}).
        new TextFamily("itemcompassstone", "item.ItemCompassStone.name",
                {metas(0)}, "item.thaumcraft.itemcompassstone",
                "{c(LG, R['lang_compass_line'])} (the key), "
                + "{c(CS, R['cs_geticon'][0])}-{R['cs_geticon'][1]} (active-icon selection), "
                + "{c(CS, R['cs_state_line'])} (state-driven icon), "
                + "{c(CS, R['cs_sub'][0])}-{R['cs_sub'][1]} (getSubItems: meta 0 only)",
                "The port ships the base key and the flat sinister_stone sprite; the state-driven active "
                + "icon is a deferred client half. getSubItems lists meta 0 only, so tabMetas is that "
                + "single meta.",
                {metas(*R["cs_tab_metas"])}),

        // blockjar block names: the original ships tile.blockJar.<meta>.name for
        // metas 0-3 (Warded/Brain/Node/Void Jar, {c(LG, R["jarblock_lang"][0])}-{R["jarblock_lang"][3]});
        // BlockJarItem's func_77667_c is the per-meta mechanism
        // ({BJI}:{span(R["jb_name"])}), and the class carries NO getSubItems
        // override, so the original's tab kept the 1.7.10 default: one meta-0 entry.
        new TextFamily("blockjar", "tile.blockJar.<meta>.name",
                {metas(0, 1, 2, 3)}, "block.thaumcraft.blockjar.<meta>",
                "{c(LG, R['jarblock_lang'][0])}-{R['jarblock_lang'][3]} (the 4 keys), "
                + "{c(BJI, R['jb_name'][0])}-{R['jb_name'][1]} (func_77667_c: unlocalizedName + '.' + meta)",
                "The port ships only the base block.thaumcraft.blockjar key today; the per-variant keys "
                + "are t_d9ff8c69's. BlockJarItem has no getSubItems override either: the original's tab "
                + "carried the single default meta-0 entry; the per-variant names ride the stack's "
                + "carriers (drops, pick-block, /give) regardless.",
                {metas(*R["default_tab_metas"])})
    );'''

    return f'''package com.jonnyutah12.thaumcraftclassic.gametest;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * BD-17 (t_4822af29) expected-set artifact — GENERATED FILE, DO NOT EDIT BY HAND.
 *
 * <p>Generated by {{@code scripts/derive_per_meta_expectations.py}} from the
 * 4.2.3.5 decompiled tree ({R["ver"]}, verified via mcmod.info) and the original
 * en_US.lang. Every meta set below was DERIVED from the original's code —
 * never copied from a card body or a ledger row — and every family carries
 * its file:line citations, computed by the script from the parsed files.
 * Re-running the script against the same tree reproduces this file
 * byte-for-byte; {{@code --check}} re-derives and diffs the committed file
 * (the drift gate).</p>
 *
 * <p>The gate that reads this artifact is {{@link PerMetaAppearanceGameTest}};
 * the meta lists live HERE and nowhere else (the card's rule: the gate never
 * hardcodes a meta list). The per-meta appearance fix cards (t_af3c986a) and
 * the per-meta text fix card (t_d9ff8c69) enumerate their work from this
 * artifact too.</p>
 *
 * <p>Prior art cross-read (NOT the derivation input): origin/wt/t_f04c44fb @
 * 675871a carries the lane's 21-family implementation table
 * (items/ItemMetaAppearance.java) + scripts/generate_itemmeta_models.py +
 * ItemMetaAppearanceGameTest; the fix cards land that work against this
 * artifact. Where the lane's measurements refine a card-body figure, this
 * file records the derived truth and flags the figure (see the
 * blockcosmeticopaque row's note on the card's "16 warded-glass metas").</p>
 */
public final class PerMetaAppearanceExpectations {{

    private PerMetaAppearanceExpectations() {{
    }}

    /** How the original made one meta's appearance differ from another's. */
    public enum Mechanism {{
        /** getIconFromDamage returns a distinct icon per meta. */
        ICON_PER_META,
        /** One sprite, tinted per meta / per stack state (a client colour half). */
        TINT_PER_META,
        /** A tinted overlay layer whose identity is the stack's aspect. */
        TINTED_OVERLAY,
        /** A live IItemRenderer / tile renderer draws the item. */
        RENDERER_DYNAMIC,
        /** A block item drawn by renderBlockAsItem: the block's side-0 face per meta. */
        BLOCK_VARIANT_SIDES,
        /** The icon varies by live world state, not by the stack's meta. */
        STATE_DRIVEN_ICON
    }}

    /** What the BD-17 gate asserts for the family, server-side. */
    public enum Expectation {{
        /** Every meta resolves a sprite selection; all selections are pairwise distinct. */
        DISTINCT_SPRITE_PER_META,
        /** The balanced meta resolves a selection distinct from every plain meta's. */
        BALANCED_VS_PLAIN,
        /** The item's model chain resolves (the dynamic half is client-owned). */
        MODEL_CHAIN_RESOLVES
    }}

    /**
     * One measured family: the port registry id, the original class, the
     * original's per-meta appearance mechanism, the gate's expectation, the
     * exact meta domain, the file:line citations, and the recorded notes.
     */
    public record Family(
            String id,
            String originalClass,
            Mechanism mechanism,
            Expectation expectation,
            Set<Integer> metas,
            String cite,
            String recorded) {{
    }}

    /**
     * One measured per-meta TEXT family (t_d9ff8c69 consumes these): the port
     * registry id, the original's lang-key shape, the metas whose name key the
     * original ships, the ported key shape, the citations, the notes, and the
     * metas the original's creative tab enumerates for the family — derived
     * from its {{@code getSubItems}} override, or the 1.7.10 {{@code Item}}
     * default (a single meta-0 stack) when the class carries none.
     */
    public record TextFamily(
            String id,
            String originalKeyShape,
            Set<Integer> metas,
            String portKeyShape,
            String cite,
            String recorded,
            Set<Integer> tabMetas) {{
    }}

{families}

{text_families}

    private static Set<Integer> metas(final int... values) {{
        final Set<Integer> set = new LinkedHashSet<>();
        for (final int v : values) {{
            set.add(v);
        }}
        return Set.copyOf(set);
    }}

    /** Every appearance-family id, in declaration order. */
    public static List<String> appearanceIds() {{
        return APPEARANCE_FAMILIES.stream().map(Family::id).toList();
    }}

    /** Every text-family id, in declaration order. */
    public static List<String> textIds() {{
        return TEXT_FAMILIES.stream().map(TextFamily::id).toList();
    }}

    /** The ids the gate must find in the registry (appearance + text families). */
    public static Set<String> allIds() {{
        final Set<String> ids = new LinkedHashSet<>(appearanceIds());
        ids.addAll(textIds());
        return Set.copyOf(ids);
    }}
}}
'''


if __name__ == "__main__":
    sys.exit(main())