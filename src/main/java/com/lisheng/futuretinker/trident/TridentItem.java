package com.lisheng.futuretinker.trident;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.lisheng.futuretinker.config.FutureTinkerConfig;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import slimeknights.tconstruct.library.tools.definition.ToolDefinition;
import slimeknights.tconstruct.library.tools.item.ModifiableItem;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

/**
 * 三叉戟。
 *
 * <p>近战基值与原版对齐（9 点伤害、1.1 攻速），但攻速与投掷初速度由头部材料的
 * {@link TridentHeadStats} 决定：攻速以差额属性的形式叠在匠魂算出来的攻速上，
 * 初速度在投掷时读（{@link TridentThrowing}）。</p>
 */
public class TridentItem extends ModifiableItem {
    private static final UUID BASE_DAMAGE_UUID = UUID.fromString("7f1c3a58-2d6b-4e90-8c14-5a9e6d2f3b70");
    private static final UUID BASE_SPEED_UUID = UUID.fromString("c4e8a1f7-9b3d-4a26-8f05-1d7b3e9a6c48");

    public TridentItem(Properties properties, ToolDefinition definition) {
        super(properties, definition);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(IToolStackView tool, EquipmentSlot slot) {
        Multimap<Attribute, AttributeModifier> base = super.getAttributeModifiers(tool, slot);
        if (slot != EquipmentSlot.MAINHAND) {
            return base;
        }
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.putAll(base);

        double damageDelta = FutureTinkerConfig.tridentBaseAttackDamage()
                - FutureTinkerConfig.TRIDENT_DEFAULT_ATTACK_DAMAGE;
        if (Math.abs(damageDelta) > 1.0E-6D) {
            builder.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_DAMAGE_UUID,
                    "futuretinker:config_trident_damage", damageDelta,
                    AttributeModifier.Operation.ADDITION));
        }
        double speedDelta = FutureTinkerConfig.tridentBaseAttackSpeed()
                - FutureTinkerConfig.TRIDENT_DEFAULT_ATTACK_SPEED;
        if (Math.abs(speedDelta) > 1.0E-6D) {
            builder.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_SPEED_UUID,
                    "futuretinker:config_trident_speed", speedDelta,
                    AttributeModifier.Operation.ADDITION));
        }
        return builder.build();
    }

    /**
     * 客户端也会走到这里，所以「装了激流 + 不在水里/雨中」必须**在这里**就返回 fail。
     *
     * <p>只靠模块里的 {@code InteractionResult.CONSUME} 不够：客户端会先播一帧使用动作，
     * 服务端再拒绝，表现为三叉戟在手上上下循环。{@code fail} 让客户端从一开始就不进入使用状态。</p>
     */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (ToolStack.isInitialized(stack)
                && ToolStack.from(stack).getModifierLevel(TridentCompat.RIPTIDE) > 0
                && !player.isInWaterOrRain()) {
            return InteractionResultHolder.fail(stack);
        }
        return super.use(level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
            TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        ToolStack tool = ToolStack.from(stack);
        tooltip.add(Component.translatable("tooltip.futuretinker.trident.attack_speed",
                String.format("%.2f", TridentStats.attackSpeed(tool))));
        tooltip.add(Component.translatable("tooltip.futuretinker.trident.launch",
                String.format("%.2f", TridentStats.launch(tool))));
    }
}
