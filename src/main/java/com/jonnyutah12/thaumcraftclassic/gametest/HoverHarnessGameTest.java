package com.jonnyutah12.thaumcraftclassic.gametest;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.accessory.AccessoryService;
import com.jonnyutah12.thaumcraftclassic.accessory.AccessorySlot;
import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.aspect.EssentiaContainer;
import com.jonnyutah12.thaumcraftclassic.items.ItemJarFilled;
import com.jonnyutah12.thaumcraftclassic.items.armor.Hover;
import com.jonnyutah12.thaumcraftclassic.registration.ModDataComponents;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogArmor;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogBaubles;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * t_a16c417d acceptance: the hover harness's slot contract and toggle hold
 * identically under BOTH accessory configurations (the suite runs with the
 * Curios bridge on the default classpath and with the built-in fallback under
 * {@code -Ptc.noCurios}, the same two arms as {@code AccessoryGameTest}).
 *
 * <p>Every probe pins one literal of the original
 * ({@code reference/decompiled/thaumcraft/thaumcraft/}): the one-slot jar
 * inventory ({@code common/container/InventoryHoverHarness.java:12},
 * {@code :63-65}), its validator ({@code :71-80}), the toggle's fuel gate
 * ({@code common/items/armor/Hover.java:28-55}), the drain interval
 * ({@code :164}, {@code 360.0F * mod} with the girdle's {@code 0.8F} at
 * {@code :154-156}) and the persisted-flag restore
 * ({@code :66-71}). The girdle is equipped through the provider-independent
 * {@link AccessoryService} facade — the Curios bridge and the fallback report
 * the same {@code (BELT, 0, stack)} triple, so the drain arithmetic probed
 * here is the same in both arms by construction.</p>
 */
