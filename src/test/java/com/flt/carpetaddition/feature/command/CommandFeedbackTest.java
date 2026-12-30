// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.feature.command;

import com.flt.carpetaddition.integration.carpet.FltSettings;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.gamerules.GameRules;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CommandFeedbackTest
{
	@Test
	void lockOnlyAppliesToFeedbackAndNeverToDetachedRules()
	{
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		var feedback = GameRules.SEND_COMMAND_FEEDBACK;
		var detached = new GameRules(List.of(feedback));
		assertFalse(FltSettings.forceCommandFeedback);
		assertFalse(CommandFeedback.isLocked(feedback));
		try
		{
			FltSettings.forceCommandFeedback = true;
			assertTrue(CommandFeedback.isLocked(feedback));
			assertFalse(CommandFeedback.isLocked(GameRules.COMMAND_BLOCK_OUTPUT));
			assertFalse(CommandFeedback.isLocked(GameRules.RANDOM_TICK_SPEED));
			assertFalse(CommandFeedback.isLocked(detached, feedback));
		}
		finally
		{
			FltSettings.forceCommandFeedback = false;
		}
		assertFalse(CommandFeedback.isLocked(feedback));
	}
}
