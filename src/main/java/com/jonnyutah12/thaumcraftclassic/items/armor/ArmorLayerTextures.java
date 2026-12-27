package com.jonnyutah12.thaumcraftclassic.items.armor;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import org.jetbrains.annotations.Nullable;

/**
 * Worn-armour layer textures for the landed armour families (TC-M7-01-r5,
 * t_6d77aaac): the {@code getArmorTexture} answers of the four original
 * classes, as the published overlay paths of
 * {@code docs/asset-mapping.csv} rows 914/958/959/1021-1024/1042-1043.
 *
 * <h2>Why the item hook, not the material layers</h2>
 * 1.21.1 resolves a material layer through
 * {@code ArmorMaterial.Layer#resolveTexture} to the forced layout
 * {@code textures/models/armor/<path>_layer_<1|2><suffix>.png}, so a material
 * layer can never name the original's published paths
 * ({@code textures/models/thaumium_1.png} and friends — D-004 keeps those
 * exact paths as the overlay contract). The seam that can name any path is
 * NeoForge's {@code IItemExtension#getArmorTexture(ItemStack, Entity,
 * EquipmentSlot, ArmorMaterial.Layer, boolean)}: {@code HumanoidArmorLayer}
 * asks it per material layer and falls back to {@code layer.texture(innerModel)}
 * when it answers null ({@code ClientHooks.getArmorTexture}, 21.1.259).
 *
 * <h2>The D-004 posture (state also carried in the commit)</h2>
 * The skins are All Rights Reserved and ship only in the asset overlay
 * (D-004), so every answer is presence-gated by {@link #wornLayerIfPublished}:
 * a code-only build has no PNG, the hook answers null, and the piece keeps
 * wearing its armour-material layer stand-in exactly as before this card.
 * The wiring is therefore overlay-build-visible: install the overlay and the
 * original skins appear; without it nothing changes.
 *
 * <h2>The second material layer</h2>
 * The original drew two passes for the dyeable family (base + {@code type !=
 * null} overlay answer, {@code ItemRobeArmor.java:109-117}) and a second
 * textured pass for the harness backpack ({@code ModelHoverHarness.java:52}).
 * 1.21.1 drives the pass count from {@code ArmorMaterial.layers()}, so the
 * SPECIAL material carries the vanilla-leather twin pair
 * ({@code ArmorMaterials.LEATHER}: dyeable base + non-dyeable overlay) and
 * each item answers per layer — {@link #isSecondLayer} tells the item which
 * pass the renderer is on.
 *
 * <p>The pure mapping methods below are the original's answers without the
 * client gate, so the parity test can pin them on a dedicated server; the
 * gate itself only ever runs inside the client armor renderer.</p>
 */
public final class ArmorLayerTextures {

    /** {@code ItemThaumiumArmor.java:46-55}: helmet/chest/boots layer. */
    public static final ResourceLocation THAUMIUM_1 = skin("thaumium_1.png");
    /** {@code ItemThaumiumArmor.java:46-55}: the leggings layer. */
    public static final ResourceLocation THAUMIUM_2 = skin("thaumium_2.png");
    /** {@code ItemRobeArmor.java:109-117}: robe chest/boots base. */
    public static final ResourceLocation ROBES_1 = skin("robes_1.png");
    /** {@code ItemRobeArmor.java:109-117}: robe chest/boots dye overlay. */
    public static final ResourceLocation ROBES_1_OVERLAY = skin("robes_1_overlay.png");
    /** {@code ItemRobeArmor.java:109-117}: robe legs base. */
    public static final ResourceLocation ROBES_2 = skin("robes_2.png");
    /** {@code ItemRobeArmor.java:109-117}: robe legs dye overlay. */
    public static final ResourceLocation ROBES_2_OVERLAY = skin("robes_2_overlay.png");
    /** {@code ItemGoggles.java:55-57}: the one answer, every call. */
    public static final ResourceLocation GOGGLES = skin("goggles.png");
    /** {@code ItemHoverHarness.java:66-68}: the worn harness layer. */
    public static final ResourceLocation HOVER_HARNESS = skin("hoverharness.png");
    /**
     * {@code ModelHoverHarness.java:52}: the original's second harness texture
     * (the OBJ backpack's sheet). The port rides it on the material's second
     * layer until the model lane lands the OBJ geometry.
     */
    public static final ResourceLocation HOVER_HARNESS_2 = skin("hoverharness2.png");

