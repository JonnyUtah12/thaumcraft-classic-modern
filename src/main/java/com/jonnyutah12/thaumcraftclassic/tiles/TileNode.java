package com.jonnyutah12.thaumcraftclassic.tiles;

import com.jonnyutah12.thaumcraftclassic.blocks.BlockDeviceBase;
import com.jonnyutah12.thaumcraftclassic.items.wands.ItemWandCasting;
import com.jonnyutah12.thaumcraftclassic.nodes.NodeLookup;
import com.jonnyutah12.thaumcraftclassic.nodes.NodeRuntime;
import com.jonnyutah12.thaumcraftclassic.nodes.NodeWandTap;
import com.jonnyutah12.thaumcraftclassic.player.ModAttachments;
import com.jonnyutah12.thaumcraftclassic.player.PlayerKnowledgeData;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogDevices;
import com.jonnyutah12.thaumcraftclassic.wands.WandVis;
import com.jonnyutah12.thaumcraftclassic.world.NodeBlockBridge;
import com.jonnyutah12.thaumcraftclassic.world.NodeTickDriver;
import com.jonnyutah12.thaumcraftclassic.world.WorldMagicData;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The vis node's block entity (TC-M5-02-fu): blockairy variant 0's tile, the
 * port of the original {@code thaumcraft.common.tiles.TileNode} presence.
 *
 * <p>The simulation itself lives in {@code NodeRuntime}/{@code NodeTickDriver}
 * over the {@code WorldMagicData.Node} record (docs/architecture/node-behavior.md)
 * — this tile is the physical host the original had: the right-click surface
 * and the render anchor. It stores no node state of its own; every read goes
 * through the record/runtime.</p>
 *
 * <p><b>Wand tap.</b> Original: {@code TileNode.onWandRightClick} (3-arg,
 * reference L153-159) started a hold-to-channel and {@code onUsingWandTick}
 * (L385-441) drew one tap every 5 ticks while the player kept right-clicking
 * the node. 1.21.1 fires block item-use once per click (no held-repeat), so
 * the port draws one tap per right-click — the recorded deviation; the tap
 * math, research gates ({@code NODETAPPER1/2}, {@code NODEPRESERVE}) and the
 * whole-vis/centi-vis payment stay exactly as {@link NodeWandTap} ports them.
 * A wand click on the node consumes the interaction even when nothing was
 * drawn (the original's channel likewise suppressed the focus cast).</p>
 *
 * <p><b>Client sync.</b> The renderer (reveal-gated, {@code NodeWorldRenderer})
 * needs the node's type/modifier/aspects; the original's tile held them
 * in-place. The port copies them off the record into synced fields on the
 * {@code getUpdateTag}/{@code getUpdatePacket} channel (the
 * {@code TileFocalManipulator} precedent — the platform default tag is empty).</p>
 */
public class TileNode extends BlockEntity implements BlockDeviceBase.DeviceItemUseTile {

    /** Synced render state — copied off the record, never authoritative. */
    private String nodeTypeId = WorldMagicData.Node.DEFAULT_TYPE;
    private String modifierId = null;
    private Map<String, Integer> aspects = Map.of();

    public TileNode(final BlockPos pos, final BlockState state) {
        super(CatalogDevices.TILE_NODE.get(), pos, state);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel server) {
            refreshFromRecord(server);
        }
    }

    /**
     * Copy the record's render state in (server side) and broadcast it. Called
     * on load and after every tap — the original's tile held the live container
     * so its renderer always read current values; this keeps that property on
     * the client through the update packet.
     */
    public void refreshFromRecord(final ServerLevel server) {
        NodeLookup.findNodeAt(server, worldPosition).ifPresent(record -> {
            this.nodeTypeId = record.type();
            this.modifierId = record.modifier();
            this.aspects = record.aspects();
        });
        // setChanged -> level.blockEntityChanged -> the update-packet broadcast
        // to tracking clients (the TileFocalManipulator channel — 1.21.1 has no
        // separate sendUpdatePacket call).
        setChanged();
    }

    /**
     * The wand tap (original {@code onUsingWandTick} server branch, reference
     * TileNode L385-441, one draw per click — see the class note). Payment
     * rides the TC-M4-02 {@code WandVis} seam: pool read off the stack, tap in
     * whole vis against {@code maxVis} centi-vis, only the amount actually
     * stored drained from the node ({@link NodeWandTap#tap}).
     */
    @Override
    public ItemInteractionResult useWithItem(final ServerLevel level, final BlockPos pos,
            final ServerPlayer player, final InteractionHand hand) {
        final net.minecraft.world.item.ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof ItemWandCasting wand)) {
            // Not a casting wand: the original's onItemUseFirst only reached the
            // tile from ItemWandCasting; anything else falls through unchanged.
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        final NodeRuntime node = NodeTickDriver.materializeAt(level, pos);
        if (node == null) {
            // No record at this cell (blockairy placed without a node — the
            // original could not exist in that state; fall through).
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        final PlayerKnowledgeData knowledge = player.getData(ModAttachments.PLAYER_KNOWLEDGE);
        final int tap = NodeWandTap.tapAmount(knowledge);
        final boolean preserve = NodeWandTap.preserveFor(knowledge, player.isShiftKeyDown(),
                "wood".equals(wand.getRodTag(stack)), "iron".equals(wand.getCapTag(stack)));
        final NodeWandTap.Result result = NodeWandTap.tap(node, WandVis.poolOf(stack),
                wand.getMaxVis(stack), tap, preserve, NodeTickDriver.levelRandom(level));
        WandVis.setPool(stack, result.pool());
        // Write through the store now (original: takeFromContainer + markDirty +
        // chunk setDirty, TileNode L421-434); the driver would persist on its
        // next pass, but a tap must survive an immediate chunk unload.
        WorldMagicData.get(level).replaceNode(new net.minecraft.world.level.ChunkPos(pos),
                pos.getX(), pos.getY(), pos.getZ(), node.toRecord());
        node.clearDirty();
        refreshFromRecord(level);
        // Consumed either way (the original's channel consumed the click even
        // when the draw found no room); a successful draw consumes the click,
        // an empty one fails without falling through to the focus cast.
        return result.taken() > 0 ? ItemInteractionResult.CONSUME
                : ItemInteractionResult.FAIL;
    }

    // ------------------------------------------------------------- persistence/sync

    @Override
    protected void saveAdditional(final CompoundTag tag, final HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("nodeType", nodeTypeId);
        if (modifierId != null) {
            tag.putString("modifier", modifierId);
        }
        final CompoundTag aspectsTag = new CompoundTag();
        for (final Map.Entry<String, Integer> entry : aspects.entrySet()) {
            aspectsTag.putInt(entry.getKey(), entry.getValue());
        }
        tag.put("aspects", aspectsTag);
    }

    @Override
    protected void loadAdditional(final CompoundTag tag, final HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.nodeTypeId = tag.getString("nodeType");
        this.modifierId = tag.getString("modifier").isEmpty() ? null : tag.getString("modifier");
        final Map<String, Integer> map = new LinkedHashMap<>();
        final CompoundTag aspectsTag = tag.getCompound("aspects");
        for (final String key : aspectsTag.getAllKeys()) {
            map.put(key, aspectsTag.getInt(key));
        }
        this.aspects = Map.copyOf(map);
    }

    @Override
    public CompoundTag getUpdateTag(final HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // ------------------------------------------------------------- render reads

    /** The synced node type id for the renderer (never the record directly). */
    public String renderNodeType() {
        return nodeTypeId;
    }

    /** The synced modifier id, or null. */
    public String renderModifier() {
        return modifierId;
    }

    /** The synced aspect container (tag → vis). */
    public Map<String, Integer> renderAspects() {
        return aspects;
    }

    /** Whether the node block is still standing over a live record (renderer guard). */
    public boolean hasNodeRecord() {
        return level != null && NodeBlockBridge.isNodeBlock(getBlockState());
    }
}
