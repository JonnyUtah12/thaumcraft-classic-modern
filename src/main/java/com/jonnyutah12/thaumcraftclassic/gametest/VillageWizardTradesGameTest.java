package com.jonnyutah12.thaumcraftclassic.gametest;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.registration.ModDataComponents;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogVillagerProfessions;
import com.jonnyutah12.thaumcraftclassic.world.VillageWizardTrades;
import com.jonnyutah12.thaumcraftclassic.world.VillageWizardTrades.WizardTradeRow;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.npc.VillagerTrades.ItemListing;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * The wizard trade list in the live server (TC-M5-05c-fu3, t_3ad13d50): the
 * 15 transcribed recipes ({@code VillageWizardManager.java:21-41}) reach the
 * {@code thaumcraft:wizard} profession through {@code VillagerTradesEvent},
 * every offer carries the measured 1.7.10 2-arg {@code MerchantRecipe}
 * defaults (maxUses 7, no xp, no price drift), the literals resolve exactly,
 * and the unregistered bath-salts row stays gated.
 *
 * <p>The transcription arithmetic (row order, counts, metas, draw order) is
 * pinned offline by {@code VillageWizardTradesTest}; these probes own what
 * only a live server can show: the event wiring actually populated
 * {@code VillagerTrades.TRADES} for our profession, the items resolve out of
 * the live registries, the {@code ItemCost} component predicate really
 * refuses a wrong-meta payment, and the {@code neoforge:item_exists}-style
 * gate holds against the real registry state.</p>
 */
