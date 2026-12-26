package com.jonnyutah12.thaumcraftclassic.worldgen;

import java.util.Random;
import net.minecraft.util.RandomSource;

/**
 * Adapter that lets the ported 1.7.10 generators (which take a
 * {@link java.util.Random}) draw from the single {@link RandomSource} stream
 * a feature receives, so pass order keeps the original's RNG stream
 * (TC-M5-05c-fu2). Only the methods the ported generators call are
 * delegated; {@code setSeed} forwards to the source so a generator seeding
 * its own internal stream consumes the same value the original did.
 */
final class RandomSourceBackedRandom extends Random {

    private final RandomSource source;

    RandomSourceBackedRandom(final RandomSource source) {
        this.source = source;
    }

    @Override
    public int nextInt() {
        return source.nextInt();
    }

    @Override
    public int nextInt(final int bound) {
        return source.nextInt(bound);
    }

    @Override
    public long nextLong() {
        return source.nextLong();
    }

    @Override
    public float nextFloat() {
        return source.nextFloat();
    }

    @Override
    public double nextDouble() {
        return source.nextDouble();
    }

    @Override
    public boolean nextBoolean() {
        return source.nextBoolean();
    }

    @Override
    public void setSeed(final long seed) {
        // java.util.Random's constructor calls this overridable setSeed
        // (Random.java subclass branch) BEFORE this subclass assigns its
        // field, so the constructor-time call must be a no-op; every later
        // setSeed forwards to the source as documented.
        if (source != null) {
            source.setSeed(seed);
        }
    }
}
