// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.mixin;

import com.flt.carpetaddition.feature.survival.SurvivalRules;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BowItem.class)
abstract class BowItemMixin
{
	@ModifyExpressionValue(method = "use", allow = 1,
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isEmpty()Z"))
	private boolean flt$missingProjectile(boolean empty, @Local ItemStack bow)
	{
		return empty && !SurvivalRules.canDrawWithoutArrows(bow);
	}

	@ModifyExpressionValue(method = "releaseUsing", allow = 1,
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getProjectile(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;"))
	private ItemStack flt$bowProjectile(ItemStack selected, ItemStack bow)
	{
		return SurvivalRules.bowProjectile(selected, bow);
	}
}
