// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.feature.survival;

import com.flt.carpetaddition.integration.carpet.FltSettings;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level.ExplosionInteraction;

public final class SurvivalRules
{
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
