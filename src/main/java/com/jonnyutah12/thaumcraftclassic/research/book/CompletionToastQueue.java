package com.jonnyutah12.thaumcraftclassic.research.book;

import com.jonnyutah12.thaumcraftclassic.research.ResearchEntryData;
import com.jonnyutah12.thaumcraftclassic.research.ResearchGraph;

/**
 * BOOK-R2 (t_3372924c): the process-wide completion-toast queue — the port of
 * the original's {@code ClientTickEventsFML.researchPopup} static
 * ({@code client/lib/ClientTickEventsFML.java:283-286}, one global toast
 * driver for the whole client). {@code network/ClientEffectHooks
 * .researchCompleteNotification} feeds it from the {@code
 * ResearchCompletePayload} handler (the port's counterpart of {@code
 * PacketResearchComplete.onMessage:47-48}), the client overlay reads it every
 * render frame, and the game probe drives it through the same seam (D-019 —
 * the dedicated-server harness never runs the client handler, so the probe
 * drives the seam, never a Screen).
 *
 * <p>The queue gates mirror the original's branch ({@code
 * PacketResearchComplete.java:41-51}): an {@code @}-key completion is a clue
 * reveal and never toasts (the original plays {@code thaumcraft:learn} and the
 * {@code tc.addclue} notification instead — the port plays the learn sound,
 * the notification has no surface yet, BD-172), and a virtual entry never
 * toasts. The original also parked the browser's scroll position here
 * ({@code GuiResearchBrowser.lastX/lastY}, {@code :38-39}); the port's book is
 * a paginated row column with no pan state (BD-13), so there is nothing to
 * park.</p>
 */
public final class CompletionToastQueue {

    private static final CompletionToastModel MODEL = new CompletionToastModel();

    private CompletionToastQueue() {
    }

    /** The one global model the overlay draws. */
    public static CompletionToastModel model() {
        return MODEL;
    }

    /**
     * The seam: queue the completion of {@code key} if the original would
     * toast it. {@code graph} is the shipped research graph (the client's own
     * copy — the payload handler passes {@code ResearchManager.graph()}).
     */
    public static void enqueue(final ResearchGraph graph, final String key, final long nowMillis) {
        if (!toastsForKey(key)) {
            return;
        }
        final ResearchEntryData entry = graph.entry(key);
        if (!toastsForEntry(entry)) {
            return;
        }
        // The graph's own nameEnUs is the label source (D-016); an entry the
        // graph names nothing renders its key (the BOOK-3/BOOK-4 posture).
        final String name = entry.nameEnUs() == null || entry.nameEnUs().isEmpty()
                ? entry.key() : entry.nameEnUs();
        MODEL.queue(new CompletionToastModel.Toast(key, name, entry.icon()), nowMillis);
    }

    /**
     * {@code PacketResearchComplete.java:41}: an {@code @}-key is the clue arm
     * (learn sound + {@code tc.addclue} notification), never a toast. An empty
     * key is the original's outer guard ({@code :39}).
     */
    public static boolean toastsForKey(final String key) {
        return key != null && !key.isEmpty() && !key.startsWith("@");
    }

    /**
     * {@code PacketResearchComplete.java:47}: a completion whose entry is
     * missing or {@code isVirtual()} never toasts.
     */
    public static boolean toastsForEntry(final ResearchEntryData entry) {
        return entry != null && (entry.flags() == null || !entry.flags().virtual());
    }

    /** Empty the queue (the client's fresh-state reset and the probe seam). */
    public static void reset() {
        MODEL.clear();
    }
}
