package com.lisheng.futuretinker.spear;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/**
 * 第一人称戳刺用的挥击时钟（仅客户端）。
 *
 * <p>不用原版的 {@code getAttackAnim}：按住左键挖方块时原版每 tick 都会重新触发一次 swing，
 * 进度永远停在开头几帧，于是「点空气 / 打实体 / 按住挖方块」三种情况的动画长得不一样。
 * 这里自己计时，一次戳刺固定 {@link #DURATION_TICKS} tick，戳刺播放期间不会被新的 swing 打断。</p>
 */
public final class SpearSwingClock {
    /** 一次完整前刺的时长（tick），与原版一次挥击一致。 */
    public static final float DURATION_TICKS = 6.0F;

    private static Player owner;
    private static int startTick = Integer.MIN_VALUE;

    private SpearSwingClock() {}

    /** 戳刺进度 [0,1]；不是同一个玩家或还没开始过时返回 0。 */
    public static float progress(Player player, float partialTicks) {
        if (player == null || player != owner) {
            return 0.0F;
        }
        float elapsed = (player.tickCount - startTick) + partialTicks;
        return Mth.clamp(elapsed / DURATION_TICKS, 0.0F, 1.0F);
    }

    /** 上一段戳刺是否还在播。 */
    public static boolean isPlaying(Player player, float partialTicks) {
        return player != null && player == owner && progress(player, partialTicks) < 1.0F;
    }

    /**
     * 玩家 swing 时调用：只有上一段播完了才开始新的一段。
     *
     * <p>这样按住左键（挖掘）每 tick 的重复 swing 不会打断动画，而是变成连续的完整戳刺；
     * 点一下空气/实体则是一段完整戳刺。</p>
     */
    public static void maybeStart(Player player, float partialTicks) {
        if (player == null) {
            return;
        }
        if (player != owner || !isPlaying(player, partialTicks)) {
            owner = player;
            startTick = player.tickCount;
        }
    }

    /** 退出世界时清掉，避免持有旧玩家引用。 */
    public static void reset() {
        owner = null;
        startTick = Integer.MIN_VALUE;
    }
}
