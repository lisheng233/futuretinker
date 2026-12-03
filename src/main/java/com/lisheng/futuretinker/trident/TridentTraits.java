package com.lisheng.futuretinker.trident;

import com.lisheng.futuretinker.FutureTinker;
import com.lisheng.futuretinker.config.FutureTinkerConfig;
import java.util.ArrayList;
import java.util.List;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.tools.helper.ModifierBuilder;
import slimeknights.tconstruct.library.tools.nbt.MaterialNBT;

/**
 * 头部材料自带的特性表：某些材料的三叉戟头天生带忠诚/引雷/激流。
 *
 * <p>表在配置里（{@code trident.head_traits}），格式 {@code material_id=modifier_id[:level]}，
 * 默认三条：末影黏晶 → 忠诚 I、紫水晶青铜 → 引雷 I、天空黏晶 → 激流 I。
 * 只影响三叉戟：这是工具定义里的模块，别的匠魂工具不会经过这里。</p>
 */
public final class TridentTraits {
    public static final String RETURNING = "tconstruct:returning";
    public static final String CHANNELING = "tconstruct:channeling";
    public static final String RIPTIDE = "futuretinker:riptide";

    private TridentTraits() {}

    /** 默认表（配置项的默认值）。 */
    public static List<String> defaultEntries() {
        return List.of(
                "tconstruct:enderslime=" + RETURNING,
                "tconstruct:amethyst_bronze=" + CHANNELING,
                "tconstruct:skyslime=" + RIPTIDE);
    }

    /** 把头部材料对应的特性加进工具。 */
    public static void apply(MaterialNBT materials, ModifierBuilder builder) {
        if (materials.size() == 0) {
            return;
        }
        String head = materials.get(0).getId().toString();
        for (String entry : FutureTinkerConfig.tridentHeadTraits()) {
            String[] parts = entry.split("=", 2);
            if (parts.length != 2) {
                continue;
            }
            if (!head.equals(parts[0].trim())) {
                continue;
            }
            String modifier = parts[1].trim();
            int level = 1;
            // 等级用 '@' 分隔（不能用 ':'，那是命名空间的分隔符）
            int at = modifier.indexOf('@');
            if (at > 0) {
                try {
                    level = Integer.parseInt(modifier.substring(at + 1).trim());
                } catch (NumberFormatException e) {
                    level = 1;
                }
                modifier = modifier.substring(0, at).trim();
            }
            if (level > 0) {
                builder.add(new ModifierId(modifier), level);
            }
        }
    }

    /** 调试用：这张表里给这个材料配了哪些特性。 */
    public static List<String> describe(String material) {
        List<String> hits = new ArrayList<>();
        for (String entry : FutureTinkerConfig.tridentHeadTraits()) {
            if (entry.startsWith(material + "=")) {
                hits.add(entry.substring(material.length() + 1));
            }
        }
        return hits;
    }

    /**
     * 解析 {@code material_id=modifier_id[:level]}；无效条目跳过并告警。
     * public 供 GameTest 验证解析规则。
     */
    public static List<String> parse(List<? extends String> entries) {
        List<String> result = new java.util.ArrayList<>();
        for (String entry : entries) {
            if (entry == null) {
                continue;
            }
            String line = entry.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split("=", 2);
            if (parts.length != 2 || parts[0].isBlank() || parts[1].isBlank()) {
                FutureTinker.LOGGER.warn("Future Tinker: 忽略无效的三叉戟头部特性 '{}'（需要 material_id=modifier_id[:level]）", entry);
                continue;
            }
            result.add(parts[0].trim() + "=" + parts[1].trim());
        }
        return result;
    }
}
