// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.feature.villager;

import com.flt.carpetaddition.integration.carpet.FltSettings;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

public final class LibrarianBooks
{
	// 重平衡的普通书按村庄类型分池。大师的定向交易不应混入其他附魔。
	private static final Set<TagKey<Enchantment>> BOOK_POOLS = Set.of(
			EnchantmentTags.TRADEABLE, EnchantmentTags.TRADES_DESERT_COMMON, EnchantmentTags.TRADES_JUNGLE_COMMON,
			EnchantmentTags.TRADES_PLAINS_COMMON, EnchantmentTags.TRADES_SAVANNA_COMMON, EnchantmentTags.TRADES_SNOW_COMMON,
			EnchantmentTags.TRADES_SWAMP_COMMON, EnchantmentTags.TRADES_TAIGA_COMMON);

	public static Stream<Holder<Enchantment>> candidates(Stream<Holder<Enchantment>> original,
			Optional<HolderSet<Enchantment>> options, ItemStack stack, LootContext context)
	{
		if (!FltSettings.villagerTradeSwiftSneak && !FltSettings.villagerTradeWindBurst)
			return original;
		if (!stack.is(Items.ENCHANTED_BOOK) || !context.hasParameter(LootContextParams.ADDITIONAL_COST_COMPONENT_ALLOWED)
				|| !(options.orElse(null) instanceof HolderSet.Named<Enchantment> pool) || !BOOK_POOLS.contains(pool.key())
				|| !(context.getOptional(LootContextParams.THIS_ENTITY) instanceof Villager villager)
				|| !villager.getVillagerData().profession().is(VillagerProfession.LIBRARIAN))
			return original;

		return appendMissing(original, pool, context.getResolver().lookupOrThrow(Registries.ENCHANTMENT));
	}

	static Stream<Holder<Enchantment>> appendMissing(Stream<Holder<Enchantment>> original,
			HolderSet<Enchantment> pool, HolderGetter<Enchantment> enchantments)
	{
		// 从当前存档解析，保留数据包已有的候选和权重。不要改动全局标签或再次收集原版列表。
		var swift = FltSettings.villagerTradeSwiftSneak ? enchantments.get(Enchantments.SWIFT_SNEAK).orElse(null) : null;
		var wind = FltSettings.villagerTradeWindBurst ? enchantments.get(Enchantments.WIND_BURST).orElse(null) : null;
		boolean addSwift = swift != null && !pool.contains(swift);
		boolean addWind = wind != null && !pool.contains(wind);
		if (addSwift && addWind)
			return Stream.concat(original, Stream.of(swift, wind));
		if (addSwift || addWind)
			return Stream.concat(original, Stream.of(addSwift ? swift : wind));
		return original;
	}
}
