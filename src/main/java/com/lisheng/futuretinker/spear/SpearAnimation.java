package com.lisheng.futuretinker.spear;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Quaternionf;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

/**
 * 原版 1.21.11 {@code SpearAnimations} 的移植：压低、疲劳摇晃、放下、回抬与戳刺。
 *
 * <p>原版的动画由 {@code KineticWeapon} 组件的几个阶段阈值驱动；这里换成
 * {@link SpearCharge.Timings} 的四段（激活 / engaged / tired / disengaged）。
 * 公式与常数照抄原版，见 1.21.11 的 {@code SpearAnimations.UseParams} /
 * {@code firstPersonUse} / {@code firstPersonAttack} / {@code thirdPersonUseItem} /
 * {@code thirdPersonAttackItem}。</p>
 */
@OnlyIn(Dist.CLIENT)
public final class SpearAnimation {
    private static final float DEG = (float) (Math.PI / 180.0);
    private static final float PI = (float) Math.PI;

    private SpearAnimation() {}

    /** 原版 UseParams：压低/抬起、摇晃、放下、回抬各自的 0~1 进度。 */
    public static final class Params {
        public final float raise;
        public final float raiseStart;
        public final float raiseMiddle;
        public final float raiseEnd;
        public final float sway;
        public final float lower;
        public final float raiseBack;
        public final float swayIntensity;
        public final float swaySlow;
        public final float swayFast;

        private Params(float raise, float raiseStart, float raiseMiddle, float raiseEnd,
                float sway, float lower, float raiseBack, float swayIntensity,
                float swaySlow, float swayFast) {
            this.raise = raise;
            this.raiseStart = raiseStart;
            this.raiseMiddle = raiseMiddle;
            this.raiseEnd = raiseEnd;
            this.sway = sway;
            this.lower = lower;
            this.raiseBack = raiseBack;
            this.swayIntensity = swayIntensity;
            this.swaySlow = swaySlow;
            this.swayFast = swayFast;
        }
    }

    public static Params params(IToolStackView tool, float ticks) {
        SpearCharge.Timings timings = SpearCharge.timings(tool);
        float delay = timings.activation();
        float engagedEnd = delay + timings.engaged();
        float tiredEnd = engagedEnd + timings.tired();
        float total = tiredEnd + timings.disengaged();
        float raise = progress(ticks, 0.0F, delay);
        float raiseStart = progress(raise, 0.0F, 0.5F);
        float raiseMiddle = progress(raise, 0.5F, 0.8F);
        float raiseEnd = progress(raise, 0.8F, 1.0F);
        // 原版：sway 从「失去挑落」前 20 tick 开始，到「失去击退」前 40 tick 结束。
        float sway = progress(ticks, engagedEnd - 20.0F, tiredEnd - 40.0F);
        float lower = easeOutCubic(easeInOutElastic(progress(ticks - 20.0F, tiredEnd - 40.0F, tiredEnd)));
        float raiseBack = progress(ticks, total - 5.0F, total);
        float intensity = 2.0F * easeOutCirc(sway) - 2.0F * easeInCirc(raiseBack);
        float slow = Mth.sin(ticks * 19.0F * DEG) * intensity;
        float fast = Mth.sin(ticks * 30.0F * DEG) * intensity;
        return new Params(raise, raiseStart, raiseMiddle, raiseEnd, sway, lower,
                raiseBack, intensity, slow, fast);
    }

