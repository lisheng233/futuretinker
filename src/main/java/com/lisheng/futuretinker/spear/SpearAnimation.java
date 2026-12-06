package com.lisheng.futuretinker.spear;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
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
 * 原版 26.3 {@code net.minecraft.client.model.effects.SpearAnimations} 的移植。
 *
 * <p>26.3 的反编译源在 {@code .art-work/spear263/net/minecraft/client/model/effects/SpearAnimations.java}，
 * 这里逐行照抄公式与符号方向：</p>
 * <ul>
 *   <li>{@code firstPersonUse} / {@code firstPersonAttack}：第一人称；</li>
 *   <li>{@code thirdPersonUseItem}：第三人称手持物品（压低 / 摇晃 / 放下 / 回抬），注意原版用
 *       {@link Axis#XN}（<b>负</b> X 轴）而不是 XP；</li>
 *   <li>{@code thirdPersonAttackItem}：第三人称挥击时物品自身的旋转/位移；</li>
 *   <li>{@code thirdPersonHandUse} / {@code thirdPersonAttackHand}：第三人称手臂姿势。</li>
 * </ul>
 *
 * <p>原版的动画由 {@code KineticWeapon} 组件的阶段阈值驱动；这里换成
 * {@link SpearCharge.Timings} 的四段（激活 / engaged / tired / disengaged），
 * {@code UseParams} 的公式保持一致。第三人称那几个可调的量（70/40/90/3/pivot/forward）
 * 留在 TOML 的 {@code [spear.animation] tp_use_*} 里，其余数值全部硬编码在本文件。</p>
 */
@OnlyIn(Dist.CLIENT)
public final class SpearAnimation {
    private static final float DEG = (float) (Math.PI / 180.0);
    private static final float PI = (float) Math.PI;

    /** 待机时主手前举的角度（原版没有这段，是我们的固定姿势，写死在这里）。 */
    private static final float ARM_IDLE_X_ROT = -70.0F;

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

    /** 26.3 {@code UseParams.fromKineticWeapon}，阶段换成 {@link SpearCharge.Timings}。 */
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

    /** 26.3 {@code firstPersonUse}。 */
    public static void firstPersonUse(PoseStack poseStack, float ticks, HumanoidArm arm, ItemStack stack) {
        Params p = params(ToolStack.from(stack), ticks);
        int invert = arm == HumanoidArm.RIGHT ? 1 : -1;
        poseStack.translate(
                invert * (p.raise * 0.15F + p.raiseEnd * -0.05F + p.sway * -0.1F + p.swaySlow * 0.005F),
                p.raise * -0.075F + p.raiseMiddle * 0.075F + p.swayFast * 0.01F,
                p.raiseStart * 0.05F + p.raiseEnd * -0.05F + p.swaySlow * 0.005F);
        rotateAround(poseStack, Axis.XP.rotationDegrees(
                        -65.0F * easeInOutBack(p.raise)
                                - 35.0F * p.lower
                                + 100.0F * p.raiseBack
                                + -0.5F * p.swayFast),
                0.0F, 0.1F, 0.0F);
        rotateAround(poseStack, Axis.YN.rotationDegrees(
                        invert * (-90.0F * progress(p.raise, 0.5F, 0.55F)
                                + 90.0F * p.sway + 2.0F * p.swaySlow)),
                invert * 0.15F, 0.0F, 0.0F);
    }

    /** 26.3 {@code firstPersonAttack}。 */
    public static void firstPersonAttack(float attack, PoseStack poseStack, HumanoidArm arm) {
        int invert = arm == HumanoidArm.RIGHT ? 1 : -1;
        float startingAmount = easeInOutSine(progress(attack, 0.0F, 0.05F));
        float middleAmount = easeOutBack(progress(attack, 0.05F, 0.2F));
        float endingAmount = easeInOutExpo(progress(attack, 0.4F, 1.0F));
        poseStack.translate(invert * 0.1F * (startingAmount - middleAmount),
                -0.075F * (startingAmount - endingAmount),
                0.65F * (startingAmount - middleAmount));
        poseStack.mulPose(Axis.XP.rotationDegrees(-70.0F * (startingAmount - endingAmount)));
        poseStack.translate(0.0F, 0.0F, -0.25F * (endingAmount - middleAmount));
    }

    /** 26.3 {@code thirdPersonUseItem}。{@code swingAnimation} 是 0~1 的挥击进度。 */
    public static void thirdPersonUse(PoseStack poseStack, ItemStack stack, float timeHeld,
            float swingAnimation, HumanoidArm arm) {
        Params p = params(ToolStack.from(stack), timeHeld);
        int invert = arm == HumanoidArm.RIGHT ? 1 : -1;
        float attack = easeInQuad(progress(swingAnimation, 0.05F, 0.2F));
        float retract = easeInOutExpo(progress(swingAnimation, 0.4F, 1.0F));
        float raiseModified = 1.0F - easeOutBack(1.0F - p.raise);
        float forward = tp("tp_use_forward");
        // 原版：translate(0, -hitFeedback*0.4, -forward*(raiseModified - raiseBack) + hitFeedback)
        // 命中反馈（hitFeedback）没有对应状态，省略。
        poseStack.translate(0.0F, 0.0F, -forward * (raiseModified - p.raiseBack));
        // 原版用 Axis.XN（负 X 轴）；写成 XP 就是反方向，之前一直调不对就是这里
        rotateAround(poseStack, Axis.XN.rotationDegrees(
                        (float) (tp("tp_use_x_raise") * (p.raise - p.raiseBack)
                                - tp("tp_use_x_swing") * (attack - retract))),
                0.0F, tp("tp_use_pivot_x"), tp("tp_use_pivot_z"));
        rotateAround(poseStack, Axis.YP.rotationDegrees(
                        invert * (float) (tp("tp_use_yaw")
                                * (p.raise - p.sway + tp("tp_use_yaw_extra") * retract + attack))),
                0.0F, 0.0F, tp("tp_use_pivot_z"));
    }

    /** 26.3 {@code thirdPersonAttackItem}。 */
    public static void thirdPersonAttack(PoseStack poseStack, float swingAnimation, HumanoidArm arm) {
        if (swingAnimation <= 0.0F) {
            return;
        }
        float attack = easeInQuad(progress(swingAnimation, 0.05F, 0.2F));
        float retract = easeInOutExpo(progress(swingAnimation, 0.4F, 1.0F));
        rotateAround(poseStack, Axis.XN.rotationDegrees(
                        (float) tp("tp_use_x_raise") * (attack - retract)),
                0.0F, -0.125F, 0.125F);
        poseStack.translate(0.0F, tp("tp_use_forward") * (attack - retract), 0.0F);
    }

    /**
     * 第三人称手臂：26.3 {@code thirdPersonHandUse} / {@code thirdPersonAttackHand}。
     *
     * <p>蓄力时完全按原版：手臂由<b>头部旋转</b>决定（{@code head.yRot/head.xRot}），
     * 钳制范围是原版的 yRot ±60°、xRot -120°~30°（此前写反了），
     * 只有滑翔/游泳时才额外减 0.9599311。挥手时用原版的
     * {@code 90*prepare - 120*attack + 30*retract}。</p>
     */
    public static void applyArmPose(Player player, ModelPart rightArm, ModelPart leftArm,
            ModelPart head, ModelPart body) {
        ItemStack stack = player.getMainHandItem();
        if (!SpearContent.isSpear(stack)) {
            return;
        }
        boolean rightHanded = player.getMainArm() == HumanoidArm.RIGHT;
        ModelPart main = rightHanded ? rightArm : leftArm;
        int invert = rightHanded ? 1 : -1;
        float swing = Mth.clamp(player.getAttackAnim(
                Minecraft.getInstance().getFrameTime()), 0.0F, 1.0F);

        if (SpearClientState.isCharging(player)) {
            main.yRot = -0.1F * invert + head.yRot;
            main.xRot = -PI / 2.0F + head.xRot + 0.8F;
            if (player.isFallFlying() || player.isSwimming()) {
                main.xRot -= 0.9599311F;
            }
            main.yRot = DEG * Mth.clamp(main.yRot / DEG, -60.0F, 60.0F);
            main.xRot = DEG * Mth.clamp(main.xRot / DEG, -120.0F, 30.0F);

            Params p = params(ToolStack.from(stack), SpearClientState.chargeTicks(player));
            main.yRot += -invert * p.swayFast * DEG * p.swayIntensity;
            main.zRot += -invert * p.swaySlow * DEG * p.swayIntensity * 0.5F;
            main.xRot += DEG * (-40.0F * p.raiseStart + 30.0F * p.raiseMiddle
                    - 20.0F * p.raiseEnd + 20.0F * p.lower + 10.0F * p.raiseBack
                    + 0.6F * p.swaySlow * p.swayIntensity);
            return;
        }

        if (swing > 0.0F) {
            // 26.3 thirdPersonAttackHand
            rightArm.yRot -= body.yRot;
            leftArm.yRot -= body.yRot;
            leftArm.xRot -= body.yRot;
            float prepare = easeInOutSine(progress(swing, 0.0F, 0.05F));
            float attack = easeInQuad(progress(swing, 0.05F, 0.2F));
            float retract = easeInOutExpo(progress(swing, 0.4F, 1.0F));
            main.xRot += (90.0F * prepare - 120.0F * attack + 30.0F * retract) * DEG;
            return;
        }

        // 待机：原版没有这段，是我们固定的前举姿势（否则矛在手里是竖的）
        main.xRot = ARM_IDLE_X_ROT * DEG;
        main.yRot = 0.0F;
        main.zRot = 0.0F;
    }

    /** 读一条第三人称可调项（{@code [spear.animation] tp_use_*}）。 */
    private static float tp(String key) {
        return (float) com.lisheng.futuretinker.config.FutureTinkerConfig.spearAnim(key);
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
