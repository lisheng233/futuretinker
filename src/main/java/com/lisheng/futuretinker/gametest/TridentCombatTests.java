package com.lisheng.futuretinker.gametest;

import com.lisheng.futuretinker.FutureTinker;
import com.lisheng.futuretinker.trident.TridentContent;
import com.lisheng.futuretinker.trident.TridentHeadStats;
import com.lisheng.futuretinker.trident.TridentItem;
import com.lisheng.futuretinker.trident.TridentStats;
import com.lisheng.futuretinker.trident.TridentThrowing;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.library.tools.stat.ToolStats;

/**
 * 三叉戟的原版对齐（M7.2）：近战伤害/攻速和原版三叉戟同一量级，投掷初速度 2.5，
 * 投掷扣 1 点耐久。
 */
@GameTestHolder(FutureTinker.MOD_ID)
public final class TridentCombatTests {
    private TridentCombatTests() {}

    private static double damageOf(ToolStack tool) {
        var modifiers = ((TridentItem) TridentContent.trident())
                .getAttributeModifiers(tool, EquipmentSlot.MAINHAND);
        double sum = 0.0D;
        for (AttributeModifier modifier : modifiers.get(Attributes.ATTACK_DAMAGE)) {
            if (modifier.getOperation() == AttributeModifier.Operation.ADDITION) {
                sum += modifier.getAmount();
            }
        }
        return sum;
    }

    private static double vanillaDamage() {
        var modifiers = new ItemStack(Items.TRIDENT).getAttributeModifiers(EquipmentSlot.MAINHAND);
        double sum = 0.0D;
        for (AttributeModifier modifier : modifiers.get(Attributes.ATTACK_DAMAGE)) {
            if (modifier.getOperation() == AttributeModifier.Operation.ADDITION) {
                sum += modifier.getAmount();
            }
        }
        return sum;
    }

    private static double speedOf(ToolStack tool) {
        var modifiers = ((TridentItem) TridentContent.trident())
                .getAttributeModifiers(tool, EquipmentSlot.MAINHAND);
        double sum = 0.0D;
        for (AttributeModifier modifier : modifiers.get(Attributes.ATTACK_SPEED)) {
            if (modifier.getOperation() == AttributeModifier.Operation.ADDITION) {
                sum += modifier.getAmount();
            }
        }
        return sum;
    }

    private static double vanillaSpeed() {
        var modifiers = new ItemStack(Items.TRIDENT).getAttributeModifiers(EquipmentSlot.MAINHAND);
        double sum = 0.0D;
        for (AttributeModifier modifier : modifiers.get(Attributes.ATTACK_SPEED)) {
            if (modifier.getOperation() == AttributeModifier.Operation.ADDITION) {
                sum += modifier.getAmount();
            }
        }
        return sum;
    }

    /** 铁三叉戟的近战伤害要贴着原版三叉戟（9 点，容差 1 点）。 */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void meleeDamageMatchesVanillaTrident(GameTestHelper helper) {
        ToolStack iron = ToolStack.from(TridentTestSupport.ironTrident());
        double ours = damageOf(iron);
        double vanilla = vanillaDamage();
        helper.assertTrue(Math.abs(ours - vanilla) <= 1.0D,
                "铁三叉戟的近战伤害偏离原版三叉戟太多：我们 " + ours + "，原版 " + vanilla
                        + "（base_stats attack_damage 或 head scale 要调）");
        helper.succeed();
    }

    /** 攻速也贴着原版（1.1；容差 0.2）。 */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void attackSpeedMatchesVanillaTrident(GameTestHelper helper) {
        ToolStack iron = ToolStack.from(TridentTestSupport.ironTrident());
        double ours = speedOf(iron);
        double vanilla = vanillaSpeed();
        helper.assertTrue(Math.abs(ours - vanilla) <= 0.25D,
                "铁三叉戟的攻速偏离原版三叉戟太多：我们 " + ours + "，原版 " + vanilla);
        helper.succeed();
    }

    /**
     * 投掷速度：匠魂投掷的速度 = 2 × charge × velocity 统计，
     * 所以满蓄力时 {@code 2 × velocity} 就是初速度；铁头应当正好 2.5 格/tick。
     */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void fullChargeThrowSpeedMatchesVanilla(GameTestHelper helper) {
        ToolStack iron = ToolStack.from(TridentTestSupport.ironTrident());
        float velocity = iron.getStats().get(ToolStats.VELOCITY);
        float launch = TridentThrowing.SPEED_FACTOR * velocity;
        helper.assertTrue(Math.abs(launch - TridentHeadStats.DEFAULT_LAUNCH) < 0.01F,
                "铁三叉戟满蓄力投掷速度应该是 " + TridentHeadStats.DEFAULT_LAUNCH
                        + "，实际 " + launch + "（velocity 统计 " + velocity + "）");
        helper.succeed();
    }

    /** 玛玉灵的初速度更快（2.8），说明头部材料真的能改投掷手感。 */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void headMaterialChangesThrowSpeed(GameTestHelper helper) {
        ToolStack manyullyn = ToolStack.from(TridentTestSupport.trident(
                TridentTestSupport.material("tconstruct:manyullyn"),
                TridentTestSupport.material("tconstruct:iron"),
                TridentTestSupport.material("tconstruct:wood")));
        float launch = TridentThrowing.SPEED_FACTOR * manyullyn.getStats().get(ToolStats.VELOCITY);
        helper.assertTrue(Math.abs(launch - 2.80F) < 0.01F,
                "玛玉灵三叉戟的投掷速度应该是 2.80，实际 " + launch);
        helper.succeed();
    }

    /**
     * 水中惯性：匠魂投掷模块会把 {@code tconstruct:water_inertia} 交给投掷实体，
     * 没这个统计的三叉戟一入水就立刻沉底（用户实测反馈）。
     */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void waterInertiaKeepsTheThrowMoving(GameTestHelper helper) {
        ToolStack iron = ToolStack.from(TridentTestSupport.ironTrident());
        float inertia = iron.getStats().get(ToolStats.WATER_INERTIA);
        helper.assertTrue(inertia > 0.9F,
                "三叉戟的水中惯性应该对齐原版（ThrownTrident#getWaterInertia = 0.99），实际 " + inertia);
        helper.succeed();
    }

    /** 三叉戟的耐久是材料决定的，但必须真的存在（不然投掷/命中扣耐久会直接坏）。 */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void durabilityIsPositive(GameTestHelper helper) {
        ToolStack iron = ToolStack.from(TridentTestSupport.ironTrident());
        float durability = iron.getStats().get(ToolStats.DURABILITY);
        helper.assertTrue(durability > 100.0F,
                "铁三叉戟的耐久不该这么低：" + durability + "（part_stats 的 scale 或 multiply_stats 要看）");
        helper.succeed();
    }
}
