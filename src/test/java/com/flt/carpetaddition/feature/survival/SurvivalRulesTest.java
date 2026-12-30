// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.feature.survival;

import com.flt.carpetaddition.integration.carpet.FltSettings;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Leashable.LeashData;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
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
		assertFalse(FltSettings.leashableMinecarts);
		assertFalse(FltSettings.limitPillagerPatrolSpawn);
		assertFalse(FltSettings.grindstoneEnchantmentDuplication);
	}

	@AfterEach
	void reset()
	{
		FltSettings.noCreeperGrief = false;
		FltSettings.infinityBowNoArrows = false;
		FltSettings.lavaStrider = false;
		FltSettings.missingToolsPlus = "#none";
		FltSettings.leashableMinecarts = false;
		FltSettings.limitPillagerPatrolSpawn = false;
		FltSettings.grindstoneEnchantmentDuplication = false;
	}

	@Test
	void grindstoneUsesTheCraftingEnchantmentsOfBooksAndTools()
	{
		var book = new ItemStack(Items.ENCHANTED_BOOK);
		var bow = new ItemStack(Items.BOW);
		EnchantmentHelper.updateEnchantments(book, values -> values.set(infinity, 1));
		bow.enchant(infinity, 1);
		assertFalse(SurvivalRules.shouldCopyGrindstoneEnchantments(book));
		FltSettings.grindstoneEnchantmentDuplication = true;
		assertTrue(SurvivalRules.shouldCopyGrindstoneEnchantments(book));
		assertTrue(SurvivalRules.shouldCopyGrindstoneEnchantments(bow));
		assertFalse(SurvivalRules.shouldCopyGrindstoneEnchantments(new ItemStack(Items.BOOK)));
		assertFalse(SurvivalRules.shouldCopyGrindstoneEnchantments(new ItemStack(Items.BOW)));
		// 普通工具上的储存附魔不是砂轮的复制来源。
		var tool = new ItemStack(Items.IRON_AXE);
		tool.set(DataComponents.STORED_ENCHANTMENTS, EnchantmentHelper.getEnchantmentsForCrafting(book));
		assertFalse(SurvivalRules.shouldCopyGrindstoneEnchantments(tool));
		FltSettings.grindstoneEnchantmentDuplication = false;
		assertFalse(SurvivalRules.shouldCopyGrindstoneEnchantments(bow));
	}

	@Test
	void pendingLeashCannotBeReplacedWhileTheWorldLoads()
	{
		var cart = new MinecartLeash()
		{
			private LeashData data;

			@Override public LeashData getLeashData() { return this.data; }
			@Override public void setLeashData(LeashData data) { this.data = data; }
			@Override public InteractionResult flt$interactLeash(Player player, InteractionHand hand, Vec3 hit)
			{
				throw new AssertionError("No interaction needed to check the saved relation");
			}
		};
		assertFalse(cart.canBeLeashed());
		FltSettings.leashableMinecarts = true;
		assertTrue(cart.canBeLeashed());
		// 使用原版栅栏坐标编码，模拟区块刚载入、绳结还没解析的状态。
		var saved = LeashData.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("[8,120,8]")).getOrThrow();
		cart.setLeashData(saved);
		assertFalse(cart.canBeLeashed());
		FltSettings.leashableMinecarts = false;
		assertFalse(cart.canBeLeashed());
		assertSame(saved, cart.getLeashData());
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
