package com.lisheng.futuretinker.trident;

import com.lisheng.futuretinker.FutureTinker;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.tools.helper.ToolDamageUtil;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

/**
 * 三叉戟的战斗表现（M7.2 / M7.3）。
 *
 * <ul>
 *   <li><b>穿刺</b>：对水生生物额外伤害，近战与投掷都吃（原版「穿刺」附魔的效果）；</li>
 *   <li><b>近战耐久</b>：原版三叉戟命中扣 2 点耐久，匠魂工具默认扣 1，这里补上多的 1 点。</li>
 * </ul>
 *
 * <p>投掷的 1 点耐久由匠魂自己的 {@code ThrownTool} 负责（它调用 ToolDamageUtil.damage）。</p>
 */
public final class TridentCombat {
    public static final ModifierId IMPALING = new ModifierId("futuretinker:impaling");

    /** 原版穿刺：每级对水生生物 +2.5 点伤害。 */
    public static final float IMPALING_PER_LEVEL = 2.5F;

    private TridentCombat() {}

    /** 穿刺对某个生物类型/等级额外加多少伤害；水生之外恒为 0。 */
    public static float impalingBonus(MobType mobType, int level) {
        if (level <= 0 || mobType != MobType.WATER) {
            return 0.0F;
        }
        return IMPALING_PER_LEVEL * level;
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide) {
            return;
        }
        int impaling = 0;
        LivingEntity holder = null;
        ItemStack weapon = ItemStack.EMPTY;

        var source = event.getSource();
        if (source.getDirectEntity() instanceof slimeknights.tconstruct.tools.entity.ToolProjectile projectile) {
            // 投掷：匠魂的 ThrownTool 会给出它携带的工具栈
            ItemStack stack = projectile.getDisplayTool();
            if (stack != null && !stack.isEmpty() && stack.is(TridentContent.trident())) {
                weapon = stack;
                impaling = ToolStack.from(stack.copy()).getModifiers().getLevel(IMPALING);
            }
        } else if (source.getEntity() instanceof LivingEntity attacker) {
            ItemStack held = attacker.getMainHandItem();
            if (held.is(TridentContent.trident())) {
                weapon = held;
                holder = attacker;
                impaling = ToolStack.from(held).getModifiers().getLevel(IMPALING);
            }
        }

        if (weapon.isEmpty()) {
            return;
        }

        // 穿刺：只对水生生物生效
        if (impaling > 0) {
            float bonus = impalingBonus(target.getMobType(), impaling);
            if (bonus > 0.0F) {
                event.setAmount(event.getAmount() + bonus);
                FutureTinker.LOGGER.debug("Future Tinker: 穿刺 +{} 对 {}", bonus, target);
            }
        }

        // 近战命中补第 2 点耐久（匠魂已经扣了 1 点）
        if (holder != null) {
            ToolStack tool = ToolStack.from(weapon);
            ToolDamageUtil.damage(tool, 1, holder, weapon);
        }
    }
}
