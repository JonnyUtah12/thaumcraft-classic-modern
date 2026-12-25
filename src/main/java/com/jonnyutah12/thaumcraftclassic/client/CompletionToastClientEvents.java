package com.jonnyutah12.thaumcraftclassic.client;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.items.ItemMetaAppearance;
import com.jonnyutah12.thaumcraftclassic.research.ResearchEntryData;
import com.jonnyutah12.thaumcraftclassic.research.ResearchManager;
import com.jonnyutah12.thaumcraftclassic.research.book.CompletionToastModel;
import com.jonnyutah12.thaumcraftclassic.research.book.CompletionToastQueue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * BOOK-R2 (t_3372924c): the client half of the "Research Completed!" toast —
 * the draw seam for {@code research/book/CompletionToastModel} (D-019: the
 * window draws the lines the model computed and keeps no state of its own).
 *
 * <p><b>The global driver, ported.</b> The original ran {@code
 * researchPopup.updateResearchWindow()} from {@code
 * ClientTickEventsFML.renderTick} ({@code client/lib/ClientTickEventsFML.java:283-286})
 * — every render tick, in-world AND over any open GUI (Forge 1.7.10's
 * RenderTickEvent END fires after the GUI). 1.21.1 splits that frame in two
 * mutually exclusive halves ({@code GameRenderer.render}: the HUD layers run
 * only with no screen open; an open screen replaces them), so the seam is
 * both: {@link RenderGuiEvent.Post} covers the in-world frame and {@link
 * ScreenEvent.Render.Post} covers the frame with a screen — the latter fires
 * once per GUI layer and once for the real screen, and only the real screen's
 * Post lands over the GUI, so the draw is gated on {@code event.getScreen()
 * == minecraft.screen}.</p>
 *
 * <p>The panel is the VANILLA achievement texture ({@code
 * GuiResearchPopup.java:25}) — not ARR, D-004-safe. The icon arm resolves the
 * graph's original item id through the frozen id contract (D-001, {@code
 * ResearchManager.normalizedItemId}) and draws it only when that id is a
 * registered item; a {@code texture}-kind (ARR) icon and an unregistered item
 * draw no icon (BD-172), and a wildcard-meta icon draws the base variant
 * because the port has no subtype enumeration (BD-172).</p>
 */
@EventBusSubscriber(modid = ThaumcraftClassic.MOD_ID, value = Dist.CLIENT)
public final class CompletionToastClientEvents {

    /** {@code GuiResearchPopup.java:25} — the vanilla achievement panel. */
    private static final ResourceLocation PANEL_TEXTURE =
            ResourceLocation.withDefaultNamespace("textures/gui/achievement/achievement_background.png");

    private CompletionToastClientEvents() {
    }

    /** The in-world frame (no screen open): the toast over the HUD. */
    @SubscribeEvent
    public static void onRenderGuiPost(final RenderGuiEvent.Post event) {
        draw(event.getGuiGraphics());
    }

    /** The frame with a screen open: the toast over the GUI, as the original drew it. */
    @SubscribeEvent
    public static void onScreenRenderPost(final ScreenEvent.Render.Post event) {
        if (event.getScreen() != Minecraft.getInstance().screen) {
            return; // GUI layers fire this too; only the real screen's Post is on top
        }
        draw(event.getGuiGraphics());
    }

    private static void draw(final GuiGraphics graphics) {
        final Minecraft mc = Minecraft.getInstance();
        // The original's driver gate: the render tick ran only with a player
        // (ClientTickEventsFML.java:279-280).
        if (mc.player == null || mc.level == null || mc.font == null) {
            return;
        }
        final long now = System.currentTimeMillis();
        final CompletionToastModel model = CompletionToastQueue.model();
        final CompletionToastModel.Active active = model.current(now);
        if (active == null) {
            return;
        }
        final int panelY = CompletionToastModel.panelY(
                CompletionToastModel.slideEase(active.progress()));

        graphics.blit(PANEL_TEXTURE, 0, panelY,
                CompletionToastModel.TEXTURE_U, CompletionToastModel.TEXTURE_V,
                CompletionToastModel.PANEL_WIDTH, CompletionToastModel.PANEL_HEIGHT);
        graphics.drawString(mc.font, CompletionToastModel.HEADER_TEXT,
                CompletionToastModel.HEADER_X, panelY + CompletionToastModel.HEADER_Y,
                CompletionToastModel.HEADER_COLOR);

        final String name = active.toast().name();
        final float scale = CompletionToastModel.nameScale(mc.font.width(name));
        if (scale >= 1.0F) {
            graphics.drawString(mc.font, name, CompletionToastModel.NAME_X,
                    panelY + CompletionToastModel.NAME_Y, CompletionToastModel.NAME_COLOR);
        } else {
            graphics.pose().pushPose();
            graphics.pose().translate(CompletionToastModel.NAME_X,
                    CompletionToastModel.nameScaledY(panelY, scale), 0.0F);
            graphics.pose().scale(scale, scale, scale);
            graphics.drawString(mc.font, name, 0, 0, CompletionToastModel.NAME_COLOR);
            graphics.pose().popPose();
        }

        drawIcon(graphics, mc, active.toast().icon(), panelY);
    }

    /**
     * {@code GuiResearchPopup.java:109-121}: the item icon arm. The original
     * ran the stack through {@code InventoryUtils.cycleItemStack}; the port
     * draws the registered item (meta mirrored per the per-meta appearance
     * contract) and nothing for an unregistered id or a wildcard meta
     * (BD-172), and skips the {@code texture} arm entirely — the original's
     * {@code icon_resource} quads are ARR art (D-004).
     */
    private static void drawIcon(final GuiGraphics graphics, final Minecraft mc,
            final ResearchEntryData.Icon icon, final int panelY) {
        if (icon == null || !"item".equals(icon.kind()) || icon.item() == null) {
            return;
        }
        final ResourceLocation id =
                ResourceLocation.parse(ResearchManager.normalizedItemId(icon.item()));
        if (!BuiltInRegistries.ITEM.containsKey(id)) {
            return; // unregistered original item: no icon is drawn (BD-172)
        }
        final ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(id));
        final int meta = icon.meta() == null ? 0 : icon.meta();
        if (meta > 0 && meta != CompletionToastModel.WILDCARD_META) {
            ItemMetaAppearance.mirror(stack, meta);
        }
        graphics.renderItem(stack, CompletionToastModel.ICON_X,
                panelY + CompletionToastModel.ICON_Y);
    }
}
