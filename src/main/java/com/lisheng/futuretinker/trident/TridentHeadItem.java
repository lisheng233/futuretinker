package com.lisheng.futuretinker.trident;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.tools.part.IMaterialItem;
import slimeknights.tconstruct.library.tools.part.ToolPartItem;
import slimeknights.tconstruct.tools.stats.HeadMaterialStats;

/**
 * 三叉戟头部件：标准 {@code tconstruct:head} 统计决定伤害与耐久，
 * 本模组的 {@link TridentHeadStats} 决定攻速与发射初速度（tooltip 里显示）。
 */
public class TridentHeadItem extends ToolPartItem {
    public TridentHeadItem(Properties properties) {
        super(properties, HeadMaterialStats.ID);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
            TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        MaterialVariantId material = IMaterialItem.getMaterialFromStack(stack);
        if (material != null) {
            tooltip.add(Component.translatable("material.futuretinker.trident_head.attack_speed",
                    String.format("%.2f", TridentStats.attackSpeedOf(material))));
            tooltip.add(Component.translatable("material.futuretinker.trident_head.launch",
                    String.format("%.2f", TridentStats.launchOf(material))));
            // 三叉戟专属的头部特性（装配后会出现在三叉戟上）
            tooltip.addAll(TridentTraits.tooltip(material.getId().toString()));
        }
    }
}
