package com.jonnyutah12.thaumcraftclassic.gametest;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.accessory.AccessoryService;
import com.jonnyutah12.thaumcraftclassic.accessory.AccessorySlot;
import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.aspect.EssentiaContainer;
import com.jonnyutah12.thaumcraftclassic.items.ItemJarFilled;
import com.jonnyutah12.thaumcraftclassic.items.armor.Hover;
import com.jonnyutah12.thaumcraftclassic.items.armor.ItemHoverHarness;
import com.jonnyutah12.thaumcraftclassic.registration.ModDataComponents;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogArmor;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogBaubles;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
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
 *
 * <p>t_46d80897 extends the suite with probes 5-6, which drive the worn-chest
 * tick driver ({@link Hover#onPlayerTick}, the port of
 * {@code ItemHoverHarness.onArmorTick}) instead of {@code handleHoverArmor}
 * directly: the flight-capability apply/remove cycle the card's "levitation
 * effect" criterion maps to (the spec — t_460904d1's
 * {@code hover-harness-spec.md} — records that NO levitation MobEffect exists
 * in the reference; hover IS {@code capabilities.isFlying}), the unequip
 * force-off guard ({@code EventHandlerEntity.java:229-232}) and the creative
 * gate ({@code ItemHoverHarness.java:98-102}). Every probe in this file calls
 * {@link #assertActiveArmMatchesEnvironment} first, so the shared assertion
 * body is arm-parameterised and the two arms cannot drift. No BD row exists
 * for a harness slot-mapping deviation — the parent card measured that the
 * trigger (the fallback failing to reproduce the Curios mapping) did not fire:
 * the slot contract is component-based and arm-independent by construction,
 * and the only accessory-layer query (the girdle in BELT) goes through
 * {@link AccessoryService#worn}, which both providers report identically.</p>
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
        assertActiveArmMatchesEnvironment(helper);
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
        assertActiveArmMatchesEnvironment(helper);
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
        assertActiveArmMatchesEnvironment(helper);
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
        assertActiveArmMatchesEnvironment(helper);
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

    /**
     * Probe 5 (t_46d80897): the card's "levitation effect applied/removed"
     * criterion, mapped to the reference's actual mechanism. The spec
     * (t_460904d1's {@code hover-harness-spec.md}, metadata
     * {@code levitation_effect}) records that the harness applies NO MobEffect
     * — there is no levitation amplifier and no duration in the original; hover
     * IS {@code capabilities.isFlying} ({@code Hover.java:75}) plus the
     * fall-distance handling plus the drain. So this probe drives the REAL
     * worn-chest tick driver ({@link Hover#onPlayerTick}, the port of
     * {@code ItemHoverHarness.onArmorTick}) with the harness equipped in the
     * chest slot, and asserts the flight capability the original wrote is
     * applied when hover engages and removed when it disengages — and that the
     * levitation MobEffect is NEVER present, which is the faithful port of the
     * spec's structural finding. The drain tick rate (360/288) and the
     * fall-distance arithmetic are pinned by probes 3 and 4; this probe adds
     * the capability apply/remove cycle the existing four do not reach (they
     * call {@code handleHoverArmor} directly, never the worn-chest driver).
     *
     * <p>Arm-parameterised: {@link #assertActiveArmMatchesEnvironment} runs
     * first, so the identical body executes under the Curios bridge and the
     * built-in fallback and a drifted arm reddens before any hover assertion.</p>
     */
    @GameTest(template = "empty")
    public static void wornHarnessAppliesAndRemovesFlightCapabilityThroughTheTickDriver(
            final GameTestHelper helper) {
        assertActiveArmMatchesEnvironment(helper);
        Hover.resetForTest();
        final Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        final ItemStack harness = new ItemStack(CatalogArmor.ITEM_HOVER_HARNESS.get());
        Hover.setJar(harness, potentiaJar(8));
        // A persisted hover flag from a previous session (Hover.java:66-71).
        harness.set(ModDataComponents.HARNESS_HOVER.get(), true);

        // Equip in the chest slot — the slot the worn driver reads
        // (player.getItemBySlot(EquipmentSlot.CHEST), the port of the original's
        // func_70440_f(2), the chestplate slot, spec §6).
        player.setItemSlot(EquipmentSlot.CHEST, harness);
        helper.assertTrue(player.getItemBySlot(EquipmentSlot.CHEST).getItem()
                        instanceof ItemHoverHarness,
                "the harness must equip in the chest slot for the worn driver to see it");

        // Baseline: no flight capability, and — the spec's structural finding —
        // no levitation MobEffect anywhere.
        helper.assertTrue(!player.getAbilities().flying && !player.getAbilities().mayfly,
                "a wearer who is not hovering must have no flight capability");
        helper.assertTrue(!player.hasEffect(MobEffects.LEVITATION),
                "the harness applies NO levitation MobEffect (spec t_460904d1: levitation_effect NOT IN REFERENCE)");

        // Drive the real worn-chest tick: the persisted flag restores hover and
        // the flight capability is applied (Hover.java:75 isFlying + the mayfly
        // half that ports Utils.resetFloatCounter, Hover.java:121-123). Seed a
        // non-zero fall distance first so the zeroing assertion below has teeth.
        player.fallDistance = 5.0F;
        Hover.onPlayerTick(new PlayerTickEvent.Post(player));
        helper.assertTrue(Hover.getHover(player),
                "the worn driver must restore hover from the persisted flag (Hover.java:66-71)");
        helper.assertTrue(player.getAbilities().flying,
                "hovering must set the flight capability (Abilities.flying, the port of capabilities.isFlying, Hover.java:75)");
        helper.assertTrue(player.getAbilities().mayfly,
                "hovering must set mayfly (the resetFloatCounter port, Hover.java:121-123)");
        helper.assertTrue(player.fallDistance == 0.0F,
                "hovering must zero the fall distance (Hover.java:125)");
        helper.assertTrue(!player.hasEffect(MobEffects.LEVITATION),
                "hover is the flight capability, NOT a levitation MobEffect (spec t_460904d1)");

        // Exercise the toggle OFF (fuel present, so the gated toggle flips the
        // live state off and returns the new off state, Hover.java:44/:53).
        helper.assertTrue(!Hover.toggleHover(player, harness),
                "the disabling press must return the new off state (Hover.java:53)");
        helper.assertTrue(!Hover.getHover(player), "the live state must read off after the toggle");

        // Drive again: the driver now reads hover off and removes the capability.
        Hover.onPlayerTick(new PlayerTickEvent.Post(player));
        helper.assertTrue(!player.getAbilities().flying && !player.getAbilities().mayfly,
                "disengaging hover must remove the flight capability (Abilities.flying/mayfly cleared)");
        helper.assertTrue(!player.hasEffect(MobEffects.LEVITATION),
                "no levitation MobEffect is ever applied, before or after hover (the card's levitation criterion maps to flight capability: spec t_460904d1 records NO MobEffect in the reference)");
        Hover.resetForTest();
        helper.succeed();
    }

    /**
     * Probe 6 (t_46d80897): the worn driver's two force-off guards, which the
     * existing four probes never reach because they call
     * {@code handleHoverArmor} directly. (a) The unequip guard
     * ({@code EventHandlerEntity.java:229-232}: hovering with the harness no
     * longer in the chest slot forces hover and the capability off). (b) The
     * creative gate ({@code ItemHoverHarness.java:98-102}: a wearer in creative
     * — {@code !capabilities.isCreativeMode}, ported as
     * {@code !getAbilities().instabuild} — is never ticked, so hover never
     * engages; dropping out of creative lets it engage on the next tick. Both
     * are driven through {@link Hover#onPlayerTick} so the guards are proved on
     * the real path, in BOTH accessory arms via the shared arm marker.
     */
    @GameTest(template = "empty")
    public static void unequippingOrCreativeWearerForcesHoverOffThroughTheTickDriver(
            final GameTestHelper helper) {
        assertActiveArmMatchesEnvironment(helper);
        Hover.resetForTest();

        // --- (a) the unequip force-off guard ---
        final Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        final ItemStack harness = new ItemStack(CatalogArmor.ITEM_HOVER_HARNESS.get());
        Hover.setJar(harness, potentiaJar(8));
        harness.set(ModDataComponents.HARNESS_HOVER.get(), true);
        player.setItemSlot(EquipmentSlot.CHEST, harness);
        Hover.onPlayerTick(new PlayerTickEvent.Post(player));
        helper.assertTrue(Hover.getHover(player) && player.getAbilities().flying,
                "the worn harness must hover with the flight capability while equipped");
        // Take the harness out of the chest slot: the driver's unequip guard
        // (EventHandlerEntity.java:229-232) must force hover and the capability off.
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        Hover.onPlayerTick(new PlayerTickEvent.Post(player));
        helper.assertTrue(!Hover.getHover(player),
                "hovering with the harness no longer in the chest slot must force hover off (EventHandlerEntity.java:229-232)");
        helper.assertTrue(!player.getAbilities().flying && !player.getAbilities().mayfly,
                "the unequip guard must also remove the flight capability");

        // --- (b) the creative gate ---
        final Player creative = helper.makeMockPlayer(GameType.SURVIVAL);
        // The gate reads getAbilities().instabuild (the port of the original's
        // !capabilities.isCreativeMode, ItemHoverHarness.java:99); the mock's
        // GameType does not populate it, so set it directly to simulate a
        // creative wearer.
        creative.getAbilities().instabuild = true;
        final ItemStack creativeHarness = new ItemStack(CatalogArmor.ITEM_HOVER_HARNESS.get());
        Hover.setJar(creativeHarness, potentiaJar(8));
        creativeHarness.set(ModDataComponents.HARNESS_HOVER.get(), true);
        creative.setItemSlot(EquipmentSlot.CHEST, creativeHarness);
        Hover.onPlayerTick(new PlayerTickEvent.Post(creative));
        helper.assertTrue(!Hover.getHover(creative) && !creative.getAbilities().flying,
                "a creative wearer must not be ticked — hover never engages (ItemHoverHarness.java:98-102 creative gate)");
        // Drop out of creative: the same worn harness must hover on the next tick.
        creative.getAbilities().instabuild = false;
        Hover.onPlayerTick(new PlayerTickEvent.Post(creative));
        helper.assertTrue(Hover.getHover(creative) && creative.getAbilities().flying,
                "once out of creative the persisted flag must restore hover and the flight capability");
        Hover.resetForTest();
        helper.succeed();
    }

    /**
     * The shared, arm-parameterised assertion body (t_46d80897). Every probe in
     * this suite runs under BOTH accessory configurations — the Curios bridge on
     * the default classpath and the built-in fallback under {@code -Ptc.noCurios}
     * — so each probe first pins the arm it is executing in: the active provider
     * id must match the loaded mods. The same body runs in both arms, so the two
     * arms cannot drift; a misconfigured or drifted arm reddens here before any
     * hover assertion is reached. (Mirrors
     * {@code AccessoryGameTest.providerSelectionMatchesEnvironment}.)
     */
    private static void assertActiveArmMatchesEnvironment(final GameTestHelper helper) {
        final boolean curiosLoaded = net.neoforged.fml.ModList.get().isLoaded("curios");
        final String providerId = AccessoryService.provider().id();
        if (curiosLoaded) {
            helper.assertTrue("curios".equals(providerId),
                    "Curios is loaded but the active accessory provider is: " + providerId);
        } else {
            helper.assertTrue("fallback".equals(providerId),
                    "Curios is absent but the active accessory provider is: " + providerId);
        }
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