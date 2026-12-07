package com.jonnyutah12.thaumcraftclassic.items;

import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * BD-17 (t_af3c986a) — the item tint table, asserted as pure maths.
 *
 * <p>The colour a client paints is a client fact no headless gate sees; the
 * numbers the client will ask for are not — they are the original's
 * {@code Item.getColorFromItemStack} arithmetic, kept in
 * {@link ItemMetaTints#color(String, int, Aspect, int)} where a unit test can
 * drive it without a registry, a stack, or a client. These assertions are the
 * mutation-proof pair for the tint half of the card: change one number in the
 * table and a test goes red.</p>
 */
class ItemMetaTintTest {

    private static final int WHITE = 0xFFFFFF;

    @Test
    void shardMetasTakeTheOreColourArrayShiftedByOne() {
        // ItemShard.getColorFromItemStack (reference .../items/ItemShard.java:37-38):
        // md == 6 ? super (untinted) : BlockCustomOreItem.colors[md + 1]. Literals,
        // not a read of the table's own array: this is the half that catches a
        // transcription slip in the array itself.
        final int[] expected = {0xFFFF7E, 0xFF3C01, 0x0090FF, 0x00A000, 0xEECCFF, 0x555577};
        for (int meta = 0; meta <= 5; meta++) {
            assertEquals(expected[meta], ItemMetaTints.color("itemshard", meta, null, 0),
                    "shard meta " + meta);
        }
        assertEquals(WHITE, ItemMetaTints.color("itemshard", 6, null, 0),
                "the balanced shard (md 6) is the original's untinted meta");
    }

    @Test
    void oreColourArrayIsTheOriginalsSevenLiterals() {
        // BlockCustomOreItem.colors at reference .../blocks/BlockCustomOreItem.java:8,
        // written there in decimal: {16777215, 16777086, 16727041, 37119, 40960,
        // 15650047, 5592439}.
        assertEquals(List.of(0xFFFFFF, 0xFFFF7E, 0xFF3C01, 0x0090FF, 0x00A000, 0xEECCFF, 0x555577),
                Arrays.stream(ItemMetaTints.ORE_COLORS).boxed().toList(),
                "the shards' colour source is the original's array, value for value");
    }

    @Test
    void filledPhialOverlayWearsTheFirstAspectAndNothingElseDoes() {
        // ItemEssence.getColorFromItemStack (reference .../items/ItemEssence.java:57-63):
        // meta != 0 && pass != 0 -> (meta == 1 && aspect ? aspect colour : white), else white.
        final Aspect aspect = Aspect.getPrimalAspects().get(0);
        assertEquals(aspect.getColor(),
                ItemMetaTints.color("itemessence", ItemPhial.META_FILLED, aspect, 1),
                "the filled phial's overlay layer (pass 1) carries the first aspect");
        assertEquals(WHITE,
                ItemMetaTints.color("itemessence", ItemPhial.META_FILLED, aspect, 0),
                "the phial glass (pass 0) is never tinted");
        assertEquals(WHITE,
                ItemMetaTints.color("itemessence", ItemPhial.META_EMPTY, aspect, 1),
                "the empty phial (meta 0) draws no aspect tint");
        assertEquals(WHITE,
                ItemMetaTints.color("itemessence", ItemPhial.META_FILLED, null, 1),
                "a filled phial with no aspect is untinted");
    }

    @Test
    void jarLabelOverlayBandWearsTheFirstAspectOnPassOneOnly() {
        // ItemResource.getColorFromItemStack (reference .../items/ItemResource.java:88-90):
        // pass 1 && md 13 && aspect -> aspect colour, else white. Meta 13 is the
        // one meta with two render passes (getRenderPasses, :78-79).
        final Aspect aspect = Aspect.getPrimalAspects().get(0);
        assertEquals(aspect.getColor(),
                ItemMetaTints.color("itemresource", ItemResource.META_JAR_LABEL, aspect, 1),
                "the jar label's label_over band (pass 1) carries the first aspect");
        assertEquals(WHITE,
                ItemMetaTints.color("itemresource", ItemResource.META_JAR_LABEL, aspect, 0),
                "the label base layer (pass 0) is untinted");
        assertEquals(WHITE,
                ItemMetaTints.color("itemresource", ItemResource.META_ALUMENTUM, aspect, 1),
                "a non-label meta is untinted on every pass");
        assertEquals(WHITE,
                ItemMetaTints.color("itemresource", ItemResource.META_JAR_LABEL, null, 1),
                "a label with no aspect is untinted");
    }
}