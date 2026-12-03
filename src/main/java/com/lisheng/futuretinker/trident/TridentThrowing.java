package com.lisheng.futuretinker.trident;

/**
 * 三叉戟投掷相关的常量与小工具。
 *
 * <p>匠魂的 {@code ThrowingModule} 里发射速度是
 * {@code 2.0 × charge × velocity 统计}（见其 onStoppedUsing 的字节码），
 * 所以工具统计里的 {@code tconstruct:velocity} 存的是「初速度的一半」：
 * 原版三叉戟 2.5 格/tick → velocity 1.25。</p>
 */
public final class TridentThrowing {
    /** 匠魂投掷模块里的速度倍率。 */
    public static final float SPEED_FACTOR = 2.0F;

    private TridentThrowing() {}

    /** 原版三叉戟的投掷初速度（格/tick）。 */
    public static float vanillaLaunch() {
        return TridentHeadStats.DEFAULT_LAUNCH;
    }
}
