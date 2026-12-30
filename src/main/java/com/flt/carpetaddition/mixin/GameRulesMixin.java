// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.mixin;

import com.flt.carpetaddition.feature.command.CommandFeedback;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRules.class)
abstract class GameRulesMixin
{
	@ModifyReturnValue(method = "get", at = @At("RETURN"), allow = 1)
	private Object flt$effectiveFeedback(Object value, GameRule<?> rule)
	{
		return CommandFeedback.isLocked((GameRules) (Object) this, rule) ? Boolean.TRUE : value;
	}

	// 保留原版有效性检查。锁定期间同时跳过底层写入和对应的变更通知，解锁后沿用存档原值。
	@Inject(method = "set", cancellable = true, allow = 1, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/gamerules/GameRuleMap;set(Lnet/minecraft/world/level/gamerules/GameRule;Ljava/lang/Object;)V"))
	private void flt$protectFeedback(GameRule<?> rule, Object value, MinecraftServer server, CallbackInfo ci)
	{
		if (CommandFeedback.isLocked((GameRules) (Object) this, rule))
			ci.cancel();
	}
}
