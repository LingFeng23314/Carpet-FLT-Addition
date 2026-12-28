// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.feature.survival;

import com.flt.carpetaddition.integration.carpet.FltSettings;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SurvivalRulesTest
{
	private static Holder<Enchantment> infinity;

	@BeforeAll
	static void bootstrap()
	{
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		// 26.3 在加载世界注册表之后才绑定物品默认组件。
		var lookup = VanillaRegistries.createWorldLookup();
		BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(lookup).forEach(pending -> pending.apply());
		infinity = lookup.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.INFINITY);
		assertFalse(FltSettings.noCreeperGrief);
		assertFalse(FltSettings.infinityBowNoArrows);
		assertFalse(FltSettings.lavaStrider);
		assertEquals("#none", FltSettings.missingToolsPlus);
	}

	@AfterEach
	void reset()
	{
		FltSettings.noCreeperGrief = false;
		FltSettings.infinityBowNoArrows = false;
		FltSettings.lavaStrider = false;
		FltSettings.missingToolsPlus = "#none";
	}

	@Test
	void glassIncludesEveryColourAndExcludesOtherTransparentBlocks()
	{
		assertTrue(SurvivalRules.isGlass(Blocks.GLASS));
		assertTrue(SurvivalRules.isGlass(Blocks.GLASS_PANE));
		assertTrue(SurvivalRules.isGlass(Blocks.TINTED_GLASS));
		assertTrue(Blocks.STAINED_GLASS.asList().stream().allMatch(SurvivalRules::isGlass));
		assertTrue(Blocks.STAINED_GLASS_PANE.asList().stream().allMatch(SurvivalRules::isGlass));
		assertFalse(SurvivalRules.isGlass(Blocks.IRON_BARS));
		assertFalse(SurvivalRules.isGlass(Blocks.ICE));
		assertFalse(SurvivalRules.isGlass(Blocks.SEA_LANTERN));
	}

	@Test
	void disabledOrUnmatchedToolsPreserveOriginalSpeed()
	{
		var state = Blocks.GLASS.defaultBlockState();
		var pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
		assertEquals(1.5F, SurvivalRules.glassMiningSpeed(1.5F, pickaxe, state));
		FltSettings.missingToolsPlus = "axe";
		assertEquals(1.5F, SurvivalRules.glassMiningSpeed(1.5F, pickaxe, state));
		assertEquals(1.0F, SurvivalRules.glassMiningSpeed(1.0F, ItemStack.EMPTY, state));
	}

	@Test
	void onlyMobInteractionIsReplaced()
	{
		for (var interaction : ExplosionInteraction.values())
			assertSame(interaction, SurvivalRules.creeperInteraction(interaction));
		FltSettings.noCreeperGrief = true;
		for (var interaction : ExplosionInteraction.values())
		{
			var expected = interaction == ExplosionInteraction.MOB ? ExplosionInteraction.NONE : interaction;
			assertSame(expected, SurvivalRules.creeperInteraction(interaction));
		}
	}

	@Test
	void onlyInfinityBowsQualifyAndReleaseRechecksTheRule()
	{
		var bow = new ItemStack(Items.BOW);
		bow.enchant(infinity, 1);
		assertFalse(SurvivalRules.canDrawWithoutArrows(bow));
		FltSettings.infinityBowNoArrows = true;
		assertTrue(SurvivalRules.canDrawWithoutArrows(bow));
		assertFalse(SurvivalRules.canDrawWithoutArrows(new ItemStack(Items.BOW)));
		var crossbow = new ItemStack(Items.CROSSBOW);
		crossbow.enchant(infinity, 1);
		assertFalse(SurvivalRules.canDrawWithoutArrows(crossbow));
		FltSettings.infinityBowNoArrows = false;
		assertSame(ItemStack.EMPTY, SurvivalRules.bowProjectile(ItemStack.EMPTY, bow));
	}

	@Test
	void preserveSelectedAmmoAndNeverShareTemporaryArrows()
	{
		FltSettings.infinityBowNoArrows = true;
		var bow = new ItemStack(Items.BOW);
		bow.enchant(infinity, 1);
		var selected = new ItemStack(Items.SPECTRAL_ARROW, 3);
		assertSame(selected, SurvivalRules.bowProjectile(selected, bow));
		assertEquals(3, selected.getCount());
		assertFalse(selected.has(DataComponents.INTANGIBLE_PROJECTILE));
		var arrow = SurvivalRules.bowProjectile(ItemStack.EMPTY, bow);
		assertTrue(arrow.is(Items.ARROW));
		assertTrue(arrow.has(DataComponents.INTANGIBLE_PROJECTILE));
		assertNotSame(arrow, SurvivalRules.bowProjectile(ItemStack.EMPTY, bow));
	}
}
