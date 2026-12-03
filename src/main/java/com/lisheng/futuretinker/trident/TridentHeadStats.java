package com.lisheng.futuretinker.trident;

import com.lisheng.futuretinker.FutureTinker;
import java.util.List;
import net.minecraft.network.chat.Component;
import slimeknights.mantle.data.loadable.primitive.FloatLoadable;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.tconstruct.library.materials.stats.IMaterialStats;
import slimeknights.tconstruct.library.materials.stats.MaterialStatType;
import slimeknights.tconstruct.library.materials.stats.MaterialStatsId;
import slimeknights.tconstruct.library.tools.stat.ModifierStatsBuilder;

/**
 * 三叉戟头的两条自定义统计：<b>攻击速度</b>与<b>发射初速度</b>。
 *
 * <p>三叉戟的基础伤害与耐久仍然走匠魂标准的 {@code tconstruct:head} 统计（别的模组
 * 添加的材料也能直接用）；这里补的是原版三叉戟另外两个决定手感的量：</p>
 * <ul>
 *   <li>{@code attack_speed} —— 近战攻击速度，原版三叉戟是 1.1；</li>
 *   <li>{@code launch} —— 投掷初速度（格/tick），原版是 2.5（忠诚每级 +0.5 由匠魂速度统计叠加）。</li>
 * </ul>
 *
 * <p>数据位置与匠魂其它统计一样：{@code data/<模组>/tinkering/materials/stats/<材料>.json}
 * 里的 {@code "futuretinker:trident_head": {"attack_speed": 1.1, "launch": 2.5}}。
 * 材料没声明时回落到 {@link TridentStats} 的内置表与默认值，所以新材料的三叉戟永远能用。</p>
 */
public record TridentHeadStats(float attackSpeed, float launch) implements IMaterialStats {
    public static final MaterialStatsId ID = new MaterialStatsId(FutureTinker.id("trident_head"));

    /** 原版三叉戟的近战攻击速度。 */
    public static final float DEFAULT_ATTACK_SPEED = 1.1F;

    /** 原版三叉戟的投掷初速度（格/tick）。 */
    public static final float DEFAULT_LAUNCH = 2.5F;

    public static final MaterialStatType<TridentHeadStats> TYPE = new MaterialStatType<>(
            ID,
            new TridentHeadStats(DEFAULT_ATTACK_SPEED, DEFAULT_LAUNCH),
            RecordLoadable.create(
                    FloatLoadable.ANY.requiredField("attack_speed", TridentHeadStats::attackSpeed),
                    FloatLoadable.ANY.requiredField("launch", TridentHeadStats::launch),
                    TridentHeadStats::new));

    @Override
    public MaterialStatType<?> getType() {
        return TYPE;
    }

    @Override
    public List<Component> getLocalizedInfo() {
        return List.of(
                Component.translatable("material.futuretinker.trident_head.attack_speed",
                        String.format("%.2f", attackSpeed)),
                Component.translatable("material.futuretinker.trident_head.launch",
                        String.format("%.2f", launch)));
    }

    @Override
    public List<Component> getLocalizedDescriptions() {
        return List.of(Component.translatable("material.futuretinker.trident_head.description"));
    }

    @Override
    public void apply(ModifierStatsBuilder builder, float scale) {
        // 这条统计不参与匠魂的工具属性计算：攻速由三叉戟自己的属性修饰符读，初速度由投掷读
    }
}
