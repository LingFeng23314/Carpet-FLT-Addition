// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.feature.survival;

import com.flt.carpetaddition.integration.carpet.FltSettings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

public interface MinecartLeash extends Leashable
{
	InteractionResult flt$interactLeash(Player player, InteractionHand hand, Vec3 hit);

	@Override
	default boolean canBeLeashed()
	{
		// 等待原版按 UUID 或栅栏位置恢复时，不能让新绳子覆盖旧关系。
		LeashData data = getLeashData();
		return FltSettings.leashableMinecarts && (data == null || data.delayedLeashInfo == null);
	}

	default boolean flt$shouldHandleLeash(Player player, InteractionHand hand)
	{
		// 关闭后不再新拴。原持有人及剪刀仍可解开现有关系。
		return canBeLeashed() || getLeashHolder() == player || player.getItemInHand(hand).is(Items.SHEARS);
	}

	default void flt$releaseOnDestroy(ServerLevel level)
	{
		boolean drops = level.getGameRules().get(GameRules.ENTITY_DROPS);
		if (isLeashed())
		{
			if (drops)
				dropLeash();
			else
				removeLeash();
		}
		else if (getLeashData().delayedLeashInfo != null)
		{
			// 原版 dropLeash 只处理已找到持有人的关系。待恢复的矿车被销毁也只能返还一次。
			setLeashData(null);
			if (drops)
				((AbstractMinecart) this).spawnAtLocation(level, Items.LEAD);
		}
	}
}
