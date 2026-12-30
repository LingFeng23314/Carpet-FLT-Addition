// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.mixin;

import com.flt.carpetaddition.feature.command.CommandFeedback;
import net.minecraft.server.jsonrpc.internalapi.MinecraftGameRuleServiceImpl;
import net.minecraft.server.jsonrpc.methods.GameRulesService.GameRuleUpdate;
import net.minecraft.world.level.gamerules.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(MinecraftGameRuleServiceImpl.class)
abstract class MinecraftGameRuleServiceMixin
{
	// JSON-RPC 原样记录并返回更新请求，统一使用实际生效值。
	@ModifyVariable(method = "updateGameRule", at = @At("HEAD"), argsOnly = true, allow = 1)
	private GameRuleUpdate<?> flt$effectiveUpdate(GameRuleUpdate<?> update)
	{
		return CommandFeedback.isLocked(update.gameRule()) && Boolean.FALSE.equals(update.value())
				? new GameRuleUpdate<>(GameRules.SEND_COMMAND_FEEDBACK, true) : update;
	}
}
