package com.jonnyutah12.thaumcraftclassic.gametest;

import com.mojang.logging.LogUtils;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.entity.EntitySection;
import net.minecraft.world.level.entity.EntitySectionStorage;
import net.minecraft.world.level.entity.EntityTickList;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;

import org.slf4j.Logger;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * The <b>visibility fanout</b> a mob-tick probe needs, and the census that names it
 * (t_9822a650, docs/testing.md#mob-tick-visibility-fanout-is-the-registration-channel).
 *
 * <p><b>What the fanout is.</b> On 21.1.259 an entity is registered for ticking by the entity
 * manager, not by the add. {@code PersistentEntitySectionManager#addEntityWithoutEvent}
 * ({@code :83-106}) puts the mob in
 * {@code sectionStorage.getOrCreateSection(SectionPos.asLong(blockPosition()))} and calls
 * {@code startTracking}/{@code startTicking} ONLY when {@code getEffectiveStatus(entity,
 * entitysection.getStatus())} says accessible/ticking — and returns {@code true} whatever
 * happened. A section's status is a SNAPSHOT taken when the section was created
 * ({@code EntitySectionStorage#createSection} → {@code intialSectionVisibility.get(chunkKey)} =
 * {@code chunkVisibility.get(chunkKey)}, whose default is {@code Visibility.HIDDEN} —
 * {@code PersistentEntitySectionManager:47-48}). The ONLY writer of a section's status afterwards
 * is {@code PersistentEntitySectionManager#updateChunkStatus(ChunkPos, Visibility)}
 * ({@code :149-180}), which stamps every section in the chunk and fires
 * {@code startTracking}/{@code startTicking} for the entities whose effective status changed. That
 * call has exactly ONE vanilla source: {@code ChunkMap#onFullChunkStatusChange} ({@code :1227-1228},
 * wired to {@code entityManager::updateChunkStatus} at {@code ServerLevel:262}), fired from
 * {@code ChunkHolder#scheduleFullChunkPromotion} ({@code :255-262}).</p>
 *
 * <p><b>Why it can be LOST, which is what strands a mob.</b> The promotion is scheduled as
 * {@code completablefuture.thenRunAsync(() -> chunkMap.onFullChunkStatusChange(pos, status),
 * executor)} and the future is completed only by {@code future.thenAccept(result ->
 * result.ifSuccess(v -> completablefuture.complete(null)))} on the chunk's work future — and the
 * NEXT promotion starts with {@code this.pendingFullStateConfirmation.cancel(false)}, cancelling
 * the confirmation of the promotion before it. So the notification is one-shot and droppable: the
 * chunk's target status is written on the holder
 * ({@code ChunkHolder#updateChunkStatus} → {@code LevelChunk#getFullStatus()} reads it), the
 * ticket is in the range the tick loop reads ({@code DistanceManager#inEntityTickingRange}), the
 * chunk loads and reads FULL — and the entity manager's {@code chunkVisibility} entry for that
 * chunk never moves off {@code HIDDEN}. Every entity added into a section of that chunk after that
 * is added SUCCESSFULLY and registered NOWHERE, and nothing re-notifies a chunk whose status never
 * changes again: no re-spawn, no re-force, no section-crossing move can reach it
 * (0/9, 0/48 + 0/4, 0/52 measured — {@link MobChunkClaim#registered}).</p>
 *
 * <p><b>The two reads a mob-tick probe has to keep apart</b> (the census this class prints):</p>
 * <ul>
 *   <li>{@link #fullStatus} — what the CHUNK recorded, {@code LevelChunk#getFullStatus()}
 *       ({@code ENTITY_TICKING} for a ticket at level {@code <= 31}). The ticket census
 *       {@link MobChunkClaim#entTicking} reads the same ticket, so a stranded chunk reads
 *       healthy here.</li>
 *   <li>{@link #chunkTickingVisibility} — what the ENTITY MANAGER recorded
 *       ({@code ServerLevel#isNaturalSpawningAllowed(ChunkPos)} = {@code entityManager
 *       .canPositionTick(chunkPos)} = {@code chunkVisibility.get(pos).isTicking()}).
 *       This is the visibility the mob's section snapshots. A chunk that reads
 *       {@code fullStatus=ENTITY_TICKING} with {@code vis=false} has LOST its fanout, and
 *       {@code ServerLevel#isPositionEntityTicking} is false for every cell in it.</li>
 * </ul>
 *
 * <p>{@code MobChunkClaim#status} is NOT one of these reads: {@code LevelChunk#getPersistedStatus()}
 * is {@code return ChunkStatus.FULL;} — a constant — so it prints {@code minecraft:full} for every
 * loaded chunk at any ticket level and says nothing about the promotion (measured: every strand leg
 * printed it).</p>
 *
 * <p><b>The gate.</b> {@link #refanout} re-issues the vanilla notification for one chunk, on the
 * thread that owns the level (the add's thread), with the status the chunk already carries —
 * {@code entityManager.updateChunkStatus(pos, chunk.getFullStatus())}. It is vanilla's own
 * recovery path, not a new ticking source: the visibility it writes is the one the chunk's ticket
 * already asks for, the sections it stamps are the ones vanilla stamps, the callbacks it fires are
 * {@code startTracking}/{@code startTicking} for entities whose effective status changes, and a
 * chunk with no ticket re-fans out to {@code INACCESSIBLE}/{@code HIDDEN} — it never ticks a mob
 * that vanilla would not tick. Mobs still tick from the chunk's slices through
 * {@code ServerLevel#tickEntities}; nothing is added to the tick set by hand and
 * {@code Entity#isAlwaysTicking()} (which has no setter on 21.1.259) is not touched.
 * {@code -Dtc.noMobVisibilityFanout} (gradle {@code -Ptc.noMobVisibilityFanout}) disarms the gate
 * for a measurement leg, which puts the lane back at the strand rate.</p>
 */
public final class MobVisibilityFanout {

    /** System property that disarms the gate; set only by a measurement leg. */
    public static final String OFF_PROPERTY = "tc.noMobVisibilityFanout";

    private static final Logger LOGGER = LogUtils.getLogger();

    /**
     * {@code ServerLevel#entityManager} (private final, {@code :184}) — the manager that owns
     * {@code chunkVisibility}, the section snapshots and the {@code entityTickList} callbacks.
     * Reflection is this suite's existing seam for internals
     * ({@code EldritchCrabGameTest#targetClassOf}, {@code CrucibleGameTest},
     * {@code GolemCombatAiGameTest}, {@code BossMobGameTest}); the names are the 21.1.259
     * neoform names this run deobfuscates to.
     */
    private static final Field ENTITY_MANAGER = field(ServerLevel.class, "entityManager");

    /** {@code PersistentEntitySectionManager#sectionStorage} (package-private, {@code :38}). */
    private static final Field SECTION_STORAGE = field(PersistentEntitySectionManager.class, "sectionStorage");

    /** {@code ServerLevel#entityTickList} (package-private final, {@code :183}). */
    private static final Field ENTITY_TICK_LIST = field(ServerLevel.class, "entityTickList");

    /** {@code PersistentEntitySectionManager#updateChunkStatus(ChunkPos, FullChunkStatus)} (public, {@code :144}). */
    private static final Method UPDATE_CHUNK_STATUS = method(PersistentEntitySectionManager.class,
            "updateChunkStatus", ChunkPos.class, FullChunkStatus.class);

    private MobVisibilityFanout() {
    }

    /** True while the gate is armed for this JVM (read per call, so a leg can flip it). */
    public static boolean armed() {
        return !Boolean.getBoolean(OFF_PROPERTY);
    }

    // ------------------------------------------------------------------ the census

    /**
     * What the CHUNK recorded: {@code LevelChunk#getFullStatus()} — {@code ENTITY_TICKING} once the
     * ticket reaches level {@code <= 31} ({@code ChunkLevel#fullStatus}). {@code "absent"} while the
     * chunk is not loaded. This read goes true on a stranded chunk; it is the ticket side.
     */
    public static String fullStatus(final ServerLevel level, final ChunkPos pos) {
        final LevelChunk chunk = level.getChunkSource().getChunkNow(pos.x, pos.z);
        return chunk == null ? "absent" : String.valueOf(chunk.getFullStatus());
    }

    /**
     * What the ENTITY MANAGER recorded for this chunk — the visibility a mob's section snapshots at
     * the add, and the half every strand leg never read. {@code false} with
     * {@link #fullStatus} {@code =ENTITY_TICKING} is a LOST fanout: the promotion wrote the chunk's
     * status and the notification never reached the manager.
     */
    public static boolean chunkTickingVisibility(final ServerLevel level, final ChunkPos pos) {
        return level.isNaturalSpawningAllowed(pos);
    }

    /** The manager's entity-load state for the chunk ({@code areEntitiesLoaded}). */
    public static boolean entitiesLoaded(final ServerLevel level, final ChunkPos pos) {
        return level.areEntitiesLoaded(pos.toLong());
    }

    /**
     * The mob's SECTION snapshot ({@code EntitySection#getStatus()}) for the cell — the value the add
     * reads. {@code "no-section"} when the cell has no section yet (the next add creates it from
     * {@link #chunkTickingVisibility}).
     */
    public static String sectionVisibility(final ServerLevel level, final BlockPos at) {
        final EntitySectionStorage<?> storage = sectionStorage(level);
        final EntitySection<?> section = storage.getSection(SectionPos.asLong(at));
        return section == null ? "no-section" : String.valueOf(section.getStatus());
    }

    /**
     * Is the mob in {@code ServerLevel#entityTickList} — the list {@code ServerLevel#tickEntities}
     * iterates? This is the read that says TICKING, and it is the census line this card is about:
     * {@code inTickList=false → true} on the fanout tick is a mob ENTERING the tick set on demand.
     */
    public static boolean inEntityTickList(final ServerLevel level, final Entity mob) {
        return tickList(level).contains(mob);
    }

    /** One census string for a log line: chunk status, manager visibility, section snapshot, tick list. */
    public static String census(final ServerLevel level, final ChunkPos pos, final BlockPos cell,
            final Entity mob) {
        return "fullStatus=" + fullStatus(level, pos)
                + " vis=" + chunkTickingVisibility(level, pos)
                + " sectionVis=" + sectionVisibility(level, cell)
                + " inTickList=" + inEntityTickList(level, mob)
                + " entLoaded=" + entitiesLoaded(level, pos);
    }

    // ------------------------------------------------------------------ the gate

    /**
     * Re-issue the chunk's visibility fanout with the status the chunk already carries — the same
     * call {@code ChunkMap#onFullChunkStatusChange} makes for this chunk, made on the level's own
     * thread. Returns a census fragment for the probe's log:
     * {@code fanout=ENTITY_TICKING sections=2 vis=false->true}.
     *
     * <p>The effect is vanilla's: {@code updateChunkStatus} stamps every section in the chunk
     * ({@code PersistentEntitySectionManager:160-179}) and fires {@code startTracking} for entities
     * whose section was not accessible and {@code startTicking} for entities whose section was not
     * ticking. A section already at the target status changes nothing, so re-arming per tick is
     * idempotent, and an untracked/unregistered mob cannot be ticked twice: {@code entityTickList}
     * is keyed on the entity id.</p>
     */
    public static String refanout(final ServerLevel level, final ChunkPos pos) {
        final LevelChunk chunk = level.getChunkSource().getChunkNow(pos.x, pos.z);
        if (chunk == null) {
            return "fanout=none chunk=absent vis=" + chunkTickingVisibility(level, pos);
        }
        final FullChunkStatus status = chunk.getFullStatus();
        final boolean before = chunkTickingVisibility(level, pos);
        final long sections = sectionStorage(level).getExistingSectionPositionsInChunk(pos.toLong()).count();
        invoke(UPDATE_CHUNK_STATUS, manager(level), pos, status);
        return "fanout=" + status + " sections=" + sections
                + " vis=" + before + "->" + chunkTickingVisibility(level, pos);
    }

    // ------------------------------------------------------------------ internals

    private static Object manager(final ServerLevel level) {
        return get(ENTITY_MANAGER, level);
    }

    private static EntitySectionStorage<?> sectionStorage(final ServerLevel level) {
        return (EntitySectionStorage<?>) get(SECTION_STORAGE, manager(level));
    }

    private static EntityTickList tickList(final ServerLevel level) {
        try {
            return (EntityTickList) ENTITY_TICK_LIST.get(level);
        } catch (final ReflectiveOperationException e) {
            throw new IllegalStateException("21.1.259 ServerLevel#entityTickList is not readable, so the"
                    + " mob-tick census cannot say TICKING (docs/testing.md"
                    + "#mob-tick-visibility-fanout-is-the-registration-channel)", e);
        }
    }

    private static Field field(final Class<?> owner, final String name) {
        try {
            final Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (final ReflectiveOperationException e) {
            throw new IllegalStateException("21.1.259 " + owner.getSimpleName() + "#" + name
                    + " is not readable — the mob-tick visibility census needs it (docs/testing.md"
                    + "#mob-tick-visibility-fanout-is-the-registration-channel)", e);
        }
    }

    private static Method method(final Class<?> owner, final String name, final Class<?>... params) {
        try {
            final Method method = owner.getMethod(name, params);
            method.setAccessible(true);
            return method;
        } catch (final ReflectiveOperationException e) {
            throw new IllegalStateException("21.1.259 " + owner.getSimpleName() + "#" + name
                    + " is not callable — the mob-tick visibility gate needs it (docs/testing.md"
                    + "#mob-tick-visibility-fanout-is-the-registration-channel)", e);
        }
    }

    private static Object get(final Field field, final Object owner) {
        try {
            return field.get(owner);
        } catch (final ReflectiveOperationException e) {
            throw new IllegalStateException("21.1.259 " + field.getDeclaringClass().getSimpleName()
                    + "#" + field.getName() + " read failed", e);
        }
    }

    private static void invoke(final Method method, final Object owner, final Object... args) {
        try {
            method.invoke(owner, args);
        } catch (final ReflectiveOperationException e) {
            throw new IllegalStateException("21.1.259 " + method.getDeclaringClass().getSimpleName()
                    + "#" + method.getName() + " call failed — the visibility fanout is the channel a"
                    + " stranded mob needs (docs/testing.md"
                    + "#mob-tick-visibility-fanout-is-the-registration-channel)", e);
        }
    }
}
