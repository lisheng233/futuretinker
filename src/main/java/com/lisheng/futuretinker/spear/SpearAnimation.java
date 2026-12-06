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
                side * (float) (p.raise * v("fp_use_side") + p.lower * v("fp_use_lower_side")
                        + p.sway * v("fp_use_sway_side") + p.swayFast * v("fp_use_sway_fast_side")),
                (float) (p.raise * v("fp_use_up") + p.raiseMiddle * v("fp_use_middle_up")
                        + p.swayFast * v("fp_use_sway_fast_up")),
                (float) (p.raiseStart * v("fp_use_start_forward") + p.lower * v("fp_use_lower_forward")
                        + p.swaySlow * v("fp_use_sway_slow_forward")));
        // 第一段抬起时整根矛再往玩家手侧收一点、并往前送一点
        poseStack.translate(side * v("fp_use_extra_side") * p.raise, 0.0F,
                v("fp_use_extra_forward") * p.raise);
        rotateAround(poseStack, Axis.XP.rotationDegrees(
                        (float) (v("fp_use_x_raise") * easeInOutBack(p.raise)
                                + v("fp_use_x_lower") * p.lower
                                + v("fp_use_x_back") * p.raiseBack
                                + v("fp_use_x_sway") * p.swayFast)),
                0.0F, v("fp_use_pivot_y"), 0.0F);
        // 原版用 Axis.YN（绕 -Y），角度按左右手取反
        rotateAround(poseStack, Axis.YN.rotationDegrees(
                        side * (float) (-v("fp_use_yaw") * progress(p.raise, 0.5F, 0.55F)
                                + v("fp_use_yaw") * p.sway + v("fp_use_yaw_sway") * p.swaySlow)),
                side * v("fp_use_pivot_x"), 0.0F, 0.0F);
    }

    /**
     * 第一人称戳刺：逐行照抄 1.21.11 {@code SpearAnimations.firstPersonAttack}。
     *
     * <p>反编译源（{@code .art-work/spear1211/hcz_src/hcz.java} 第 90~97 行）就是三段：
     * 平移 {@code (side*0.1*(p4-p5), -0.075*(p4-p6), 0.65*(p4-p5))}、
     * 绕 Y 轴 {@code -70*(p4-p6)}、再向前 {@code -0.25*(p6-p5)}。
     * **没有** Z 轴翻滚，也不该只有一个平移——绕 Y 的那 70° 才是把矛头甩向正前方的那一下。</p>
     */
    public static void firstPersonAttack(float attackProgress, PoseStack poseStack, HumanoidArm arm,
            boolean applyUpVector) {
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        float p4 = easeInOutSine(progress(attackProgress, 0.0F, 0.05F));
        float p5 = easeOutBack(progress(attackProgress, 0.05F, 0.2F));
        float p6 = easeInOutExpo(progress(attackProgress, 0.4F, 1.0F));
        float strike = p4 - p5;   // 挥出进度：0 = 还在待机，峰值 = 戳出去的那一刻
        poseStack.translate(side * v("fp_attack_side") * strike,
                v("fp_attack_up") * (p4 - p6),
                v("fp_attack_forward") * strike);
        poseStack.translate(0.0F, 0.0F, v("fp_attack_push") * (p6 - p5));
        // 可配置的「向上向量」：整段挥击都是常量，不乘挥出进度（乘了就只在戳出去那一两帧出现）。
        // 只有「按住左键挖方块」不加（由调用方传入 false），打实体和打空气都加。
        if (applyUpVector) {
            poseStack.translate(0.0F, v("fp_attack_up_vector"), 0.0F);
        }
        // 三轴旋转是**恒定角度**：整个动画都不变，用来把矛从模型 display 的朝向掰到想要的方向
        // （例如绕 X 转 90 度 = 从沿 Y 变成沿 Z）。默认 0 = 保持 display 的朝向。
        poseStack.mulPose(Axis.XP.rotationDegrees(v("fp_attack_x_rot")));
        poseStack.mulPose(Axis.YP.rotationDegrees(v("fp_attack_y_rot")));
        poseStack.mulPose(Axis.ZP.rotationDegrees(v("fp_attack_z_rot")));
    }

    /** 第三人称：手持物品的压低/摇晃/放下。调用点在物品渲染之前（已经做完 hand transform）。 */
    public static void thirdPersonUse(PoseStack poseStack, ItemStack stack, float ticks,
            HumanoidArm arm) {
        ToolStack tool = ToolStack.from(stack);
        SpearCharge.Timings timings = SpearCharge.timings(tool);
        Params p = params(tool, ticks);
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        float normal = Mth.clamp(ticks / (float) timings.total(), 0.0F, 1.0F);
        float p6 = easeInQuad(progress(normal, 0.05F, 0.2F));
        float p7 = easeInOutExpo(progress(normal, 0.4F, 1.0F));
        float raise = 1.0F - easeOutBack(1.0F - p.raise);
        poseStack.translate(0.0F, 0.0F, -v("tp_use_forward") * (raise - p.raiseBack));
        rotateAround(poseStack, Axis.XP.rotationDegrees(
                        (float) (v("tp_use_x_raise") * (p.raise - p.raiseBack)
                                + v("tp_use_x_swing") * (p6 - p7))),
                0.0F, v("tp_use_pivot_x"), v("tp_use_pivot_z"));
        rotateAround(poseStack, Axis.YP.rotationDegrees(
                        side * (float) (v("tp_use_yaw")
                                * (p.raise - p.sway + v("tp_use_yaw_extra") * p7 + p6))),
                0.0F, 0.0F, v("tp_use_pivot_z"));
        // 恒定修正：先摆正角度（绕手部原点），再按手部坐标系微调位置
        poseStack.mulPose(Axis.XP.rotationDegrees(v("tp_use_rot_x")));
        poseStack.mulPose(Axis.YP.rotationDegrees(side * v("tp_use_rot_y")));
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * v("tp_use_rot_z")));
        poseStack.translate(side * v("tp_use_offset_x"), v("tp_use_offset_y"), v("tp_use_offset_z"));
    }

    /** 第三人称戳刺：原版 thirdPersonAttackItem。{@code attack} 是 0~1 的挥击进度。 */
    public static void thirdPersonAttack(PoseStack poseStack, float attack, HumanoidArm arm) {
        if (attack <= 0.0F) {
            return;
        }
        float p6 = easeInQuad(progress(attack, 0.05F, 0.2F));
        float p7 = easeInOutExpo(progress(attack, 0.4F, 1.0F));
        float k = v("tp_use_forward") * (p6 - p7);
        if (v("tp_attack_x_rot") != 0.0F) {
            rotateAround(poseStack, Axis.XP.rotationDegrees(v("tp_attack_x_rot") * (p6 - p7)),
                    0.0F, -0.125F, 0.125F);
        }
        poseStack.translate(v("tp_attack_tx") * k, v("tp_attack_ty") * k, v("tp_attack_tz") * k);
    }

    /** 第三人称手臂：把主手抬到向前的持矛姿势，并按原版加疲劳摇晃。 */
    public static void applyArmPose(Player player, ModelPart rightArm, ModelPart leftArm) {
        ItemStack stack = player.getMainHandItem();
        if (!SpearContent.isSpear(stack)) {
            return;
        }
        boolean rightHanded = player.getMainArm() == HumanoidArm.RIGHT;
        ModelPart main = rightHanded ? rightArm : leftArm;
        ModelPart off = rightHanded ? leftArm : rightArm;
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
            main.xRot = (float) (v("arm_idle_x_rot") * DEG
                    + v("arm_attack_x_rot_delta") * DEG * punch);
            main.yRot = 0.0F;
            main.zRot = 0.0F;
            return;
        }
        main.xRot = -0.1F * side + off.xRot;
        main.yRot = -PI / 2.0F + off.yRot + 0.8F;
        main.yRot -= 0.9599311F;
        main.xRot = Mth.clamp(main.xRot, -60.0F * DEG, 60.0F * DEG);
        main.yRot = Mth.clamp(main.yRot, -120.0F * DEG, 30.0F * DEG);

        Params p = params(ToolStack.from(stack), SpearClientState.chargeTicks(player));
        main.xRot += -side * p.swayFast * p.swayIntensity * DEG;
        main.zRot += -side * p.swaySlow * p.swayIntensity * DEG * 0.5F;
        main.yRot += DEG * (-40.0F * p.raiseStart + 30.0F * p.raiseMiddle
                - 20.0F * p.raiseEnd + 20.0F * p.lower + 10.0F * p.raiseBack
                + 0.6F * p.swaySlow * p.swayIntensity);
    }

    /** 读一条动画配置。 */
    private static float v(String key) {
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
