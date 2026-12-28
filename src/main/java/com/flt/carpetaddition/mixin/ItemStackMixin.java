// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.mixin;

import com.flt.carpetaddition.feature.survival.SurvivalRules;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemStack.class)
abstract class ItemStackMixin
{
	// 在 Carpet 的 Item 速度判定之后、玩家效率附魔加成之前计算。
	@ModifyReturnValue(method = "getDestroySpeed(Lnet/minecraft/world/level/block/state/BlockState;)F", at = @At("RETURN"), allow = 1)
	private float flt$glassMiningSpeed(float original, BlockState state)
	{
		return SurvivalRules.glassMiningSpeed(original, (ItemStack) (Object) this, state);
	}
}
