package com.jonnyutah12.thaumcraftclassic.worldgen;

import java.util.Random;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;

/**
 * Datapack biome keys the code paths need (TC-M5-05c-fu2). Like
 * {@code TaintBiomes.TAINT_BIOME}, the biomes themselves are datapack objects
 * under {@code data/thaumcraft/worldgen/biome/}; only the keys live here.
 */
public final class TcBiomes {

    /**
     * Datapack biome id (the content-mapping.csv {@code new_id} contract, row
     * {@code Thaumcraft:biome.BiomeGenMagicalForest}).
     */
    public static final ResourceKey<Biome> MAGICAL_FOREST =
            ResourceKey.create(Registries.BIOME,
                    ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID,
                            "biome.biomegenmagicalforest"));

    private TcBiomes() {
    }
}
