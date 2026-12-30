// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.mixin;

import com.flt.carpetaddition.feature.survival.SurvivalRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GrindstoneMenu.class)
abstract class GrindstoneMenuMixin
{
	@Shadow @Final private ContainerLevelAccess access;

	@Shadow
	protected abstract void mergeEnchantsFrom(ItemStack target, ItemStack source);

	// 此时原版已检查两个输入各一件，尚未判断能否修复。只改服务端上槽，继续由原版计算结果并同步。
	@Inject(method = "mergeItems", at = @At("HEAD"), allow = 1)
	private void flt$copyEnchantments(ItemStack top, ItemStack bottom, CallbackInfoReturnable<ItemStack> cir)
	{
		if (SurvivalRules.shouldCopyGrindstoneEnchantments(bottom)
				&& this.access.evaluate((level, pos) -> level instanceof ServerLevel, false))
			mergeEnchantsFrom(top, bottom);
	}
}
