// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.feature.survival;

import com.flt.carpetaddition.integration.carpet.FltSettings;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.StainedGlassPaneBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class SurvivalRules
{
	// 26.3 按装备槽给附魔的属性修饰符加后缀。只认深海探索者，不把其他水中移速加成算进来。
	private static final Identifier DEPTH_STRIDER_FEET = Identifier.withDefaultNamespace("enchantment.depth_strider/feet");

	public static boolean shouldCopyGrindstoneEnchantments(ItemStack source)
	{
		// 附魔书读取储存的附魔，工具读取自身附魔，与砂轮合并时使用的组件一致。
		return FltSettings.grindstoneEnchantmentDuplication
				&& !EnchantmentHelper.getEnchantmentsForCrafting(source).isEmpty();
	}

	public static boolean useWaterMovementInLava(LivingEntity entity)
	{
		return FltSettings.lavaStrider && entity instanceof Player && entity.isInLava()
				&& entity.getAttributes().hasModifier(Attributes.WATER_MOVEMENT_EFFICIENCY, DEPTH_STRIDER_FEET);
	}

	public static float glassMiningSpeed(float original, ItemStack stack, BlockState state)
	{
		String mode = FltSettings.missingToolsPlus;
		if ("#none".equals(mode) || !isGlass(state.getBlock()))
			return original;

		var tag = switch (mode)
		{
			case "pickaxe" -> ItemTags.PICKAXES;
			case "axe" -> ItemTags.AXES;
			case "shovel" -> ItemTags.SHOVELS;
			case "hoe" -> ItemTags.HOES;
			default -> null;
		};
		if (tag == null || !stack.is(tag))
			return original;

		var tool = stack.get(DataComponents.TOOL);
		if (tool != null)
		{
			// 有些工具的首条规则只限制掉落。取首个速度值，保留其他来源提供的更高速度。
			for (var rule : tool.rules())
			{
				var speed = rule.speed();
				if (speed.isPresent())
					return Math.max(original, speed.get());
			}
		}
		return original;
	}

	static boolean isGlass(Block block)
	{
		// 普通玻璃板和铁栏杆共用方块类，不能按基类或音效一并匹配。
		return block == Blocks.GLASS || block == Blocks.GLASS_PANE || block == Blocks.TINTED_GLASS
				|| block instanceof StainedGlassBlock || block instanceof StainedGlassPaneBlock;
	}

	public static ExplosionInteraction creeperInteraction(ExplosionInteraction original)
	{
		return FltSettings.noCreeperGrief && original == ExplosionInteraction.MOB ? ExplosionInteraction.NONE : original;
	}

	public static boolean canDrawWithoutArrows(ItemStack bow)
	{
		if (!FltSettings.infinityBowNoArrows || !bow.is(Items.BOW))
			return false;
		var enchantments = bow.getEnchantments();
		for (var enchantment : enchantments.keySet())
		{
			if (enchantment.is(Enchantments.INFINITY))
				return enchantments.getLevel(enchantment) > 0;
		}
		return false;
	}

	public static ItemStack bowProjectile(ItemStack selected, ItemStack bow)
	{
		// 蓄力期间可能换箭或关规则，松手时优先使用原版刚选出的弹药。
		if (!selected.isEmpty() || !canDrawWithoutArrows(bow))
			return selected;
		ItemStack arrow = new ItemStack(Items.ARROW);
		// 临时箭不进入背包。即使数据包改写了无限的弹药消耗，也不能回收这支箭。
		arrow.set(DataComponents.INTANGIBLE_PROJECTILE, Unit.INSTANCE);
		return arrow;
	}

	public static boolean canUseHand(ServerPlayer player, InteractionHand hand)
	{
		// 原版客户端预测无箭弓起手失败，会为同一次点击追加副手交互。
		if (!FltSettings.infinityBowNoArrows || hand != InteractionHand.OFF_HAND
				|| !player.isUsingItem() || player.getUsedItemHand() != InteractionHand.MAIN_HAND)
			return true;
		ItemStack bow = player.getUseItem();
		if (!canDrawWithoutArrows(bow) || !player.getProjectile(bow).isEmpty())
			return true;

		// 保持服务端物品不变，纠正客户端已预测的消耗。
		if (!player.getOffhandItem().isEmpty())
			player.connection.send(player.getInventory().createInventoryUpdatePacket(Inventory.SLOT_OFFHAND));
		return false;
	}
}
