package com.lisheng.futuretinker.trident;

import com.lisheng.futuretinker.FutureTinker;
import java.util.List;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.mantle.data.loadable.record.SingletonLoader;
import slimeknights.tconstruct.library.module.HookProvider;
import slimeknights.tconstruct.library.module.ModuleHook;
import slimeknights.tconstruct.library.tools.definition.ToolDefinition;
import slimeknights.tconstruct.library.tools.definition.module.ToolHooks;
import slimeknights.tconstruct.library.tools.definition.module.ToolModule;
import slimeknights.tconstruct.library.tools.definition.module.build.ToolStatsHook;
import slimeknights.tconstruct.library.tools.definition.module.build.ToolTraitHook;
import slimeknights.tconstruct.library.tools.helper.ModifierBuilder;
import slimeknights.tconstruct.library.tools.nbt.IToolContext;
import slimeknights.tconstruct.library.tools.nbt.MaterialNBT;
import slimeknights.tconstruct.library.tools.stat.ModifierStatsBuilder;
import slimeknights.tconstruct.library.tools.stat.ToolStats;

/**
 * 三叉戟头部的两条规则，做成工具定义里的模块（{@code futuretinker:trident_head_module}）：
 *
 * <ol>
 *   <li><b>统计</b>：把头部材料的 {@link TridentHeadStats} 写进工具统计——
 *       攻速 = 基础 1.1 + (材料攻速 − 1.1)，发射速度 = 2.0 × velocity，
 *       所以 velocity 里存的是「初速度的一半」（原版 2.5 → 1.25）；</li>
 *   <li><b>特性</b>：按 {@link TridentTraits} 的表，给头部材料叠上忠诚/引雷/激流这类 trait。</li>
 * </ol>
 *
 * <p>这两个钩子（{@code ToolHooks.TOOL_STATS} / {@code TOOL_TRAITS}）都是匠魂公开的，
 * 所以不需要改匠魂的代码。</p>
 */
public final class TridentHeadModule implements ToolModule, ToolStatsHook, ToolTraitHook {
    private static final RecordLoadable<TridentHeadModule> LOADER =
            new SingletonLoader<>(TridentHeadModule::new);

    private final RecordLoadable<TridentHeadModule> loader;

    private TridentHeadModule(RecordLoadable<TridentHeadModule> loader) {
        this.loader = loader;
    }

    /** 注册到匠魂的工具定义模块表；必须在数据包加载之前调用。 */
    public static void register() {
        ToolModule.LOADER.register(FutureTinker.id("trident_head_module"), LOADER);
    }

    @Override
    public RecordLoadable<? extends ToolModule> getLoader() {
        return loader;
    }

    @Override
    public List<ModuleHook<?>> getDefaultHooks() {
        return HookProvider.defaultHooks(ToolHooks.TOOL_STATS, ToolHooks.TOOL_TRAITS);
    }

    @Override
    public void addToolStats(IToolContext context, ModifierStatsBuilder builder) {
        MaterialNBT materials = context.getMaterials();
        if (materials.size() == 0) {
            return;
        }
        float attackSpeed = TridentStats.attackSpeedOf(materials.get(0).getVariant());
        float launch = TridentStats.launchOf(materials.get(0).getVariant());
        // 基础统计里攻击速度是 1.1、velocity 是 1.0，这里只补材料带来的差额
        ToolStats.ATTACK_SPEED.update(builder, attackSpeed - TridentHeadStats.DEFAULT_ATTACK_SPEED);
        // 匠魂投掷速度 = 2.0 × charge × velocity，所以 velocity = 初速度 / 2.0
        ToolStats.VELOCITY.update(builder, launch / TridentThrowing.SPEED_FACTOR - 1.0F);
    }

    @Override
    public void addTraits(ToolDefinition definition, MaterialNBT materials, ModifierBuilder builder) {
        TridentTraits.apply(materials, builder);
    }
}
