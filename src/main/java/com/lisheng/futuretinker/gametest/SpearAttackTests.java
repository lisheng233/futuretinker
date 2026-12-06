package com.lisheng.futuretinker.gametest;

import com.google.common.collect.Multimap;
import com.lisheng.futuretinker.FutureTinker;
import com.lisheng.futuretinker.spear.SpearAttack;
import com.lisheng.futuretinker.spear.SpearCharge;
import com.lisheng.futuretinker.spear.SpearItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * 长矛的「戳刺」规矩：触及、最短距离、满蓄力、不暴击、不挖方块、多目标、0.125 碰撞箱放大。
 *
 * <p>都用 40 格高空做战场：GameTest 的结构紧挨着，不抬高的话扫描会打到隔壁测试的实体。</p>
 */
@GameTestHolder(FutureTinker.MOD_ID)
public final class SpearAttackTests {
    private SpearAttackTests() {}

    private static Player highPlayer(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        player.setPos(player.getX(), player.getY() + 40.0D, player.getZ());
        return player;
    }

    private static Wolf wolfAt(Player player, double distance, GameTestHelper helper) {
        Wolf wolf = helper.spawn(EntityType.WOLF, new BlockPos(1, 1, 1));
        wolf.moveTo(player.getX() + distance, player.getY(), player.getZ(), 0.0F, 0.0F);
        return wolf;
    }

    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void reachBonusIsOnMainHand(GameTestHelper helper) {
        ItemStack spear = SpearTestSupport.ironSpear();
        Multimap<Attribute, AttributeModifier> modifiers = spear.getAttributeModifiers(EquipmentSlot.MAINHAND);
        boolean found = modifiers.get(ForgeMod.ENTITY_REACH.get()).stream()
                .anyMatch(modifier -> modifier.getAmount() == SpearItem.REACH_BONUS
                        && modifier.getOperation() == AttributeModifier.Operation.ADDITION);
        helper.assertTrue(found,
                "长矛没有给主手加 forge:entity_reach +" + SpearItem.REACH_BONUS
                        + "，触及还是原版 3 格（实际修饰符：" + modifiers + "）");
        helper.succeed();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void jabNeedsFullChargeAndMinRange(GameTestHelper helper) {
        Player player = highPlayer(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, SpearTestSupport.ironSpear());
        player.resetAttackStrengthTicker();
        Wolf far = wolfAt(player, 3.0D, helper);

        AttackEntityEvent notCharged = new AttackEntityEvent(player, far);
        SpearAttack.onAttack(notCharged);
        helper.assertTrue(notCharged.isCanceled(),
                "没满蓄力也戳出去了：原版长矛必须等攻击冷却 100% 才能攻击");

        SpearTestSupport.forceFullCharge(player);
        AttackEntityEvent charged = new AttackEntityEvent(player, far);
        SpearAttack.onAttack(charged);
        helper.assertTrue(!charged.isCanceled(),
                "满蓄力 + 3 格距离，戳刺被错误取消（min range 是 " + SpearAttack.MIN_JAB_RANGE + "）");

        Wolf close = wolfAt(player, 1.0D, helper);
        AttackEntityEvent tooClose = new AttackEntityEvent(player, close);
        SpearAttack.onAttack(tooClose);
        helper.assertTrue(tooClose.isCanceled(),
                "距离 1 格还能戳：原版长矛 2 格内打不到");
        helper.succeed();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void criticalHitIsDenied(GameTestHelper helper) {
        Player player = highPlayer(helper);
        Wolf wolf = wolfAt(player, 3.0D, helper);

        player.setItemInHand(InteractionHand.MAIN_HAND, SpearTestSupport.ironSpear());
        CriticalHitEvent withSpear = new CriticalHitEvent(player, wolf, 1.5F, true);
        SpearAttack.onCritical(withSpear);
        helper.assertTrue(withSpear.getResult() == Event.Result.DENY,
                "拿着长矛仍然暴击：原版长矛不会暴击（应该把事件结果设成 DENY）");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        CriticalHitEvent withFist = new CriticalHitEvent(player, wolf, 1.5F, true);
        SpearAttack.onCritical(withFist);
        helper.assertTrue(withFist.getResult() == Event.Result.DEFAULT,
                "空手时也被我们的暴击拦截改了结果，影响面太大");
        helper.succeed();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void spearDoesNotMineBlocks(GameTestHelper helper) {
        Player player = highPlayer(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, SpearTestSupport.ironSpear());
        BlockPos pos = helper.absolutePos(new BlockPos(0, 0, 0));

        PlayerInteractEvent.LeftClickBlock event =
                new PlayerInteractEvent.LeftClickBlock(player, pos, Direction.UP);
        SpearAttack.onLeftClickBlock(event);
        helper.assertTrue(event.getUseBlock() == Event.Result.DENY && event.getUseItem() == Event.Result.DENY,
                "拿着长矛左键方块还能挖：原版长矛对块也是戳刺，不破坏方块");
        helper.succeed();
    }

    /**
     * 热读：直接改 TOML 文件后，{@code spearAnim} 必须读到新值。
     *
     * <p>这条测的就是「Configured 里改完保存、动画立刻生效」：不依赖 Forge 是否在客户端
     * 渲染线程上重载了 common 配置。</p>
     */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void spearAnimationHotReloadsFromFile(GameTestHelper helper) {
        java.nio.file.Path file = net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get()
                .resolve("futuretinker-common.toml");
        helper.assertTrue(java.nio.file.Files.isRegularFile(file), "测试前提：配置文件不存在 " + file);
        String original;
        try {
            original = java.nio.file.Files.readString(file, java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            helper.fail("读配置失败: " + e);
            return;
        }
        String changed = original.replaceFirst("(?m)^(\\s*idle_x_rot\\s*=\\s*)-?[0-9.]+", "$1" + 33.5D);
        helper.assertTrue(!changed.equals(original), "测试前提：文件里没找到 idle_x_rot 这一行");
        try {
            java.nio.file.Files.writeString(file, changed, java.nio.charset.StandardCharsets.UTF_8);
            com.lisheng.futuretinker.config.FutureTinkerConfig.invalidateSpearAnimFileCacheForTest();
            double actual = com.lisheng.futuretinker.config.FutureTinkerConfig.spearAnim("arm.idle_x_rot");
            helper.assertTrue(Math.abs(actual - 33.5D) < 1.0E-6D,
                    "改文件后 arm.idle_x_rot 应该是 33.5，实际读到 " + actual + "（热读没生效？）");
        } catch (java.io.IOException e) {
            helper.fail("写配置失败: " + e);
            return;
        } finally {
            try {
                java.nio.file.Files.writeString(file, original, java.nio.charset.StandardCharsets.UTF_8);
            } catch (java.io.IOException ignored) {
                // 恢复失败会让后面的测试读到 33.5，交给 readability 测试去暴露
            }
            com.lisheng.futuretinker.config.FutureTinkerConfig.invalidateSpearAnimFileCacheForTest();
        }
        helper.succeed();
    }

    /**
     * 配置真的被读到了：键名写错时 {@code spearAnim} 会静默返回 0，动画看起来就像「没动/乱掉」。
     * 这里钉死几条当前默认值，防止键名和读取端再次脱节。
     */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void spearAnimationConfigIsReadable(GameTestHelper helper) {
        record Expectation(String key, double value) {}
        Expectation[] expected = {
                new Expectation("arm.idle_x_rot", 15.0D),
                new Expectation("arm.attack_x_rot_delta", -45.0D),
                new Expectation("first_person.use.x_raise", -90.0D),
                new Expectation("first_person.use.yaw", 0.0D),
                new Expectation("first_person.attack.side", 0.5D),
                new Expectation("first_person.attack.push", 0.6D),
                new Expectation("third_person.use.forward", 0.38D),
                new Expectation("third_person.use.x_raise", 150.0D),
                new Expectation("third_person.use.pivot_z", -0.5D),
                new Expectation("third_person.attack.x_rot", 10.0D),
                new Expectation("third_person.attack.tx", -0.2D),
                new Expectation("third_person.attack.ty", 0.5D),
                new Expectation("third_person.attack.tz", 0.0D),
                new Expectation("jab.reach", 4.5D),
        };
        for (Expectation expectation : expected) {
            double actual = com.lisheng.futuretinker.config.FutureTinkerConfig.spearAnim(expectation.key());
            helper.assertTrue(Math.abs(actual - expectation.value()) < 1.0E-6D,
                    "配置 " + expectation.key() + " 应该是 " + expectation.value()
                            + "，实际读到 " + actual + "（键名或读取端不匹配？）");
        }
        helper.succeed();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void sweepHitsEveryTargetInFront(GameTestHelper helper) {
        Player player = highPlayer(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, SpearTestSupport.ironSpear());
        SpearTestSupport.forceFullCharge(player);
        player.setYRot(-90.0F);
        player.setXRot(0.0F);

        Zombie near = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        Zombie far = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        near.moveTo(player.getX() + 2.5D, player.getY(), player.getZ(), 0.0F, 0.0F);
        far.moveTo(player.getX() + 3.5D, player.getY(), player.getZ(), 0.0F, 0.0F);

        float nearHealth = near.getHealth();
        float farHealth = far.getHealth();
        SpearAttack.sweep(player, null);

        helper.assertTrue(near.getHealth() < nearHealth && far.getHealth() < farHealth,
                "一次戳刺没有同时打到前方两个目标（原版长矛可以命中多个目标）：近 "
                        + nearHealth + "->" + near.getHealth() + "，远 " + farHealth + "->" + far.getHealth());
        helper.succeed();
    }

    /** 戳刺射程必须封顶在 4.5 格（创造 6.5）：站在 5 格外的僵尸不能被扫到。 */
    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void jabReachIsCappedAtFourPointFive(GameTestHelper helper) {
        // makeMockPlayer 是创造模式（触及 6.5），这里要测生存的 4.5，所以用 FakePlayer
        Player player = net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(helper.getLevel());
        BlockPos base = helper.absolutePos(new BlockPos(1, 1, 1));
        player.moveTo(base.getX() + 0.5D, base.getY() + 40.0D, base.getZ() + 0.5D, -90.0F, 0.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, SpearTestSupport.ironSpear());
        SpearTestSupport.forceFullCharge(player);
        player.setYRot(-90.0F);
        player.setXRot(0.0F);

        Zombie far = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        far.setNoAi(true);
        far.moveTo(player.getX() + 5.0D, player.getY(), player.getZ(), 0.0F, 0.0F);
        float health = far.getHealth();
        SpearAttack.sweep(player, null);
        helper.assertTrue(far.getHealth() >= health,
                "5 格外的僵尸不该被戳到（射程上限 " + SpearCharge.MAX_REACH + " 格）");

        Zombie near = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        near.setNoAi(true);
        near.moveTo(player.getX() + 4.0D, player.getY(), player.getZ(), 0.0F, 0.0F);
        float nearHealth = near.getHealth();
        SpearAttack.sweep(player, null);
        helper.assertTrue(near.getHealth() < nearHealth,
                "4 格内的僵尸应该被戳到（射程上限 " + SpearCharge.MAX_REACH + " 格）");
        helper.succeed();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void hitboxMarginMakesNearMissesHit(GameTestHelper helper) {
        Player player = highPlayer(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, SpearTestSupport.ironSpear());
        SpearTestSupport.forceFullCharge(player);
        player.setYRot(-90.0F);
        player.setXRot(0.0F);

        // 僵尸碰撞箱半宽 0.3；把它偏到 0.36：射线擦不到真实碰撞箱，但放大 0.125 后能擦到
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        zombie.moveTo(player.getX() + 3.0D, player.getY(), player.getZ() + 0.36D, 0.0F, 0.0F);

        AABB realBox = zombie.getBoundingBox();
        var rawHit = realBox.clip(player.getEyePosition(),
                player.getEyePosition().add(player.getLookAngle().scale(4.5D)));
        helper.assertTrue(rawHit.isEmpty(),
                "测试前提不成立：不放大碰撞箱时射线本来就打中了（目标没偏够）");

        float health = zombie.getHealth();
        SpearAttack.sweep(player, null);
        helper.assertTrue(zombie.getHealth() < health,
                "擦边 0.06 格没打中：原版长矛给目标碰撞箱放大 " + SpearAttack.HITBOX_MARGIN + " 格");
        helper.succeed();
    }
}
