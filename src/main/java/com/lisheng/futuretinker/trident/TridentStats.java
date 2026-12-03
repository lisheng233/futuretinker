package com.lisheng.futuretinker.trident;

import com.lisheng.futuretinker.config.FutureTinkerConfig;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import slimeknights.tconstruct.library.materials.MaterialRegistry;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.MaterialNBT;

/**
 * 三叉戟的头部数值：攻速与发射初速度。
 *
 * <p>取值顺序（和狼牙棒的硬度/韧性同一套约定）：</p>
 * <ol>
 *   <li>配置覆盖表 {@code trident.material_stats.overrides}，格式 {@code material_id=attack_speed,launch}；</li>
 *   <li>材料数据里声明的 {@link TridentHeadStats}（其它模组也能写）；</li>
 *   <li>内置经典材料表（下面 {@link #CLASSIC}）；</li>
 *   <li>默认值：攻速 1.1、初速度 2.5（原版三叉戟）。</li>
 * </ol>
 */
public final class TridentStats {
    /** 经典材料的内置值，{攻速, 初速度}。没列到的材料走默认值或推导。 */
    private static final Map<String, float[]> CLASSIC = new LinkedHashMap<>();

    static {
        put("tconstruct:wood", 1.20F, 2.30F);
        put("tconstruct:flint", 1.00F, 2.60F);
        put("tconstruct:rock", 1.05F, 2.40F);
        put("tconstruct:iron", 1.10F, 2.50F);
        put("tconstruct:copper", 1.10F, 2.45F);
        put("tconstruct:gold", 1.25F, 2.35F);
        put("tconstruct:rose_gold", 1.20F, 2.50F);
        put("tconstruct:amethyst_bronze", 1.15F, 2.70F);
        put("tconstruct:pig_iron", 0.95F, 2.60F);
        put("tconstruct:cobalt", 1.15F, 2.65F);
        put("tconstruct:manyullyn", 1.00F, 2.80F);
        put("tconstruct:prismarine", 1.05F, 2.55F);
        put("tconstruct:hepatizon", 1.05F, 2.60F);
        put("tconstruct:knightslime", 1.00F, 2.50F);
        put("tconstruct:slimesteel", 1.05F, 2.50F);
        put("tconstruct:queens_slime", 1.10F, 2.55F);
        put("tconstruct:nahuatl", 1.00F, 2.45F);
        put("tconstruct:necronium", 0.95F, 2.90F);
        put("tconstruct:seared_stone", 1.00F, 2.40F);
        put("tconstruct:scorched_stone", 1.00F, 2.45F);
        put("tconstruct:skyslime", 1.30F, 2.60F);
        put("tconstruct:enderslime", 1.15F, 2.70F);
        put("tconstruct:earthslime", 1.20F, 2.35F);
    }

    private TridentStats() {}

    private static void put(String id, float attackSpeed, float launch) {
        CLASSIC.put(id, new float[] {attackSpeed, launch});
    }

    /** 三叉戟头材料的攻速；没数据时走内置表/默认值。 */
    public static float attackSpeedOf(@Nullable MaterialVariantId material) {
        if (material == null) {
            return TridentHeadStats.DEFAULT_ATTACK_SPEED;
        }
        return valuesOf(material)[0];
    }

    /** 三叉戟头材料的发射初速度（格/tick）。 */
    public static float launchOf(@Nullable MaterialVariantId material) {
        if (material == null) {
            return TridentHeadStats.DEFAULT_LAUNCH;
        }
        return valuesOf(material)[1];
    }

    /** 工具上三叉戟头材料（材料下标 0）的攻速。 */
    public static float attackSpeed(IToolStackView tool) {
        return attackSpeedOf(headMaterial(tool));
    }

    /** 工具上三叉戟头材料的发射初速度。 */
    public static float launch(IToolStackView tool) {
        return launchOf(headMaterial(tool));
    }

    /** 材料下标 0 的材料；空工具返回 null。 */
    @Nullable
    public static MaterialVariantId headMaterial(IToolStackView tool) {
        MaterialNBT materials = tool.getMaterials();
        return materials.size() == 0 ? null : materials.get(0).getVariant();
    }

    private static float[] valuesOf(MaterialVariantId material) {
        float[] override = FutureTinkerConfig.tridentMaterialOverride(material);
        if (override != null) {
            return override;
        }
        var stats = MaterialRegistry.getInstance()
                .getMaterialStats(material.getId(), TridentHeadStats.ID)
                .filter(TridentHeadStats.class::isInstance)
                .map(TridentHeadStats.class::cast);
        if (stats.isPresent()) {
            TridentHeadStats head = stats.get();
            return new float[] {sanitize(head.attackSpeed(), TridentHeadStats.DEFAULT_ATTACK_SPEED),
                    sanitize(head.launch(), TridentHeadStats.DEFAULT_LAUNCH)};
        }
        float[] classic = CLASSIC.get(material.getId().toString());
        if (classic != null) {
            return classic;
        }
        return new float[] {TridentHeadStats.DEFAULT_ATTACK_SPEED, TridentHeadStats.DEFAULT_LAUNCH};
    }

    private static float sanitize(float value, float fallback) {
        return Float.isFinite(value) && value > 0.0F ? value : fallback;
    }

    /** 内置经典表（只读，GameTest 用它证明「不是所有材料都是 1.1 / 2.5」）。 */
    public static Map<String, float[]> classicTable() {
        return Map.copyOf(CLASSIC);
    }
}
