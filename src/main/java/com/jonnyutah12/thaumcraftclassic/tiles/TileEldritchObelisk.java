package com.jonnyutah12.thaumcraftclassic.tiles;

import com.jonnyutah12.thaumcraftclassic.blocks.BlockDeviceBase;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEldritchRealm;
import com.jonnyutah12.thaumcraftclassic.api.entities.IEldritchMob;
import com.jonnyutah12.thaumcraftclassic.world.outerlands.EldritchRealmValues;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Eldritch obelisk (content-mapping.csv {@code thaumcraft:tileeldritchobelisk},
 * hosted on blockEldritch variant 1).
 *
 * <p>Original: {@code thaumcraft.common.tiles.TileEldritchObelisk}. Every 20
 * ticks it scans a 6-cell radius for living entities that implement
 * {@link IEldritchMob} and, on any that do not already carry regeneration,
 * applies <b>damage boost (Strength)</b> and <b>regeneration</b> for 40 ticks
 * at amplifier 0, ambient ({@code TileEldritchObelisk.java:41-44}:
 * {@code Potion.field_76420_g} and {@code Potion.field_76428_l}, each
 * {@code new PotionEffect(id, 40, 0, true)}). SRG decode
 * ({@code reference/mcp-mappings/fields_1.7.10_mcp_stable_11.csv}):
 * {@code :3644 field_76420_g,damageBoost} and {@code :3651
 * field_76428_l,regeneration}. An earlier javadoc on this lane decoded the two
 * fields as slowness and weakness and the port followed the mis-decode —
 * t_8b84dcbf flipped the pair back to the original's buffs and pinned them in
 * {@code EldritchObeliskGameTest}. 1.21.1's five-argument
 * {@link MobEffectInstance} constructor carries the ambient flag verbatim
 * ({@code ambient=true, visible=true} — {@code visible} at the shorter
 * constructor's default). Cadence note: the original's {@code counter} is
 * never incremented, so its check runs every tick; the port's 20-tick period
 * is behaviourally equivalent because the 40-tick refresh never lets the
 * regeneration lapse while the mob stands in range. The obelisk is the
 * Outer Lands' defence against its own monsters: the census is
 * {@code IEldritchMob}, never players.</p>
 *
 * <p>Deferred (TC-M7-02): the client-side half of the original tick draws a
 * wisp beam from the obelisk top to every eldritch mob in range, and the
 * 5-cell render bounding box (the obelisk model is 1×5) is render
 * territory.</p>
 */
public class TileEldritchObelisk extends BlockEntity implements BlockDeviceBase.TickingDeviceTile {

    private int counter = 0;

    public TileEldritchObelisk(final BlockPos pos, final BlockState state) {
        super(CatalogEldritchRealm.TILE_ELDRITCH_OBELISK.get(), pos, state);
    }

    public int counter() {
        return counter;
    }

    @Override
    public void serverTick() {
        if (level == null || level.isClientSide) {
            return;
        }
        if (counter % EldritchRealmValues.OBELISK_TICK_PERIOD != 0) {
            counter++;
            return;
        }
        counter++;
        for (final LivingEntity entity : eldritchMobsInRange()) {
            if (entity.hasEffect(MobEffects.REGENERATION)) {
                continue;
            }
            // The original's new PotionEffect(id, 40, 0, true) at :43-44 — the
            // five-argument constructor carries the ambient flag verbatim.
            entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST,
                    EldritchRealmValues.OBELISK_EFFECT_TICKS,
                    EldritchRealmValues.OBELISK_EFFECT_AMPLIFIER, true, true));
            entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION,
                    EldritchRealmValues.OBELISK_EFFECT_TICKS,
                    EldritchRealmValues.OBELISK_EFFECT_AMPLIFIER, true, true));
        }
    }

    /** The original's {@code EntityUtils.getEntitiesInRange(..., EntityLivingBase.class, 6.0)} filtered to eldritch mobs. */
    public List<LivingEntity> eldritchMobsInRange() {
        final double r = EldritchRealmValues.OBELISK_RANGE;
        final AABB box = new AABB(worldPosition.getX() + 0.5 - r, worldPosition.getY() - r, worldPosition.getZ() + 0.5 - r,
                worldPosition.getX() + 0.5 + r, worldPosition.getY() + r, worldPosition.getZ() + 0.5 + r);
        return level.getEntitiesOfClass(LivingEntity.class, box,
                TileEldritchObelisk::isEldritch).stream().toList();
    }

    private static boolean isEldritch(final Entity entity) {
        return entity instanceof IEldritchMob;
    }
}
