package com.lisheng.futuretinker.trident;

import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.tools.nbt.ModifierNBT;

/**
 * 三叉戟强化之间的不兼容关系（对齐原版附魔冲突）。
 *
 * <p>原版：激流（Riptide）与忠诚（Loyalty）、引雷（Channeling）互斥；
 * 忠诚与引雷可以共存；穿刺没有冲突。匠魂的强化 JSON 没有 {@code incompatible} 字段，
 * 所以这一层由 {@link TridentCompatMixin} 在 {@code ToolStack#addModifier} 入口拦下来，
 * 两个方向都管。</p>
 */
public final class TridentCompat {
    public static final ModifierId RIPTIDE = new ModifierId("futuretinker:riptide");
    public static final ModifierId RETURNING = new ModifierId("tconstruct:returning");
    public static final ModifierId CHANNELING = new ModifierId("tconstruct:channeling");

    private TridentCompat() {}

    /** 往带这些强化的三叉戟上加 {@code adding} 是否被拦。 */
    public static boolean isBlocked(ModifierNBT modifiers, ModifierId adding) {
        boolean hasRiptide = modifiers.getLevel(RIPTIDE) > 0;
        boolean hasReturning = modifiers.getLevel(RETURNING) > 0;
        boolean hasChanneling = modifiers.getLevel(CHANNELING) > 0;
        if (adding.equals(RIPTIDE)) {
            return hasReturning || hasChanneling;
        }
        if (adding.equals(RETURNING) || adding.equals(CHANNELING)) {
            return hasRiptide;
        }
        return false;
    }

    /** 给人看的冲突说明（tooltip / 测试消息共用）。 */
    public static String describeConflict(ModifierId adding) {
        if (adding.equals(RIPTIDE)) {
            return "激流和忠诚/引雷互斥（原版附魔冲突）";
        }
        if (adding.equals(RETURNING) || adding.equals(CHANNELING)) {
            return "带激流的三叉戟不能再装忠诚/引雷（原版附魔冲突）";
        }
        return "没有冲突";
    }
}
