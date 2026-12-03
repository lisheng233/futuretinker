package com.lisheng.futuretinker.trident;

import com.lisheng.futuretinker.module.CreativeTab;
import com.lisheng.futuretinker.module.FtModule;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.RegisterEvent;
import com.lisheng.futuretinker.FutureTinker;
import slimeknights.tconstruct.library.materials.MaterialRegistry;

/**
 * 三叉戟（模块四）。
 *
 * <p>4 部件（三叉戟头 + 坚韧套环 + 坚韧手柄 ×2）→ 必须上匠魂砧；头部材料决定伤害、
 * 耐久、攻速与发射初速度；投掷走匠魂的 {@code tconstruct:throwing}，
 * 忠诚/引雷复用匠魂强化，穿刺/激流是本模组的新强化。</p>
 */
public final class TridentModule implements FtModule {
    public static final String ID = "trident";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public void attach(IEventBus modBus) {
        MinecraftForge.EVENT_BUS.addListener(TridentCombat::onHurt);
        net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> TridentClient.register(modBus));
        FutureTinker.LOGGER.info("Future Tinker: 三叉戟已接入（4 部件 + 投掷 + 忠诚/引雷/穿刺/激流）");
    }

    @Override
    public void commonSetup() {
        // 自定义头部统计要在材料数据加载之前注册；模块关掉就不注册
        MaterialRegistry.getInstance().registerStatType(TridentHeadStats.TYPE);
        // 工具定义里的模块（头部统计 → 攻速/发射速度、材料自带特性）也要在这里注册
        TridentHeadModule.register();
        // 激流的行为模块（抢在投掷模块前面处理右键）
        TridentRiptideModule.register();
    }

    @Override
    public void registerRegistries(RegisterEvent event) {
        TridentContent.registerItems(event);
        if (Registries.ITEM.equals(event.getRegistryKey())) {
            CreativeTab.add(TridentContent::trident);
            CreativeTab.add(TridentContent::tridentHead);
            TridentContent.casts().forEach(cast -> CreativeTab.add(() -> cast));
        }
    }

    @Override
    public List<ResourceLocation> contentItems() {
        return List.of(FutureTinker.id(TridentContent.ID), FutureTinker.id(TridentContent.HEAD_ID),
                FutureTinker.id(TridentContent.HEAD_ID + "_cast"),
                FutureTinker.id(TridentContent.HEAD_ID + "_sand_cast"),
                FutureTinker.id(TridentContent.HEAD_ID + "_red_sand_cast"));
    }
}
