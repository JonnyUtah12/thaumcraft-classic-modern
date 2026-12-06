package com.jonnyutah12.thaumcraftclassic.client;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

/**
 * The hover harness toggle key (t_a16c417d): the port of the original
 * {@code keyH} binding — {@code new KeyBinding("Activate Hover Harness", 35,
 * "key.categories.misc")} ({@code common/lib/events/KeyHandler.java:22}; key
 * code 35 is {@code GLFW_KEY_H}). The press handling rides
 * {@code client/HoverClientEvents} (consumeClick on the client tick), the
 * server side of the toggle is {@code items/armor/Hover} via
 * {@code FlyToServerPayload} (the port of {@code PacketFlyToServer},
 * {@code common/lib/network/misc/PacketFlyToServer.java}).
 */
@EventBusSubscriber(modid = ThaumcraftClassic.MOD_ID, value = net.neoforged.api.distmarker.Dist.CLIENT,
        bus = EventBusSubscriber.Bus.MOD)
public final class HoverKeyBindings {

    /** The original's description string, {@code KeyHandler.java:22}. */
    public static final String NAME_KEY = "key.thaumcraft.hoverharness";

    /** The original's category, {@code KeyHandler.java:22} ({@code key.categories.misc}). */
    public static final String CATEGORY_KEY = "key.categories.misc";

    /** The toggle binding: H, the original's key code 35 ({@code KeyHandler.java:22}). */
    public static final KeyMapping TOGGLE_HOVER = new KeyMapping(
            NAME_KEY, InputConstants.Type.KEYSYM,
            org.lwjgl.glfw.GLFW.GLFW_KEY_H, CATEGORY_KEY);

    @SubscribeEvent
    public static void onRegisterKeyMappings(final RegisterKeyMappingsEvent event) {
        event.register(TOGGLE_HOVER);
    }

    private HoverKeyBindings() {
    }
}