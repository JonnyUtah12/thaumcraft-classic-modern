package com.jonnyutah12.thaumcraftclassic.client;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.items.armor.Hover;
import com.jonnyutah12.thaumcraftclassic.items.armor.ItemHoverHarness;
import com.jonnyutah12.thaumcraftclassic.network.payload.FlyToServerPayload;
import com.jonnyutah12.thaumcraftclassic.registration.ModEnchantments;
import com.jonnyutah12.thaumcraftclassic.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The client half of the hover harness (t_a16c417d): the toggle key press,
 * the hover sound and the hover movement modifier — the port of the original
 * {@code Hover.handleHoverArmor} client branch ({@code common/items/
 * armor/Hover.java:76-114}) plus its key press site ({@code common/lib/
 * events/KeyHandler.java:86-89}).
 *
 * <p>Two deliberate port deviations from the original's client branch, both
 * recorded on the server class ({@code items/armor/Hover}): the original ran
 * {@code expendCharge} on the client too ({@code Hover.java:77}) — the port
 * drains on the server only and the client reads the synced flight state
 * ({@code Abilities.flying}, carried by the abilities packet the server sends
 * on every hover flip) — and the original's client-side restore packet
 * ({@code Hover.java:68-70}) has no counterpart, the same abilities packet
 * covering it.</p>
 *
 * <p>The toggle's fuel gate ({@code Hover.java:41-42}: enabling without fuel
 * is refused) runs here before the packet is sent, mirroring the original's
 * client-side {@code toggleHover} gate; the server re-applies its own state
 * machine through {@code FlyToServerPayload} → {@code ServerNetworkHooks.setHover}
 * → {@code Hover.setHover} (the port of {@code PacketFlyToServer.onMessage},
 * {@code common/lib/network/misc/PacketFlyToServer.java:33}).</p>
 */
@EventBusSubscriber(modid = ThaumcraftClassic.MOD_ID, value = net.neoforged.api.distmarker.Dist.CLIENT)
public final class HoverClientEvents {

    /**
     * The hover sound timing: the original's {@code static HashMap<Integer,
     * Long> timing} keyed by entity id ({@code Hover.java:26}), one
     * {@code thaumcraft:jacobs} playback per 1200 ms ({@code Hover.java:78-97}).
     */
    private static final Map<UUID, Long> TIMING = new ConcurrentHashMap<>();

    /** The original's hover sound cadence in ms ({@code Hover.java:85}). */
    private static final long SOUND_INTERVAL_MS = 1200L;

    @SubscribeEvent
    public static void onClientTick(final ClientTickEvent.Post event) {
        final LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        final ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof ItemHoverHarness)) {
            return;
        }
        // ItemHoverHarness.java:99 — the creative gate mirrors the server's.
        if (player.getAbilities().instabuild) {
            return;
        }

        // KeyHandler.java:86-89 — the H press toggles the worn harness.
        if (HoverKeyBindings.TOGGLE_HOVER.consumeClick()) {
            // The synced flight state is the client's hover read (class javadoc).
            final boolean hover = player.getAbilities().flying;
            final short fuel = Hover.readFuel(chest);
            // Hover.java:41-42 — enabling without fuel is refused.
            if (hover || fuel > 0) {
                PacketDistributor.sendToServer(new FlyToServerPayload(!hover));
                // Hover.java:47-50 — hhon/hhoff at the player, 0.33F / 1.0F.
                player.level().playSound(null, player.blockPosition(),
                        !hover ? ModSounds.HHON.get() : ModSounds.HHOFF.get(),
                        SoundSource.MASTER, 0.33F, 1.0F);
            }
        }

        // Hover.java:76-114 — the client presentation while hovering.
        if (player.getAbilities().flying) {
            playHoverSound(player);
            applyHoverMovementModifier(player, chest);
        }
    }

    /** Hover.java:78-97 — {@code thaumcraft:jacobs} every 1200 ms, volume 0.05F. */
    private static void playHoverSound(final LocalPlayer player) {
        final long now = System.currentTimeMillis();
        final Long last = TIMING.get(player.getUUID());
        if (last == null || now >= last) {
            TIMING.put(player.getUUID(), now + SOUND_INTERVAL_MS);
            // Hover.java:94 — pitch 1.0F + rand * 0.05F.
            player.level().playSound(null, player.blockPosition(), ModSounds.JACOBS.get(),
                    SoundSource.MASTER, 0.05F,
                    1.0F + player.level().getRandom().nextFloat() * 0.05F);
        }
    }

    /**
     * Hover.java:99-111 — the hover movement modifier: the haste enchantment
     * level on the harness (the original's {@code Config.enchHaste}, max 3,
     * {@code common/config/Config.java:251}; the port's enchantment is
     * {@code thaumcraft:ench_haste}), {@code mod = 0.7F + 0.075F * haste},
     * +0.21F with the hover girdle, capped at 1.0F, then {@code motionX *= mod}
     * and {@code motionZ *= mod}. The girdle read goes through the
     * provider-independent accessory facade — identical under both arms.
     *
     * <p>The port scales the predicted delta movement on the client tick; the
     * server's motion is untouched, exactly the asymmetry the original's
     * client branch had.</p>
     */
    private static void applyHoverMovementModifier(final LocalPlayer player, final ItemStack chest) {
        final Holder<Enchantment> haste = player.level().registryAccess()
                .registryOrThrow(Registries.ENCHANTMENT)
                .getHolder(ModEnchantments.HASTE)
                .orElse(null);
        final int hasteLevel = haste == null ? 0 : EnchantmentHelper.getItemEnchantmentLevel(haste, chest);
        float mod = 0.7F + 0.075F * hasteLevel;
        if (Hover.hasHoverGirdle(player)) {
            mod += 0.21F;
        }
        if (mod > 1.0F) {
            mod = 1.0F;
        }
        final Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(new Vec3(motion.x * mod, motion.y, motion.z * mod));
    }

    private HoverClientEvents() {
    }
}