@GameTestHolder(ThaumcraftClassic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VillageWizardTradesGameTest {

    private VillageWizardTradesGameTest() {
    }

    /** A stream that always answers 0 — every random bound collapses to its base. */
    private static final class ZeroRandom implements RandomSource {
        @Override
        public int nextInt(final int bound) {
            return 0;
        }

        @Override
        public int nextInt() {
            return 0;
        }

        @Override
        public long nextLong() {
            return 0L;
        }

        @Override
        public boolean nextBoolean() {
            return false;
        }

        @Override
        public float nextFloat() {
            return 0F;
        }

        @Override
        public double nextDouble() {
            return 0D;
        }

        @Override
        public double nextGaussian() {
            return 0D;
        }

        @Override
        public void setSeed(final long seed) {
            // the zero stream ignores seeds
        }

        @Override
        public RandomSource fork() {
            return this;
        }

        @Override
        public net.minecraft.world.level.levelgen.PositionalRandomFactory forkPositional() {
            return null;
        }
    }

    private static ItemStack metaStack(final ResourceLocation id, final int count, final int meta) {
        final ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(id), count);
        if (meta > 0) {
            stack.set(ModDataComponents.ITEM_META.get(), meta);
        }
        return stack;
    }

    /**
     * The event wiring shipped: the live {@code VillagerTrades.TRADES} map
     * carries the wizard profession with exactly the live rows on level 1 and
     * nothing on levels 2-5 (the original's flat list — no level gating).
     */
    @GameTest(template = "empty")
    public static void wizardTradePoolShipsOnLevelOne(final GameTestHelper helper) {
        final VillagerProfession wizard = CatalogVillagerProfessions.WIZARD.get();
        final Int2ObjectMap<ItemListing[]> trades = VillagerTrades.TRADES.get(wizard);
        helper.assertTrue(trades != null, "VillagerTrades.TRADES has no entry for thaumcraft:wizard "
                + "— the VillagerTradesEvent handler never populated the profession");
        final int live = VillageWizardTrades.liveRows().size();
        helper.assertTrue(trades.get(1) != null && trades.get(1).length == live,
                "level-1 pool holds " + (trades.get(1) == null ? 0 : trades.get(1).length)
                        + " listings, expected the " + live + " live rows");
        for (int level = 2; level <= 5; level++) {
            final ItemListing[] higher = trades.get(level);
            helper.assertTrue(higher == null || higher.length == 0,
                    "level " + level + " must be empty — the original had no level progression");
        }
        helper.succeed();
    }

    /**
     * Every live listing produces an offer carrying the measured defaults:
     * maxUses 7 (the 1.7.10 2-arg constructor's {@code bipush 7}), xp 0
     * (1.7.10 has no per-offer xp field), priceMultiplier 0.0 (no such field
     * either), uses 0 and demand 0 (the constructor's pinned delegations).
     */
    @GameTest(template = "empty")
    public static void offersCarryTheMeasuredMerchantRecipeDefaults(final GameTestHelper helper) {
        final RandomSource random = RandomSource.create(20261226L);
        for (final WizardTradeRow row : VillageWizardTrades.liveRows()) {
            final MerchantOffer offer = VillageWizardTrades.listing(row).getOffer(null, random);
            helper.assertTrue(offer != null, "live row :" + row.line() + " produced no offer");
            helper.assertTrue(offer.getMaxUses() == VillageWizardTrades.MAX_USES,
                    "row :" + row.line() + " maxUses=" + offer.getMaxUses() + ", measured default is 7");
            helper.assertTrue(offer.getXp() == VillageWizardTrades.XP,
                    "row :" + row.line() + " xp=" + offer.getXp() + ", 1.7.10 trades paid no xp");
            helper.assertTrue(offer.getPriceMultiplier() == VillageWizardTrades.PRICE_MULTIPLIER,
                    "row :" + row.line() + " priceMultiplier=" + offer.getPriceMultiplier()
                            + ", 1.7.10 has no price drift");
            helper.assertTrue(offer.getUses() == 0 && offer.getDemand() == 0,
                    "row :" + row.line() + " must start at uses=0 demand=0 (measured ctor pins)");
        }
        helper.succeed();
    }

    /**
     * The literals resolve exactly. Under the zero stream every count is its
     * base and every random meta its floor, so each offer must equal the
     * original line: same buy item + count + meta, same sell item + count +
     * meta. The meta-18 buy additionally proves the ItemCost component
     * predicate: a bare (meta-0) itemresource stack must NOT satisfy a
     * gold-coin cost — the 1.7.10 damage match, re-expressed.
     */
    @GameTest(template = "empty")
    public static void offerLiteralsMatchTheOriginalLines(final GameTestHelper helper) {
        final RandomSource zero = new ZeroRandom();
        for (final WizardTradeRow row : VillageWizardTrades.liveRows()) {
            final MerchantOffer offer = VillageWizardTrades.listing(row).getOffer(null, zero);
            helper.assertTrue(offer != null, "row :" + row.line() + " produced no offer");
            final ItemStack expectedCost =
                    metaStack(row.buy(), row.buyCount(), row.buyMeta());
            final ItemStack expectedResult =
                    metaStack(row.sell(), row.sellCount(), row.sellMeta());
            helper.assertTrue(ItemStack.isSameItemSameComponents(offer.getBaseCostA(), expectedCost),
                    "row :" + row.line() + " cost is "
                            + BuiltInRegistries.ITEM.getKey(offer.getBaseCostA().getItem())
                            + " x" + offer.getBaseCostA().getCount() + " meta "
                            + offer.getBaseCostA().get(ModDataComponents.ITEM_META.get())
                            + ", expected " + row.buy() + " x" + row.buyCount() + " meta " + row.buyMeta());
            helper.assertTrue(ItemStack.isSameItemSameComponents(offer.getResult(), expectedResult),
                    "row :" + row.line() + " result is "
                            + BuiltInRegistries.ITEM.getKey(offer.getResult().getItem())
                            + " x" + offer.getResult().getCount() + " meta "
                            + offer.getResult().get(ModDataComponents.ITEM_META.get())
                            + ", expected " + row.sell() + " x" + row.sellCount() + " meta " + row.sellMeta());
        }
        // the meta-precise payment check on the flagship row (:21, 20 gold coins)
        final MerchantOffer coins = VillageWizardTrades
                .listing(VillageWizardTrades.TRADES.get(0)).getOffer(null, new ZeroRandom());
        helper.assertTrue(coins.satisfiedBy(metaStack(VillageWizardTrades.TRADES.get(0).buy(), 20, 18),
                        ItemStack.EMPTY),
                "20 gold coins (itemresource meta 18) must satisfy the :21 cost");
        helper.assertTrue(!coins.satisfiedBy(metaStack(VillageWizardTrades.TRADES.get(0).buy(), 20, 0),
                        ItemStack.EMPTY),
                "20 alumentum (bare itemresource) must NOT satisfy the :21 gold-coin cost");
        helper.succeed();
    }

    /**
     * The bath-salts row (VillageWizardManager.java:34) stays gated while
     * {@code thaumcraft:itembathsalts} is unregistered (ledger row 261,
     * not_started) — the {@code neoforge:item_exists} posture at runtime, the
     * same shape {@code PechTradeChestPool} ships. The table itself always
     * carries all 15 rows so a future content card flips the row live by
     * registering the item alone.
     */
    @GameTest(template = "empty")
    public static void bathSaltsRowStaysGatedWhileUnregistered(final GameTestHelper helper) {
        helper.assertTrue(VillageWizardTrades.TRADES.size() == 15,
                "the table must always carry all 15 transcribed rows, found "
                        + VillageWizardTrades.TRADES.size());
        final ResourceLocation salts = ResourceLocation.fromNamespaceAndPath("thaumcraft", "itembathsalts");
        final boolean saltsRegistered = BuiltInRegistries.ITEM.get(salts) != Items.AIR;
        final int live = VillageWizardTrades.liveRows().size();
        if (saltsRegistered) {
            helper.assertTrue(live == 15,
                    "bath salts are registered, so all 15 rows must be live, found " + live);
        } else {
            helper.assertTrue(live == 14,
                    "with bath salts unregistered exactly 14 rows must be live, found " + live);
            final Int2ObjectMap<ItemListing[]> trades =
                    VillagerTrades.TRADES.get(CatalogVillagerProfessions.WIZARD.get());
            final RandomSource zero = new ZeroRandom();
            for (final ItemListing listing : trades.get(1)) {
                final MerchantOffer offer = listing.getOffer(null, zero);
                helper.assertTrue(offer == null
                                || !BuiltInRegistries.ITEM.getKey(offer.getResult().getItem()).equals(salts),
                        "no pool listing may resolve to the gated bath-salts result");
            }
        }
        helper.succeed();
    }

    /**
     * The type gate: the handler adds nothing to any other profession — the
     * event fires once per profession and only {@code thaumcraft:wizard}
     * passes the gate (the original's {@code getProfession() == entWizardId}
     * check at {@code VillageWizardManager.java:20}).
     */
    @GameTest(template = "empty")
    public static void handlerIgnoresEveryOtherProfession(final GameTestHelper helper) {
        for (final VillagerProfession profession : BuiltInRegistries.VILLAGER_PROFESSION) {
            if (profession == CatalogVillagerProfessions.WIZARD.get()) {
                continue;
            }
            final Int2ObjectMap<List<ItemListing>> trades = new Int2ObjectOpenHashMap<>();
            for (int level = 1; level <= 5; level++) {
                trades.put(level, NonNullList.create());
            }
            VillageWizardTrades.addWizardTrades(
                    new net.neoforged.neoforge.event.village.VillagerTradesEvent(
                            trades, profession, helper.getLevel().registryAccess()));
            for (int level = 1; level <= 5; level++) {
                helper.assertTrue(trades.get(level).isEmpty(),
                        "the wizard handler leaked " + trades.get(level).size()
                                + " listing(s) into profession "
                                + BuiltInRegistries.VILLAGER_PROFESSION.getKey(profession)
                                + " level " + level);
            }
        }
        helper.succeed();
    }
}
