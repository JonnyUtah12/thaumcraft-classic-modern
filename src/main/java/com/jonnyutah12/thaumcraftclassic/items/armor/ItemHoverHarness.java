package com.jonnyutah12.thaumcraftclassic.items.armor;

import com.jonnyutah12.thaumcraftclassic.api.IRunicArmor;
import com.jonnyutah12.thaumcraftclassic.api.IVisDiscountGear;
import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.aspect.AspectList;
import com.jonnyutah12.thaumcraftclassic.menus.HoverHarnessMenu;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Thaumostatic Harness (t_cbf098b3): port of
 * {@code thaumcraft.common.items.armor.ItemHoverHarness}
 * ({@code common/items/armor/ItemHoverHarness.java}), registered in the chest
 * slot ({@code ConfigItems.java:429},
 * {@code new ItemHoverHarness(ThaumcraftApi.armorMatSpecial, 1, 1)} — armorType
 * 1 = chestplate, renderIndex 1, the same constructor arguments as the robe
 * chest piece). Spec: t_460904d1's {@code hover-harness-spec.md}, every value
 * below cited to the decompiled original.
 *
 * <h2>What this card ships (item-level contract only)</h2>
 * <ul>
 *   <li>flat durability 400 — {@code func_77656_e(400)} (line 37; the literal
 *       is authoritative, though it coincides with the SPECIAL chestplate
 *       material value {@code 25 * 16}), carried as
 *       {@code ArmorSetRules.HOVER_HARNESS_MAX_DAMAGE}</li>
 *   <li>{@code EnumRarity.epic} (lines 70-72) — {@code Rarity.EPIC} via
 *       {@code CatalogArmor} (1.21.1 has no {@code getRarity} to override)</li>
 *   <li>anvil repair with a gold ingot (lines 74-76) — the same resolution as
 *       {@code ItemGoggles} (lines 63-64, identical original shape)</li>
 *   <li>vis discount Aer 5 / every other aspect 2 (lines 79-81,
 *       {@code aspect == Aspect.AIR ? 5 : 2})</li>
 *   <li>runic charge 0 (lines 51-53)</li>
 *   <li>the two {@code tc.visdiscount} tooltip lines (lines 124-125)</li>
 * </ul>
 * The original's creative-tab call (line 38, {@code Thaumcraft.tabTC}) needs
 * no port wiring: {@code ModCreativeTabs} enumerates every thaumcraft-namespace
 * item automatically.
 *
 * <h2>What does NOT ride this card</h2>
 * <ul>
 *   <li>the hover behaviour itself — flight capability, fall-distance handling
 *       and the per-tick ENERGY drain ({@code onArmorTick}, lines 98-102 →
 *       {@code Hover.handleHoverArmor}) — and the one-slot jar container with
 *       its {@code "jar"}/{@code "charge"} NBT: t_a16c417d</li>
 *   <li>the jar aspect tooltip lines' knowledge gate (undiscovered aspects
 *       rendering {@code tc.aspect.unknown}, {@code ItemHoverHarness.java:113-117}):
 *       the port's jar tooltips show every aspect ungated, the established
 *       {@code ItemJarFilled} convention — the lines themselves ride the
 *       {@code thaumcraft:harness_jar} component read (t_a16c417d)</li>
 *   <li>the right-click GUI open ({@code func_77659_a}, lines 83-96, gui_id
 *       17) LANDED with TC-M7-04-m3-c (t_ce3cc5ea): {@link #use} opens
 *       {@code thaumcraft:gui_hover_harness} server-side, titled with the
 *       original's {@code container.hoverharness} key (BD-152)</li>
 *   <li>the worn armour texture LANDED with TC-M7-01-r5 (t_6d77aaac):
 *       {@link #getArmorTexture} answers the original's
 *       {@code thaumcraft:textures/models/hoverharness.png} (lines 66-68)
 *       on the first material layer and {@code hoverharness2.png} — the
 *       texture the original's custom model bound for the OBJ backpack
 *       ({@code client/renderers/models/gear/ModelHoverHarness.java:52}) —
 *       on the second, presence-gated per D-004
 *       ({@link ArmorLayerTextures}). What still rides the model/FX lane:
 *       the custom worn model itself (the OBJ backpack geometry the second
 *       texture was authored for) and the second icon {@code lightningring}
 *       (line 58, the harness FX)</li>
 * </ul>
 *
 * <p>The original also implements the {@code IRepairable} marker; that
 * interface has no port counterpart (see {@code ItemThaumiumArmor}), so the
 * anvil rule below is the whole repair contract.</p>
 */
public class ItemHoverHarness extends ArmorItem
        implements IRunicArmor, IVisDiscountGear {

    public ItemHoverHarness(final Holder<ArmorMaterial> material, final Type type,
                            final Properties properties) {
        super(material, type, properties);
    }

    /** Original lines 51-53: {@code return 0}. */
    @Override
    public int getRunicCharge(final ItemStack stack) {
        return ArmorSetRules.RUNIC_CHARGE_UNUPGRADED;
    }

    /**
     * Original lines 79-81: {@code return aspect == Aspect.AIR ? 5 : 2;}.
     * The port's {@code Aspect} is registry-backed; identity against the
     * registered {@code aer} singleton carries the original's {@code ==}
     * semantics ({@code Aspect}'s javadoc: registry objects are singletons per
     * id, and {@code getAspect} is the established lookup idiom, e.g.
     * {@code RunicShielding.java:245}). A null aspect answers 2, exactly as
     * the original does ({@code null != Aspect.AIR}).
     */
    @Override
    public int getVisDiscount(final ItemStack stack, final Player player, final Aspect aspect) {
        final Aspect aer = Aspect.getAspect("aer");
        return aer != null && aspect == aer
                ? ArmorSetRules.HOVER_HARNESS_VIS_DISCOUNT_AER
                : ArmorSetRules.HOVER_HARNESS_VIS_DISCOUNT;
    }

    /**
     * Original lines 74-76: repairable with a gold ingot
     * ({@code Items.field_151043_k} = {@code gold_ingot}). Same resolution as
     * {@code ItemGoggles} (lines 63-64, byte-identical original shape):
     * replaces {@code super}, whose material-level rule is the shared
     * {@code armorMatSpecial} fabric rule.
     */
    @Override
    public boolean isValidRepairItem(final ItemStack toRepair, final ItemStack repair) {
        return repair.is(Items.GOLD_INGOT);
    }

    /**
     * Original lines 104-126: super's lines, then the jar's aspect lines
     * (lines 106-122, t_a16c417d: the port reads the jar from the
     * {@code thaumcraft:harness_jar} component instead of the {@code "jar"}
     * NBT; the knowledge gate — undiscovered aspects rendering
     * {@code tc.aspect.unknown}, lines 113-117 — does not ride over, the
     * {@code ItemJarFilled} port convention shows every aspect ungated), then
     * the two vis-discount lines (lines 124-125).
     */
    @Override
    public void appendHoverText(final ItemStack stack, final Item.TooltipContext context,
                                final List<Component> tooltip, final TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        final AspectList jarAspects = Hover.getJarAspects(stack);
        if (jarAspects != null && jarAspects.size() > 0) {
            for (final Aspect aspect : jarAspects.getAspectsSorted()) {
                tooltip.add(Component.literal(aspect.getName() + " x " + jarAspects.getAmount(aspect)));
            }
        }
        tooltip.add(Component.translatable("tc.visdiscount")
                .append(": " + getVisDiscount(stack, null, null) + "%")
                .withStyle(ChatFormatting.DARK_PURPLE));
        tooltip.add(Component.translatable("tc.visdiscount")
                .append(" (Aer): " + getVisDiscount(stack, null, Aspect.getAspect("aer")) + "%")
                .withStyle(ChatFormatting.DARK_PURPLE));
    }

    /**
     * Original {@code ItemHoverHarness.func_77659_a} (onItemRightClick,
     * {@code ItemHoverHarness.java:83-96}): server side only, the player opens
     * GUI 17 at their own position. The position arguments were pure 1.7.10
     * GUI-channel plumbing — {@code ContainerHoverHarness} reads the harness off
     * {@code InventoryPlayer.getCurrentItem()} ({@code ContainerHoverHarness.java:28},
     * the port's {@code Inventory#getSelected()}) and never reads the
     * coordinates — so the port needs no payload: the menu carries the harness
     * stack itself. The window title is the original's
     * {@code InventoryHoverHarness.func_145825_b} key
     * ({@code InventoryHoverHarness.java:82-84}, {@code container.hoverharness}),
     * shipped in en_us.json with the item's wording (BD-152 — the original's own
     * lang file never carried the key; the port ships it so the window title
     * resolves). The client half did nothing in the original, and the arm swing
     * vanilla already plays is the whole of it — the same resolution
     * {@code ItemFocusPouch.use} took for gui_id 5.
     */
    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player player,
                                                  final InteractionHand hand) {
        final ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.sidedSuccess(stack, true);
        }
        player.openMenu(new SimpleMenuProvider(
                (menuId, inventory, menuPlayer) -> new HoverHarnessMenu(menuId, inventory),
                Component.translatable(Hover.CONTAINER_TITLE)));
        return InteractionResultHolder.consume(stack);
    }

    /**
     * TC-M7-01-r5: the original's {@code getArmorTexture} (lines 66-68)
     * answers {@code hoverharness.png} on the first pass; the second pass
     * answers {@code hoverharness2.png}, the sheet the original's custom
     * {@code ModelHoverHarness} bound for the OBJ backpack
     * ({@code ModelHoverHarness.java:52}) — until that geometry lands the
     * pass rides the vanilla body model, recorded in this class' javadoc.
     * Presence-gated per D-004 ({@link ArmorLayerTextures}); null keeps the
     * material-layer stand-in in a code-only build.
     */
    @Override
    @Nullable
    public ResourceLocation getArmorTexture(final ItemStack stack, final Entity entity,
                                            final EquipmentSlot slot,
                                            final ArmorMaterial.Layer layer,
                                            final boolean innerModel) {
        return ArmorLayerTextures.wornLayerIfPublished(
                ArmorLayerTextures.hoverHarnessWornLayer(
                        ArmorLayerTextures.isSecondLayer(getMaterial().value(), layer)));
    }
}