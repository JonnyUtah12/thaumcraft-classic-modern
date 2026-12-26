package com.jonnyutah12.thaumcraftclassic.world;

import com.jonnyutah12.thaumcraftclassic.registration.ModDataComponents;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogVillagerProfessions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.VillagerTrades.ItemListing;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;

import java.util.ArrayList;
import java.util.List;

/**
 * The wizard's trade list (TC-M5-05c-fu3, t_3ad13d50): the port of the
 * {@code IVillageTradeHandler} half of {@code VillageWizardManager} —
 * reference {@code thaumcraft/common/lib/world/VillageWizardManager.java:19-43},
 * exactly 15 {@code MerchantRecipe}s added behind the gate
 * {@code villager.getProfession() == ConfigEntities.entWizardId} (:20).
 * The modern channel is NeoForge's {@code VillagerTradesEvent} (the event's
 * own javadoc names it the successor of {@code IVillageTradeHandler}), fired
 * once per registered profession on data load
 * ({@code VillagerTradingManager.postVillagerEvents}); the handler targets
 * {@link CatalogVillagerProfessions#WIZARD} — the profession the register
 * card (t_9aff3edb) minted for numeric id 190.
 *
 * <h2>Every literal transcribed verbatim</h2>
 * The table below is row-for-row the original's, each row cited to its line
 * in {@code VillageWizardManager.java}. Metadata rides the port's shared
 * convention ({@code thaumcraft:item_meta}, meta 0 = bare stack — the same
 * split {@code SmeltingBonuses.rollStack} and the shipped recipe JSONs use);
 * the buy side demands the meta through the {@link ItemCost} component
 * predicate so a player cannot pay gold coins (meta 18) with alumentum
 * (meta 0) — the 1.7.10 damage-value match, re-expressed. The random stack
 * bounds ({@code 20 + random.nextInt(3)} etc.) are evaluated per offer, the
 * same moment the original evaluated them (its handler ran on every trade-GUI
 * open; the modern listings re-roll on villager restock).
 *
 * <h2>maxUses / xp / priceMultiplier — measured, not invented</h2>
 * All 15 original recipes use the 2-arg {@code MerchantRecipe(buy, sell)}
 * form. The measurement card (t_e4e13a1e) read that constructor's defaults
 * from the sha1-verified 1.7.10 server jar bytecode: {@code maxUses = 7},
 * {@code uses = 0}, and <b>no {@code xp} and no {@code priceMultiplier}
 * field exists in 1.7.10</b> — a trade granted no experience and never
 * drifted in price. 1.21.1's {@code MerchantOffer} has no 2-arg form, so
 * every offer passes the measured values explicitly: {@code maxUses = 7},
 * {@code xp = 0} (the measured semantics of "no per-offer xp concept"),
 * {@code priceMultiplier = 0.0F} (the measured semantics of "no such field";
 * also the codec default).
 *
 * <h2>All fifteen trades ride level 1</h2>
 * 1.7.10 villagers had no level system — the handler's whole list was the
 * trade list, every recipe visible at once. The modern level map (1-5) has
 * no "no gating" shape, and inventing a 1-5 distribution would fabricate a
 * progression the original never had, so all fifteen listings join level 1:
 * every trade is available to a freshly-generated wizard from its first
 * interaction, faithful to the original's flat list. The platform mechanics
 * difference is inherent to the channel: a level-1 villager surfaces two
 * listings from its level-1 pool per restock ({@code Villager#getAvailableTrades}),
 * where the original surfaced all fifteen.
 *
 * <h2>Registry gating (the {@code neoforge:item_exists} posture, at runtime)</h2>
 * A row joins the pool only when both its items resolve in
 * {@link BuiltInRegistries#ITEM} — the exact posture {@code PechTradeInventory}
 * records for the pech table. Today that gates exactly one row: trade #12's
 * {@code thaumcraft:itembathsalts} is ledger row 261, still
 * {@code not_started}, so the bath-salts offer stays absent until a content
 * card registers the item — the same way the shipped recipe JSONs gate on
 * {@code neoforge:item_exists}. The other fourteen rows' items are all
 * {@code done,tested} ledger entries.
 */