@GameTestHolder(ThaumcraftClassic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HoverHarnessGameTest {

    /**
     * Probe 1: the slot contract — one slot, the original's validator, and
     * the jar/charge/hover-flag round-trip on the harness stack.
     */
    @GameTest(template = "empty")
    public static void harnessCarriesOneValidatedJarSlot(final GameTestHelper helper) {
        Hover.resetForTest();
        helper.assertTrue(Hover.SLOT_COUNT == 1,
                "the harness must carry exactly 1 slot (InventoryHoverHarness.java:12, :63-65), got "
                        + Hover.SLOT_COUNT);
        helper.assertTrue(Hover.SLOT_INDEX == 0,
                "the slot's container index must be 0 (ContainerHoverHarness.java:30)");
        helper.assertTrue("container.hoverharness".equals(Hover.CONTAINER_TITLE),
                "the container title key must be the original's (InventoryHoverHarness.java:83)");

        // The validator: a filled jar with ENERGY (potentia) passes; everything
        // the original's func_94041_b rejects fails (InventoryHoverHarness.java:71-80).
        helper.assertTrue(Hover.acceptsJar(potentiaJar(8)),
                "a jar holding potentia must be accepted (InventoryHoverHarness.java:71-80)");
        helper.assertTrue(!Hover.acceptsJar(ItemJarFilled.stack(ItemJarFilled.META_WARDED)),
                "an empty jar must be rejected (no aspects)");
        helper.assertTrue(!Hover.acceptsJar(otherAspectJar(4)),
                "a jar without ENERGY must be rejected");
        helper.assertTrue(!Hover.acceptsJar(new ItemStack(Items.DIRT)),
                "a non-jar item must be rejected");
        helper.assertTrue(!Hover.acceptsJar(ItemStack.EMPTY),
                "an empty stack must be rejected");

        // The jar round-trip on the harness stack (the container-close write-back,
        // ContainerHoverHarness.java:104-125).
        final ItemStack harness = new ItemStack(CatalogArmor.ITEM_HOVER_HARNESS.get());
        helper.assertTrue(Hover.getJar(harness).isEmpty(), "a fresh harness carries no jar");
        Hover.setJar(harness, potentiaJar(8));
        helper.assertTrue(Hover.getJar(harness).is(ItemJarFilled.stack(ItemJarFilled.META_WARDED).getItem()),
                "the jar must round-trip through the harness stack");
        helper.assertTrue(Hover.readFuel(harness) == 8, "the fuel read must see 8 potentia, got "
                + Hover.readFuel(harness));
        Hover.setJar(harness, ItemStack.EMPTY);
        helper.assertTrue(Hover.getJar(harness).isEmpty(), "emptying the slot must clear the jar");
        helper.assertTrue(Hover.readFuel(harness) == 0, "an emptied harness has no fuel");

        // The charge counter and the persisted hover flag (Hover.java:158-169, :66-71).
        helper.assertTrue(Hover.getCharge(harness) == 0, "an absent charge counter reads 0");
        harness.set(ModDataComponents.HARNESS_CHARGE.get(), 42);
        helper.assertTrue(Hover.getCharge(harness) == 42, "the charge counter must round-trip");
        helper.assertTrue(!harness.has(ModDataComponents.HARNESS_HOVER.get()),
                "a fresh harness carries no hover flag");
        harness.set(ModDataComponents.HARNESS_HOVER.get(), true);
        helper.assertTrue(harness.has(ModDataComponents.HARNESS_HOVER.get())
                        && Boolean.TRUE.equals(harness.get(ModDataComponents.HARNESS_HOVER.get())),
                "the hover flag must round-trip with presence semantics");
        Hover.resetForTest();
        helper.succeed();
    }

    /**
     * Probe 2: the toggle — the fuel gate ({@code Hover.java:41-42}: enabling
     * without fuel is refused), the flip ({@code :44}, {@code :53}) and the
     * live-state accessors ({@code :57-63}).
     */
    @GameTest(template = "empty")
    public static void toggleRequiresFuelAndFlipsTheLiveState(final GameTestHelper helper) {
        Hover.resetForTest();
        final Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        final ItemStack harness = new ItemStack(CatalogArmor.ITEM_HOVER_HARNESS.get());

        // No fuel: enabling is refused, the state stays off.
        helper.assertTrue(!Hover.toggleHover(player, harness),
                "enabling without fuel must be refused (Hover.java:41-42)");
        helper.assertTrue(!Hover.getHover(player), "a refused toggle must leave the state off");

        // With fuel: enabling flips on, disabling flips off (no fuel needed to turn off).
        Hover.setJar(harness, potentiaJar(8));
        helper.assertTrue(Hover.toggleHover(player, harness), "a fueled toggle must enable (Hover.java:44)");
        helper.assertTrue(Hover.getHover(player), "the live state must read on");
        // Hover.java:53 returns the NEW state (!old), so the disabling press
        // returns false — the state flip is what matters.
        helper.assertTrue(!Hover.toggleHover(player, harness),
                "the disabling press must return the new off state (Hover.java:53)");
        helper.assertTrue(!Hover.getHover(player), "the live state must read off");

        // Disabling is never fuel-gated: drain the jar, then turn off from on.
        Hover.setJar(harness, ItemStack.EMPTY);
        Hover.setHover(player, true);
        helper.assertTrue(!Hover.toggleHover(player, harness),
                "disabling from on must work without fuel and return the new off state "
                        + "(Hover.java:41 gates only enabling)");
        helper.assertTrue(!Hover.getHover(player), "the state must be off after the fuelless disable");

        // setHover/getHover round-trip (Hover.java:57-63); an absent entry reads false.
        Hover.resetForTest();
        helper.assertTrue(!Hover.getHover(player), "an absent entry reads false (Hover.java:61-63)");
        Hover.setHover(player, true);
        helper.assertTrue(Hover.getHover(player), "setHover(true) must read back");
        Hover.setHover(player, false);
        helper.assertTrue(!Hover.getHover(player), "setHover(false) must read back");
        Hover.resetForTest();
        helper.succeed();
    }

    /**
     * Probe 3: the drain arithmetic — one ENERGY unit buys
     * {@code 360.0F * mod} ticks of hover ({@code Hover.java:164}), and the
     * girdle in the BELT slot shortens the interval to {@code 288} ticks
     * ({@code :154-156}, {@code :103} client side). The girdle is equipped
     * through the active provider, so this probe proves the arm-identical
     * mapping: the same assertion body runs under the Curios bridge and the
     * built-in fallback.
     */
    @GameTest(template = "empty")
    public static void drainCostsOneUnitPer360TicksAnd288WithTheGirdle(final GameTestHelper helper) {
        Hover.resetForTest();

        // --- no girdle: mod 1.0, cap 360.0F ---
        final Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        final ItemStack harness = new ItemStack(CatalogArmor.ITEM_HOVER_HARNESS.get());
        Hover.setJar(harness, potentiaJar(2));
        for (int tick = 0; tick < 360; tick++) {
            helper.assertTrue(Hover.expendCharge(player, harness),
                    "charge tick " + tick + " must keep hovering (Hover.java:164-166)");
        }
        helper.assertTrue(Hover.getCharge(harness) == 360,
                "the charge must reach the cap, got " + Hover.getCharge(harness));
        // The 361st call drains: charge resets, one unit leaves the jar, fuel remains.
        helper.assertTrue(Hover.expendCharge(player, harness),
                "the drain tick must return true while fuel remains (Hover.java:179)");
        helper.assertTrue(Hover.getCharge(harness) == 0, "the charge must reset on drain (Hover.java:169)");
        helper.assertTrue(Hover.readFuel(harness) == 1,
                "one ENERGY unit must leave the jar (2 -> 1), got " + Hover.readFuel(harness));

        // The second unit exhausts the jar: the aspects clear (the original's
        // empty-list remove, Hover.java:173) and the drain returns false.
        for (int tick = 0; tick < 360; tick++) {
            helper.assertTrue(Hover.expendCharge(player, harness), "second-unit charge tick " + tick);
        }
        helper.assertTrue(!Hover.expendCharge(player, harness),
                "the exhausted jar must end the hover (Hover.java:179 fuel > 0)");
        helper.assertTrue(Hover.readFuel(harness) == 0, "the jar must hold no ENERGY after exhaustion");

        // --- girdle in the BELT slot: mod 0.8F, cap 288.0 ---
        final Player girdled = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(AccessoryService.provider().equip(girdled, AccessorySlot.BELT, 0,
                        CatalogBaubles.ITEM_GIRDLE_HOVER.get().stack(0)),
                "the hover girdle must equip in the BELT slot under the active provider");
        helper.assertTrue(Hover.hasHoverGirdle(girdled),
                "the girdle check must see the worn girdle through the accessory facade");
        final ItemStack girdleHarness = new ItemStack(CatalogArmor.ITEM_HOVER_HARNESS.get());
        Hover.setJar(girdleHarness, potentiaJar(2));
        for (int tick = 0; tick < 288; tick++) {
            helper.assertTrue(Hover.expendCharge(girdled, girdleHarness),
                    "girdle charge tick " + tick + " must keep hovering (mod 0.8, Hover.java:154-156)");
        }
        helper.assertTrue(Hover.expendCharge(girdled, girdleHarness),
                "the girdle drain must land at 288 ticks (360.0F * 0.8F)");
        helper.assertTrue(Hover.readFuel(girdleHarness) == 1,
                "the girdle harness must have drained exactly one unit at 288, got "
                        + Hover.readFuel(girdleHarness));
        // The drain resets the charge counter (Hover.java:169) — the next unit
        // starts charging from zero under the girdle's shorter cap.
        helper.assertTrue(Hover.getCharge(girdleHarness) == 0, "the girdle drain must reset the charge");
        Hover.resetForTest();
        helper.succeed();
    }

    /**
     * Probe 4: the persisted-flag lifecycle — restore on the first tick of a
     * fresh session ({@code Hover.java:66-71}), the flag staying on while fuel
     * lasts ({@code :126-128}), and the self-off when the jar runs dry
     * ({@code :130-132}, flag sync off at {@code :135-137}).
     */
    @GameTest(template = "empty")
    public static void hoverFlagRestoresFromThePersistedFlagAndSelfOffsWhenDry(
            final GameTestHelper helper) {
        Hover.resetForTest();
        final Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        final ItemStack harness = new ItemStack(CatalogArmor.ITEM_HOVER_HARNESS.get());
        Hover.setJar(harness, potentiaJar(4));
        // A persisted hover flag from a previous session (the original's "hover"
        // NBT byte, Hover.java:66-71).
        harness.set(ModDataComponents.HARNESS_HOVER.get(), true);

        // Fresh session (no live entry): the first tick restores hover from the flag.
        helper.assertTrue(!Hover.getHover(player), "a fresh session starts off");
        Hover.handleHoverArmor(player, harness);
        helper.assertTrue(Hover.getHover(player),
                "the first tick must restore hover from the persisted flag (Hover.java:66-71)");
        helper.assertTrue(player.fallDistance == 0.0F,
                "hovering must zero the fall distance (Hover.java:125)");
        helper.assertTrue(Boolean.TRUE.equals(harness.get(ModDataComponents.HARNESS_HOVER.get())),
                "the flag must stay on while hovering with fuel (Hover.java:126-128)");

        // Drain the jar dry: the next tick turns hover off through the gated
        // toggle (Hover.java:130-132) and syncs the flag off (:135-137).
        Hover.setJar(harness, ItemStack.EMPTY);
        Hover.handleHoverArmor(player, harness);
        helper.assertTrue(!Hover.getHover(player),
                "a fuelless hover must turn itself off (Hover.java:130-132)");
        helper.assertTrue(Boolean.FALSE.equals(harness.get(ModDataComponents.HARNESS_HOVER.get())),
                "the flag must sync off (Hover.java:135-137)");

        // The worn-not-hovering relaxation: fallDistance *= 0.75 (Hover.java:134).
        player.fallDistance = 4.0F;
        Hover.handleHoverArmor(player, harness);
        helper.assertTrue(Math.abs(player.fallDistance - 3.0F) < 1.0E-4F,
                "a worn harness must relax the fall distance by 0.75 (Hover.java:134), got "
                        + player.fallDistance);
        Hover.resetForTest();
        helper.succeed();
    }

    /** A warded jar holding {@code amount} potentia (the ENERGY aspect). */
    private static ItemStack potentiaJar(final int amount) {
        final ItemStack jar = ItemJarFilled.stack(ItemJarFilled.META_WARDED);
        jar.set(ModDataComponents.ESSENTIA_CONTAINER.get(),
                EssentiaContainer.of(Aspect.getAspect("potentia"), amount));
        return jar;
    }

    /** A warded jar holding a non-ENERGY aspect (terra). */
    private static ItemStack otherAspectJar(final int amount) {
        final ItemStack jar = ItemJarFilled.stack(ItemJarFilled.META_WARDED);
        jar.set(ModDataComponents.ESSENTIA_CONTAINER.get(),
                EssentiaContainer.of(Aspect.getAspect("terra"), amount));
        return jar;
    }

    private HoverHarnessGameTest() {
    }
}