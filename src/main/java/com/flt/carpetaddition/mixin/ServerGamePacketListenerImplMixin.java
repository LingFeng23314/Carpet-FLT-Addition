// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.mixin;

import com.flt.carpetaddition.feature.survival.SurvivalRules;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerGamePacketListenerImpl.class)
abstract class ServerGamePacketListenerImplMixin
{
	@Shadow public ServerPlayer player;

	// 在原版切回主线程并确认交互序号后，沿用物品不可用时的返回路径。
	@ModifyExpressionValue(method = {"handleUseItem", "handleUseItemOn", "handleInteract"},
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isItemEnabled(Lnet/minecraft/world/flag/FeatureFlagSet;)Z"),
			require = 3, expect = 3, allow = 3)
	private boolean flt$allowBowInteraction(boolean enabled, @Local InteractionHand hand)
	{
		return enabled && SurvivalRules.canUseHand(this.player, hand);
	}
}
