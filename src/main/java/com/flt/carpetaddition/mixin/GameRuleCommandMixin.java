// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.mixin;

import com.flt.carpetaddition.feature.command.CommandFeedback;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.commands.GameRuleCommand;
import net.minecraft.world.level.gamerules.GameRule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GameRuleCommand.class)
abstract class GameRuleCommandMixin
{
	// 命令用传入值生成成功消息。让原版走“已为 true”的未变更分支，避免误报关闭成功。
	@ModifyExpressionValue(method = "setRule", allow = 1, at = @At(value = "INVOKE",
			target = "Lcom/mojang/brigadier/context/CommandContext;getArgument(Ljava/lang/String;Ljava/lang/Class;)Ljava/lang/Object;"))
	private static Object flt$effectiveArgument(Object value, @Local(argsOnly = true) GameRule<?> rule)
	{
		return CommandFeedback.isLocked(rule) ? Boolean.TRUE : value;
	}
}
