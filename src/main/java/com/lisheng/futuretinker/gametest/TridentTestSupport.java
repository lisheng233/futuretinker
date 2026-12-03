package com.lisheng.futuretinker.gametest;

import com.lisheng.futuretinker.trident.TridentContent;
import net.minecraft.world.item.ItemStack;
import slimeknights.tconstruct.library.materials.MaterialRegistry;
import slimeknights.tconstruct.library.materials.definition.IMaterial;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.library.tools.helper.ToolBuildHandler;
import slimeknights.tconstruct.library.tools.item.IModifiable;
import slimeknights.tconstruct.library.tools.nbt.MaterialNBT;

/**
 * 测试辅助：造三叉戟。
 *
 * <p>部件顺序是 {@code 三叉戟头 / 坚韧套环 / 坚韧手柄 / 坚韧手柄}，
 * 所以材料表下标 0 = 头、1 = 套环、2 和 3 = 手柄。</p>
 */
final class TridentTestSupport {
    private TridentTestSupport() {}

    static IMaterial material(String id) {
        return MaterialRegistry.getMaterial(new MaterialId(id));
    }

    static ItemStack trident(IMaterial head, IMaterial binding, IMaterial handle) {
        return ToolBuildHandler.buildItemFromMaterials((IModifiable) TridentContent.trident(),
                MaterialNBT.of(head, binding, handle, handle));
    }

    static ItemStack ironTrident() {
        IMaterial iron = material("tconstruct:iron");
        return trident(iron, iron, iron);
    }
}
