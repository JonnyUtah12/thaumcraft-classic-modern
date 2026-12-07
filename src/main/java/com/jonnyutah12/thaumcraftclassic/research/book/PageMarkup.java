package com.jonnyutah12.thaumcraftclassic.research.book;

import java.util.ArrayList;
import java.util.List;

/**
 * The 1.7.10 Thaumonomicon page-markup mapping (t_77554687): every formatting
 * code the 309 converted page values carry, mapped to what the page renderer
 * needs on 1.21.1 — driven entirely by the measured inventory
 * {@code docs/research-page-formatting-inventory.json} (t_aa83fa15 @ 2ef6f355:
 * 19 distinct codes, 990 occurrences — 370 U+00A7 section codes over 86 pages
 * + 620 angle-tag occurrences). The brief's {@code #l}, {@code $#/$},
 * {@code &}-codes and backslash escapes are all measured ZERO and are not
 * mapped here because they do not occur; the inventory's
 * {@code absentFromBrief} records that measurement.
 *
 * <p><b>Why a plain class (D-019 rule 2).</b> This is the measurable half of
 * the markup seam: it imports no Minecraft/NeoForge/Mojang type, so the unit
 * probes pin it on a plain JVM and the game harness never needs it. The window
 * ({@code client/ThaumonomiconScreen}) consumes its segments and applies the
 * 1.21.1 equivalents at draw time.</p>
 *
 * <p><b>The one mapping case per measured code.</b></p>
 * <ul>
 *   <li><b>Section codes</b> (§0-§9, §a-§f colours; §k obfuscated, §l bold,
 *   §m strikethrough, §n underline, §o italic; §r reset) map to
 *   {@link MarkupStyle} with the exact legacy semantics 1.21.1 itself carries:
 *   {@code Style.applyLegacyFormat} (decompiled 1.21.1 {@code Style.java:393-427})
 *   — a colour clears k/l/m/n/o and sets the colour, a format flag sets only
 *   that flag, RESET yields the empty style. The palette is 1.21.1's own legacy
 *   palette ({@code ChatFormatting.java:17-38}, identical to 1.7.10's
 *   {@code EnumChatFormatting}). 1.21.1 has NO automatic section-sign parser,
 *   so these pairs must be parsed here (the inventory's verdict); the window
 *   turns a {@link MarkupStyle} into a {@code Style} via
 *   {@code TextColor.fromRgb} + the {@code withBold/Italic/Underlined/...}
 *   setters — the faithful equivalents, not a substitute.</li>
 *   <li><b>{@code <BR>}</b> (and the {@code <BR/>} spelling the original
 *   renderer also accepted, {@code TCFontRenderer.java:629-630}) maps to
 *   {@link Break}: a real newline is a hard break on the wrap path
 *   ({@code StringSplitter.java:265}), which is what the original produced —
 *   it replaced {@code <BR>} with {@code \n} before wrapping
 *   ({@code TCFontRenderer.java:630-631}).</li>
 *   <li><b>{@code <LINE>}</b> (and {@code <LINE/>}) maps to {@link Rule} —
 *   <b>no faithful 1.21.1 equivalent</b> (inventory verdict: custom drawing
 *   required). The original substituted a {@code \n@n@\n} placeholder and
 *   blitted a 96x4 slice of {@code textures/gui/gui_researchbook.png} at
 *   (x + width/2 - 48, y + 2) ({@code TCFontRenderer.java:573-575, 585-590}).
 *   The port's documented substitute: the window draws a 96 px wide centred
 *   horizontal rule (the original's own rule width) as a filled rectangle —
 *   the ARR texture is not shipped (D-004). Never a silent drop.</li>
 *   <li><b>{@code <IMG>}...{@code </IMG>}</b> maps to {@link Image} carrying
 *   the original's payload grammar {@code domain:path:x:y:width:height:scale}
 *   ({@code TCFontRenderer.java:576-592}: split on {@code :}, the seven fields
 *   bound in that order) — <b>no faithful 1.21.1 equivalent</b> (inventory
 *   verdict: no 1.21.1 component embeds an arbitrary texture; all 29 payloads
 *   are {@code thaumcraft:textures/misc/research*.png}). The port's documented
 *   substitute: the payload is carried (never dropped, never fatal) and the
 *   window draws a dim {@code [image: <file>]} placeholder, because the
 *   research textures are ARR and not shipped ({@code docs/asset-mapping.csv}
 *   marks them UNUSED / local-build overlay only, D-004). An unmatched
 *   {@code </IMG>} is dropped; an unclosed {@code <IMG>} consumes to end of
 *   string as its payload (the original threw {@code StringIndexOutOfBounds}
 *   there — {@code TCFontRenderer.java:577-578} — a latent bug the measured
 *   corpus never hits: 29 open, 29 close).</li>
 * </ul>
 *
 * <p><b>Deterministic fallbacks (documented, never a raw leak).</b> A section
 * sign whose next character is not one of the 16 legacy codes — or a section
 * sign at end of string — is dropped with its character (1.21.1 renders a raw
 * section sign literally, so passing it through would leak markup to the
 * player). Any other angle-bracket text is literal, exactly as the original
 * rendered it (its renderer recognised only the tags above,
 * {@code TCFontRenderer.java:622-655}); the measured corpus carries none
 * (inventory: every {@code <}/{@code >} sits inside a classified tag).</p>
 *
 * <p>The behavioural deviations this mapping introduces (the {@link Rule} and
 * {@link Image} substitutes) are recorded in {@code docs/BEHAVIORAL_DEVIATIONS.md}
 * by the deviations card (t_2510437e), which cross-checks its rows against
 * this class and its probes.</p>
 */
