// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.integration.carpet;

import carpet.api.settings.Rule;
import carpet.api.settings.RuleCategory;

public final class FltSettings
{
	@Rule(categories = RuleCategory.SURVIVAL)
	public static boolean noCreeperGrief = false;

	@Rule(categories = RuleCategory.SURVIVAL)
	public static boolean infinityBowNoArrows = false;

	@Rule(categories = RuleCategory.SURVIVAL)
	public static boolean lavaStrider = false;

	@Rule(categories = RuleCategory.SURVIVAL, options = {"#none", "pickaxe", "axe", "shovel", "hoe"})
	public static String missingToolsPlus = "#none";

	@Rule(categories = RuleCategory.SURVIVAL)
	public static boolean leashableMinecarts = false;

	@Rule(categories = RuleCategory.SURVIVAL)
	public static boolean limitPillagerPatrolSpawn = false;

	@Rule(categories = RuleCategory.SURVIVAL)
	public static boolean grindstoneEnchantmentDuplication = false;

	@Rule(categories = RuleCategory.COMMAND)
	public static boolean forceCommandFeedback = false;

	@Rule(categories = RuleCategory.SURVIVAL)
	public static boolean villagerTradeSwiftSneak = false;

	@Rule(categories = RuleCategory.SURVIVAL)
	public static boolean villagerTradeWindBurst = false;
}
