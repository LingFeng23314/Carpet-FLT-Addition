// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.feature.villager;

import com.flt.carpetaddition.integration.carpet.FltSettings;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LibrarianBooksTest
{
	private static HolderGetter<Enchantment> enchantments;
	private static Holder<Enchantment> protection, swift, wind;

	@BeforeAll
	static void bootstrap()
	{
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		enchantments = VanillaRegistries.createWorldLookup().lookupOrThrow(Registries.ENCHANTMENT);
		protection = enchantments.getOrThrow(Enchantments.PROTECTION);
		swift = enchantments.getOrThrow(Enchantments.SWIFT_SNEAK);
		wind = enchantments.getOrThrow(Enchantments.WIND_BURST);
		assertFalse(FltSettings.villagerTradeSwiftSneak);
		assertFalse(FltSettings.villagerTradeWindBurst);
	}

	@AfterEach
	void reset()
	{
		FltSettings.villagerTradeSwiftSneak = false;
		FltSettings.villagerTradeWindBurst = false;
	}

	@Test
	void switchesPreserveExistingChoicesAndWorkIndependently()
	{
		var pool = HolderSet.direct(protection);
		var original = pool.stream();
		assertSame(original, LibrarianBooks.appendMissing(original, pool, enchantments));
		FltSettings.villagerTradeSwiftSneak = true;
		assertEquals(List.of(protection, swift), LibrarianBooks.appendMissing(pool.stream(), pool, enchantments).toList());
		FltSettings.villagerTradeWindBurst = true;
		assertEquals(List.of(protection, swift, wind), LibrarianBooks.appendMissing(pool.stream(), pool, enchantments).toList());
		FltSettings.villagerTradeSwiftSneak = false;
		assertEquals(List.of(protection, wind), LibrarianBooks.appendMissing(pool.stream(), pool, enchantments).toList());
		assertEquals(List.of(protection), pool.stream().toList());
	}

	@Test
	void dataPackEntriesAreNeverWeightedTwice()
	{
		FltSettings.villagerTradeSwiftSneak = true;
		FltSettings.villagerTradeWindBurst = true;
		var partial = HolderSet.direct(wind, protection);
		assertEquals(List.of(wind, protection, swift),
				LibrarianBooks.appendMissing(partial.stream(), partial, enchantments).toList());
		var complete = HolderSet.direct(swift, protection, wind);
		var original = complete.stream();
		assertSame(original, LibrarianBooks.appendMissing(original, complete, enchantments));
	}
}
