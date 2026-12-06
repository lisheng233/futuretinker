package com.lisheng.futuretinker.gametest;

import com.google.common.collect.Multimap;
import com.lisheng.futuretinker.FutureTinker;
import com.lisheng.futuretinker.spear.SpearAttack;
import com.lisheng.futuretinker.spear.SpearContent;
import com.lisheng.futuretinker.spear.WoodenSpearItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;


/**
 * 复刻的 26.3 原版木矛（{@code futuretinker:wooden_spear}）的验收测试。
 *
 * <p>数值来源：26.3 的 {@code Items.WOODEN_SPEAR} +
 * {@code Item.Properties#spear(ToolMaterial.WOOD, 0.65F, ...)}。</p>
 */
@GameTestHolder(FutureTinker.MOD_ID)
public final class WoodenSpearTests {
    private WoodenSpearTests() {}

    private static ItemStack woodenSpear() {
        return new ItemStack(SpearContent.woodenSpear());
    }

    /** 每个测试用**新的** FakePlayer：共用一个会让属性修饰符重复叠加（Modifier is already applied）。 */
    private static Player freshPlayer(GameTestHelper helper) {
        Player player = new net.minecraftforge.common.util.FakePlayer(helper.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "wooden-spear-test"));
        BlockPos base = helper.absolutePos(new BlockPos(1, 1, 1));
        player.moveTo(base.getX() + 0.5D, base.getY() + 40.0D, base.getZ() + 0.5D, -90.0F, 0.0F);
        return player;
    }

    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void woodenSpearIsRegisteredWithVanillaDurability(GameTestHelper helper) {
        helper.assertTrue(SpearContent.woodenSpear() instanceof WoodenSpearItem,
                "futuretinker:wooden_spear 没有注册成 WoodenSpearItem");
        ItemStack stack = woodenSpear();
        helper.assertTrue(stack.getMaxDamage() == WoodenSpearItem.DURABILITY,
                "木矛耐久应该是 " + WoodenSpearItem.DURABILITY + "，实际 " + stack.getMaxDamage());
        helper.succeed();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void woodenSpearAttributesMatchVanilla(GameTestHelper helper) {
        Multimap<Attribute, AttributeModifier> modifiers =
                woodenSpear().getAttributeModifiers(EquipmentSlot.MAINHAND);

        boolean reach = modifiers.get(ForgeMod.ENTITY_REACH.get()).stream()
                .anyMatch(modifier -> Math.abs(modifier.getAmount() - WoodenSpearItem.REACH_BONUS) < 1.0E-6D
                        && modifier.getOperation() == AttributeModifier.Operation.ADDITION);
        helper.assertTrue(reach, "木矛没有给主手加 forge:entity_reach +1.5（原版 26.3 的 AttackRange 4.5）");

        double expectedSpeed = 1.0D / 0.65D - 4.0D;
        boolean speed = modifiers.get(Attributes.ATTACK_SPEED).stream()
                .anyMatch(modifier -> Math.abs(modifier.getAmount() - expectedSpeed) < 1.0E-4D
                        && modifier.getOperation() == AttributeModifier.Operation.ADDITION);
        helper.assertTrue(speed, "木矛攻击速度修饰符应该是 " + expectedSpeed
                + "（26.3：1/0.65 - 4），实际 " + modifiers.get(Attributes.ATTACK_SPEED));

        boolean damage = modifiers.get(Attributes.ATTACK_DAMAGE).isEmpty();
        helper.assertTrue(damage, "26.3 木矛的攻击伤害加成是 0，不该有 ATTACK_DAMAGE 修饰符：" 
                + modifiers.get(Attributes.ATTACK_DAMAGE));
        helper.succeed();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void woodenSpearRecipeExists(GameTestHelper helper) {
        ResourceLocation id = FutureTinker.id("wooden_spear");
        helper.assertTrue(helper.getLevel().getRecipeManager().byKey(id).isPresent(),
                "没有找到木矛配方 futuretinker:wooden_spear（26.3 是 2 木棍 + 1 木板）");
        helper.succeed();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void woodenSpearJabsInRangeOnly(GameTestHelper helper) {
        Player player = freshPlayer(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, woodenSpear());
        SpearTestSupport.forceFullCharge(player);

        Zombie far = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        far.setNoAi(true);
        far.moveTo(player.getX() + 5.0D, player.getY(), player.getZ(), 0.0F, 0.0F);
        float farHealth = far.getHealth();
        SpearAttack.sweep(player, null);
        helper.assertTrue(far.getHealth() >= farHealth, "5 格外的僵尸不该被木矛戳到（射程 4.5）");

        Zombie near = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        near.setNoAi(true);
        near.moveTo(player.getX() + 3.5D, player.getY(), player.getZ(), 0.0F, 0.0F);
        float nearHealth = near.getHealth();
        SpearAttack.sweep(player, null);
        helper.assertTrue(near.getHealth() < nearHealth, "3.5 格的僵尸应该被木矛戳到");
        helper.succeed();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = FutureTinker.MOD_ID, template = "empty3x3x3", required = true)
    public static void woodenSpearBehavesLikeSpearForBlockAndCrit(GameTestHelper helper) {
        Player player = freshPlayer(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, woodenSpear());
        BlockPos base = helper.absolutePos(new BlockPos(1, 1, 1));

        PlayerInteractEvent.LeftClickBlock click =
                new PlayerInteractEvent.LeftClickBlock(player, base, Direction.UP);
        SpearAttack.onLeftClickBlock(click);
        helper.assertTrue(click.getUseBlock() == Event.Result.DENY
                        && click.getUseItem() == Event.Result.DENY,
                "拿木矛左键方块没有改成戳刺（应该 DENY 掉挖方块）");

        Zombie target = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        target.moveTo(player.getX() + 3.0D, player.getY(), player.getZ(), 0.0F, 0.0F);
        CriticalHitEvent crit = new CriticalHitEvent(player, target, 1.5F, true);
        SpearAttack.onCritical(crit);
        helper.assertTrue(crit.getResult() == Event.Result.DENY, "拿木矛还会暴击：原版长矛不暴击");
        helper.succeed();
    }
}
