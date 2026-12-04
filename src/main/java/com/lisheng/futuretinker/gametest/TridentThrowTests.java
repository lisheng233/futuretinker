package com.lisheng.futuretinker.gametest;

import com.lisheng.futuretinker.FutureTinker;
import com.lisheng.futuretinker.trident.TridentContent;
import com.lisheng.futuretinker.trident.TridentRiptideModule;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.tools.entity.ThrownTool;

/**
 * 三叉戟的投掷与激流（M7.2 / M7.3 的端到端部分）。
 *
 * <p>这里真的走一遍物品的 {@code use → releaseUsing} 流程，而不是只看 trait：
 * 投掷必须生成匠魂的 {@link ThrownTool}、手里那把三叉戟要离手；
 * 激流在旱地不接管右键（让给投掷），发射公式单独验证。</p>
 */
@GameTestHolder(FutureTinker.MOD_ID)
public final class TridentThrowTests {
    private TridentThrowTests() {}

    private static final int FULL_USE = 72000;

    /** 按住 20 tick 后松手：应当生成 ThrownTool，并且手里那把三叉戟被拿走。 */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void throwingSpawnsThrownTool(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer();
        ItemStack trident = TridentTestSupport.ironTrident();
        player.setItemInHand(InteractionHand.MAIN_HAND, trident);

        InteractionResultHolder<ItemStack> use = player.getMainHandItem().use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(use.getResult().consumesAction(),
                "按住右键应该开始蓄力（结果是 " + use.getResult() + "）");

        player.getMainHandItem().releaseUsing(level, player, FULL_USE - 20);

        AABB box = player.getBoundingBox().inflate(4.0D);
        var thrown = level.getEntitiesOfClass(ThrownTool.class, box);
        helper.assertTrue(!thrown.isEmpty(),
                "松手后没有生成 ThrownTool（周围实体 " + level.getEntitiesOfClass(ThrownTool.class, box) + "）");
        helper.assertTrue(player.getMainHandItem().isEmpty(),
                "投掷后手里那把三叉戟应该离手，实际还是 " + player.getMainHandItem());

        ThrownTool entity = thrown.get(0);
        helper.assertTrue(!entity.getDisplayTool().isEmpty(),
                "投出去的三叉戟实体没有携带工具栈");
        helper.assertTrue(entity.getDisplayTool().is(TridentContent.trident()),
                "投出去的东西不是三叉戟：" + entity.getDisplayTool());
        helper.succeed();
    }

    /**
     * 原版行为：装了激流的三叉戟**不能投掷**，旱地上右键没有反应。
     *
     * <p>匠魂的交互分发是 FirstMerger：只有 {@code consumesAction()} 的结果才会中断后续模块，
     * 所以这里必须是 CONSUME 而不是 PASS——PASS 会让投掷模块照常把三叉戟扔出去。</p>
     */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void riptideBlocksThrowingOnDryLand(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer();
        ItemStack trident = TridentTestSupport.ironTrident();
        ToolStack tool = ToolStack.from(trident);
        tool.addModifier(new ModifierId("futuretinker:riptide"), 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, trident);
        // 同一批测试可能共用区域，先数一下已有的投掷物，避免把上一个测试留下的当成本次结果
        AABB box = player.getBoundingBox().inflate(4.0D);
        int thrownBefore = level.getEntitiesOfClass(ThrownTool.class, box).size();

        var use = trident.use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(use.getResult() == net.minecraft.world.InteractionResult.FAIL,
                "旱地上带激流的三叉戟应该在 use() 里就被拒掉（FAIL），实际 " + use.getResult());
        helper.assertTrue(!player.isUsingItem(),
                "旱地上带激流的三叉戟不该开始蓄力（会变成投掷）");
        int thrownAfter = level.getEntitiesOfClass(ThrownTool.class, box).size();
        helper.assertTrue(thrownAfter == thrownBefore,
                "旱地上带激流的三叉戟不该被扔出去（投掷物 " + thrownBefore + " -> " + thrownAfter + "）");
        helper.succeed();
    }

    /**
     * 激流的发射公式：1 级 1.5 格/tick、3 级 3.0 格/tick，扣 1 点耐久、20 tick 冷却。
     *
     * <p>GameTest 里没有可用的水中右键流程（mock 玩家的 isInWater 不会被流体更新），
     * 所以这里直接调行为模块的 {@link TridentRiptideModule#launch}，验证真正推人的那段。</p>
     */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void riptideLaunchPushesThePlayer(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // makeMockPlayer 是创造模式，创造模式不消耗耐久（ModifierUtil.consumesResources）；
        // 这里改用 Forge 的 FakePlayer（生存向：不 instabuild，冷却/耐久都真的走）
        Player player = net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(level);
        player.setItemInHand(InteractionHand.MAIN_HAND, TridentTestSupport.ironTrident());
        ToolStack tool = ToolStack.from(player.getMainHandItem());
        tool.addModifier(new ModifierId("futuretinker:riptide"), 3);
        int damageBefore = tool.getDamage();

        player.setDeltaMovement(0.0D, 0.0D, 0.0D);
        player.setYRot(0.0F);
        player.setXRot(0.0F);
        TridentRiptideModule.launch(player, 3, tool);

        double speed = player.getDeltaMovement().length();
        helper.assertTrue(speed >= 2.5D,
                "3 级激流应该至少推到 2.5 格/tick（原版 3.0），实际 " + speed);
        helper.assertTrue(player.isAutoSpinAttack(),
                "激流应该进入旋转攻击（原版的表现：动作 + 路径伤害），实际 isAutoSpinAttack=false");
        helper.assertFalse(player.getCooldowns().isOnCooldown(tool.getItem()),
                "原版激流没有冷却，这里却上了冷却");
        int damageAfter = tool.getDamage();
        helper.assertTrue(damageAfter == damageBefore + 1,
                "激流发射应该扣 1 点耐久（损伤 " + damageBefore + " -> " + damageAfter
                        + "，创造模式 " + player.isCreative() + "）");
        helper.succeed();
    }
}
