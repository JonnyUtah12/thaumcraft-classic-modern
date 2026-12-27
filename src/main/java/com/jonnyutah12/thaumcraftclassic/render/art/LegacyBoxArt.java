package com.jonnyutah12.thaumcraftclassic.render.art;

/**
 * The shared box vocabulary for the machine world-art plans (TC-M7-01-r7 /
 * t_b53c8766): a legacy {@code ModelRenderer} box transcribed to block-unit
 * extents plus per-face UV rects.
 *
 * <p>The unwrap is the 1.7.10 {@code ModelBox} quadList, verified against the
 * vanilla constructor: DOWN {@code (u+d,v)-(u+d+w,v+d)}; UP {@code
 * (u+d+w,v)-(u+d+2w,v+d)}; NORTH {@code (u+d,v+d)-(u+d+w,v+d+h)}; SOUTH
 * {@code (u+d+w+d,v+d)-(u+2d+2w,v+d+h)}; WEST {@code (u,v+d)-(u+d,v+d+h)};
 * EAST {@code (u+d+w,v+d)-(u+d+w+d,v+d+h)} — normalized by the box's own
 * texture size (each {@code ModelRenderer.setTextureSize} call ships per
 * part). The v coordinate needs no flip: Minecraft uploads the image's top row
 * at v=0 in both 1.7.10 ({@code TextureUtil}) and 1.21.1 ({@code
 * SpriteLoader}), so the legacy rect is what 1.21.1 must name.</p>
 *
 * <p>The legacy {@code mirror} flag is deliberately not reproduced: 1.7.10
 * reads it when {@code addBox} runs, and the Techne exporter that generated
 * every Thaumcraft {@code ModelRenderer} model sets {@code mirror = true}
 * AFTER the addBox call, so it never took effect in the original.</p>
 */
public final class LegacyBoxArt {

    /** One legacy box: block-unit extents + per-face UV rects ({@code u0, v0, u1, v1}, v0 = rect top). */
    public record PartBox(float[] from, float[] to,
            float[] uvUp, float[] uvDown, float[] uvNorth, float[] uvSouth, float[] uvWest, float[] uvEast) {
    }

    /** A part plus its {@code setRotationPoint} pivot (pixel units). */
    public record Part(PartBox box, float[] rotationPoint) {
    }

    /** The transcription described in the class javadoc; coordinates in pixel units. */
    public static PartBox legacyBox(final int u, final int v, final float x, final float y, final float z,
            final float w, final float h, final float d, final int texW, final int texH) {
        final float tw = texW, th = texH;
        return new PartBox(
                new float[] {x / 16.0F, y / 16.0F, z / 16.0F},
                new float[] {(x + w) / 16.0F, (y + h) / 16.0F, (z + d) / 16.0F},
                new float[] {(u + d + w) / tw, v / th, (u + d + w + w) / tw, (v + d) / th},
                new float[] {(u + d) / tw, v / th, (u + d + w) / tw, (v + d) / th},
                new float[] {(u + d) / tw, (v + d) / th, (u + d + w) / tw, (v + d + h) / th},
                new float[] {(u + d + w + d) / tw, (v + d) / th, (u + d + w + d + w) / tw, (v + d + h) / th},
                new float[] {u / tw, (v + d) / th, (u + d) / tw, (v + d + h) / th},
                new float[] {(u + d + w) / tw, (v + d) / th, (u + d + w + d) / tw, (v + d + h) / th});
    }

    private LegacyBoxArt() {
    }
}