public final class PageMarkup {

    /** The 1.7.10/1.21.1 section-sign prefix ({@code ChatFormatting.PREFIX_CODE}). */
    public static final char SECTION_SIGN = '\u00a7';

    /**
     * The resolved style of a run of page text, in 1.7.10 section-code terms.
     * A {@code null} colour means "no colour code seen"; the flags mirror
     * {@code Style}'s resolved legacy state (a colour code clears all five
     * flags, {@code Style.applyLegacyFormat}; RESET yields
     * {@link #EMPTY}).
     *
     * @param color         the legacy palette ARGB of the last colour code, or null
     * @param bold          §l seen since the last reset/colour
     * @param italic        §o seen since the last reset/colour
     * @param underlined    §n seen since the last reset/colour
     * @param strikethrough §m seen since the last reset/colour
     * @param obfuscated    §k seen since the last reset/colour
     */
    public record MarkupStyle(Integer color, boolean bold, boolean italic, boolean underlined,
                              boolean strikethrough, boolean obfuscated) {

        /** The style of text no section code has touched: no colour, no flags. */
        public static final MarkupStyle EMPTY = new MarkupStyle(null, false, false, false, false, false);
    }

    /** One piece of a page value the renderer draws. */
    public sealed interface Segment permits Text, Break, Rule, Image {
    }

    /** A run of visible text carrying the style the section codes gave it. */
    public record Text(String text, MarkupStyle style) implements Segment {
    }

    /** A {@code <BR>}/{@code <BR/>}: the hard break the original wrapped on. */
    public record Break() implements Segment {
    }

    /** A {@code <LINE>}/{@code <LINE/>}: the horizontal rule (documented substitute). */
    public record Rule() implements Segment {
    }

    /**
     * A {@code <IMG>}...{@code </IMG>} with its payload carried.
     *
     * @param payload the text between the tags, verbatim (never dropped)
     * @param domain  payload field 0, or null when the payload does not parse
     * @param path    payload field 1, or null when the payload does not parse
     * @param x       payload field 2 (crop x), 0 when unparsed
     * @param y       payload field 3 (crop y), 0 when unparsed
     * @param width   payload field 4 (crop width), 0 when unparsed
     * @param height  payload field 5 (crop height), 0 when unparsed
     * @param scale   payload field 6 (draw scale), 0 when unparsed
     * @param parsed  whether all seven fields parsed (the original's split-on-colon
     *                grammar, {@code TCFontRenderer.java:576-592})
     */
    public record Image(String payload, String domain, String path, int x, int y, int width, int height,
                        float scale, boolean parsed) implements Segment {

        /** Parse one payload with the original's grammar; never throws, never drops. */
        static Image of(final String payload) {
            final String[] fields = payload.split(":");
            if (fields.length < 7) {
                return new Image(payload, null, null, 0, 0, 0, 0, 0f, false);
            }
            try {
                return new Image(payload, fields[0], fields[1],
                        Integer.parseInt(fields[2]), Integer.parseInt(fields[3]),
                        Integer.parseInt(fields[4]), Integer.parseInt(fields[5]),
                        Float.parseFloat(fields[6]), true);
            } catch (final NumberFormatException e) {
                return new Image(payload, null, null, 0, 0, 0, 0, 0f, false);
            }
        }
    }

    private PageMarkup() {
    }

