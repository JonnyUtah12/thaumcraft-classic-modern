package com.jonnyutah12.thaumcraftclassic.items.armor;

import com.jonnyutah12.thaumcraftclassic.api.IRunicArmor;
import com.jonnyutah12.thaumcraftclassic.api.IVisDiscountGear;
import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.aspect.AspectList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;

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
 *   <li>the right-click GUI open ({@code func_77659_a}, lines 83-92, gui_id
 *       17) and the jar aspect tooltip lines (lines 107-122, reading the
 *       {@code "jar"} NBT): the GUI rides t_ce3cc5ea, the tooltip lines ride
 *       t_a16c417d with the container</li>
 *   <li>the worn armour model and texture ({@code getArmorTexture} →
 *       {@code thaumcraft:textures/models/hoverharness.png}, lines 66-68) and
 *       the second icon {@code lightningring} (line 58): TC-M7-01/03 — until
 *       then the harness wears with the SPECIAL material's layer, the
 *       documented missing-model pattern the other armour pieces follow</li>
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
}