    /**
     * 第一人称：按住右键压低。
     *
     * <p>逐行照抄 1.21.11 {@code SpearAnimations.firstPersonUse}：先绕 X 轴把矛压平，
     * 再绕 -Y 轴把矛头收到准星附近。此前把第二段写成了 Z 轴滚转，导致右键全程竖直；
     * 原版的命中反馈下压没有对应状态，省略。</p>
     */
    public static void firstPersonUse(PoseStack poseStack, float ticks, HumanoidArm arm, ItemStack stack) {
        Params p = params(ToolStack.from(stack), ticks);
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        poseStack.translate(
                side * (float) (p.raise * SpearAnimationSettings.FP_USE_SIDE + p.lower * SpearAnimationSettings.FP_USE_LOWER_SIDE
                        + p.sway * SpearAnimationSettings.FP_USE_SWAY_SIDE + p.swayFast * SpearAnimationSettings.FP_USE_SWAY_FAST_SIDE),
                (float) (p.raise * SpearAnimationSettings.FP_USE_UP + p.raiseMiddle * SpearAnimationSettings.FP_USE_MIDDLE_UP
                        + p.swayFast * SpearAnimationSettings.FP_USE_SWAY_FAST_UP),
                (float) (p.raiseStart * SpearAnimationSettings.FP_USE_START_FORWARD + p.lower * SpearAnimationSettings.FP_USE_LOWER_FORWARD
                        + p.swaySlow * SpearAnimationSettings.FP_USE_SWAY_SLOW_FORWARD));
        // 第一段抬起时整根矛再往玩家手侧收一点、并往前送一点
        poseStack.translate(side * SpearAnimationSettings.FP_USE_EXTRA_SIDE * p.raise, 0.0F,
                SpearAnimationSettings.FP_USE_EXTRA_FORWARD * p.raise);
        rotateAround(poseStack, Axis.XP.rotationDegrees(
                        (float) (SpearAnimationSettings.FP_USE_X_RAISE * easeInOutBack(p.raise)
                                + SpearAnimationSettings.FP_USE_X_LOWER * p.lower
                                + SpearAnimationSettings.FP_USE_X_BACK * p.raiseBack
                                + SpearAnimationSettings.FP_USE_X_SWAY * p.swayFast)),
                0.0F, SpearAnimationSettings.FP_USE_PIVOT_Y, 0.0F);
        // 原版用 Axis.YN（绕 -Y），角度按左右手取反
        rotateAround(poseStack, Axis.YN.rotationDegrees(
                        side * (float) (-SpearAnimationSettings.FP_USE_YAW * progress(p.raise, 0.5F, 0.55F)
                                + SpearAnimationSettings.FP_USE_YAW * p.sway + SpearAnimationSettings.FP_USE_YAW_SWAY * p.swaySlow)),
                side * SpearAnimationSettings.FP_USE_PIVOT_X, 0.0F, 0.0F);
    }

    /**
     * 第一人称戳刺：逐行照抄 1.21.11 {@code SpearAnimations.firstPersonAttack}。
     *
     * <p>反编译源（{@code .art-work/spear1211/hcz_src/hcz.java} 第 90~97 行）就是三段：
     * 平移 {@code (side*0.1*(p4-p5), -0.075*(p4-p6), 0.65*(p4-p5))}、
     * 绕 Y 轴 {@code -70*(p4-p6)}、再向前 {@code -0.25*(p6-p5)}。
     * **没有** Z 轴翻滚，也不该只有一个平移——绕 Y 的那 70° 才是把矛头甩向正前方的那一下。</p>
     */
    public static void firstPersonAttack(float attackProgress, PoseStack poseStack, HumanoidArm arm) {
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        float p4 = easeInOutSine(progress(attackProgress, 0.0F, 0.05F));
        float p5 = easeOutBack(progress(attackProgress, 0.05F, 0.2F));
        float p6 = easeInOutExpo(progress(attackProgress, 0.4F, 1.0F));
        float strike = p4 - p5;   // 挥出进度：0 = 还在待机，峰值 = 戳出去的那一刻
        poseStack.translate(side * SpearAnimationSettings.FP_ATTACK_SIDE * strike,
                SpearAnimationSettings.FP_ATTACK_UP * (p4 - p6),
                SpearAnimationSettings.FP_ATTACK_FORWARD * strike);
        poseStack.translate(0.0F, 0.0F, SpearAnimationSettings.FP_ATTACK_PUSH * (p6 - p5));
        // 三轴旋转是**恒定角度**：整个动画都不变，用来把矛从模型 display 的朝向掰到想要的方向
        // （例如绕 X 转 90 度 = 从沿 Y 变成沿 Z）。默认 0 = 保持 display 的朝向。
        poseStack.mulPose(Axis.XP.rotationDegrees(SpearAnimationSettings.FP_ATTACK_X_ROT));
        poseStack.mulPose(Axis.YP.rotationDegrees(SpearAnimationSettings.FP_ATTACK_Y_ROT));
        poseStack.mulPose(Axis.ZP.rotationDegrees(SpearAnimationSettings.FP_ATTACK_Z_ROT));
    }

