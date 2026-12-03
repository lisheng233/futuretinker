package com.lisheng.futuretinker.gametest;

import com.lisheng.futuretinker.FutureTinker;
import com.lisheng.futuretinker.config.FutureTinkerConfig;
import com.lisheng.futuretinker.trident.TridentContent;
import com.lisheng.futuretinker.trident.TridentHeadStats;
import com.lisheng.futuretinker.trident.TridentStats;
import com.lisheng.futuretinker.trident.TridentTraits;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.materials.MaterialRegistry;
import slimeknights.tconstruct.library.recipe.partbuilder.IPartBuilderRecipe;
import slimeknights.tconstruct.library.recipe.tinkerstation.building.ToolBuildingRecipe;
import slimeknights.tconstruct.library.tools.definition.ToolDefinition;
import slimeknights.tconstruct.library.tools.definition.ToolDefinitionLoader;
import slimeknights.tconstruct.library.tools.definition.module.material.ToolPartsHook;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.library.tools.stat.ToolStats;
import slimeknights.tconstruct.library.tools.part.IToolPart;
import slimeknights.tconstruct.library.tools.part.PartCastItem;

/**
 * 三叉戟的数据形状（M7.1）：4 部件顺序、匠魂砧装配、头 5 锭、三种铸模、投掷 trait、
 * 头部统计决定攻速/初速度、百科页标签。
 */
@GameTestHolder(FutureTinker.MOD_ID)
public final class TridentDataTests {
    private static final String HEAD = "futuretinker:trident_head";
    private static final String BINDING = "tconstruct:tough_binding";
    private static final String HANDLE = "tconstruct:tough_handle";

    private static final List<String> EXPECTED_PARTS = List.of(HEAD, BINDING, HANDLE, HANDLE);

    private static final List<String> EXPECTED_RECIPES = List.of(
            "tools/building/trident",
            "tools/parts/builder/trident_head",
            "tools/parts/casting/trident_head_gold_cast",
            "tools/parts/casting/trident_head_sand_cast",
            "tools/parts/casting/trident_head_composite",
            "smeltery/casts/gold/trident_head",
            "smeltery/casts/sand/molding/trident_head",
            "smeltery/casts/sand/builder_block/trident_head",
            "smeltery/casts/sand/builder_cast/trident_head",
            "smeltery/casts/red_sand/molding/trident_head",
            "smeltery/casts/red_sand/builder_block/trident_head",
            "smeltery/casts/red_sand/builder_cast/trident_head");

    private static final List<String> EXPECTED_CASTS = List.of(
            "futuretinker:trident_head_cast",
            "futuretinker:trident_head_sand_cast",
            "futuretinker:trident_head_red_sand_cast");

    private TridentDataTests() {}

    private static ToolDefinition definition() {
        return ToolDefinitionLoader.getInstance().getRegisteredToolDefinitions().stream()
                .filter(candidate -> candidate.getId().equals(TridentContent.DEFINITION.getId()))
                .findFirst()
                .orElse(null);
    }

    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void definitionHasFourOrderedParts(GameTestHelper helper) {
        ToolDefinition definition = definition();
        helper.assertTrue(definition != null,
                "找不到三叉戟的工具定义 " + TridentContent.DEFINITION.getId()
                        + "（data/futuretinker/tinkering/tool_definitions/trident.json 没加载？）");
        List<String> names = ToolPartsHook.parts(definition).stream()
                .map(part -> ForgeRegistries.ITEMS.getKey(((IToolPart) part).asItem()).toString())
                .toList();
        helper.assertTrue(names.equals(EXPECTED_PARTS),
                "三叉戟的部件顺序不对。期望 " + EXPECTED_PARTS + "，实际 " + names
                        + "（顺序决定材料下标：0 头 / 1 套环 / 2、3 手柄）");
        helper.succeed();
    }

