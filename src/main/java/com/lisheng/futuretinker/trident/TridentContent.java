package com.lisheng.futuretinker.trident;

import com.lisheng.futuretinker.FutureTinker;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.RegisterEvent;
import slimeknights.tconstruct.library.tools.definition.ToolDefinition;
import slimeknights.tconstruct.library.tools.part.IMaterialItem;
import slimeknights.tconstruct.library.tools.part.PartCastItem;

/**
 * 三叉戟的物品：三叉戟本体 + 三叉戟头部件 + 三种铸模。
 *
 * <p>部件顺序（材料下标）：0 三叉戟头 / 1 坚韧套环 / 2 坚韧手柄 / 3 坚韧手柄。</p>
 */
public final class TridentContent {
    public static final String ID = "trident";
    public static final String HEAD_ID = "trident_head";

    public static final ToolDefinition DEFINITION = ToolDefinition.create(FutureTinker.id(ID));

    private static Item trident;
    private static Item tridentHead;
    private static Item tridentHeadCast;
    private static Item tridentHeadSandCast;
    private static Item tridentHeadRedSandCast;

    private TridentContent() {}

    static void registerItems(RegisterEvent event) {
        if (!Registries.ITEM.equals(event.getRegistryKey())) {
            return;
        }
        event.register(Registries.ITEM, FutureTinker.id(ID),
                () -> trident = new TridentItem(new Item.Properties().stacksTo(1), DEFINITION));
        event.register(Registries.ITEM, FutureTinker.id(HEAD_ID),
                () -> tridentHead = new TridentHeadItem(new Item.Properties()));
        event.register(Registries.ITEM, FutureTinker.id(HEAD_ID + "_cast"),
                () -> tridentHeadCast = new PartCastItem(new Item.Properties(), TridentContent::tridentHeadPart));
        event.register(Registries.ITEM, FutureTinker.id(HEAD_ID + "_sand_cast"),
                () -> tridentHeadSandCast = new PartCastItem(new Item.Properties(), TridentContent::tridentHeadPart));
        event.register(Registries.ITEM, FutureTinker.id(HEAD_ID + "_red_sand_cast"),
                () -> tridentHeadRedSandCast = new PartCastItem(new Item.Properties(), TridentContent::tridentHeadPart));
    }

    public static Item trident() {
        return Objects.requireNonNull(trident, "Future Tinker: 三叉戟还没注册");
    }

    public static Item tridentHead() {
        return Objects.requireNonNull(tridentHead, "Future Tinker: 三叉戟头还没注册");
    }

    public static IMaterialItem tridentHeadPart() {
        return (IMaterialItem) tridentHead();
    }

    public static List<Item> casts() {
        return List.of(Objects.requireNonNull(tridentHeadCast, "Future Tinker: 三叉戟头铸模还没注册"),
                Objects.requireNonNull(tridentHeadSandCast, "Future Tinker: 沙子铸模还没注册"),
                Objects.requireNonNull(tridentHeadRedSandCast, "Future Tinker: 红沙铸模还没注册"));
    }

    public static boolean isTrident(ItemStack stack) {
        return !stack.isEmpty() && stack.is(trident());
    }

    public static List<Item> items() {
        return List.of(trident(), tridentHead(), Objects.requireNonNull(tridentHeadCast, "Future Tinker: 三叉戟头铸模还没注册"),
                Objects.requireNonNull(tridentHeadSandCast, "Future Tinker: 沙子铸模还没注册"),
                Objects.requireNonNull(tridentHeadRedSandCast, "Future Tinker: 红沙铸模还没注册"));
    }
}
