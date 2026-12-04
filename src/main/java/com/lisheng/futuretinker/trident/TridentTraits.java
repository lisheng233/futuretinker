package com.lisheng.futuretinker.trident;

import com.lisheng.futuretinker.FutureTinker;
import com.lisheng.futuretinker.config.FutureTinkerConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.tools.helper.ModifierBuilder;
import slimeknights.tconstruct.library.tools.nbt.MaterialNBT;

/**
 * 头部材料自带的特性表：某些材料的三叉戟头天生带忠诚/引雷/激流。
 *
 * <p>表在配置里（{@code trident.head_traits}），格式 {@code material_id=modifier_id[@level]}，
 * 默认三条：末影黏晶 → 忠诚 I、紫水晶青铜 → 引雷 I、天空黏晶 → 激流 I。
 * 只影响三叉戟：这是工具定义里的模块，别的匠魂工具不会经过这里。</p>
 *
 * <p>注意：这些是**三叉戟专属**特性，和材料在匠魂里的原生特性（比如紫水晶青铜的「粉碎」）
 * 是两回事，两者会同时出现在造好的三叉戟上。</p>
 */
public final class TridentTraits {
    public static final String RETURNING = "tconstruct:returning";
    public static final String CHANNELING = "tconstruct:channeling";
    public static final String RIPTIDE = "futuretinker:riptide";

    /** 一条「材料 → 特性」配置。 */
    public record Entry(String material, String modifier, int level) {}

    private TridentTraits() {}

    /** 默认表（配置项的默认值）。 */
    public static List<String> defaultEntries() {
        return List.of(
                "tconstruct:enderslime=" + RETURNING,
                "tconstruct:amethyst_bronze=" + CHANNELING,
                "tconstruct:skyslime=" + RIPTIDE);
    }

    /** 解析配置里的整张表。 */
    public static List<Entry> entries() {
        return parseEntries(FutureTinkerConfig.tridentHeadTraits());
    }

    /** 某个材料在表里的特性。 */
    public static List<Entry> entriesFor(String material) {
        List<Entry> hits = new ArrayList<>();
        for (Entry entry : entries()) {
            if (entry.material().equals(material)) {
                hits.add(entry);
            }
        }
        return hits;
    }

    /** 把头部材料对应的特性加进工具。 */
    public static void apply(MaterialNBT materials, ModifierBuilder builder) {
        if (materials.size() == 0) {
            return;
        }
        for (Entry entry : entriesFor(materials.get(0).getId().toString())) {
            builder.add(new ModifierId(entry.modifier()), entry.level());
        }
    }

    /** 部件 tooltip 用：把材料对应的特性翻译成「引雷 I」。 */
    public static List<Component> tooltip(String material) {
        List<Component> lines = new ArrayList<>();
        for (Entry entry : entriesFor(material)) {
            lines.add(Component.translatable("tooltip.futuretinker.trident_head.trait",
                    Component.translatable("modifier." + entry.modifier()),
                    roman(entry.level())));
        }
        return lines;
    }

    /** 等级用罗马数字显示（I / II / III），和匠魂自己的强化等级显示一致。 */
    static String roman(int level) {
        return switch (level) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> Integer.toString(level);
        };
    }

    /** 调试用：这张表里给这个材料配了哪些特性（原始字符串）。 */
    public static List<String> describe(String material) {
        List<String> hits = new ArrayList<>();
        for (Entry entry : entriesFor(material)) {
            hits.add(entry.modifier() + "@" + entry.level());
        }
        return hits;
    }

    /**
     * 解析 {@code material_id=modifier_id[@level]}；无效条目跳过并告警。
     * public 供 GameTest 验证解析规则。
     */
    public static List<String> parse(List<? extends String> entries) {
        List<String> result = new ArrayList<>();
        for (Entry entry : parseEntries(entries)) {
            result.add(entry.material() + "=" + entry.modifier() + "@" + entry.level());
        }
        return result;
    }

    private static List<Entry> parseEntries(List<? extends String> entries) {
        List<Entry> result = new ArrayList<>();
        for (String raw : entries) {
            if (raw == null) {
                continue;
            }
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split("=", 2);
            if (parts.length != 2 || parts[0].isBlank() || parts[1].isBlank()) {
                FutureTinker.LOGGER.warn("Future Tinker: 忽略无效的三叉戟头部特性 '{}'（需要 material_id=modifier_id[@level]）", raw);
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
            if (level <= 0) {
                FutureTinker.LOGGER.warn("Future Tinker: 忽略等级为 0 的三叉戟头部特性 '{}'", raw);
                continue;
            }
            result.add(new Entry(parts[0].trim(), modifier, level));
        }
        return result;
    }
}
