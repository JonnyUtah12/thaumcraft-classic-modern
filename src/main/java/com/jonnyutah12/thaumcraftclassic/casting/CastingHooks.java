package com.jonnyutah12.thaumcraftclassic.casting;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * Casting lifecycle: drops the static activation-cooldown map when the server
 * stops. The original's {@code WandManager} cooldown maps were static and
 * survived world sessions; the port's static-state rule (cf. the visnet lane's
 * {@link com.jonnyutah12.thaumcraftclassic.visnet.VisNetworkHooks}) requires
 * an explicit drop so a second world in the same JVM inherits no cooldowns.
 */
@EventBusSubscriber(modid = ThaumcraftClassic.MOD_ID)
public final class CastingHooks {

    @SubscribeEvent
    public static void onServerStopped(final ServerStoppedEvent event) {
        WandCasting.clearAllActivationCooldowns();
    }

    private CastingHooks() {
    }
}
