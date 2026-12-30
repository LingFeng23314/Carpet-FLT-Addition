// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.feature.command;

import carpet.CarpetServer;
import com.flt.carpetaddition.integration.carpet.FltSettings;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;

public final class CommandFeedback
{
	public static boolean isLocked(GameRule<?> rule)
	{
		return FltSettings.forceCommandFeedback && rule == GameRules.SEND_COMMAND_FEEDBACK;
	}

	public static boolean isLocked(GameRules rules, GameRule<?> rule)
	{
		// 单人游戏的界面、规则副本与服务端共用类。只对当前存档的实际规则表生效。
		if (!isLocked(rule))
			return false;
		var server = CarpetServer.minecraft_server;
		return server != null && server.getGameRules() == rules;
	}
}
