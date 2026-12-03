package com.lisheng.futuretinker.mixin;

import com.lisheng.futuretinker.trident.TridentCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

/**
 * 在「给工具加强化」的入口处拦掉不兼容的组合。
 *
 * <p>匠魂没有原生 incompatible 字段（modifier JSON 只有
 * condition / level_display / modules / priority / redirects / show_in_tooltips / translation_key），
 * 所以按照原版附魔冲突自己拦：激流 ⟂ 忠诚、激流 ⟂ 引雷，双向都拦。</p>
 *
 * <p>{@code remap = false}：ToolStack 是匠魂的类，不是 Minecraft 的类，方法名不会被 SRG 重映射。</p>
 */
@Mixin(ToolStack.class)
public abstract class ToolStackMixin {
    @Inject(method = "addModifier", at = @At("HEAD"), cancellable = true, remap = false)
    private void futuretinker$blockIncompatibleModifier(ModifierId modifier, int level, CallbackInfo callback) {
        ToolStack self = (ToolStack) (Object) this;
        if (TridentCompat.isBlocked(self.getModifiers(), modifier)) {
            callback.cancel();
        }
    }
}
