package com.lisheng.futuretinker.trident;

import com.lisheng.futuretinker.FutureTinker;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.phys.Vec3;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.mantle.data.loadable.record.SingletonLoader;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.build.ValidateModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.interaction.GeneralInteractionModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.interaction.InteractionSource;
import slimeknights.tconstruct.library.modifiers.hook.interaction.UsingToolModifierHook;
import slimeknights.tconstruct.library.modifiers.modules.ModifierModule;
import slimeknights.tconstruct.library.module.HookProvider;
import slimeknights.tconstruct.library.module.ModuleHook;
import slimeknights.tconstruct.library.tools.helper.ToolDamageUtil;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

/**
 * 激流（{@code futuretinker:riptide}）的行为模块。
 *
 * <p>原版是「水中/雨中蓄力 → 松手把自己发射出去并进入旋转攻击」，这里照做：
 * 松手时还在水里/雨里才发射；按住不足 10 tick 不发射；发射后进入 20 tick 旋转攻击
 * （原版 riptide 的表现就是这段 spin attack，它负责动作、也负责对路径上的目标造成伤害），
 * 并且**没有冷却**；每次发射扣 1 点耐久（创造模式不扣）。</p>
 *
 * <p>它必须抢在匠魂的投掷模块前面处理右键，所以 {@link #getPriority()} 比投掷模块高
 * （投掷模块的优先级是 0）。按原版，带激流的三叉戟**不能投掷**：不在水里/雨里时右键直接
 * 返回 {@link InteractionResult#CONSUME}（无反应、也不会让投掷模块接手）。</p>
 *
 * <p>同时兼任 {@link ValidateModifierHook}：工具上同时有激流和忠诚/引雷时，
 * 装配会直接报错（见 {@link TridentCompat}）。</p>
 */
public final class TridentRiptideModule implements ModifierModule, GeneralInteractionModifierHook,
        UsingToolModifierHook, ValidateModifierHook {
    private static final RecordLoadable<TridentRiptideModule> LOADER =
            new SingletonLoader<>(TridentRiptideModule::new);

    /** 原版蓄力门槛：10 tick。 */
    private static final int MIN_CHARGE = 10;

    /** 原版旋转攻击持续 20 tick（这就是 riptide 的「动作」，期间沿路径撞到的目标都吃伤害）。 */
    private static final int SPIN_TICKS = 20;

    private final RecordLoadable<TridentRiptideModule> loader;

    private TridentRiptideModule(RecordLoadable<TridentRiptideModule> loader) {
        this.loader = loader;
    }

    public static void register() {
        ModifierModule.LOADER.register(FutureTinker.id("riptide"), LOADER);
    }

    @Override
    public RecordLoadable<? extends ModifierModule> getLoader() {
        return loader;
    }

    @Override
    public List<ModuleHook<?>> getDefaultHooks() {
        return HookProvider.defaultHooks(ModifierHooks.GENERAL_INTERACT, ModifierHooks.TOOL_USING,
                ModifierHooks.VALIDATE);
    }

    @Override
    public Integer getPriority() {
        // 投掷模块（tconstruct:throwing）是 0；激流要在水里抢走右键
        return 150;
    }

    @Override
    public Component validate(IToolStackView tool, ModifierEntry modifier) {
        return TridentCompat.validateRiptide(tool.getModifiers());
    }

    @Override
    public InteractionResult onToolUse(IToolStackView tool, ModifierEntry modifier, Player player,
            InteractionHand hand, InteractionSource source) {
        if (source != InteractionSource.RIGHT_CLICK || player.isSpectator()) {
            return InteractionResult.PASS;
        }
        if (!player.isInWaterOrRain()) {
            // 原版：装了激流的三叉戟**不能投掷**，旱地上右键没有反应。
            // 这里必须返回 consumesAction 的结果，否则匠魂的 FirstMerger 会继续让投掷模块接管。
            return InteractionResult.CONSUME;
        }
        GeneralInteractionModifierHook.startUsing(tool, modifier.getId(), player, hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public int getUseDuration(IToolStackView tool, ModifierEntry modifier) {
        return 72000;
    }

    @Override
    public UseAnim getUseAction(IToolStackView tool, ModifierEntry modifier) {
        return UseAnim.SPEAR;
    }

    @Override
    public void onStoppedUsing(IToolStackView tool, ModifierEntry modifier, LivingEntity entity, int timeLeft) {
        if (!(entity instanceof Player player)) {
            return;
        }
        int held = getUseDuration(tool, modifier) - timeLeft;
        if (held < MIN_CHARGE) {
            return;
        }
        if (!player.isInWaterOrRain() || player.isPassenger()) {
            return;
        }
        int level = Math.max(1, modifier.getLevel());
        launch(player, level, tool);
    }

    /**
     * 把玩家沿视线发射出去（原版公式 {@code 3 * (1 + 等级) / 4} 格/tick）。
     *
     * <p>单独抽出来是为了能在 GameTest 里直接验证「推出去多远」，而不必真的模拟水中右键。</p>
     */
    public static void launch(Player player, int level, IToolStackView tool) {
        float strength = 3.0F * (1.0F + level) / 4.0F;
        Vec3 look = player.getLookAngle();
        player.push(look.x * strength, look.y * strength, look.z * strength);
        player.hurtMarked = true;
        // 原版就是 startAutoSpinAttack(20)：动作 + 路径伤害都由多出来的旋转攻击负责，没有冷却
        player.startAutoSpinAttack(SPIN_TICKS);
        ToolDamageUtil.damage(tool, 1, player, player.getMainHandItem());
        if (player.onGround()) {
            player.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(0.0D, 1.1999999D, 0.0D));
        }
        var sound = level >= 3 ? SoundEvents.TRIDENT_RIPTIDE_3
                : level == 2 ? SoundEvents.TRIDENT_RIPTIDE_2 : SoundEvents.TRIDENT_RIPTIDE_1;
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound,
                SoundSource.PLAYERS, 1.0F, 1.0F);
    }
}
