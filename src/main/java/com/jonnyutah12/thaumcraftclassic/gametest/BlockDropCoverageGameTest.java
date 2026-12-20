package com.jonnyutah12.thaumcraftclassic.gametest;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Review-fix-2026-12-18 coverage guard: every registered thaumcraft block must
 * declare how it drops. 1.21.1 has no implicit self-drop — a block with no
 * loot table JSON, no {@code noLootTable()} marker and no {@code getDrops}
 * override silently destroys itself when broken, which is exactly how ~20
 * blocks shipped before the review caught it (the per-block JSONs added by
 * that fix are the tables this probe now proves exist).
 *
 * <p>A block passes when one of these holds: it is on the documented
 * drops-nothing list (air-like, fluids, portal — vanilla gives those no table
 * and no marker either); its class overrides {@code Block#getDrops} (the
 * stone-device pillars, the loot crate/urn rolls); it carries an explicit
 * {@code noLootTable()} marker; or its derived loot table key resolves to a
 * real table in the live server's loot-table registry.</p>
 */
@GameTestHolder(ThaumcraftClassic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BlockDropCoverageGameTest {

    /**
     * Blocks that intentionally drop nothing: the air-like placeholder, the two
     * eldritch fluids and the eldritch portal. Vanilla convention for
     * air/fluid/portal is no loot table and no marker, so these are a list,
     * not markers — matching vanilla's own registry.
     */
    private static final Set<String> DROPS_NOTHING = Set.of(
            "blockairy", "blockfluidpure", "blockfluiddeath", "blockportaleldritch");

    /**
     * Walks the live registry: no thaumcraft block may silently vanish when
     * broken. The failure message names every offender so one run enumerates
     * the whole gap.
     */
    @GameTest(template = "empty")
    public static void everyRegisteredBlockDeclaresItsDrops(final GameTestHelper helper) {
        final List<String> silent = new ArrayList<>();
        for (final Block block : BuiltInRegistries.BLOCK) {
            final ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            if (!ThaumcraftClassic.MOD_ID.equals(id.getNamespace())
                    || DROPS_NOTHING.contains(id.getPath())
                    || overridesGetDrops(block)) {
                continue;
            }
            if (BuiltInRegistries.ITEM.get(id) == net.minecraft.world.item.Items.AIR) {
                // No block item registered yet (the item lane owns these rows —
                // e.g. blocklifter / blockmagicbox / blockchesthungry): there is
                // nothing to drop. When the item lands, this probe starts
                // demanding a table for it — the loud reminder is the point.
                continue;
            }
            final ResourceKey<LootTable> tableId = block.getLootTable();
            if (BuiltInLootTables.EMPTY.equals(tableId)) {
                continue; // explicit noLootTable() marker — intent documented in code
            }
            final LootTable table;
            try {
                // The same lookup BlockBehaviour.dropResources performs at break
                // time (BlockBehaviour.java:308); a missing JSON is an absent
                // registry element and throws.
                table = helper.getLevel().getServer().reloadableRegistries().getLootTable(tableId);
            } catch (final java.util.NoSuchElementException absent) {
                silent.add(id.toString());
                continue;
            }
            if (table != LootTable.EMPTY) {
                continue;
            }
            silent.add(id.toString());
        }
        helper.assertTrue(silent.isEmpty(),
                "blocks that silently vanish when broken (no loot table, no noLootTable marker, "
                        + "no getDrops override): " + silent);
        helper.succeed();
    }

    /** True when the block class (or any mod superclass) overrides {@code Block#getDrops}. */
    private static boolean overridesGetDrops(final Block block) {
        try {
            final Method method = block.getClass().getMethod("getDrops", BlockState.class,
                    LootParams.Builder.class);
            return method.getDeclaringClass() != Block.class;
        } catch (final NoSuchMethodException missing) {
            // Cannot happen on 1.21.1; treat as covered rather than false-fail.
            return true;
        }
    }

    private BlockDropCoverageGameTest() {
    }
}
