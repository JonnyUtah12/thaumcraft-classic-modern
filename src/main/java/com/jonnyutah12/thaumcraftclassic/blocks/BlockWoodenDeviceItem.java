package com.jonnyutah12.thaumcraftclassic.blocks;

import com.jonnyutah12.thaumcraftclassic.items.ExtraTabStacks;
import com.jonnyutah12.thaumcraftclassic.items.PerMetaTabContent;
import com.jonnyutah12.thaumcraftclassic.registration.ModDataComponents;
import com.jonnyutah12.thaumcraftclassic.render.art.BannerWorldArt;
import com.jonnyutah12.thaumcraftclassic.tiles.TileBanner;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Block item for {@link BlockWoodenDevice} (content-mapping.csv row
 * {@code thaumcraft:blockWoodenDevice}, item_class=BlockWoodenDeviceItem).
 *
 * <p>The original registered an {@code ItemBlock} per device block whose only
 * logic was the creative-tab meta listing; the sub-kind names came from the
 * {@code tile.<id>.<meta>.name} keys (e.g. {@code tile.blockWoodenDevice.0.name=Arcane Bellows}, {@code .4.name=Arcane Bore Base}, {@code .5.name=Arcane Bore}). TC-M7-01b restores
 * those names through {@link VariantBlockItem}, which reads the stack's
 * {@code variant} value; the creative-tab listing is {@link #tabMetas()} — the original's
 * {@code getSubBlocks} meta set, landed by TC-M7-01-r7 (t_b53c8766).</p>
 *
 * <p>Meta 3 carries no original name key, so that variant keeps the base label — the sparse set is declared in {@link BlockVariantNames}.</p>
 *
 * <p>TC-M7-01-r7e (t_11f1443a) lands the two remaining halves of the original
 * item class: the {@code getSubBlocks} loop that appended sixteen meta-8
 * banner stacks each carrying an NBT {@code color} byte (here:
 * {@link #extraTabStacks()} — meta-8 stacks carrying the
 * {@code thaumcraft:banner_color} component), and the {@code onItemUse}
 * banner wiring ({@code BlockWoodenDeviceItem.java:95-130}): after placing
 * variant 8, the clicked face picks wall-vs-pole and the facing (top/bottom →
 * pole, facing from the player yaw; a side → wall, facing from the side), and
 * the stack's colour lands on the tile. The original also read an {@code
 * aspect} NBT string here; the port's drop round-trip carries the tile's own
 * NBT through the vanilla {@code block_entity_data} component, so a recoloured
 * or emblazoned banner survives break-and-replace without a placement read.</p>
 */
public class BlockWoodenDeviceItem extends VariantBlockItem implements PerMetaTabContent, ExtraTabStacks {

    /** The original's {@code getSubBlocks} meta set ({@code BlockWoodenDevice.java}); the
     * {@link LinkedHashSet} keeps the original's tab display order verbatim. */
    public static final Set<Integer> TAB_METAS = Collections.unmodifiableSet(
            new LinkedHashSet<>(java.util.Arrays.asList(0, 1, 2, 4, 5, 6, 7, 8)));

    /** The original's banner colour loop: {@code for (a = 0; a < 16; a++)
     * add meta-8 stack with NBT color=a} ({@code BlockWoodenDevice.getSubBlocks}). */
    public static final List<Integer> BANNER_TAB_COLOURS = List.of(0, 1, 2, 3, 4, 5, 6, 7,
            8, 9, 10, 11, 12, 13, 14, 15);

    @Override
    public Set<Integer> tabMetas() {
        return TAB_METAS;
    }

    @Override
    public List<ItemStack> extraTabStacks() {
        final List<ItemStack> stacks = new ArrayList<>(BANNER_TAB_COLOURS.size());
        for (final int colour : BANNER_TAB_COLOURS) {
            final ItemStack stack = new ItemStack(this);
            stack.set(ModDataComponents.ITEM_META.get(), BlockWoodenDevice.VARIANT_BANNER);
            stack.set(ModDataComponents.BANNER_COLOR.get(), colour);
            stacks.add(stack);
        }
        return stacks;
    }

    @Override
    public InteractionResult useOn(final UseOnContext context) {
        // :118-126 — the stack's colour lands on the tile (the original's NBT
        // "color" byte; the port's component twin). The read must happen
        // BEFORE super.useOn: placement consumes the stack, and ItemStack#get
        // answers null for a consumed count-0 stack (getComponents is EMPTY
        // when isEmpty), so a single-count banner would place colourless.
        final Integer colour = context.getItemInHand().get(ModDataComponents.BANNER_COLOR.get());
        final InteractionResult result = super.useOn(context);
        final Level level = context.getLevel();
        final Direction face = context.getClickedFace();
        final BlockPos placed = context.getClickedPos().relative(face);
        final BlockState state = level.getBlockState(placed);
        if (!(state.getBlock() instanceof BlockDeviceBase device)
                || device.variant(state) != BlockWoodenDevice.VARIANT_BANNER
                || !(level.getBlockEntity(placed) instanceof TileBanner tile)) {
            return result;
        }
        // BlockWoodenDeviceItem.java:97-116 — top/bottom face: pole banner,
        // facing from the player yaw; a side face: wall banner facing that side.
        if (face == Direction.UP || face == Direction.DOWN) {
            tile.setWall(false);
            tile.setFacing((byte) BannerWorldArt.poleFacingFor(
                    context.getPlayer() == null ? 0.0F : context.getPlayer().getYRot()));
        } else {
            tile.setWall(true);
            tile.setFacing((byte) BannerWorldArt.wallFacingFor(face));
        }
        if (colour != null) {
            tile.setColor(colour.byteValue());
        }
        level.sendBlockUpdated(placed, state, state, Block.UPDATE_CLIENTS);
        return result;
    }

    public BlockWoodenDeviceItem(final Block block, final Properties properties) {
        super(block, properties);
    }
}
