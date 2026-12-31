// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.mixin;

import com.flt.carpetaddition.feature.villager.LibrarianBooks;
import com.llamalad7.mixinextras.injector.ModifyReceiver;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

@Mixin(EnchantRandomlyFunction.class)
abstract class EnchantRandomlyFunctionMixin
{
	@Shadow @Final private Optional<HolderSet<Enchantment>> options;

	// 在兼容性过滤前追加，沿用原版的筛选、随机抽取、等级和定价。
	@ModifyReceiver(method = "run", allow = 1, at = @At(value = "INVOKE",
			target = "Ljava/util/stream/Stream;filter(Ljava/util/function/Predicate;)Ljava/util/stream/Stream;"))
	private Stream<Holder<Enchantment>> flt$addLibrarianBooks(Stream<Holder<Enchantment>> original,
			Predicate<? super Holder<Enchantment>> filter, ItemStack stack, LootContext context)
	{
		return LibrarianBooks.candidates(original, this.options, stack, context);
	}
}
