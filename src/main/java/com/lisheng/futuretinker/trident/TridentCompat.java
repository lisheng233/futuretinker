package com.lisheng.futuretinker.trident;

import net.minecraft.network.chat.Component;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.tools.nbt.ModifierNBT;

/**
 * 三叉戟强化之间的不兼容关系（对齐原版附魔冲突）。
 *
 * <p>原版：激流（Riptide）与忠诚（Loyalty）、引雷（Channeling）互斥；忠诚与引雷可以共存。
 * 匠魂的强化 JSON 没有 {@code incompatible} 字段，但配方在装配后会调用
 * {@code ToolStack#tryValidate()}，所以把校验放进激流自己的
 * {@code ValidateModifierHook}：工具上同时出现激流和忠诚/引雷时，装配**直接报错**，
 * 不会吞材料、也不会吞能力槽。</p>
 */
public final class TridentCompat {
    public static final ModifierId RIPTIDE = new ModifierId("futuretinker:riptide");
    public static final ModifierId RETURNING = new ModifierId("tconstruct:returning");
    public static final ModifierId CHANNELING = new ModifierId("tconstruct:channeling");

    private TridentCompat() {}

    /**
     * 校验工具上的激流是否和忠诚/引雷共存。
     *
     * @return null 表示没问题；否则是给玩家看的中文/英文错误
     */
    public static Component validateRiptide(ModifierNBT modifiers) {
        if (modifiers.getLevel(RIPTIDE) <= 0) {
            return null;
        }
        boolean returning = modifiers.getLevel(RETURNING) > 0;
        boolean channeling = modifiers.getLevel(CHANNELING) > 0;
        if (!returning && !channeling) {
            return null;
        }
        return Component.translatable("tooltip.futuretinker.trident.incompatible");
    }
}