    /**
     * Map one raw page value to the segments the renderer draws. One pass, no
     * allocation beyond the segment list; clean text (no codes at all) maps to
     * a single {@link Text} run in {@link MarkupStyle#EMPTY}.
     *
     * @param raw the page value verbatim (graph {@code textEnUs}); null-safe
     * @return the segments in order; never contains a raw 1.7.10 code
     */
    public static List<Segment> translate(final String raw) {
        final List<Segment> out = new ArrayList<>();
        if (raw == null || raw.isEmpty()) {
            return List.of();
        }
        final StringBuilder text = new StringBuilder();
        MarkupStyle style = MarkupStyle.EMPTY;
        int i = 0;
        while (i < raw.length()) {
            final char c = raw.charAt(i);
            if (c == SECTION_SIGN) {
                if (i + 1 < raw.length() && isLegacyCode(raw.charAt(i + 1))) {
                    flush(out, text, style);
                    style = applyCode(style, raw.charAt(i + 1));
                    i += 2;
                } else {
                    // Documented fallback: an unknown § pair (or a trailing §) is
                    // dropped — 1.21.1 renders a section sign literally, so
                    // passing it through would leak raw markup to the player.
                    i += 2;
                }
            } else if (c == '<') {
                if (raw.startsWith("<BR>", i) || raw.startsWith("<BR/>", i)) {
                    flush(out, text, style);
                    out.add(new Break());
                    i += raw.startsWith("<BR/>", i) ? 5 : 4;
                } else if (raw.startsWith("<LINE>", i) || raw.startsWith("<LINE/>", i)) {
                    flush(out, text, style);
                    out.add(new Rule());
                    i += raw.startsWith("<LINE/>", i) ? 7 : 6;
                } else if (raw.startsWith("<IMG>", i)) {
                    flush(out, text, style);
                    final int close = raw.indexOf("</IMG>", i + 5);
                    final int payloadEnd = close < 0 ? raw.length() : close;
                    out.add(Image.of(raw.substring(i + 5, payloadEnd)));
                    // An unclosed <IMG> consumes to end of string (the original
                    // threw here — TCFontRenderer.java:577-578 — a latent bug the
                    // measured corpus never hits).
                    i = close < 0 ? raw.length() : close + 6;
                } else if (raw.startsWith("</IMG>", i)) {
                    // Documented fallback: an image closer with no open <IMG>
                    // carries nothing; drop it rather than leak the raw tag.
                    i += 6;
                } else {
                    // Any other angle text is literal, as the original rendered
                    // it (its renderer recognised only the tags above).
                    text.append(c);
                    i++;
                }
            } else {
                text.append(c);
                i++;
            }
        }
        flush(out, text, style);
        return List.copyOf(out);
    }

    /** Append the accumulated run as a {@link Text} segment when non-empty. */
    private static void flush(final List<Segment> out, final StringBuilder text, final MarkupStyle style) {
        if (text.length() > 0) {
            out.add(new Text(text.toString(), style));
            text.setLength(0);
        }
    }

    /** True for the 16 legacy section codes ({@code ChatFormatting} chars 0-9a-fk-or). */
    private static boolean isLegacyCode(final char code) {
        return (code >= '0' && code <= '9') || (code >= 'a' && code <= 'f')
                || code == 'k' || code == 'l' || code == 'm' || code == 'n' || code == 'o' || code == 'r';
    }

    /**
     * One case per legacy section code, with {@code Style.applyLegacyFormat}'s
     * exact semantics (decompiled 1.21.1 {@code Style.java:393-427}): a colour
     * clears obfuscated/bold/strikethrough/underline/italic and sets the colour;
     * a format flag sets only that flag; RESET yields the empty style. The
     * palette values are 1.21.1's own legacy colours
     * ({@code ChatFormatting.java:17-38}).
     */
    private static MarkupStyle applyCode(final MarkupStyle style, final char code) {
        switch (code) {
            case '0': return colour(0x000000);
            case '1': return colour(0x0000AA);
            case '2': return colour(0x00AA00);
            case '3': return colour(0x00AAAA);
            case '4': return colour(0xAA0000);
            case '5': return colour(0xAA00AA);
            case '6': return colour(0xFFAA00);
            case '7': return colour(0xAAAAAA);
            case '8': return colour(0x555555);
            case '9': return colour(0x5555FF);
            case 'a': return colour(0x55FF55);
            case 'b': return colour(0x55FFFF);
            case 'c': return colour(0xFF5555);
            case 'd': return colour(0xFF55FF);
            case 'e': return colour(0xFFFF55);
            case 'f': return colour(0xFFFFFF);
            case 'k': return new MarkupStyle(style.color(), style.bold(), style.italic(),
                    style.underlined(), style.strikethrough(), true);
            case 'l': return new MarkupStyle(style.color(), true, style.italic(),
                    style.underlined(), style.strikethrough(), style.obfuscated());
            case 'm': return new MarkupStyle(style.color(), style.bold(), style.italic(),
                    style.underlined(), true, style.obfuscated());
            case 'n': return new MarkupStyle(style.color(), style.bold(), style.italic(),
                    true, style.strikethrough(), style.obfuscated());
            case 'o': return new MarkupStyle(style.color(), style.bold(), true,
                    style.underlined(), style.strikethrough(), style.obfuscated());
            case 'r': return MarkupStyle.EMPTY;
            default: throw new IllegalArgumentException("not a legacy section code: " + code);
        }
    }

    /** A colour code: the new colour, all five flags cleared (applyLegacyFormat). */
    private static MarkupStyle colour(final int argb) {
        return new MarkupStyle(argb, false, false, false, false, false);
    }
}