package com.jonnyutah12.thaumcraftclassic.registration;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.aspect.EssentiaContainer;
import com.jonnyutah12.thaumcraftclassic.foci.FocusPouchContents;
import com.jonnyutah12.thaumcraftclassic.foci.FocusUpgradeList;
import com.jonnyutah12.thaumcraftclassic.research.ResearchNoteData;
import com.jonnyutah12.thaumcraftclassic.wands.VisPool;
import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Data component registration holder (TC-M2-01 registration architecture).
 *
 * <p>Replaces the original's ad-hoc ItemStack NBT keys (wand charge, vis
 * storage, research hints, ...) with typed {@code DataComponentType}s. The
 * component id set is defined by the feature milestones that need them
 * (M4+); this holder exists so component registration is wired before any
 * item construction reads a component (NeoForge orders
 * {@code data_component_type} before items for exactly that reason).</p>
 */
public final class ModDataComponents {

    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENT_TYPES =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, ThaumcraftClassic.MOD_ID);

    /**
     * Essentia contents of a stack (TC-M4-01): replaces the original
     * {@code IEssentiaContainerItem} ItemStack NBT key "Aspects" with a typed
     * component. Persistent (the original wrote it to stack NBT) and synced
     * for the aspect-tinted rendering the original read client-side
     * (docs/aspects.md).
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<EssentiaContainer>> ESSENTIA_CONTAINER =
            DATA_COMPONENT_TYPES.register("essentia_container",
                    () -> DataComponentType.<EssentiaContainer>builder()
                            .persistent(EssentiaContainer.CODEC)
                            .networkSynchronized(EssentiaContainer.STREAM_CODEC)
                            .build());

    /**
     * Vis charge carried by a stack (TC-M4-02): replaces the original's
     * per-aspect centi-vis {@code NBTTagInt} keys written on wand/amulet
     * stacks by {@code ItemWandCasting.storeVis}/{@code getVis}. Capacity is
     * not stored — it derives from the rod component via
     * {@code WandVis.maxVis}; the rod/cap components arrive with TC-M6-01.
     * Synced to the client for the charge tooltip the original rendered from
     * the same NBT. Semantics: docs/architecture/vis.md.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<VisPool>> VIS_POOL =
            DATA_COMPONENT_TYPES.register("vis_pool",
                    () -> DataComponentType.<VisPool>builder()
                            .persistent(VisPool.CODEC)
                            .networkSynchronized(VisPool.STREAM_CODEC)
                            .build());

    /**
     * Original damage value of a multi-meta item (TC-M6-04a convention,
     * first used by ItemResource; TC-M8-02 baubles carry their original metas
     * the same way). 1.21.1 has no damage-value variants, so the meta travels
     * on the stack; {@code new_id} stays one registered object per
     * content-mapping.csv row (docs/architecture/registration.md).
     *
     * <p>TC-M6-08-s widened the range from 0..63 to the original's full
     * damage-value domain: {@code ItemGolemCore}'s blank core is metadata
     * <b>100</b> (the {@code golem_core_blank} icon and the crucible row
     * {@code recipe.42.crucible}'s catalyst) and the original's "any metadata"
     * wildcard is <b>32767</b> ({@code ResearchManager.META_ANY}; the
     * ADVANCEDGOLEM research icon's {@code ItemGolemPlacer} meta). The shipped
     * data files already carry those values, so the narrower codec rejected
     * rows that used to gate out on an unregistered item.</p>
     * <p>The wand family (TC-M6-01-s, t_becee16b / t_4b191041) needed the same
     * widening for its own reason: the wand rod item's original damage values
     * reach 100 (the primal staff core, {@code ItemWandRod.func_150895_a}) and a
     * wand's damage value is {@code capCraftCost × rodCraftCost} (up to 9 × 32,
     * ×1.5 for a sceptre, {@code ArcaneWandRecipe}/{@code ArcaneSceptreRecipe}),
     * i.e. {@code 0..1023} — a strict subset of the domain above, so the wand
     * rows and the golem rows share one codec bound. Widening a persistent
     * codec's accepted range is additive: every value the previous bound
     * accepted still encodes and decodes identically.</p>
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> ITEM_META =
            DATA_COMPONENT_TYPES.register("item_meta",
                    () -> DataComponentType.<Integer>builder()
                            .persistent(Codec.intRange(0, 32767))
                            .networkSynchronized(ByteBufCodecs.VAR_INT)
                            .build());

    /**
     * The rod a wand stack is built from (TC-M6-01): the original's
     * {@code "rod"} ItemStack NBT key written by
     * {@code ItemWandCasting.setRod} ({@code common/items/wands/
     * ItemWandCasting.java:499-500}, a {@code NBTTagString} of the rod tag).
     * An absent component resolves to the wood rod, exactly as the original's
     * {@code getRod} did.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> WAND_ROD =
            DATA_COMPONENT_TYPES.register("wand_rod",
                    () -> DataComponentType.<String>builder()
                            .persistent(Codec.STRING)
                            .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                            .build());

    /**
     * The cap a wand stack is built from (TC-M6-01): the original's
     * {@code "cap"} NBT key ({@code ItemWandCasting.setCap}, line 522-524).
     * An absent component resolves to the iron cap, as in the original's
     * {@code getCap}.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> WAND_CAP =
            DATA_COMPONENT_TYPES.register("wand_cap",
                    () -> DataComponentType.<String>builder()
                            .persistent(Codec.STRING)
                            .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                            .build());

    /**
     * The sceptre marker (TC-M6-01): the original wrote a
     * {@code NBTTagByte} under the {@code "sceptre"} key on the wand stack
     * ({@code ArcaneSceptreRecipe.getCraftingResult},
     * {@code ItemWandCasting.java:101-102}) and {@code isSceptre} tested the
     * key's <em>presence</em> ({@code func_74764_b("sceptre")}, line 490-491) —
     * so a present-but-false value still reads as a sceptre, and the port
     * preserves that by always writing {@code TRUE} and testing presence.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> WAND_SCEPTRE =
            DATA_COMPONENT_TYPES.register("wand_sceptre",
                    () -> DataComponentType.<Boolean>builder()
                            .persistent(Codec.BOOL)
                            .networkSynchronized(ByteBufCodecs.BOOL)
                            .build());

    /**
     * The focus a wand stack carries (TC-M6-02): the original wrote the whole
     * focus {@code ItemStack} into the wand's NBT under the {@code "focus"} key
     * ({@code ItemWandCasting.setFocus}, {@code common/items/wands/
     * ItemWandCasting.java:471-477}) and read it back with {@code getFocusItem}
     * (lines 462-469).
     *
     * <p>The port stores the focus's <em>tag</em> — the focus's registered
     * identity — exactly as {@link #WAND_ROD}/{@link #WAND_CAP} store their
     * component tags, and rebuilds the stack on demand. A data component cannot
     * hold an {@code ItemStack}: vanilla validates that a component value
     * implements {@code equals}/{@code hashCode} and {@code ItemStack} does not
     * ("Data components must implement equals and hashCode", the reason vanilla
     * wraps stacks in {@code ItemContainerContents}). Focus <em>upgrades</em>
     * are the only per-stack state a focus carries, and they are TC-M6-03-s, so
     * the tag is the whole of what this slice needs. An absent component is the
     * original's {@code null} focus.</p>
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> WAND_FOCUS =
            DATA_COMPONENT_TYPES.register("wand_focus",
                    () -> DataComponentType.<String>builder()
                            .persistent(Codec.STRING)
                            .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                            .build());

    /**
     * The contents of a focus pouch (TC-M6-02): the original's
     * {@code "Inventory"} {@code NBTTagList} of {@code {Slot: byte, ...item}}
     * compounds ({@code ItemFocusPouch.getInventory}/{@code setInventory},
     * {@code common/items/wands/ItemFocusPouch.java:63-93}), kept as a
     * positional bounded list so slot indices survive the save path.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<FocusPouchContents>> FOCUS_POUCH_CONTENTS =
            DATA_COMPONENT_TYPES.register("focus_pouch_contents",
                    () -> DataComponentType.<FocusPouchContents>builder()
                            .persistent(FocusPouchContents.CODEC)
                            .networkSynchronized(FocusPouchContents.STREAM_CODEC)
                            .build());

    /**
     * The upgrades applied to a focus stack (TC-M6-03-s): the original's
     * {@code "upgrade"} {@code NBTTagList} of {@code {id: short}} compounds
     * ({@code ItemFocusBasic.getAppliedUpgrades}/{@code setFocusUpgradeTagList},
     * {@code reference/decompiled/…/api/wands/ItemFocusBasic.java:129-207}), kept
     * as the original's fixed five rank slots.
     *
     * <p>A component does not have to be persistent to be useful, but this one is
     * the focus's only per-stack state and the original persisted it, so it is
     * persisted and synced (the client renders the upgrade tooltip).</p>
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<FocusUpgradeList>> FOCUS_UPGRADES =
            DATA_COMPONENT_TYPES.register("focus_upgrades",
                    () -> DataComponentType.<FocusUpgradeList>builder()
                            .persistent(FocusUpgradeList.CODEC)
                            .networkSynchronized(FocusUpgradeList.STREAM_CODEC)
                            .build());

    /**
     * The applied upgrades of the focus a wand carries (TC-M6-03-s).
     *
     * <p>The original's wand stored the focus <em>stack</em> under its
     * {@code "focus"} NBT key ({@code ItemWandCasting.setFocus},
     * {@code ItemWandCasting.java:471-477}), so the focus's upgrade tag list
     * travelled with it. The port's {@link #WAND_FOCUS} stores the focus's tag
     * (a component cannot hold an {@code ItemStack}), and rebuilds the stack on
     * demand — which would drop the upgrades. This component carries them across
     * the rebuild, so a fitted focus keeps its upgrades exactly as the original's
     * stored stack did.</p>
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<FocusUpgradeList>> WAND_FOCUS_UPGRADES =
            DATA_COMPONENT_TYPES.register("wand_focus_upgrades",
                    () -> DataComponentType.<FocusUpgradeList>builder()
                            .persistent(FocusUpgradeList.CODEC)
                            .networkSynchronized(FocusUpgradeList.STREAM_CODEC)
                            .build());
    /**
     * The block the equal-trade focus has picked, carried on the wand (TC-M6-03-p).
     *
     * <p>The original's wand stored the focus stack, so the {@code "picked"}
     * compound written by a sneak-pick ({@code ItemFocusTrade.java:93-95})
     * lived on that stack and came back on the next cast. The port rebuilds
     * the focus from its tag on every cast, which drops per-stack state — so
     * the pick travels on the wand beside the upgrades snapshot above, and
     * {@code ItemWandCasting.focusItem} restores it onto the rebuilt stack.
     * It is persisted because the original persisted the pick over logout, and
     * it is a one-slot {@link ItemContainerContents} for the same reason
     * {@code PICKED_BLOCK} is.</p>
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> WAND_FOCUS_PICKED =
            DATA_COMPONENT_TYPES.register("wand_focus_picked",
                    () -> DataComponentType.<ItemContainerContents>builder()
                            .persistent(ItemContainerContents.CODEC)
                            .networkSynchronized(ItemContainerContents.STREAM_CODEC)
                            .build());


    /**
     * The aspect a jar label / filled jar locks its jar to (TC-M4-06-s): the
     * original wrote the label's tag string to the {@code AspectFilter} key on
     * the stack's NBT ({@code ItemJarFilled.getFilter},
     * {@code BlockJar.getDrops}); 1.21.1 gives it its own component so the
     * contents ({@link #ESSENTIA_CONTAINER}) and the label stay separate.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> JAR_FILTER =
            DATA_COMPONENT_TYPES.register("jar_filter",
                    () -> DataComponentType.<String>builder()
                            .persistent(Codec.STRING)
                            .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                            .build());

    /**
     * Dye colour of a hanging banner carried by its stack (TC-M4-03 fix): the
     * original wrote {@code banner.field_77990_d.func_74774_a("color", (byte)a)}
     * on the banner ItemStack inside {@code ConfigRecipes.initializeArcaneRecipes}
     * ({@code ConfigRecipes.java:750-752}, the {@code for (int a = 0; a < 16; a++)}
     * loop that registers {@code Banner_0..Banner_15}), and read it back at
     * render/placement time ({@code TileBanner.java:48}
     * {@code this.setColor(nbttagcompound.func_74771_c("color"))} and
     * {@code ItemBannerRenderer.java:39}). The port keeps that value as a typed
     * component so the recipe rows (data {@code recipe.112.arcane_shaped.<0..15>})
     * decode and the colour survives into the banner the player places.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> BANNER_COLOR =
            DATA_COMPONENT_TYPES.register("banner_color",
                    () -> DataComponentType.<Integer>builder()
                            .persistent(Codec.intRange(0, 15))
                            .networkSynchronized(ByteBufCodecs.VAR_INT)
                            .build());

    /**
     * Robe armour tint (TC-M6-07-s): the original wrote a 24-bit RGB int to the
     * stack's {@code display.color} NBT — {@code ItemRobeArmor.setColor}
     * ({@code common/items/armor/ItemRobeArmor.java:118-131}), read by
     * {@code getColor} (lines 96-104, default {@code 6961280}) and written by
     * {@code RecipesRobeArmorDyes}, which mixes two dyes into a blended colour.
     * 1.21.1's {@code minecraft:base_color} carries a {@code DyeColor} (16
     * values), so it cannot hold the original's blended colour; the port keeps
     * the full int on its own component, same shape as {@link #BANNER_COLOR}.
     * The client read (the dyeable layer tint) is the armour model pass,
     * TC-M7-01.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> ARMOR_COLOR =
            DATA_COMPONENT_TYPES.register("armor_color",
                    () -> DataComponentType.<Integer>builder()
                            .persistent(Codec.intRange(0, 0xFFFFFF))
                            .networkSynchronized(ByteBufCodecs.VAR_INT)
                            .build());

    /**
     * Runic hardening bonus (TC-M8-02): the original's {@code "RS.HARDEN"}
     * ItemStack NBT int read by {@code EventHandlerRunic.getFinalCharge}
     * ({@code common/lib/events/EventHandlerRunic.java:347-350}); written by
     * the Runic Augmentation flow (TC-M6-07), summed into runic shield
     * capacity by {@code RunicShielding.finalCharge}.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> RUNIC_HARDENING =
            DATA_COMPONENT_TYPES.register("runic_hardening",
                    () -> DataComponentType.<Integer>builder()
                            .persistent(Codec.INT)
                            .networkSynchronized(ByteBufCodecs.VAR_INT)
                            .build());

    /**
     * The puzzle state of one research note (TC-M3-04-s-ii): replaces the
     * original's {@code ResearchNoteData} ItemStack NBT written by
     * {@code ResearchManager.createNote} and read by
     * {@code ResearchManager.getData} ({@code common/lib/research/
     * ResearchManager.java:110/191}, and the note item's own
     * {@code onItemRightClick}/{@code addInformation}). Persistent codec is
     * {@link ResearchNoteData#CODEC}, which writes the original
     * {@code key}/{@code color}/{@code complete}/{@code copies}/{@code hexgrid}
     * tag layout, and the network codec is its {@code STREAM_CODEC} — the
     * original synced the whole note NBT to the client with the stack, which is
     * what a synced component does here (the note's own screen is a later card).
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ResearchNoteData>> RESEARCH_NOTE =
            DATA_COMPONENT_TYPES.register("research_note",
                    () -> DataComponentType.<ResearchNoteData>builder()
                            .persistent(ResearchNoteData.CODEC)
                            .networkSynchronized(ResearchNoteData.STREAM_CODEC)
                            .build());

    /**
     * The owner stamped on the items a pech drops when its trade window closes
     * (TC-M7-04-m3-b, BD-73): the original's {@code EntityItem.setOwner} —
     * {@code ContainerPech.java:211} {@code ei.func_145799_b("PechDrop")} — a
     * free-form <b>String</b> on the item entity, read by
     * {@code AIPechItemEntityGoto.java:76-77}
     * ({@code ((EntityItem)e).func_145800_j()}) so the pech never chases its own
     * drop back ({@code :78}).
     *
     * <p>It is a component of the port's own, not vanilla's
     * {@code minecraft:entity_data}: that component's persistent codec is
     * {@code CustomData.CODEC_WITH_ID} ({@code DataComponents.java:172}), which
     * {@code CustomData.java:33-35} validates with
     * {@code tag.contains("id", 8) ? success : error("Missing id for entity in: " + tag)}
     * — a marker compound with no entity {@code id} therefore throws
     * {@code IllegalStateException} out of {@code ItemStack#save} on EVERY world
     * save, {@code ServerLevel#save} logs {@code Error saving [N minecraft:diamond]}
     * and the stack is dropped from the chunk data (item loss on save/reload;
     * 186 occurrences in 53/53 legs at t_8b63e037's census). Renaming the key
     * cannot dodge that gate — it fires on the absence of {@code id}, not on the
     * {@code Owner} key. A {@code Codec.STRING} component of our own encodes
     * unconditionally, and the value is exactly the original's owner string.</p>
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> PECH_DROP_OWNER =
            DATA_COMPONENT_TYPES.register("pech_drop_owner",
                    () -> DataComponentType.<String>builder()
                            .persistent(Codec.STRING)
                            .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                            .build());
    /**
     * The block the equal-trade focus carries (TC-M6-03-p): the original's
     * {@code "picked"} NBT on the focus stack — {@code ItemFocusBasic
     * .getPickedBlock}/{@code setPickedBlock}
     * ({@code ItemFocusTrade.java:93-95} stores {@code BlockUtils
     * .createStackedBlock(bi, md)} on a sneak-pick; {@code :97-99,116-120}
     * reads it back for the swap). The port keeps it as the stack of the
     * picked block's item ({@code BlockItemUtils.getBlockItemStack}), carried in
     * a one-slot {@link ItemContainerContents}: NeoForge rejects a component
     * whose value type does not declare {@code equals}/{@code hashCode}, and
     * {@code ItemStack} does not (1.20.5 dropped its {@code equals}), which is
     * why vanilla wraps stacks in {@code ItemContainerContents} too.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> PICKED_BLOCK =
            DATA_COMPONENT_TYPES.register("picked_block",
                    () -> DataComponentType.<ItemContainerContents>builder()
                            .persistent(ItemContainerContents.CODEC)
                            .networkSynchronized(ItemContainerContents.STREAM_CODEC)
                            .build());

    /**
     * The excavation focus's in-flight dig (TC-M6-03-p): the original's
     * excavate block coordinates and accumulated break progress on the
     * player's properties ({@code ItemFocusExcavation.java:170-188}); the
     * port tracks it on the wand stack that owns the channel. See
     * {@code casting/DigState}.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.jonnyutah12.thaumcraftclassic.casting.DigState>> WAND_DIG_STATE =
            DATA_COMPONENT_TYPES.register("wand_dig_state",
                    () -> DataComponentType.<com.jonnyutah12.thaumcraftclassic.casting.DigState>builder()
                            .persistent(com.jonnyutah12.thaumcraftclassic.casting.DigState.CODEC)
                            .networkSynchronized(com.jonnyutah12.thaumcraftclassic.casting.DigState.STREAM_CODEC)
                            .build());

    /**
     * The filled jar a hover harness carries (t_a16c417d): the original's
     * {@code "jar"} ItemStack NBT key — written on container close
     * ({@code common/container/ContainerHoverHarness.java:104-125}, esp.
     * {@code :106-113}), read by the toggle fuel gate and the drain
     * ({@code common/items/armor/Hover.java:31-32}, {@code :143-144},
     * {@code :176-178}). A one-slot {@link ItemContainerContents}: a data
     * component cannot hold an {@code ItemStack} directly (the
     * {@link #WAND_FOCUS_PICKED} javadoc records the equals/hashCode gate),
     * and the harness has exactly one slot
     * ({@code InventoryHoverHarness.java:12}, {@code :63-65}). Synced because
     * the client's toggle gate and the harness tooltip read the jar's
     * aspects from it.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> HARNESS_JAR =
            DATA_COMPONENT_TYPES.register("harness_jar",
                    () -> DataComponentType.<ItemContainerContents>builder()
                            .persistent(ItemContainerContents.CODEC)
                            .networkSynchronized(ItemContainerContents.STREAM_CODEC)
                            .build());

    /**
     * The hover charge counter of a harness stack (t_a16c417d): the original's
     * {@code "charge"} {@code NBTTagShort} ({@code common/items/armor/
     * Hover.java:158-169}) — initialized to 0 when absent, incremented once
     * per tick toward the {@code 360.0F * mod} cap, reset to 0 on each drain.
     * Persistent only: no client reader exists in the port (the original's
     * client-side {@code expendCharge} dual mutation did not ride over — the
     * server is the single drain authority).
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> HARNESS_CHARGE =
            DATA_COMPONENT_TYPES.register("harness_charge",
                    () -> DataComponentType.<Integer>builder()
                            .persistent(Codec.intRange(0, 32767))
                            .build());

    /**
     * The persisted hover flag of a harness stack (t_a16c417d): the original's
     * {@code "hover"} {@code NBTTagByte} ({@code common/items/armor/Hover.java}
     * — written/synced every tick at {@code :116-118}, {@code :126-128},
     * {@code :135-137}, restored on the first tick of a fresh session at
     * {@code :66-71}). Synced like the original NBT was; the live toggle state
     * remains the server-side map ({@code items/armor/Hover}).
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> HARNESS_HOVER =
            DATA_COMPONENT_TYPES.register("harness_hover",
                    () -> DataComponentType.<Boolean>builder()
                            .persistent(Codec.BOOL)
                            .networkSynchronized(ByteBufCodecs.BOOL)
                            .build());

    /**
     * The thaumometer's current reading (t_acdb5314): the tag of the primary
     * aspect the client-side scan loop last validated on the held stack. The
     * original's scanner screen drew the scanned target's aspects
     * ({@code ItemThaumometerRenderer}'s first-person branch); the port
     * carries the primary aspect's tag so the baked-model/tint layer can show
     * the dial state without a live renderer. Written client-side while a scan
     * is held (the scan itself is client-side), cleared when the scan stops —
     * persistent + synced by the port's component convention, transient in
     * value by design. See {@code items/ItemThaumometerAppearance}.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> SCAN_READING =
            DATA_COMPONENT_TYPES.register("scan_reading",
                    () -> DataComponentType.<String>builder()
                            .persistent(Codec.STRING)
                            .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                            .build());

    private ModDataComponents() {
    }
}
