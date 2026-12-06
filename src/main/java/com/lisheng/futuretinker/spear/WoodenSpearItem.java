package com.lisheng.futuretinker.spear;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.util.UUID;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeMod;

/**
 * 复刻 26.3 的原版木矛（{@code minecraft:wooden_spear}）为普通物品。
 *
 * <p>数值取自 26.3 的 {@code Items.WOODEN_SPEAR =
 * new Item.Properties().spear(ToolMaterial.WOOD, 0.65F, 0.7F, 0.75F, 5.0F, 14.0F, 10.0F, 5.1F, 15.0F, 4.6F)}
 * 与 {@code Item.Properties#spear} 的实现：</p>
 * <ul>
 *   <li>耐久 {@code ToolMaterial.WOOD.durability()} = 59；</li>
 *   <li>攻击伤害加成 = {@code material.attackDamageBonus()} = 0（木矛基础伤害就是玩家基础 1 点）；</li>
 *   <li>攻击速度 = {@code 1.0F / attackDuration - 4.0}，attackDuration 0.65 s → <b>-2.4615</b>
 *       （玩家基础 4.0，最终 1.5385）；</li>
 *   <li>{@code AttackRange(2.0F, 4.5F, 2.0F, 6.5F, 0.125F, 0.5F)} → 触及 +1.5（原版近战 3.0 → 4.5）。</li>
 * </ul>
 *
 * <p>26.3 的 {@code KineticWeapon}（右键蓄力）/ {@code PiercingWeapon}（穿透）在 1.20.1 没有对应组件，
 * 这里不模拟；左键戳刺沿用本模组 {@link SpearAttack} 的判定（2.0~4.5、0.125 碰撞箱放大、多目标）。</p>
 */
public class WoodenSpearItem extends Item {
    /** {@code ToolMaterial.WOOD.durability()}。 */
    public static final int DURABILITY = 59;

    /** 26.3：{@code 1.0F / attackDuration - 4.0}，attackDuration = 0.65。 */
    public static final double ATTACK_SPEED_DELTA = 1.0D / 0.65D - 4.0D;

    /** 26.3 AttackRange：近战 3.0 + 1.5 = 4.5。 */
    public static final double REACH_BONUS = 1.5D;

    private static final UUID REACH_UUID = UUID.fromString("5d2a8f31-91c7-4e0b-8f47-2c6b9e1d7a03");
    private static final UUID SPEED_UUID = UUID.fromString("b7c41e29-3f8d-4a06-9c15-6e2d8b4f01a7");

    public WoodenSpearItem(Properties properties) {
        super(properties);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        Multimap<Attribute, AttributeModifier> base = super.getDefaultAttributeModifiers(slot);
        if (slot != EquipmentSlot.MAINHAND) {
            return base;
        }
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.putAll(base);
        builder.put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(REACH_UUID,
                "futuretinker:wooden_spear_reach", REACH_BONUS,
                AttributeModifier.Operation.ADDITION));
        builder.put(Attributes.ATTACK_SPEED, new AttributeModifier(SPEED_UUID,
                "futuretinker:wooden_spear_speed", ATTACK_SPEED_DELTA,
                AttributeModifier.Operation.ADDITION));
        return builder.build();
    }
}
