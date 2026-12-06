package com.lisheng.futuretinker.spear;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * 长矛动画的**硬编码参数表**（所有数值来自玩家最后调好的 futuretinker-common.toml）。
 *
 * <p>动画代码只读这里，不再读配置；{@code [spear.animation]} 里的同名键保留下来
 * 仅作参数展示（改它们不会影响动画）。要改数值就改本文件。</p>
 */
@OnlyIn(Dist.CLIENT)
public final class SpearAnimationSettings {
    private SpearAnimationSettings() {}

    /** tp_use_forward = 0.38 */
    public static final float TP_USE_FORWARD = 0.38F;
    /** tp_use_x_raise = 40.0 */
    public static final float TP_USE_X_RAISE = 40.0F;
    /** tp_use_x_swing = -40.0 */
    public static final float TP_USE_X_SWING = -40.0F;
    /** tp_use_yaw = 90.0 */
    public static final float TP_USE_YAW = 90.0F;
    /** tp_use_yaw_extra = 0.0 */
    public static final float TP_USE_YAW_EXTRA = 0.0F;
    /** tp_use_pivot_x = 0.0 */
    public static final float TP_USE_PIVOT_X = 0.0F;
    /** tp_use_pivot_z = 0.125 */
    public static final float TP_USE_PIVOT_Z = 0.125F;
    /** arm_idle_x_rot = 15.0 */
    public static final float ARM_IDLE_X_ROT = 15.0F;
    /** arm_attack_x_rot_delta = -45.0 */
    public static final float ARM_ATTACK_X_ROT_DELTA = -45.0F;
    /** fp_use_side = 0.15 */
    public static final float FP_USE_SIDE = 0.15F;
    /** fp_use_lower_side = -0.05 */
    public static final float FP_USE_LOWER_SIDE = -0.05F;
    /** fp_use_sway_side = -0.1 */
    public static final float FP_USE_SWAY_SIDE = -0.1F;
    /** fp_use_sway_fast_side = 0.005 */
    public static final float FP_USE_SWAY_FAST_SIDE = 0.005F;
    /** fp_use_up = 0.0 */
    public static final float FP_USE_UP = 0.0F;
    /** fp_use_middle_up = 0.075 */
    public static final float FP_USE_MIDDLE_UP = 0.075F;
    /** fp_use_sway_fast_up = 0.01 */
    public static final float FP_USE_SWAY_FAST_UP = 0.01F;
    /** fp_use_start_forward = 0.05 */
    public static final float FP_USE_START_FORWARD = 0.05F;
    /** fp_use_lower_forward = -0.05 */
    public static final float FP_USE_LOWER_FORWARD = -0.05F;
    /** fp_use_sway_slow_forward = 0.005 */
    public static final float FP_USE_SWAY_SLOW_FORWARD = 0.005F;
    /** fp_use_extra_side = -0.1 */
    public static final float FP_USE_EXTRA_SIDE = -0.1F;
    /** fp_use_extra_forward = -0.1 */
    public static final float FP_USE_EXTRA_FORWARD = -0.1F;
    /** fp_use_x_raise = -90.0 */
    public static final float FP_USE_X_RAISE = -90.0F;
    /** fp_use_x_lower = -30.0 */
    public static final float FP_USE_X_LOWER = -30.0F;
    /** fp_use_x_back = 100.0 */
    public static final float FP_USE_X_BACK = 100.0F;
    /** fp_use_x_sway = -0.5 */
    public static final float FP_USE_X_SWAY = -0.5F;
    /** fp_use_yaw = 0.0 */
    public static final float FP_USE_YAW = 0.0F;
    /** fp_use_yaw_sway = 2.0 */
    public static final float FP_USE_YAW_SWAY = 2.0F;
    /** fp_use_pivot_y = 0.1 */
    public static final float FP_USE_PIVOT_Y = 0.1F;
    /** fp_use_pivot_x = 0.15 */
    public static final float FP_USE_PIVOT_X = 0.15F;
    /** fp_attack_side = 0.5 */
    public static final float FP_ATTACK_SIDE = 0.5F;
    /** fp_attack_up = 0.25 */
    public static final float FP_ATTACK_UP = 0.25F;
    /** fp_attack_forward = 0.6 */
    public static final float FP_ATTACK_FORWARD = 0.6F;
    /** fp_attack_push = 0.5 */
    public static final float FP_ATTACK_PUSH = 0.5F;
    /** fp_attack_x_rot = -90.0 */
    public static final float FP_ATTACK_X_ROT = -90.0F;
    /** fp_attack_y_rot = 0.0 */
    public static final float FP_ATTACK_Y_ROT = 0.0F;
    /** fp_attack_z_rot = 0.0 */
    public static final float FP_ATTACK_Z_ROT = 0.0F;
    /** tp_use_offset_x = 0.125 */
    public static final float TP_USE_OFFSET_X = 0.125F;
    /** tp_use_offset_y = 0.0 */
    public static final float TP_USE_OFFSET_Y = 0.0F;
    /** tp_use_offset_z = 0.125 */
    public static final float TP_USE_OFFSET_Z = 0.125F;
    /** tp_use_rot_x = 0.0 */
    public static final float TP_USE_ROT_X = 0.0F;
    /** tp_use_rot_y = 0.0 */
    public static final float TP_USE_ROT_Y = 0.0F;
    /** tp_use_rot_z = -30.0 */
    public static final float TP_USE_ROT_Z = -30.0F;
    /** tp_attack_x_rot = 10.0 */
    public static final float TP_ATTACK_X_ROT = 10.0F;
    /** tp_attack_tx = -0.2 */
    public static final float TP_ATTACK_TX = -0.2F;
    /** tp_attack_ty = 0.25 */
    public static final float TP_ATTACK_TY = 0.25F;
    /** tp_attack_tz = 0.0 */
    public static final float TP_ATTACK_TZ = 0.0F;
    /** jab_min_range = 2.0 */
    public static final float JAB_MIN_RANGE = 2.0F;
    /** jab_reach = 4.5 */
    public static final float JAB_REACH = 4.5F;
    /** jab_creative_reach = 6.5 */
    public static final float JAB_CREATIVE_REACH = 6.5F;
    /** jab_hitbox_margin = 0.125 */
    public static final float JAB_HITBOX_MARGIN = 0.125F;
}
