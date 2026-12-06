package com.lisheng.futuretinker.mixin;

import com.lisheng.futuretinker.spear.SpearAnimation;
import com.lisheng.futuretinker.spear.SpearClient;
import com.lisheng.futuretinker.spear.SpearClientState;
import com.lisheng.futuretinker.spear.SpearContent;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 第三人称的持矛动作：在物品渲染前（hand transform 之后）套用原版 1.21.11 的
 * {@code SpearAnimations.thirdPersonUseItem / thirdPersonAttackItem}。
 *
 * <p>作用对象是 {@code Player}，状态来自 {@link SpearClientState}（本地玩家直接读输入，
 * 其他玩家读服务端广播）。</p>
 */
@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandLayerMixin {
    @Inject(method = "renderArmWithItem",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem("
                            + "Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;"
                            + "Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;"
                            + "Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void futuretinker$spearThirdPerson(LivingEntity entity, ItemStack stack,
            ItemDisplayContext context, HumanoidArm arm, PoseStack poseStack,
            MultiBufferSource buffer, int light, CallbackInfo callback) {
        // 三叉戟长按右键（UseAnim.SPEAR / THROW_SPEAR 姿势）时，平面模型的矛头会朝后；
        // 绕着手的竖直轴翻 180°，矛头就朝前了（只动使用中的那一帧，待机姿势不变）。
        if (com.lisheng.futuretinker.trident.TridentContent.isTrident(stack)
                && entity.isUsingItem() && entity.getUseItem() == stack) {
            poseStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(180.0F));
        }

        if (!(entity instanceof Player player) || !SpearContent.isJabWeapon(stack)) {
            return;
        }
        float partialTicks = Minecraft.getInstance().getFrameTime();
        if (SpearContent.isSpear(stack) && SpearClientState.isCharging(player)) {
            SpearAnimation.thirdPersonUse(poseStack, stack,
                    SpearClientState.chargeTicks(player, partialTicks),
                    player.getAttackAnim(partialTicks), arm);
        } else {
            SpearAnimation.thirdPersonAttack(poseStack, player.getAttackAnim(partialTicks), arm);
        }
    }

    /** 第三人称也显式用 32×32 in-hand 模型，GUI 仍用图标模型。 */
    @Redirect(method = "renderArmWithItem",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem("
                            + "Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;"
                            + "Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;"
                            + "Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void futuretinker$renderSpearHand(ItemInHandRenderer renderer, LivingEntity entity, ItemStack stack,
            ItemDisplayContext context, boolean leftHand, PoseStack poseStack,
            MultiBufferSource buffer, int light) {
        if (entity instanceof Player && SpearContent.isSpear(stack)) {
            SpearClient.renderHandModel(entity, stack, context, leftHand, poseStack, buffer, light);
        } else {
            renderer.renderItem(entity, stack, context, leftHand, poseStack, buffer, light);
        }
    }
}
