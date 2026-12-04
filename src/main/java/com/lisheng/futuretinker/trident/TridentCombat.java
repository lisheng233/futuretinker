package com.lisheng.futuretinker.trident;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import slimeknights.tconstruct.library.tools.helper.ToolDamageUtil;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

/**
 * 三叉戟的战斗表现。
 *
 * <ul>
 *   <li><b>近战耐久</b>：原版三叉戟命中扣 2 点耐久，匠魂工具默认扣 1，这里补上多的 1 点；</li>
 *   <li><b>「抖包袱」成就</b>：原版这条成就判定的是「伤害的直接来源是 {@code minecraft:trident}」，
 *       而匠魂把三叉戟当匠魂工具投出去，实体类型是 {@code tconstruct:thrown_tool}，
 *       所以原版触发器不会响；这里在投掷命中时替玩家补发。</li>
 * </ul>
 *
 * <p>投掷的 1 点耐久由匠魂自己的 {@code ThrownTool} 负责（它调用 ToolDamageUtil.damage）。</p>
 */
public final class TridentCombat {
    /** 原版「抖包袱」成就与它的判据名。 */
    private static final ResourceLocation THROW_TRIDENT_ADVANCEMENT =
            new ResourceLocation("minecraft", "adventure/throw_trident");
    private static final String THROW_TRIDENT_CRITERION = "shot_trident";

    private TridentCombat() {}

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide) {
            return;
        }
        var source = event.getSource();

        // 投掷命中：三叉戟实体带着工具栈
        if (source.getDirectEntity() instanceof slimeknights.tconstruct.tools.entity.ToolProjectile projectile) {
            ItemStack stack = projectile.getDisplayTool();
            if (stack != null && !stack.isEmpty() && stack.is(TridentContent.trident())) {
                awardThrowTrident(source);
            }
            return;
        }

        // 近战命中：补第 2 点耐久（匠魂已经扣了 1 点）
        if (source.getEntity() instanceof LivingEntity attacker) {
            ItemStack held = attacker.getMainHandItem();
            if (held.is(TridentContent.trident())) {
                ToolStack tool = ToolStack.from(held);
                ToolDamageUtil.damage(tool, 1, attacker, held);
            }
        }
    }

    /**
     * 补发原版「抖包袱」（把三叉戟扔出去打中生物）。
     *
     * <p>只在服务端、且扔出去的是玩家时触发；没有这条成就（被数据包删掉）时静默跳过。</p>
     */
    private static void awardThrowTrident(net.minecraft.world.damagesource.DamageSource source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        var advancement = player.server.getAdvancements()
                .getAdvancement(THROW_TRIDENT_ADVANCEMENT);
        if (advancement != null) {
            player.getAdvancements().award(advancement, THROW_TRIDENT_CRITERION);
        }
    }
}
