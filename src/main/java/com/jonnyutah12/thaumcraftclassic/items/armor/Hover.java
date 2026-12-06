package com.jonnyutah12.thaumcraftclassic.items.armor;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.accessory.AccessoryService;
import com.jonnyutah12.thaumcraftclassic.accessory.AccessorySlot;
import com.jonnyutah12.thaumcraftclassic.accessory.WornAccessory;
import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.aspect.AspectList;
import com.jonnyutah12.thaumcraftclassic.aspect.IEssentiaContainerItem;
import com.jonnyutah12.thaumcraftclassic.items.ItemJarFilled;
import com.jonnyutah12.thaumcraftclassic.items.baubles.ItemGirdleHover;
import com.jonnyutah12.thaumcraftclassic.registration.ModDataComponents;
import com.jonnyutah12.thaumcraftclassic.world.outerlands.OuterLands;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Thaumostatic Harness hover behaviour (t_a16c417d): the port of
 * {@code thaumcraft.common.items.armor.Hover}
 * ({@code common/items/armor/Hover.java}) plus the harness's one-slot jar
 * contract ({@code common/container/InventoryHoverHarness.java}). Spec:
 * t_460904d1's {@code hover-harness-spec.md}; every value below is cited to
 * the decompiled original.
 *
 * <h2>The structural finding that shapes this port</h2>
 * The harness applies NO MobEffect — hover is the flight capability plus
 * fall-distance handling plus a per-tick ENERGY (potentia) drain from the
 * filled jar in the harness's single slot (spec §4). Two 1.21.1 facts force
 * adapters here, both behaviour-preserving:
 * <ul>
 *   <li><b>1.21.1 has no armor tick.</b> The original rode
 *       {@code onArmorTick} ({@code ItemHoverHarness.java:98-102}); the
 *       1.21.1 {@code Item} class has no armor methods at all (verified
 *       against the compiled jar — zero {@code *Armor*} members, and no
 *       armor-tick call site anywhere in the decompiled MC sources). The
 *       per-tick drive therefore rides {@link PlayerTickEvent.Post}
 *       ({@link #onPlayerTick}) for the worn chest slot — the same once-per-
 *       tick-while-worn cadence, same creative gate.</li>
 *   <li><b>{@code capabilities.isFlying} has no single 1.21.1 counterpart.</b>
 *       The port sets {@code Abilities.flying} (the flight state the original
 *       wrote, {@code Hover.java:75}) AND {@code Abilities.mayfly} while
 *       hovering. The mayfly half is the faithful port of the original's
 *       {@code Utils.resetFloatCounter} call ({@code Hover.java:121-123}):
 *       1.21.1 kicks a player who floats ({@code clientIsFloating},
 *       {@code ServerGamePacketListenerImpl.java:927-937}), and that check is
 *       skipped exactly when {@code abilities.mayfly} is set — the same
 *       exemption the original bought by reflection. The flight gate in
 *       {@code ServerGamePacketListenerImpl.handlePlayerAbilities}
 *       ({@code flying = packet.isFlying() && mayfly}, line 1755) also makes
 *       mayfly the only way a server-set flying state survives the client's
 *       own flight-toggle packets.</li>
 * </ul>
 *
 * <h2>State: the original's two layers, ported</h2>
 * <ul>
 *   <li><b>Live toggle state</b> — the original's
 *       {@code static HashMap<Integer, Boolean> hovering} keyed by entity id
 *       ({@code Hover.java:25}, keyed by {@code func_145782_y()}); the port
 *       keys by {@link UUID} and clears the entry on logout (the original
 *       never removed entries — an unbounded leak with no observable benefit;
 *       removal changes nothing because the relog restore below reads the
 *       persisted component, exactly as the original's did).</li>
 *   <li><b>Persisted state</b> — the original's {@code "hover"}
 *       {@code NBTTagByte} on the armor stack, written/synced every tick
 *       ({@code Hover.java:116-118}, {@code :126-128}, {@code :135-137}) and
 *       restored on the first tick after a fresh session
 *       ({@code Hover.java:66-71}). The port rides the
 *       {@code thaumcraft:harness_hover} component
 *       ({@link ModDataComponents#HARNESS_HOVER}), which persists and syncs
 *       like the original NBT did. The original's client-side restore packet
 *       ({@code Hover.java:68-70}) has no port counterpart: the abilities
 *       packet ({@code onUpdateAbilities}) carries the flight state to the
 *       client.</li>
 * </ul>
 * The jar itself rides {@code thaumcraft:harness_jar} (a one-slot
 * {@link ItemContainerContents} — a data component cannot hold an
 * {@code ItemStack} directly; the same reason {@code WAND_FOCUS_PICKED} and
 * {@code PICKED_BLOCK} wrap theirs), the charge counter
 * {@code thaumcraft:harness_charge} (the original's {@code "charge"}
 * {@code NBTTagShort}, {@code Hover.java:158-169}).
 *
 * <h2>Both accessory arms</h2>
 * The only query that touches the accessory layer is the hover-girdle check
 * (the original read baubles slot 3, {@code Hover.java:101-104},
 * {@code :154-156}); it goes through {@link AccessoryService#worn}, the
 * provider-independent facade — the Curios bridge and the built-in fallback
 * both report the same {@code (AccessorySlot.BELT, index, stack)} triples,
 * so the drain interval and the client movement modifier are identical under
 * either configuration. No slot-mapping deviation exists to record.
 *
 * <h2>What does NOT ride this card</h2>
 * <ul>
 *   <li>the right-click GUI open (gui_id 17,
 *       {@code ItemHoverHarness.java:83-96}) and the jar screen itself:
 *       t_ce3cc5ea binds to the contract this class exposes
 *       ({@link #SLOT_COUNT}, {@link #SLOT_INDEX}, {@link #acceptsJar},
 *       {@link #getJar}, {@link #setJar}, {@link #CONTAINER_TITLE}).</li>
 *   <li>the worn armour model and the second icon (TC-M7-01/03).</li>
 *   <li>the knowledge gate on the tooltip aspect lines (undiscovered aspects
 *       would show {@code tc.aspect.unknown}, {@code ItemHoverHarness.java:113-117}):
 *       the port's jar tooltips show every aspect ungated, the established
 *       {@code ItemJarFilled} convention (its class javadoc, "Not ported:
 *       the knowledge-gated tooltip").</li>
 *   <li>the original's client-side {@code expendCharge} call
 *       ({@code Hover.java:77}) — the port drains on the server only; the
 *       client reads the synced state. One authority, no dual mutation.</li>
 * </ul>
 */
@EventBusSubscriber(modid = ThaumcraftClassic.MOD_ID)
public final class Hover {

    /**
     * The harness's slot count: the original's
     * {@code private ItemStack[] stackList = new ItemStack[1];}
     * ({@code InventoryHoverHarness.java:12}) and {@code func_70297_j_()}
     * returning 1 ({@code InventoryHoverHarness.java:63-65}). Frozen by the
     * GUI card's slot binding (t_ce3cc5ea).
     */
    public static final int SLOT_COUNT = 1;

    /**
     * The single slot's container index: the original added
     * {@code new Slot(this.input, 0, 80, 32)} — index 0 at screen (80, 32)
     * ({@code ContainerHoverHarness.java:30}).
     */
    public static final int SLOT_INDEX = 0;

    /**
     * The container title key: {@code func_145825_b()} returns
     * {@code "container.hoverharness"} ({@code InventoryHoverHarness.java:82-84}).
     */
    public static final String CONTAINER_TITLE = "container.hoverharness";

    /**
     * The charge cap literal: {@code if (charge < 360.0F * mod)}
     * ({@code Hover.java:164}). The original's
     * {@code EFFICIENCY = 360} constant ({@code Hover.java:24}) is dead code
     * — declared, never referenced; the live literal is the float here.
     */
    public static final float CHARGE_CAP = 360.0F;

    /**
     * The girdle drain modifier: {@code mod = 0.8F} when the hover girdle sits
     * in the belt slot ({@code Hover.java:154-156}) — the girdle SHORTENS the
     * per-unit interval to 288 ticks (spec §2: it increases drain while
     * granting the mobility/fall benefits).
     */
    public static final float GIRDLE_MOD = 0.8F;

    /**
     * The live toggle state: the port of {@code static HashMap<Integer,
     * Boolean> hovering} ({@code Hover.java:25}), keyed by player UUID.
     * Server-side only; the client reads the synced flight state.
     */
    private static final Map<UUID, Boolean> HOVERING = new ConcurrentHashMap<>();

    private Hover() {
    }

    // ------------------------------------------------------------------
    // Toggle (spec §5)
    // ------------------------------------------------------------------

    /**
     * Original {@code Hover.toggleHover} ({@code Hover.java:28-55}): enabling
     * requires fuel in the jar's ENERGY aspect ({@code :30-42}); the flip and
     * the return value follow {@code :44}, {@code :53}. The original's
     * client-side packet send and {@code hhon}/{@code hhoff} sound
     * ({@code :45-51}) ride the client key handler
     * ({@code client/HoverClientEvents}), which runs the same gate before
     * sending {@code FlyToServerPayload}; the server-side auto-off path
     * ({@code Hover.java:113}, {@code :131}) calls this method directly.
     */
    public static boolean toggleHover(final Player player, final ItemStack armor) {
        final boolean hover = getHover(player);
        final short fuel = readFuel(armor);
        if (!hover && fuel <= 0) {
            return false;
        }
        setHover(player, !hover);
        return !hover;
    }

    /** Original {@code Hover.setHover} ({@code Hover.java:57-59}). */
    public static void setHover(final Player player, final boolean hover) {
        HOVERING.put(player.getUUID(), hover);
    }

    /**
     * Original {@code Hover.getHover} ({@code Hover.java:61-63}): absent
     * entry reads false.
     */
    public static boolean getHover(final Player player) {
        final Boolean hover = HOVERING.get(player.getUUID());
        return hover != null && hover;
    }

    // ------------------------------------------------------------------
    // Per-tick behaviour (spec §2-4)
    // ------------------------------------------------------------------

    /**
     * Original {@code Hover.handleHoverArmor} ({@code Hover.java:65-140}),
     * server branch only — the port has one state authority. Runs once per
     * tick while the harness is worn and the wearer is not in creative mode
     * (the creative gate is {@code ItemHoverHarness.java:99},
     * {@code !capabilities.isCreativeMode} → {@code !instabuild}, applied by
     * the tick driver below).
     *
     * <p>Sequence, in the original's order: restore the live state from the
     * persisted flag when the session has none yet ({@code :66-71}), write the
     * flight capability every tick ({@code :75} →
     * {@link #applyHoverAbilities}), initialise the persisted flag
     * ({@code :116-118}), then drain-or-relax: hovering with fuel zeroes the
     * fall distance ({@code :125}); otherwise a stale hover flag turns itself
     * off ({@code :130-132}) and the fall distance relaxes by the original's
     * 0.75 factor ({@code :134} — note this runs whenever the harness is worn
     * and hover is not actively draining, exactly as in the original, so a
     * worn harness soft-lands even with hover off).</p>
     */
    public static void handleHoverArmor(final Player player, final ItemStack armor) {
        if (armor.isEmpty()) {
            return;
        }
        // Hover.java:66-71 — restore the live state from the persisted flag
        // on the first tick of a fresh session. The original's client branch
        // re-sent a packet here (:68-70); the abilities sync covers the port.
        if (!HOVERING.containsKey(player.getUUID()) && armor.has(ModDataComponents.HARNESS_HOVER.get())) {
            HOVERING.put(player.getUUID(), Boolean.TRUE.equals(armor.get(ModDataComponents.HARNESS_HOVER.get())));
        }

        final boolean hover = getHover(player);
        // Hover.java:75 — capabilities.isFlying = hover, every tick.
        applyHoverAbilities(player, hover);

        // Hover.java:116-118 — initialise the persisted flag.
        if (!armor.has(ModDataComponents.HARNESS_HOVER.get())) {
            armor.set(ModDataComponents.HARNESS_HOVER.get(), hover);
        }

        if (hover && expendCharge(player, armor)) {
            // Hover.java:121-123 — Utils.resetFloatCounter: the port's
            // anti-float-kick exemption is the mayfly half of
            // applyHoverAbilities (class javadoc), set above.
            // Hover.java:125 — no fall damage while hovering.
            player.fallDistance = 0.0F;
            // Hover.java:126-128 — sync the flag on.
            if (!Boolean.TRUE.equals(armor.get(ModDataComponents.HARNESS_HOVER.get()))) {
                armor.set(ModDataComponents.HARNESS_HOVER.get(), true);
            }
        } else {
            // Hover.java:130-132 — fuel exhausted (or hover off): the stale
            // hover flag turns itself off through the same gated toggle.
            if (hover) {
                toggleHover(player, armor);
            }
            // Hover.java:134 — the worn-not-hovering fall relaxation.
            player.fallDistance *= 0.75F;
            // Hover.java:135-137 — sync the flag off.
            if (Boolean.TRUE.equals(armor.get(ModDataComponents.HARNESS_HOVER.get()))) {
                armor.set(ModDataComponents.HARNESS_HOVER.get(), false);
            }
        }
    }

    /**
     * Original {@code Hover.expendCharge} ({@code Hover.java:142-184}): the
     * per-tick ENERGY drain. Reads the fuel from the jar's ENERGY aspect
     * ({@code :143-151}), applies the girdle modifier ({@code :153-156}),
     * initialises the charge counter ({@code :158-160}), then either charges
     * one tick toward the cap — {@code charge < 360.0F * mod} ({@code :164-166},
     * so one ENERGY unit buys {@code 360 * mod} ticks of hover) — or resets
     * the charge, decrements the fuel and rewrites the jar's aspect list
     * ({@code :169-179}). The original's {@code new AspectList().remove(ENERGY)}
     * on the exhausted path ({@code :173}) is an empty list, which the port's
     * {@code setAspects} turns into a component removal — the jar ends empty,
     * as in the original.
     *
     * @return true while the hover may continue this tick (charging, or a
     *         drain that left fuel); false when there is no fuel — the caller
     *         turns the hover off on false ({@code Hover.java:130-132}).
     */
    public static boolean expendCharge(final Player player, final ItemStack harness) {
        if (harness.isEmpty() || !harness.has(ModDataComponents.HARNESS_JAR.get())) {
            return false;
        }
        final ItemStack jar = getJar(harness);
        short fuel = 0;
        ItemJarFilled jarItem = null;
        if (!jar.isEmpty() && jar.getItem() instanceof final ItemJarFilled filled) {
            jarItem = filled;
            final AspectList aspects = filled.getAspects(jar);
            if (aspects != null && aspects.size() > 0
                    && aspects.getAmount(energyAspect()) > 0) {
                fuel = (short) aspects.getAmount(energyAspect());
            }
        }

        // Hover.java:153-156 — the girdle modifier, via the provider-
        // independent accessory facade (the original read baubles slot 3).
        float mod = 1.0F;
        if (hasHoverGirdle(player)) {
            mod = GIRDLE_MOD;
        }

        // Hover.java:158-160 — initialise the charge counter.
        if (!harness.has(ModDataComponents.HARNESS_CHARGE.get())) {
            harness.set(ModDataComponents.HARNESS_CHARGE.get(), 0);
        }

        // Hover.java:162 — the charge key is guaranteed present by the
        // initialisation above, so the original's second hasKey test is
        // always true here.
        if (fuel > 0) {
            final int charge = harness.getOrDefault(ModDataComponents.HARNESS_CHARGE.get(), 0);
            if (charge < CHARGE_CAP * mod) {
                harness.set(ModDataComponents.HARNESS_CHARGE.get(), charge + 1);
                return true;
            }
            harness.set(ModDataComponents.HARNESS_CHARGE.get(), 0);
            if (--fuel > 0) {
                jarItem.setAspects(jar, new AspectList().add(energyAspect(), fuel));
            } else {
                jarItem.setAspects(jar, new AspectList().remove(energyAspect()));
            }
            // Hover.java:176-178 — the jar rewrite after the drain.
            setJar(harness, jar);
            return fuel > 0;
        }
        return false;
    }

    // ------------------------------------------------------------------
    // Slot contract (spec §1) — the surface t_ce3cc5ea (GUI) binds to
    // ------------------------------------------------------------------

    /**
     * The original's slot validator, {@code InventoryHoverHarness.func_94041_b}
     * ({@code InventoryHoverHarness.java:71-80}): a non-empty
     * {@code ItemJarFilled} whose aspect list is non-empty and carries at
     * least one ENERGY (potentia). The original's {@code func_77942_o()}
     * guard reads as the stack-exists/non-empty test in every call site
     * ({@code Hover.java:31}, {@code :33}, {@code :66}, {@code :116},
     * {@code :126}, {@code :135}, {@code :143}, {@code :146}) — an empty-jar
     * reading would make the harness inoperable, contradicting the shipped
     * original.
     */
    public static boolean acceptsJar(final ItemStack jar) {
        if (jar.isEmpty() || !(jar.getItem() instanceof ItemJarFilled)) {
            return false;
        }
        final AspectList aspects = ((IEssentiaContainerItem) jar.getItem()).getAspects(jar);
        return aspects != null && aspects.size() > 0 && aspects.getAmount(energyAspect()) > 0;
    }

    /**
     * The jar carried by the harness stack — the port of the original's
     * {@code "jar"} ItemStack NBT, written on container close
     * ({@code ContainerHoverHarness.java:104-125}, esp. {@code :106-113}) and
     * read by the drain ({@code Hover.java:143-144}). Empty when none.
     */
    public static ItemStack getJar(final ItemStack harness) {
        final ItemContainerContents contents = harness.get(ModDataComponents.HARNESS_JAR.get());
        if (contents == null || contents.getSlots() == 0) {
            return ItemStack.EMPTY;
        }
        return contents.getStackInSlot(SLOT_INDEX);
    }

    /**
     * Stores the jar on the harness stack (the container-close write-back,
     * {@code ContainerHoverHarness.java:104-125}). An empty/null jar removes
     * the component — the original wrote an empty {@code NBTTagCompound}
     * there ({@code :112}), which every reader (fuel, validator, drain)
     * already treats as "no jar".
     */
    public static void setJar(final ItemStack harness, final ItemStack jar) {
        if (jar == null || jar.isEmpty()) {
            harness.remove(ModDataComponents.HARNESS_JAR.get());
        } else {
            harness.set(ModDataComponents.HARNESS_JAR.get(),
                    ItemContainerContents.fromItems(List.of(jar)));
        }
    }

    /**
     * The jar's aspect list, or null — the read the original's tooltip
     * ({@code ItemHoverHarness.java:106-122}) and fuel reads share.
     */
    public static AspectList getJarAspects(final ItemStack harness) {
        final ItemStack jar = getJar(harness);
        if (jar.isEmpty() || !(jar.getItem() instanceof IEssentiaContainerItem container)) {
            return null;
        }
        return container.getAspects(jar);
    }

    /** The ENERGY (potentia) amount in the harness's jar — 0 when none. */
    public static short readFuel(final ItemStack harness) {
        if (harness.isEmpty() || !harness.has(ModDataComponents.HARNESS_JAR.get())) {
            return 0;
        }
        final ItemStack jar = getJar(harness);
        if (jar.isEmpty() || !(jar.getItem() instanceof ItemJarFilled)) {
            return 0;
        }
        final AspectList aspects = ((IEssentiaContainerItem) jar.getItem()).getAspects(jar);
        if (aspects == null || aspects.size() == 0) {
            return 0;
        }
        final int energy = aspects.getAmount(energyAspect());
        return energy > 0 ? (short) energy : 0;
    }

    /** The charge counter value (the original's {@code "charge"} short). */
    public static int getCharge(final ItemStack harness) {
        return harness.getOrDefault(ModDataComponents.HARNESS_CHARGE.get(), 0);
    }

    /**
     * The hover girdle check — the original read baubles slot 3
     * ({@code BaublesApi.getBaubles(player).func_70301_a(3)} instanceof
     * {@code ItemGirdleHover}, {@code Hover.java:101-104},
     * {@code :154-156}); slot 3 is the BELT slot
     * ({@code AccessorySlot.java:29-30}). {@link AccessoryService#worn} is
     * the provider-independent facade: the Curios bridge and the built-in
     * fallback report identical {@code (slot, index, stack)} triples, so this
     * check — and everything downstream of it — is the same in both arms.
     */
    public static boolean hasHoverGirdle(final Player player) {
        for (final WornAccessory worn : AccessoryService.worn(player)) {
            if (worn.slot() == AccessorySlot.BELT
                    && worn.stack().getItem() instanceof ItemGirdleHover) {
                return true;
            }
        }
        return false;
    }

    /** Test-only: clears the live toggle map ({@code RunicShielding.resetForTest} precedent). */
    public static void resetForTest() {
        HOVERING.clear();
    }

    // ------------------------------------------------------------------
    // Internals
    // ------------------------------------------------------------------

    /**
     * The flight application: {@code Hover.java:75}'s
     * {@code capabilities.isFlying = hover} ported to
     * {@code Abilities.flying}, plus the mayfly half that keeps a server-set
     * flight state stable (class javadoc). Syncs the abilities packet only
     * when something actually changed.
     */
    private static void applyHoverAbilities(final Player player, final boolean hover) {
        final net.minecraft.world.entity.player.Abilities abilities = player.getAbilities();
        if (abilities.flying == hover && abilities.mayfly == hover) {
            return;
        }
        abilities.flying = hover;
        abilities.mayfly = hover;
        if (player instanceof final ServerPlayer serverPlayer && serverPlayer.connection != null) {
            serverPlayer.onUpdateAbilities();
        }
    }

    /** The ENERGY aspect — the original's {@code Aspect.ENERGY} ("potentia", {@code Aspect.java:31}). */
    private static Aspect energyAspect() {
        return Aspect.getAspect("potentia");
    }

    // ------------------------------------------------------------------
    // Event wiring (game bus)
    // ------------------------------------------------------------------

    /**
     * The per-tick driver: the port of {@code ItemHoverHarness.onArmorTick}
     * ({@code ItemHoverHarness.java:98-102} — creative gate, then
     * {@code handleHoverArmor} on the worn chest harness; the original's
     * armor-slot read is {@code func_70440_f(2)}, the chestplate slot, per
     * the spec §6) plus the two {@code EventHandlerEntity.livingTick}
     * guards ({@code EventHandlerEntity.java:220-232}) and the break-speed
     * bonus ({@code :722-725}). 1.21.1 has no armor tick (class javadoc), so
     * the worn-chest scan rides the player tick.
     */
    @SubscribeEvent
    public static void onPlayerTick(final PlayerTickEvent.Post event) {
        final Player player = event.getEntity();
        if (player.level().isClientSide) {
            return;
        }
        final ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        final boolean wearingHarness = chest.getItem() instanceof ItemHoverHarness;

        // EventHandlerEntity.java:220-227 — the outer-dimension force-off:
        // in the Outer Lands (the original's Config.dimensionOuterId = -42,
        // Config.java:91), a non-creative flyer is grounded every 20 ticks
        // with the tc.break.fly chat line.
        if (!player.getAbilities().instabuild
                && OuterLands.isOuterLands(player.level())
                && player.tickCount % 20 == 0
                && (player.getAbilities().flying || getHover(player))) {
            applyHoverAbilities(player, false);
            setHover(player, false);
            player.sendSystemMessage(Component.translatable("tc.break.fly")
                    .withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
        }

        // EventHandlerEntity.java:229-232 — hovering with the harness no
        // longer in the chest slot: force off.
        if (getHover(player) && !wearingHarness) {
            setHover(player, false);
            applyHoverAbilities(player, false);
        }

        // ItemHoverHarness.java:98-102 — the creative gate, then the tick.
        if (wearingHarness && !player.getAbilities().instabuild) {
            handleHoverArmor(player, chest);
        }
    }

    /**
     * Original {@code EventHandlerEntity.breakSpeedEvent}
     * ({@code EventHandlerEntity.java:722-725}): while hovering, off the
     * ground and not in creative mode, mining speed is the original's
     * {@code originalSpeed * 5.0F} ({@code field_70122_E} is {@code onGround}
     * per the repo's 1.7.10 fields mapping).
     */
    @SubscribeEvent
    public static void onBreakSpeed(final PlayerEvent.BreakSpeed event) {
        if (!(event.getEntity() instanceof final Player player)) {
            return;
        }
        if (!player.getAbilities().instabuild && !player.onGround() && getHover(player)) {
            event.setNewSpeed(event.getOriginalSpeed() * 5.0F);
        }
    }

    /**
     * Live-map hygiene: the original's {@code hovering} map never removed
     * entries (an unbounded leak); the port drops the entry on logout. No
     * observable change — the relog restore reads the persisted component
     * ({@code Hover.java:66-71}), exactly as the original's did.
     */
    @SubscribeEvent
    public static void onPlayerLoggedOut(final PlayerEvent.PlayerLoggedOutEvent event) {
        HOVERING.remove(event.getEntity().getUUID());
    }
}