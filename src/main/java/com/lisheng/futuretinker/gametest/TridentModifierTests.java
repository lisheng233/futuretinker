package com.lisheng.futuretinker.gametest;

import com.lisheng.futuretinker.FutureTinker;
import com.lisheng.futuretinker.trident.TridentCompat;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.modifiers.ModifierManager;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

/**
 * 三叉戟的强化（M7.3）：激流配方在、注册成功、和忠诚/引雷不兼容（装配时直接报错）。
 *
 * <p>不兼容走的是激流自己的 {@code ValidateModifierHook}：匠魂在装配后会对结果工具跑
 * {@code tryValidate()}，所以「同时装两个」的配方会失败、不会吞材料。</p>
 */
@GameTestHolder(FutureTinker.MOD_ID)
public final class TridentModifierTests {
    private TridentModifierTests() {}

    private static final String RIPTIDE = "futuretinker:riptide";

    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void modifierRecipesAreLoaded(GameTestHelper helper) {
        for (String path : new String[] {
                "tools/modifiers/ability/riptide_level_1",
                "tools/modifiers/ability/riptide_level_2",
                "tools/modifiers/ability/riptide_level_3"}) {
            var id = FutureTinker.id(path);
            helper.assertTrue(helper.getLevel().getRecipeManager().byKey(id).isPresent(),
                    "强化配方没加载：" + id);
        }
        helper.succeed();
    }

    /**
     * 三级激流是**三条独立配方**（1 级能力槽、2/3 级升级槽），和匠魂「幸运」同一个写法。
     *
     * <p>之前用一条 {@code multilevel_modifier} 只放 2–3 级，实机只升到 1 级；这里直接读我们的
     * 配方 JSON，把等级和槽位钉死，防止再退回那个写法。</p>
     */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void riptideRecipesCoverAllThreeLevels(GameTestHelper helper) {
        String[][] expected = {
                {"riptide_level_1", "1", "abilities"},
                {"riptide_level_2", "2", "upgrades"},
                {"riptide_level_3", "3", "upgrades"},
        };
        for (String[] row : expected) {
            String path = "data/futuretinker/recipes/tools/modifiers/ability/" + row[0] + ".json";
            String json = TridentBookTests.resourceForTest(path);
            helper.assertTrue(json != null, "配方文件不存在：" + path);
            var root = com.google.gson.JsonParser.parseString(json).getAsJsonObject();
            helper.assertTrue(root.get("level").getAsInt() == Integer.parseInt(row[1]),
                    row[0] + " 的 level 应该是 " + row[1] + "，实际 " + root.get("level"));
            helper.assertTrue(root.getAsJsonObject("slots").has(row[2]),
                    row[0] + " 应该吃 " + row[2] + " 槽，实际 " + root.get("slots"));
            helper.assertTrue(root.get("result").getAsString().equals("futuretinker:riptide"),
                    row[0] + " 的结果强化不对：" + root.get("result"));
        }
        helper.succeed();
    }

    /** 激流真的注册进了匠魂的 modifier 注册表（不是只有 JSON 文件）。 */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void modifiersAreRegistered(GameTestHelper helper) {
        var modifier = ModifierManager.getValue(new ModifierId(RIPTIDE));
        helper.assertTrue(modifier != null && !modifier.getId().equals(ModifierManager.EMPTY),
                "激流没注册（实际 " + (modifier == null ? "null" : modifier.getId()) + "）");
        helper.succeed();
    }

    /** 只有激流时校验通过（能正常装）。 */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void riptideAloneValidates(GameTestHelper helper) {
        ToolStack tool = ToolStack.from(TridentTestSupport.ironTrident());
        tool.addModifier(new ModifierId(RIPTIDE), 1);
        Component error = tool.tryValidate();
        helper.assertTrue(error == null,
                "只有激流的三叉戟不该报错，实际：" + error);
        helper.succeed();
    }

    /** 激流 + 忠诚：装配校验必须报错（这样配方失败、不吞材料）。 */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void riptideConflictsWithReturning(GameTestHelper helper) {
        ToolStack tool = ToolStack.from(TridentTestSupport.ironTrident());
        tool.addModifier(TridentCompat.RETURNING, 1);
        tool.addModifier(new ModifierId(RIPTIDE), 1);
        Component error = tool.tryValidate();
        helper.assertTrue(error != null,
                "激流 + 忠诚应该报不兼容，实际 tryValidate 返回 null（会吞材料）");
        helper.succeed();
    }

    /** 激流 + 引雷：同样必须报错（两个方向都由激流自己的 validate 管）。 */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void riptideConflictsWithChanneling(GameTestHelper helper) {
        ToolStack tool = ToolStack.from(TridentTestSupport.ironTrident());
        tool.addModifier(new ModifierId(RIPTIDE), 1);
        tool.addModifier(TridentCompat.CHANNELING, 1);
        Component error = tool.tryValidate();
        helper.assertTrue(error != null,
                "激流 + 引雷应该报不兼容，实际 tryValidate 返回 null");
        helper.succeed();
    }

    /** 忠诚 + 引雷可以共存（原版里它们只和激流冲突）。 */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void returningAndChannelingCoexist(GameTestHelper helper) {
        ToolStack tool = ToolStack.from(TridentTestSupport.ironTrident());
        tool.addModifier(TridentCompat.RETURNING, 1);
        tool.addModifier(TridentCompat.CHANNELING, 1);
        Component error = tool.tryValidate();
        helper.assertTrue(error == null,
                "忠诚 + 引雷应该可以共存，实际报错：" + error);
        helper.succeed();
    }
}