    /**
     * 4 部件跨过匠魂砧的门槛：{@code ToolBuildingRecipe#requiresAnvil()} 必须为真，
     * 而且这条配方真的在配方管理器里（不是只写在 JSON 里）。
     */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void buildingRecipeNeedsAnvil(GameTestHelper helper) {
        var recipe = helper.getLevel().getRecipeManager().byKey(FutureTinker.id("tools/building/trident"))
                .orElse(null);
        helper.assertTrue(recipe instanceof ToolBuildingRecipe,
                "三叉戟的装配配方没加载或类型不对：" + recipe);
        helper.assertTrue(((ToolBuildingRecipe) recipe).requiresAnvil(),
                "4 部件的三叉戟必须上匠魂砧，但 requiresAnvil() 返回 false（部件数没被算进去？）");
        helper.succeed();
    }

    /** 三叉戟头是 5 锭部件：部件台 cost 5，两种铸模的 item_cost 也是 5。 */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void headCostsFive(GameTestHelper helper) {
        var recipe = helper.getLevel().getRecipeManager().byKey(FutureTinker.id("tools/parts/builder/trident_head"))
                .orElse(null);
        helper.assertTrue(recipe instanceof IPartBuilderRecipe,
                "三叉戟头的部件台配方没加载：" + recipe);
        int cost = ((IPartBuilderRecipe) recipe).getCost();
        helper.assertTrue(cost == 5, "三叉戟头应该是 5 锭部件，实际 cost = " + cost);

        // 浇筑侧的 item_cost 没有公开访问器，直接读发布出去的 JSON（数据和数据之间也要一致）
        for (String path : List.of("tools/parts/casting/trident_head_gold_cast",
                "tools/parts/casting/trident_head_sand_cast",
                "tools/parts/casting/trident_head_composite")) {
            String json = readResource("data/futuretinker/recipes/" + path + ".json");
            helper.assertTrue(json != null, "铸模配方文件不存在：" + path);
            helper.assertTrue(json.replace(" ", "").contains("\"item_cost\":5"),
                    "铸模配方 " + path + " 的 item_cost 不是 5：" + json);
        }
        helper.succeed();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void recipesAreLoaded(GameTestHelper helper) {
        for (String path : EXPECTED_RECIPES) {
            ResourceLocation id = FutureTinker.id(path);
            helper.assertTrue(helper.getLevel().getRecipeManager().byKey(id).isPresent(),
                    "配方没有加载：" + id + "（data/futuretinker/recipes/" + path + ".json）");
        }
        helper.succeed();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void castsAreRegistered(GameTestHelper helper) {
        for (String id : EXPECTED_CASTS) {
            Item item = BuiltInRegistries.ITEM.getOptional(new ResourceLocation(id)).orElse(null);
            helper.assertTrue(item instanceof PartCastItem,
                    "三叉戟头铸模没注册：" + id + "（期望 PartCastItem，实际 " + item + "）");
        }
        helper.succeed();
    }

    /** 投掷能力来自匠魂的 {@code tconstruct:throwing} trait——没有它右键就只是普通使用。 */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void throwingTraitIsApplied(GameTestHelper helper) {
        ToolStack tool = ToolStack.from(TridentTestSupport.ironTrident());
        int level = tool.getModifiers().getLevel(new ModifierId("tconstruct:throwing"));
        helper.assertTrue(level >= 1,
                "三叉戟上没有 tconstruct:throwing trait（实际等级 " + level + "），投掷不会生效");
        helper.succeed();
    }

    /**
     * 头部材料决定攻速与发射初速度：铁走内置表（1.10 / 2.50），玛玉灵走另一组值（1.00 / 2.80）。
     * 这条断言既能抓住「统计没接上」，也能抓住「所有材料都被写死成同一组数」。
     */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void headStatsDriveAttackSpeedAndLaunch(GameTestHelper helper) {
        ToolStack iron = ToolStack.from(TridentTestSupport.ironTrident());
        float ironSpeed = TridentStats.attackSpeed(iron);
        float ironLaunch = TridentStats.launch(iron);
        helper.assertTrue(Math.abs(ironSpeed - 1.10F) < 0.01F,
                "铁头的攻速应该是 1.10，实际 " + ironSpeed);
        helper.assertTrue(Math.abs(ironLaunch - 2.50F) < 0.01F,
                "铁头的发射初速度应该是 2.50，实际 " + ironLaunch);

        ToolStack manyullyn = ToolStack.from(TridentTestSupport.trident(
                TridentTestSupport.material("tconstruct:manyullyn"),
                TridentTestSupport.material("tconstruct:iron"),
                TridentTestSupport.material("tconstruct:wood")));
        float manyullynLaunch = TridentStats.launch(manyullyn);
        helper.assertTrue(Math.abs(manyullynLaunch - 2.80F) < 0.01F,
                "玛玉灵头的发射初速度应该是 2.80，实际 " + manyullynLaunch
                        + "（说明头部统计没被读取，所有材料都掉到默认值了）");
        helper.assertTrue(Math.abs(TridentStats.attackSpeed(manyullyn) - 1.00F) < 0.01F,
                "玛玉灵头的攻速应该是 1.00，实际 " + TridentStats.attackSpeed(manyullyn));
        helper.succeed();
    }

    /**
     * 头部统计真的进了工具统计（不是只在 tooltip 里显示）：
     * 攻速统计 = 材料攻速，velocity 统计 = 初速度 / 2（匠魂投掷里速度 = 2 × charge × velocity）。
     */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void toolStatsCarryHeadSpeedAndLaunch(GameTestHelper helper) {
        ToolStack iron = ToolStack.from(TridentTestSupport.ironTrident());
        float speed = iron.getStats().get(ToolStats.ATTACK_SPEED);
        float velocity = iron.getStats().get(ToolStats.VELOCITY);
        helper.assertTrue(Math.abs(speed - 1.10F) < 0.01F,
                "铁三叉戟的攻击速度统计应该是 1.10，实际 " + speed + "（TridentHeadModule 没生效？）");
        helper.assertTrue(Math.abs(velocity - 1.25F) < 0.01F,
                "铁三叉戟的 velocity 统计应该是 2.50 / 2 = 1.25，实际 " + velocity);

        ToolStack manyullyn = ToolStack.from(TridentTestSupport.trident(
                TridentTestSupport.material("tconstruct:manyullyn"),
                TridentTestSupport.material("tconstruct:iron"),
                TridentTestSupport.material("tconstruct:wood")));
        float manyullynVelocity = manyullyn.getStats().get(ToolStats.VELOCITY);
        helper.assertTrue(Math.abs(manyullynVelocity - 1.40F) < 0.01F,
                "玛玉灵头的 velocity 应该是 2.80 / 2 = 1.40，实际 " + manyullynVelocity
                        + "；头部材料=" + manyullyn.getMaterials().get(0).getId()
                        + "，launchOf=" + TridentStats.launchOf(manyullyn.getMaterials().get(0).getVariant())
                        + "，stat=" + manyullyn.getStats().get(ToolStats.VELOCITY));
        helper.succeed();
    }

    /** 诊断：returning 这个 modifier 到底注册了没有，以及 ModifierNBT.Builder 会不会把它吃掉。 */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void returningModifierIsRegistered(GameTestHelper helper) {
        var id = new ModifierId(TridentTraits.RETURNING);
        var modifier = slimeknights.tconstruct.library.modifiers.ModifierManager.getValue(id);
        helper.assertTrue(modifier != null, "ModifierManager.getValue(returning) 返回 null");
        var builder = slimeknights.tconstruct.library.tools.nbt.ModifierNBT.builder();
        builder.add(id, 1);
        int level = builder.build().getLevel(id);
        helper.assertTrue(level == 1,
                "ModifierNBT.Builder 把 returning 吃掉了：level=" + level
                        + "，modifierId=" + modifier.getId() + "，EMPTY="
                        + slimeknights.tconstruct.library.modifiers.ModifierManager.EMPTY);
        helper.succeed();
    }

    /** 直接问匠魂的 trait 钩子：头部特性表确实会产出忠诚 I（绕开「建造时会不会被过滤」）。 */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void traitHookProducesReturning(GameTestHelper helper) {
        ToolDefinition definition = definition();
        var materials = slimeknights.tconstruct.library.tools.nbt.MaterialNBT.of(
                TridentTestSupport.material("tconstruct:enderslime"),
                TridentTestSupport.material("tconstruct:iron"),
                TridentTestSupport.material("tconstruct:wood"),
                TridentTestSupport.material("tconstruct:wood"));
        var traits = slimeknights.tconstruct.library.tools.definition.module.build.ToolTraitHook
                .getTraits(definition, materials);
        int level = traits.getLevel(new ModifierId(TridentTraits.RETURNING));
        var hooks = definition.getData().getHooks().getAllModules();
        helper.assertTrue(level == 1,
                "ToolTraitHook 没产出忠诚：等级 " + level + "，全部 traits="
                        + traits.serializeToNBT() + "，hooks=" + hooks.keySet());
        helper.succeed();
    }

    /** 材料自带特性只来自这张表：末影黏晶头天生忠诚 I，铁头没有。 */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void headMaterialCanGrantTraits(GameTestHelper helper) {
        ToolStack iron = ToolStack.from(TridentTestSupport.ironTrident());
        int ironReturning = iron.getModifiers().getLevel(new ModifierId(TridentTraits.RETURNING));
        helper.assertTrue(ironReturning == 0,
                "铁头不该自带忠诚，实际等级 " + ironReturning);

        ToolStack ender = ToolStack.from(TridentTestSupport.trident(
                TridentTestSupport.material("tconstruct:enderslime"),
                TridentTestSupport.material("tconstruct:iron"),
                TridentTestSupport.material("tconstruct:wood")));
        int enderReturning = ender.getModifiers().getLevel(new ModifierId(TridentTraits.RETURNING));
        helper.assertTrue(enderReturning == 1,
                "末影黏晶头应该自带忠诚 I，实际等级 " + enderReturning
                        + "；头部材料=" + ender.getMaterials().get(0).getId()
                        + "，配置表=" + FutureTinkerConfig.tridentHeadTraits()
                        + "，describe=" + TridentTraits.describe(ender.getMaterials().get(0).getId().toString()));
        helper.succeed();
    }

    /** 没声明统计、也不在内置表里的材料，必须回落到原版默认值（别把三叉戟做成材料一换就废）。 */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void unknownMaterialFallsBackToVanilla(GameTestHelper helper) {
        var classic = TridentStats.classicTable().keySet();
        String unknown = MaterialRegistry.getMaterials().stream()
                .map(material -> material.getIdentifier().toString())
                .filter(id -> !classic.contains(id))
                .findFirst().orElseThrow(() -> new IllegalStateException("找不到内置表之外的材料"));
        var material = TridentTestSupport.material(unknown);
        float speed = TridentStats.attackSpeedOf(material.getIdentifier());
        float launch = TridentStats.launchOf(material.getIdentifier());
        helper.assertTrue(Math.abs(speed - TridentHeadStats.DEFAULT_ATTACK_SPEED) < 0.01F,
                "不在内置表里的材料 " + unknown + " 的攻速应该回落到默认值 "
                        + TridentHeadStats.DEFAULT_ATTACK_SPEED + "，实际 " + speed);
        helper.assertTrue(Math.abs(launch - TridentHeadStats.DEFAULT_LAUNCH) < 0.01F,
                "不在内置表里的材料 " + unknown + " 的初速度应该回落到默认值 "
                        + TridentHeadStats.DEFAULT_LAUNCH + "，实际 " + launch);
        helper.succeed();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void tridentIsListedInTheEncyclopedia(GameTestHelper helper) {
        var tag = ItemTags.create(new ResourceLocation("tconstruct:modifiable/special"));
        helper.assertTrue(TridentContent.trident().builtInRegistryHolder().is(tag),
                "三叉戟不在 tconstruct:modifiable/special 里，匠魂百科的「特殊工具」章节就不会有它");
        String page = "assets/tconstruct/book/encyclopedia/en_us/tools/staff/futuretinker_trident.json";
        helper.assertTrue(TridentDataTests.class.getClassLoader().getResource(page) != null,
                "百科页面的文案文件不存在：" + page);
        helper.succeed();
    }

    private static String readResource(String path) {
        try (InputStream stream = TridentDataTests.class.getClassLoader().getResourceAsStream(path)) {
            return stream == null ? null : new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }
}
