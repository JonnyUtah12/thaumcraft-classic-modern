package com.jonnyutah12.thaumcraftclassic.gametest;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.network.payload.AspectPoolPayload;
import com.jonnyutah12.thaumcraftclassic.network.payload.ResearchCompletePayload;
import com.jonnyutah12.thaumcraftclassic.network.payload.SyncWarpPayload;
import com.jonnyutah12.thaumcraftclassic.network.payload.WarpMessagePayload;
import com.jonnyutah12.thaumcraftclassic.player.ModAttachments;
import com.jonnyutah12.thaumcraftclassic.player.PlayerKnowledgeData;
import com.jonnyutah12.thaumcraftclassic.research.ResearchEntryData;
import com.jonnyutah12.thaumcraftclassic.research.ResearchManager;
import com.jonnyutah12.thaumcraftclassic.research.book.CompletionToastModel;
import com.jonnyutah12.thaumcraftclassic.research.book.CompletionToastQueue;
import com.mojang.authlib.GameProfile;
import io.netty.channel.Channel;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;
import net.neoforged.neoforge.network.payload.SyncAttachmentsPayload;
import net.neoforged.neoforge.network.registration.ChannelAttributes;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * BOOK-R2 (t_3372924c): the "Research Completed!" toast on the dedicated
 * game-test server. The harness has no client, so the payload handler and the
 * render overlay never run (D-019) — these probes drive the completion for
 * real through {@link ResearchManager#completeResearch} and then drive the
 * queue seam ({@code research/book/CompletionToastQueue.enqueue}) exactly the
 * way {@code network/ClientEffectHooks.researchCompleteNotification} does,
 * never a Screen. The handler→hook→seam routing is pinned by source scan in
 * {@code ResearchBrowserGraphContentTest}.
 *
 * <p><b>The {@code @} measurement the card demanded.</b> The split card
 * guessed the clue branch was moot port-side ("the note puzzle completes
 * plain keys"). Measured: it is NOT moot — {@code
 * ResearchManager.completeRandomClue} ({@code research/ResearchManager.java:440-448})
 * sends {@code ResearchCompletePayload("@" + key)} whenever a craft trigger
 * reveals hidden research (the production hook is {@code
 * research/ResearchEvents.java:40}), so {@code @}-keys do reach the client
 * handler. The faithful consequence is recorded here: an {@code @}-key drives
 * the learn-sound arm and must never toast (the original's
 * {@code PacketResearchComplete.java:41-51} branch).</p>
 */
@GameTestHolder(ThaumcraftClassic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CompletionToastGameTest {

    private CompletionToastGameTest() {
    }

    @GameTest(template = "empty")
    public static void completionDrivesTheToastSeam(final GameTestHelper helper) {
        final ServerPlayer player = freshPlayer(helper);
        final String key = firstToastablePlainKey();

        helper.assertTrue(ResearchManager.completeResearch(player, key),
                "the real completion must report success");
        final PlayerKnowledgeData knowledge = player.getData(ModAttachments.PLAYER_KNOWLEDGE);
        helper.assertTrue(knowledge.knowsResearch(key),
                "completeResearch must land in PLAYER_KNOWLEDGE — the toast rides the same "
                        + "completion the payload announces");

        // The seam, driven exactly as the client payload handler drives it.
        CompletionToastQueue.reset();
        final long now = System.currentTimeMillis();
        CompletionToastQueue.enqueue(ResearchManager.graph(), key, now);

        final CompletionToastModel model = CompletionToastQueue.model();
        final CompletionToastModel.Active active = model.current(now);
        helper.assertTrue(active != null && key.equals(active.toast().key()),
                "the queue seam must receive the completed entry, got " + active);
        helper.assertTrue(active.toast().name().equals(ResearchManager.graph().entry(key).nameEnUs()),
                "the toast label is the graph's own nameEnUs (D-016)");
        // The slide: hidden above the edge at the window start (t=0 → e=1 →
        // y=-36), settled at y=0 by the middle of the window (t=1/8 onward).
        helper.assertTrue(CompletionToastModel.panelY(
                        CompletionToastModel.slideEase(active.progress())) == -36,
                "a toast at t=0 starts fully above the screen edge (y = -(int)(1 * 36))");
        final CompletionToastModel.Active later = model.current(now + 1500L);
        helper.assertTrue(later != null && key.equals(later.toast().key()),
                "the head survives the middle of its 3000 ms window");
        helper.assertTrue(CompletionToastModel.panelY(
                        CompletionToastModel.slideEase(later.progress())) == 0,
                "the panel is fully in (y=0) at mid-window");
        CompletionToastQueue.reset();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void clueKeyCompletionNeverToasts(final GameTestHelper helper) {
        // Measured: @-keys DO arrive through this payload (completeRandomClue,
        // the craft-trigger clue reveal) — the original answers them with the
        // learn sound + tc.addclue notification, never the toast (:41-46).
        CompletionToastQueue.reset();
        final String plain = firstToastablePlainKey();
        final String key = "@" + plain;
        // The gate itself, asserted directly: the original checks the prefix
        // BEFORE the graph lookup (PacketResearchComplete.java:41), so the
        // missing-entry gate must not be what drops the @-key here.
        helper.assertTrue(CompletionToastQueue.toastsForKey(plain),
                "a plain key must pass the key gate");
        helper.assertTrue(!CompletionToastQueue.toastsForKey(key),
                "the @ prefix itself must fail the key gate (PacketResearchComplete.java:41)");
        CompletionToastQueue.enqueue(ResearchManager.graph(), key, System.currentTimeMillis());
        helper.assertTrue(CompletionToastQueue.model().current(System.currentTimeMillis()) == null,
                "an @-key completion is the clue arm — it must never queue a toast");
        helper.assertTrue(CompletionToastQueue.model().size() == 0,
                "the clue arm must leave the queue empty");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void virtualEntryNeverToasts(final GameTestHelper helper) {
        // The original's :47 gate: isVirtual() completions never toast.
        String virtualKey = null;
        for (final ResearchEntryData entry : ResearchManager.graph().entries()) {
            if (entry.flags() != null && entry.flags().virtual()) {
                virtualKey = entry.key();
                break;
            }
        }
        helper.assertTrue(virtualKey != null, "the shipped graph carries virtual entries");
        CompletionToastQueue.reset();
        CompletionToastQueue.enqueue(ResearchManager.graph(), virtualKey, System.currentTimeMillis());
        helper.assertTrue(CompletionToastQueue.model().current(System.currentTimeMillis()) == null,
                virtualKey + " is virtual — the :47 gate must drop it before the queue");
        CompletionToastQueue.reset();
        helper.succeed();
    }

    /**
     * The live-registry half of the icon sweep: every {@code kind:"item"} icon
     * of the shipped graph either resolves (through the frozen id contract,
     * D-001) to a registered item — which the overlay draws — or sits in the
     * recorded unregistered set, for which the overlay draws nothing (BD-172).
     * No sprite is invented: the ledger equivalence is pinned unit-side in
     * {@code CompletionToastModelTest}; this probe pins the live registry and
     * fails if the recorded set drifts either way.
     */
    @GameTest(template = "empty")
    public static void everyItemIconResolvesOrIsRecordedUnregistered(final GameTestHelper helper) {
        final Set<String> unregistered = new LinkedHashSet<>();
        int resolved = 0;
        for (final ResearchEntryData entry : ResearchManager.graph().entries()) {
            final ResearchEntryData.Icon icon = entry.icon();
            if (icon == null || !"item".equals(icon.kind()) || icon.item() == null) {
                continue;
            }
            final ResourceLocation id =
                    ResourceLocation.parse(ResearchManager.normalizedItemId(icon.item()));
            if (net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(id)) {
                resolved++;
            } else {
                unregistered.add(id.toString());
            }
        }
        helper.assertTrue(resolved > 0, "some icons must resolve, got 0");
        final Set<String> recorded = new LinkedHashSet<>(List.of(
                "thaumcraft:blockjarnodeitem", "thaumcraft:bootstraveller",
                "thaumcraft:itemaxeelemental", "thaumcraft:itembathsalts",
                "thaumcraft:itembottletaint", "thaumcraft:itembowbone",
                "thaumcraft:itemhelmetfortress", "thaumcraft:itemhelmetvoidfortress",
                "thaumcraft:itemhoeelemental", "thaumcraft:itempickaxeelemental",
                "thaumcraft:itemprimalcrusher", "thaumcraft:itemsanitychecker",
                "thaumcraft:itemsanitysoap", "thaumcraft:itemshovelelemental",
                "thaumcraft:itemswordelemental", "thaumcraft:primalarrow",
                // thaumcraft:blockessentiareservoir left this set with
                // TC-M4-07-r (t_c69f9092): the reservoir block + same-id item
                // registered, so its icon resolves and the toast draws it.
                // Ledger-done BLOCKS whose item form is not registered
                // (content-mapping item_class=-): the block exists in the
                // world but there is no ITEM to draw at GuiResearchPopup's
                // icon slot — found by this very probe on the live registry.
                "thaumcraft:blocklifter", "thaumcraft:blockchesthungry"));
        helper.assertTrue(unregistered.equals(recorded),
                "the unregistered icon set drifted — the overlay draws no icon for exactly these "
                        + "original items (BD-172); update the record on purpose. live=" + unregistered);
        helper.succeed();
    }

    /** Data-derived (D-019): the first plain, non-virtual, warp-0 entry. */
    private static String firstToastablePlainKey() {
        for (final ResearchEntryData entry : ResearchManager.graph().entries()) {
            final boolean virtual = entry.flags() != null && entry.flags().virtual();
            // warp 0: the ad-hoc channel set carries the warp payloads, but a
            // warp-0 entry keeps this probe's packet surface minimal.
            if (!virtual && entry.warp() == 0) {
                return entry.key();
            }
        }
        throw new IllegalStateException("the shipped graph has no warp-0 non-virtual entry");
    }

    /**
     * A bare ServerPlayer in the test level with a dummy net handler, mirroring
     * {@code ResearchProgressionGameTest.freshPlayer}: real players always have
     * a connection before attachment writes, and the ad-hoc channel declares
     * every payload {@code completeResearch} may send so NeoForge's send guard
     * accepts them.
     */
    private static ServerPlayer freshPlayer(final GameTestHelper helper) {
        final MinecraftServer server = helper.getLevel().getServer();
        final CommonListenerCookie cookie = CommonListenerCookie.createInitial(
                new GameProfile(UUID.randomUUID(), "tc-toast-"
                        + UUID.randomUUID().toString().substring(0, 8)), false);
        final ServerPlayer player =
                new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());

        final Channel nettyChannel = new EmbeddedChannel();
        final Connection connection = new Connection(PacketFlow.SERVERBOUND) {
            @Override
            public Channel channel() {
                return nettyChannel;
            }
        };
        ChannelAttributes.setConnectionType(connection, ConnectionType.NEOFORGE);
        final var adHoc = ChannelAttributes.getOrCreateAdHocChannels(connection);
        adHoc.add(SyncAttachmentsPayload.TYPE.id());
        adHoc.add(ResearchCompletePayload.TYPE.id());
        adHoc.add(AspectPoolPayload.TYPE.id());
        adHoc.add(SyncWarpPayload.TYPE.id());
        adHoc.add(WarpMessagePayload.TYPE.id());
        player.connection = new ServerGamePacketListenerImpl(server, connection, player, cookie);
        return player;
    }
}