    /**
     * 第三人称右键蓄力：<b>逐行复制</b> 26.3 {@code SpearAnimations.thirdPersonUseItem}
     * （反编译源 {@code .art-work/spear263/net/minecraft/client/model/effects/SpearAnimations.java}）。
     *
     * <p>要点：旋转用 {@link Axis#XN}（<b>负</b> X 轴）；支点 {@code (0, -0.03125, 0.125)}；
     * Y 轴 {@code invert * 90 * (raise - sway + 3 * retract + attack)}、支点 z {@code 0.125}；
     * 前送 {@code -forwardMovement * (raiseModified - raiseBack)}。
     * 原版的命中反馈（{@code ticksSinceKineticHitFeedback}）在 1.20.1 没有对应状态，省略。</p>
     */
    public static void thirdPersonUse(PoseStack poseStack, ItemStack stack, float timeHeld,
            float swingAnimation, HumanoidArm arm) {
        Params p = params(ToolStack.from(stack), timeHeld);
        int invert = arm == HumanoidArm.RIGHT ? 1 : -1;
        float attack = easeInQuad(progress(swingAnimation, 0.05F, 0.2F));
        float retract = easeInOutExpo(progress(swingAnimation, 0.4F, 1.0F));
        float raiseModified = 1.0F - easeOutBack(1.0F - p.raise);
        poseStack.translate(0.0F, 0.0F, -SpearAnimationSettings.TP_USE_FORWARD * (raiseModified - p.raiseBack));
        rotateAround(poseStack, Axis.XN.rotationDegrees(
                        (float) (SpearAnimationSettings.TP_USE_X_RAISE * (p.raise - p.raiseBack)
                                + SpearAnimationSettings.TP_USE_X_SWING * (attack - retract))),
                0.0F, SpearAnimationSettings.TP_USE_PIVOT_X, SpearAnimationSettings.TP_USE_PIVOT_Z);
        rotateAround(poseStack, Axis.YP.rotationDegrees(
                        invert * (float) (SpearAnimationSettings.TP_USE_YAW
                                * (p.raise - p.sway + SpearAnimationSettings.TP_USE_YAW_EXTRA * retract + attack))),
                0.0F, 0.0F, SpearAnimationSettings.TP_USE_PIVOT_Z);
        // 原版没有这两段；留作手动微调，默认 0 = 完全等价原版
        poseStack.mulPose(Axis.XP.rotationDegrees(SpearAnimationSettings.TP_USE_ROT_X));
        poseStack.mulPose(Axis.YP.rotationDegrees(invert * SpearAnimationSettings.TP_USE_ROT_Y));
        poseStack.mulPose(Axis.ZP.rotationDegrees(invert * SpearAnimationSettings.TP_USE_ROT_Z));
        poseStack.translate(invert * SpearAnimationSettings.TP_USE_OFFSET_X, SpearAnimationSettings.TP_USE_OFFSET_Y, SpearAnimationSettings.TP_USE_OFFSET_Z);
    }

    /** 第三人称戳刺：原版 thirdPersonAttackItem。{@code attack} 是 0~1 的挥击进度。 */
    public static void thirdPersonAttack(PoseStack poseStack, float attack, HumanoidArm arm) {
        if (attack <= 0.0F) {
            return;
        }
        float p6 = easeInQuad(progress(attack, 0.05F, 0.2F));
        float p7 = easeInOutExpo(progress(attack, 0.4F, 1.0F));
        float k = SpearAnimationSettings.TP_USE_FORWARD * (p6 - p7);
        if (SpearAnimationSettings.TP_ATTACK_X_ROT != 0.0F) {
            rotateAround(poseStack, Axis.XP.rotationDegrees(SpearAnimationSettings.TP_ATTACK_X_ROT * (p6 - p7)),
                    0.0F, -0.125F, 0.125F);
        }
        poseStack.translate(SpearAnimationSettings.TP_ATTACK_TX * k, SpearAnimationSettings.TP_ATTACK_TY * k, SpearAnimationSettings.TP_ATTACK_TZ * k);
    }