@EventBusSubscriber(modid = ThaumcraftClassic.MOD_ID)
public final class VillageWizardTrades {

    /** Measured 1.7.10 2-arg {@code MerchantRecipe} default (t_e4e13a1e §5). */
    public static final int MAX_USES = 7;
    /** 1.7.10 has no per-offer xp field at all — a trade paid none (t_e4e13a1e §5). */
    public static final int XP = 0;
    /** 1.7.10 has no priceMultiplier field at all — prices never drifted (t_e4e13a1e §5). */
    public static final float PRICE_MULTIPLIER = 0.0F;

    /**
     * One transcribed recipe. {@code buyMeta}/{@code sellMeta} are the
     * original's damage values; 0 means the bare modern stack (the port's
     * meta-0 convention). {@code *CountRand > 0} adds
     * {@code random.nextInt(*CountRand)} to the base count; {@code sellMetaRand > 0}
     * makes the sell meta {@code sellMeta + random.nextInt(sellMetaRand)} —
     * the original's {@code random.nextInt(6)} shard roll and
     * {@code 3 + random.nextInt(6)} bauble-blank roll.
     */
    public record WizardTradeRow(
            int line,
            ResourceLocation buy, int buyCount, int buyCountRand, int buyMeta,
            ResourceLocation sell, int sellCount, int sellCountRand, int sellMeta, int sellMetaRand) {
    }

    private static ResourceLocation tc(final String path) {
        return ResourceLocation.fromNamespaceAndPath("thaumcraft", path);
    }

