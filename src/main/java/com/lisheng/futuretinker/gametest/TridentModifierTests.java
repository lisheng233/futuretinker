package com.lisheng.futuretinker.gametest;

import com.lisheng.futuretinker.FutureTinker;
import com.lisheng.futuretinker.trident.TridentCombat;
import com.lisheng.futuretinker.trident.TridentCompat;
import net.minecraft.world.entity.MobType;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.modifiers.ModifierManager;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

/**
 * 三叉戟的强化（M7.3）：激流/穿刺的配方在、激流与忠诚/引雷双向不兼容、忠诚与引雷可共存、
 * 穿刺只对水生生物加伤。
 */
@GameTestHolder(FutureTinker.MOD_ID)
public final class TridentModifierTests {
    private TridentModifierTests() {}

    private static final String RIPTIDE = "futuretinker:riptide";
    private static final String IMPALING = "futuretinker:impaling";

    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void modifierRecipesAreLoaded(GameTestHelper helper) {
        for (String path : new String[] {
                "tools/modifiers/ability/riptide_level_1",
                "tools/modifiers/ability/riptide_levels_2_3",
                "tools/modifiers/upgrade/impaling"}) {
            var id = FutureTinker.id(path);
            helper.assertTrue(helper.getLevel().getRecipeManager().byKey(id).isPresent(),
                    "强化配方没加载：" + id);
        }
        helper.succeed();
    }

    /** 两个新强化真的注册进了匠魂的 modifier 注册表（不是只有 JSON 文件）。 */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void modifiersAreRegistered(GameTestHelper helper) {
        for (String id : new String[] {RIPTIDE, IMPALING}) {
            var modifier = ModifierManager.getValue(new ModifierId(id));
            helper.assertTrue(modifier != null && !modifier.getId().equals(ModifierManager.EMPTY),
                    "强化没注册：" + id + "（实际 " + (modifier == null ? "null" : modifier.getId()) + "）");
        }
        helper.succeed();
    }

    /** 有激流时加不上忠诚/引雷（双向拦截的一半）。 */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void riptideBlocksReturningAndChanneling(GameTestHelper helper) {
        ToolStack tool = ToolStack.from(TridentTestSupport.ironTrident());
        tool.addModifier(new ModifierId(RIPTIDE), 1);
        helper.assertTrue(tool.getModifiers().getLevel(new ModifierId(RIPTIDE)) == 1,
                "激流没装上，后面的拦截判定就没意义了");

        tool.addModifier(TridentCompat.RETURNING, 1);
        helper.assertTrue(tool.getModifiers().getLevel(TridentCompat.RETURNING) == 0,
                "带激流的三叉戟不该能装忠诚（原版附魔冲突），实际等级 "
                        + tool.getModifiers().getLevel(TridentCompat.RETURNING));

        tool.addModifier(TridentCompat.CHANNELING, 1);
        helper.assertTrue(tool.getModifiers().getLevel(TridentCompat.CHANNELING) == 0,
                "带激流的三叉戟不该能装引雷（原版附魔冲突），实际等级 "
                        + tool.getModifiers().getLevel(TridentCompat.CHANNELING));
        helper.succeed();
    }

    /** 有忠诚/引雷时加不上激流（双向拦截的另一半）。 */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void returningBlocksRiptide(GameTestHelper helper) {
        ToolStack tool = ToolStack.from(TridentTestSupport.ironTrident());
        tool.addModifier(TridentCompat.RETURNING, 1);
        helper.assertTrue(tool.getModifiers().getLevel(TridentCompat.RETURNING) == 1,
                "忠诚没装上，后面的拦截判定就没意义了");
        tool.addModifier(new ModifierId(RIPTIDE), 1);
        helper.assertTrue(tool.getModifiers().getLevel(new ModifierId(RIPTIDE)) == 0,
                "带忠诚的三叉戟不该能装激流，实际等级 "
                        + tool.getModifiers().getLevel(new ModifierId(RIPTIDE)));

        ToolStack tool2 = ToolStack.from(TridentTestSupport.ironTrident());
        tool2.addModifier(TridentCompat.CHANNELING, 1);
        tool2.addModifier(new ModifierId(RIPTIDE), 1);
        helper.assertTrue(tool2.getModifiers().getLevel(new ModifierId(RIPTIDE)) == 0,
                "带引雷的三叉戟不该能装激流");
        helper.succeed();
    }

    /** 忠诚 + 引雷可以共存（原版里它们只和激流冲突）。 */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void returningAndChannelingCoexist(GameTestHelper helper) {
        ToolStack tool = ToolStack.from(TridentTestSupport.ironTrident());
        tool.addModifier(TridentCompat.RETURNING, 1);
        tool.addModifier(TridentCompat.CHANNELING, 1);
        helper.assertTrue(tool.getModifiers().getLevel(TridentCompat.RETURNING) == 1,
                "忠诚不该被引雷拦掉");
        helper.assertTrue(tool.getModifiers().getLevel(TridentCompat.CHANNELING) == 1,
                "引雷不该被忠诚拦掉");
        helper.succeed();
    }

    /** 穿刺只对水生生物加伤，每级 2.5 点。 */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void impalingOnlyHitsAquatic(GameTestHelper helper) {
        float aquatic = TridentCombat.impalingBonus(MobType.WATER, 2);
        float undead = TridentCombat.impalingBonus(MobType.UNDEAD, 2);
        helper.assertTrue(Math.abs(aquatic - 5.0F) < 0.01F,
                "2 级穿刺对水生生物应该 +5.0，实际 +" + aquatic);
        helper.assertTrue(undead == 0.0F,
                "穿刺不该对亡灵加伤，实际 +" + undead);
        helper.assertTrue(TridentCombat.impalingBonus(MobType.WATER, 0) == 0.0F,
                "0 级穿刺不应该加伤");
        helper.succeed();
    }
}