    /** 第三人称手臂：把主手抬到向前的持矛姿势，并按原版加疲劳摇晃。 */
    public static void applyArmPose(Player player, ModelPart rightArm, ModelPart leftArm,
            ModelPart head) {
        ItemStack stack = player.getMainHandItem();
        if (!SpearContent.isSpear(stack)) {
            return;
        }
        boolean rightHanded = player.getMainArm() == HumanoidArm.RIGHT;
        ModelPart main = rightHanded ? rightArm : leftArm;
        int side = rightHanded ? 1 : -1;

        // 非蓄力：手臂常态就前举 70°（先把手的位置定下来），长矛是水平持握；
        // 左键/挖掘时在同一姿势上再做一次前压。不这么做的话待机手臂垂着，
        // 矛在手里就是竖的（用户看到的「始终在 Y 轴」）。
        if (!SpearClientState.isCharging(player)) {
            float punch = 0.0F;
            if (player.swinging) {
                float swing = Mth.clamp(player.getAttackAnim(
                        net.minecraft.client.Minecraft.getInstance().getFrameTime()), 0.0F, 1.0F);
                punch = Mth.sin(PI * swing);          // 0 → 1 → 0，方向无关
            }
            main.xRot = (float) (SpearAnimationSettings.ARM_IDLE_X_ROT * DEG
                    + SpearAnimationSettings.ARM_ATTACK_X_ROT_DELTA * DEG * punch);
            main.yRot = 0.0F;
            main.zRot = 0.0F;
            return;
        }
        // 逐行复制 26.3 thirdPersonHandUse：手臂由**头部旋转**决定，
        // 钳制是原版的 yRot ±60°、xRot -120°~30°（此前写反了）；
        // 只有滑翔 / 游泳时才额外减 0.9599311。
        main.yRot = -0.1F * side + head.yRot;
        main.xRot = -PI / 2.0F + head.xRot + 0.8F;
        if (player.isFallFlying() || player.isSwimming()) {
            main.xRot -= 0.9599311F;
        }
        main.yRot = DEG * Mth.clamp(main.yRot / DEG, -60.0F, 60.0F);
        main.xRot = DEG * Mth.clamp(main.xRot / DEG, -120.0F, 30.0F);
        main.zRot = 0.0F;

        Params p = params(ToolStack.from(stack), SpearClientState.chargeTicks(player));
        main.yRot += -side * p.swayFast * p.swayIntensity * DEG;
        main.zRot += -side * p.swaySlow * p.swayIntensity * DEG * 0.5F;
        main.yRot += DEG * (-40.0F * p.raiseStart + 30.0F * p.raiseMiddle
                - 20.0F * p.raiseEnd + 20.0F * p.lower + 10.0F * p.raiseBack
                + 0.6F * p.swaySlow * p.swayIntensity);
    }


    // ===== helper =====

    private static float progress(float value, float start, float end) {
        return Mth.clamp(Mth.inverseLerp(value, start, end), 0.0F, 1.0F);
    }

    private static void rotateAround(PoseStack poseStack, Quaternionf rotation,
            float x, float y, float z) {
        poseStack.translate(x, y, z);
        poseStack.mulPose(rotation);
        poseStack.translate(-x, -y, -z);
    }

    private static float easeInQuad(float t) {
        return t * t;
    }

    private static float easeOutCubic(float t) {
        float u = 1.0F - t;
        return 1.0F - u * u * u;
    }

    private static float easeInCirc(float t) {
        return 1.0F - (float) Math.sqrt(1.0F - t * t);
    }

    private static float easeOutCirc(float t) {
        float u = t - 1.0F;
        return (float) Math.sqrt(1.0F - u * u);
    }

    private static float easeInOutBack(float t) {
        float c2 = 2.5949094F;
        if (t < 0.5F) {
            float u = 2.0F * t;
            return u * u * ((c2 + 1.0F) * u - c2) / 2.0F;
        }
        float u = 2.0F * t - 2.0F;
        return (u * u * ((c2 + 1.0F) * u + c2) + 2.0F) / 2.0F;
    }

    private static float easeInOutSine(float t) {
        return -(Mth.cos(t * PI) - 1.0F) / 2.0F;
    }

    private static float easeInOutExpo(float t) {
        if (t <= 0.0F) {
            return 0.0F;
        }
        if (t >= 1.0F) {
            return 1.0F;
        }
        return t < 0.5F
                ? (float) (Math.pow(2.0, 20.0 * t - 10.0) / 2.0)
                : (float) ((2.0 - Math.pow(2.0, -20.0 * t + 10.0)) / 2.0);
    }

    private static float easeOutBack(float t) {
        float c1 = 1.70158F;
        float c3 = c1 + 1.0F;
        float u = t - 1.0F;
        return 1.0F + c3 * u * u * u + c1 * u * u;
    }

    private static float easeInOutElastic(float t) {
        if (t <= 0.0F) {
            return 0.0F;
        }
        if (t >= 1.0F) {
            return 1.0F;
        }
        float c5 = 2.0F * PI / 3.0F;
        return t < 0.5F
                ? (float) (-(Math.pow(2.0, 20.0 * t - 10.0)
                        * Mth.sin((20.0F * t - 11.125F) * c5)) / 2.0)
                : (float) ((Math.pow(2.0, -20.0 * t + 10.0)
                        * Mth.sin((20.0F * t - 11.125F) * c5)) / 2.0 + 1.0);
    }
}
