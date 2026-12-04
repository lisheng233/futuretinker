package com.lisheng.futuretinker.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.lisheng.futuretinker.FutureTinker;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

/**
 * 三叉戟的百科与装配界面（用户反馈的三件事：
 * 头部材料特性对不上、大百科里没有激流、工匠砧合成错位）。
 *
 * <ul>
 *   <li>头部材料特性：紫水晶青铜头造出来的三叉戟必须带「引雷 I」，
 *       同时部件 tooltip 也要能显示这条（见 {@code TridentHeadItem}）；</li>
 *   <li>大百科：激流要挂进对应的 modifiers tag，并且页面文件存在（页面是按
 *       {@code <namespace>_<path>.json} 找的）；</li>
 *   <li>工匠砧：站台布局必须有 4 个输入槽，坐标落在匠魂的布局坐标系里
 *       （0..90 / 0..66，抄的是 cleaver 那套四部件布局）。</li>
 * </ul>
 */
@GameTestHolder(FutureTinker.MOD_ID)
public final class TridentBookTests {
    private TridentBookTests() {}

    static String resourceForTest(String path) {
        return resource(path);
    }

    private static String resource(String path) {
        try (InputStream stream = TridentBookTests.class.getClassLoader().getResourceAsStream(path)) {
            return stream == null ? null : new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }

    /** 紫水晶青铜头造出来的三叉戟必须带引雷 I（头部特性表真的生效）。 */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void amethystBronzeHeadGrantsChanneling(GameTestHelper helper) {
        ToolStack tool = ToolStack.from(TridentTestSupport.trident(
                TridentTestSupport.material("tconstruct:amethyst_bronze"),
                TridentTestSupport.material("tconstruct:iron"),
                TridentTestSupport.material("tconstruct:wood")));
        int level = tool.getModifiers().getLevel(new ModifierId("tconstruct:channeling"));
        helper.assertTrue(level == 1,
                "紫水晶青铜头的三叉戟应该自带引雷 I，实际等级 " + level
                        + "；头部材料=" + tool.getMaterials().get(0).getId()
                        + "，表里配的=" + com.lisheng.futuretinker.trident.TridentTraits
                                .describe(tool.getMaterials().get(0).getId().toString()));
        helper.succeed();
    }

    /** 激流要挂进大百科的 tag，并且页面文案文件都在（中英各一份）。 */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void encyclopediaListsRiptide(GameTestHelper helper) {
        checkTag(helper, "abilities/interaction", "futuretinker:riptide");

        for (String page : new String[] {
                "assets/tconstruct/book/encyclopedia/zh_cn/abilities/interact/futuretinker_riptide.json",
                "assets/tconstruct/book/encyclopedia/en_us/abilities/interact/futuretinker_riptide.json"}) {
            String json = resource(page);
            helper.assertTrue(json != null, "百科页面不存在：" + page);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            String id = root.has("modifier_id") ? root.get("modifier_id").getAsString() : "";
            helper.assertTrue(id.startsWith("futuretinker:"),
                    page + " 的 modifier_id 不对：" + id);
        }
        helper.succeed();
    }

    /**
     * 强化 tag 的合并结果在运行时不好取（匠魂的 modifier 注册表不在 GameTest 的 registryAccess 里），
     * 但「我们的数据包有没有把条目写进这个 tag」可以直接验证：把同名资源**全部**列出来
     * （匠魂 jar 一份、本模组一份），只要其中一份带我们的条目就说明合并后会生效。
     */
    private static void checkTag(GameTestHelper helper, String tagPath, String entry) {
        var path = "data/tconstruct/tinkering/tags/modifiers/" + tagPath + ".json";
        try {
            var urls = TridentBookTests.class.getClassLoader().getResources(path);
            boolean found = false;
            while (urls.hasMoreElements() && !found) {
                var url = urls.nextElement();
                String json;
                try (InputStream stream = url.openStream()) {
                    json = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
                }
                JsonArray values = JsonParser.parseString(json).getAsJsonObject().getAsJsonArray("values");
                if (values == null) {
                    continue;
                }
                for (var value : values) {
                    if (entry.equals(value.getAsString())) {
                        found = true;
                        break;
                    }
                }
            }
            helper.assertTrue(found, "没有任何数据包把 " + entry + " 写进 tag " + path
                    + "（大百科不会生成这一页）");
        } catch (IOException e) {
            helper.assertTrue(false, "读 tag 资源失败：" + e);
        }
    }

    /**
     * 物品模型必须是**UTF-8 的合法 JSON**，并且三张 layer 贴图都在。
     *
     * <p>踩过：用 PowerShell 的 {@code >} 重定向写 JSON，结果是 UTF-16LE + BOM，资源包读不了，
     * 三叉戟在物品栏直接变成紫黑方块，但 Gradle 构建一点不报错。</p>
     */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void tridentModelIsValidUtf8(GameTestHelper helper) {
        String path = "assets/futuretinker/models/item/trident.json";
        String json = resource(path);
        helper.assertTrue(json != null, "物品模型不存在：" + path);
        var root = JsonParser.parseString(json).getAsJsonObject();
        var textures = root.getAsJsonObject("textures");
        helper.assertTrue(textures != null, "物品模型没有 textures");
        for (String layer : new String[] {"layer0", "layer1", "layer2"}) {
            helper.assertTrue(textures.has(layer), "物品模型缺少 " + layer);
            String tex = textures.get(layer).getAsString();
            String expected = "assets/futuretinker/textures/" + tex.substring("futuretinker:".length()) + ".png";
            helper.assertTrue(resource(expected) != null, "贴图不存在：" + expected);
        }
        helper.succeed();
    }

    /** 工匠砧布局：4 个输入槽，坐标在匠魂布局坐标系里，且四个槽位置不重复。 */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void stationLayoutFitsTheAnvil(GameTestHelper helper) {
        String json = resource("data/futuretinker/tinkering/station_layouts/trident.json");
        helper.assertTrue(json != null, "站台布局文件不存在：station_layouts/trident.json");
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        JsonArray slots = root.getAsJsonArray("input_slots");
        helper.assertTrue(slots != null && slots.size() == 4,
                "四部件三叉戟的布局应该有 4 个输入槽，实际 " + (slots == null ? 0 : slots.size()));
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (var element : slots) {
            JsonObject slot = element.getAsJsonObject();
            int x = slot.get("x").getAsInt();
            int y = slot.get("y").getAsInt();
            helper.assertTrue(x >= 0 && x <= 90 && y >= 0 && y <= 66,
                    "槽位坐标超出匠魂布局坐标系：" + x + "," + y);
            helper.assertTrue(seen.add(x + "," + y),
                    "两个槽位重叠在 " + x + "," + y + "（会画在一起）");
        }
        helper.succeed();
    }
}