    private static ResourceLocation skin(final String name) {
        return ResourceLocation.fromNamespaceAndPath(
                ThaumcraftClassic.MOD_ID, "textures/models/" + name);
    }

    /**
     * The original keys the answer on the piece ({@code ItemThaumiumArmor
     * .java:46-55}): the leggings draw {@code thaumium_2.png}, every other
     * piece {@code thaumium_1.png}. The port's per-slot items carry the same
     * split on {@code type}.
     */
    public static ResourceLocation thaumiumWornLayer(final ArmorItem.Type type) {
        return type == ArmorItem.Type.LEGGINGS ? THAUMIUM_2 : THAUMIUM_1;
    }

    /**
     * The original ({@code ItemRobeArmor.java:109-117}): chest and boots draw
     * {@code robes_1.png}, legs {@code robes_2.png}, and the {@code type !=
     * null} overlay call answers the matching {@code _overlay} sheet. The
     * 1.21.1 overlay call is the material's second layer pass.
     */
    public static ResourceLocation robeWornLayer(final ArmorItem.Type type,
                                                 final boolean overlayLayer) {
        if (type == ArmorItem.Type.LEGGINGS) {
            return overlayLayer ? ROBES_2_OVERLAY : ROBES_2;
        }
        return overlayLayer ? ROBES_1_OVERLAY : ROBES_1;
    }

    /**
     * The original ({@code ItemGoggles.java:55-57}) answers {@code goggles
     * .png} unconditionally — base call and overlay call alike — and the runic
     * goggles are the same sheet tinted, so {@code runic_goggles.png} stays
     * UNUSED (the audit's census row says the original never consumed it).
     */
    public static ResourceLocation gogglesWornLayer() {
        return GOGGLES;
    }

    /**
     * First pass: the original's {@code getArmorTexture} answer
     * ({@code ItemHoverHarness.java:66-68}, {@code hoverharness.png}).
     * Second pass: {@code hoverharness2.png}, the texture the original's
     * custom model bound for the OBJ backpack ({@code ModelHoverHarness
     * .java:52}); until that geometry lands the pass rides the vanilla body
     * model, recorded in {@code ItemHoverHarness}'s javadoc.
     */
    public static ResourceLocation hoverHarnessWornLayer(final boolean secondLayer) {
        return secondLayer ? HOVER_HARNESS_2 : HOVER_HARNESS;
    }

    /**
     * Which pass of a two-layer material the renderer is on. The identity
     * comparison is sound: {@code HumanoidArmorLayer} passes the instances
     * out of this very material's {@code layers()} list.
     */
    public static boolean isSecondLayer(final ArmorMaterial material,
                                        final ArmorMaterial.Layer layer) {
        final List<ArmorMaterial.Layer> layers = material.layers();
        return layers.size() > 1 && layer == layers.get(1);
    }

    /**
     * The D-004 gate: answer the skin only when the overlay actually ships
     * it. A code-only build (no ARR PNGs) answers null and the piece keeps
     * the armour-material layer stand-in; the client armor renderer is the
     * only caller, and the dist guard keeps the client classes untouched
     * anywhere else.
     */
    @Nullable
    public static ResourceLocation wornLayerIfPublished(final ResourceLocation skin) {
        if (FMLEnvironment.dist != Dist.CLIENT) {
            return null;
        }
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.getResourceManager() == null) {
            return null;
        }
        // 1.21.1's presence probe: ResourceProvider.getResource answers null for
        // an absent path (hasResource/contains were retired upstream).
        return minecraft.getResourceManager().getResource(skin) != null ? skin : null;
    }

    private ArmorLayerTextures() {
    }
}
