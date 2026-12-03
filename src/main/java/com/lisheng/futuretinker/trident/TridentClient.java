package com.lisheng.futuretinker.trident;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import slimeknights.tconstruct.library.client.materials.MaterialRenderInfo;
import slimeknights.tconstruct.library.client.materials.MaterialRenderInfoLoader;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.tools.nbt.MaterialNBT;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.library.tools.part.IMaterialItem;

/**
 * 三叉戟的客户端上色。
 *
 * <p>贴图分三层：0 三叉戟头（材料下标 0）、1 套环（材料下标 1）、2 杆（材料下标 2/3）；
 * 部件图标按自身材料染色。</p>
 */
@OnlyIn(Dist.CLIENT)
public final class TridentClient {
    private TridentClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(TridentClient::onRegisterColors);
    }

    private static void onRegisterColors(RegisterColorHandlersEvent.Item event) {
        event.register(TridentClient::toolColor, TridentContent.trident());
        event.register((stack, index) -> index == 0 ? partColor(stack) : -1, TridentContent.tridentHead());
    }

    private static int toolColor(ItemStack stack, int index) {
        if (index < 0 || index > 2) {
            return -1;
        }
        MaterialNBT materials = ToolStack.from(stack).getMaterials();
        if (index >= materials.size()) {
            return 0xFFFFFFFF;
        }
        return colorOf(materials.get(index).getId());
    }

    private static int partColor(ItemStack stack) {
        MaterialVariantId material = IMaterialItem.getMaterialFromStack(stack);
        return material == null ? 0xFFFFFFFF : colorOf(material);
    }

    private static int colorOf(MaterialVariantId material) {
        return MaterialRenderInfoLoader.INSTANCE.getRenderInfo(material)
                .map(MaterialRenderInfo::vertexColor)
                .orElse(0xFFFFFFFF);
    }
}