    private static ResourceLocation mc(final String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    /** The 15 rows of {@code VillageWizardManager.java:21-41}, in order. */
    public static final List<WizardTradeRow> TRADES = List.of(
            new WizardTradeRow(21, tc("itemresource"), 20, 3, 18, mc("emerald"), 1, 0, 0, 0),
            new WizardTradeRow(22, mc("emerald"), 1, 0, 0, tc("itemresource"), 1, 0, 9, 0),
            new WizardTradeRow(23, tc("itemresource"), 4, 3, 3, mc("emerald"), 1, 0, 0, 0),
            new WizardTradeRow(24, mc("emerald"), 1, 0, 0, tc("itemresource"), 1, 0, 0, 0),
            new WizardTradeRow(25, tc("itemresource"), 4, 3, 6, mc("emerald"), 1, 0, 0, 0),
            new WizardTradeRow(26, mc("emerald"), 1, 0, 0, tc("itemresource"), 1, 0, 1, 0),
            new WizardTradeRow(27, tc("itemnuggetchicken"), 24, 8, 0, mc("emerald"), 1, 0, 0, 0),
            new WizardTradeRow(28, mc("book"), 4, 3, 0, tc("itemresource"), 1, 0, 9, 0),
            new WizardTradeRow(29, tc("itemnuggetbeef"), 24, 8, 0, mc("emerald"), 1, 0, 0, 0),
            new WizardTradeRow(30, mc("emerald"), 1, 0, 0, tc("itemshard"), 2, 2, 0, 6),
            new WizardTradeRow(33, mc("emerald"), 1, 0, 0, tc("itemmanabean"), 1, 2, 0, 0),
            new WizardTradeRow(34, mc("emerald"), 5, 3, 0, tc("itembathsalts"), 1, 0, 0, 0),
            new WizardTradeRow(35, mc("emerald"), 5, 3, 0, tc("itemringrunic"), 1, 0, 0, 0),
            new WizardTradeRow(36, mc("emerald"), 5, 3, 0, tc("itemamuletvis"), 1, 0, 0, 0),
            new WizardTradeRow(37, mc("emerald"), 5, 3, 0, tc("itembaubleblanks"), 1, 0, 3, 6));

    private VillageWizardTrades() {
    }

    /**
     * The trade handler: {@code manipulateTradesForVillager}'s profession gate
     * ({@code VillageWizardManager.java:20}) becomes the event's type gate;
     * the recipe-list appends become level-1 pool appends.
     */
    @SubscribeEvent
    public static void addWizardTrades(final VillagerTradesEvent event) {
        if (event.getType() != CatalogVillagerProfessions.WIZARD.get()) {
            return;
        }
        final List<ItemListing> levelOne = event.getTrades().get(1);
        for (final WizardTradeRow row : TRADES) {
            if (isLive(row)) {
                levelOne.add(listing(row));
            }
        }
    }

    /** The rows whose buy AND sell items are registered — the pool's draw space. */
    public static List<WizardTradeRow> liveRows() {
        final List<WizardTradeRow> live = new ArrayList<>();
        for (final WizardTradeRow row : TRADES) {
            if (isLive(row)) {
                live.add(row);
            }
        }
        return live;
    }

    /** Is this row resolvable right now? (the {@code neoforge:item_exists} posture) */
    public static boolean isLive(final WizardTradeRow row) {
        return BuiltInRegistries.ITEM.get(row.buy()) != Items.AIR
                && BuiltInRegistries.ITEM.get(row.sell()) != Items.AIR;
    }

    /** The listing for one row (package-visible surface for the probes). */
    public static ItemListing listing(final WizardTradeRow row) {
        return (trader, random) -> offer(row, random);
    }

    /**
     * The offer for one row: the original's {@code new MerchantRecipe(buy, sell)}
     * with the measured defaults passed explicitly. Draws happen in the
     * original's argument order — buy count, then sell count, then sell meta —
     * so a scripted stream replays the original's stack sizes exactly.
     * {@code null} if a row's item vanished between event time and offer time.
     */
    public static MerchantOffer offer(final WizardTradeRow row, final RandomSource random) {
        final Item buyItem = BuiltInRegistries.ITEM.get(row.buy());
        final Item sellItem = BuiltInRegistries.ITEM.get(row.sell());
        if (buyItem == Items.AIR || sellItem == Items.AIR) {
            return null;
        }
        ItemCost cost = new ItemCost(buyItem, buyCount(row, random));
        if (row.buyMeta() > 0) {
            final int meta = row.buyMeta();
            cost = cost.withComponents(builder ->
                    builder.expect(ModDataComponents.ITEM_META.get(), meta));
        }
        final ItemStack result = new ItemStack(sellItem, sellCount(row, random));
        final int meta = sellMeta(row, random);
        if (meta > 0) {
            result.set(ModDataComponents.ITEM_META.get(), meta);
        }
        return new MerchantOffer(cost, result, MAX_USES, XP, PRICE_MULTIPLIER);
    }

    /** {@code buyCount + random.nextInt(buyCountRand)} — 0 rand = fixed base. */
    public static int buyCount(final WizardTradeRow row, final RandomSource random) {
        return row.buyCount() + (row.buyCountRand() > 0 ? random.nextInt(row.buyCountRand()) : 0);
    }

    /** {@code sellCount + random.nextInt(sellCountRand)} — 0 rand = fixed base. */
    public static int sellCount(final WizardTradeRow row, final RandomSource random) {
        return row.sellCount() + (row.sellCountRand() > 0 ? random.nextInt(row.sellCountRand()) : 0);
    }

    /** {@code sellMeta + random.nextInt(sellMetaRand)} — 0 rand = fixed meta. */
    public static int sellMeta(final WizardTradeRow row, final RandomSource random) {
        return row.sellMeta() + (row.sellMetaRand() > 0 ? random.nextInt(row.sellMetaRand()) : 0);
    }
}
