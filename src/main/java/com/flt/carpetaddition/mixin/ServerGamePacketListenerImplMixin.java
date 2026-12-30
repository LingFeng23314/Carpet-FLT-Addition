// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.mixin;

import com.flt.carpetaddition.feature.command.CommandFeedback;
import com.flt.carpetaddition.feature.survival.SurvivalRules;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerGamePacketListenerImpl.class)
abstract class ServerGamePacketListenerImplMixin
{
	@Shadow public ServerPlayer player;

	// 经原版权限和规则键校验后，只跳过锁定的那一项及其广播。同包其他设置继续处理。
	@WrapWithCondition(method = "handleSetGameRule", allow = 1, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;setGameRuleValue(Lnet/minecraft/world/level/gamerules/GameRules;Lnet/minecraft/world/level/gamerules/GameRule;Ljava/lang/String;)V"))
	private boolean flt$allowGameRuleChange(ServerGamePacketListenerImpl listener, GameRules rules, GameRule<?> rule, String value)
	{
		return !CommandFeedback.isLocked(rules, rule);
	}

	// 在原版切回主线程并确认交互序号后，沿用物品不可用时的返回路径。
	@ModifyExpressionValue(method = {"handleUseItem", "handleUseItemOn", "handleInteract"},
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isItemEnabled(Lnet/minecraft/world/flag/FeatureFlagSet;)Z"),
			require = 3, expect = 3, allow = 3)
	private boolean flt$allowBowInteraction(boolean enabled, @Local InteractionHand hand)
	{
		return enabled && SurvivalRules.canUseHand(this.player, hand);
	}
}
