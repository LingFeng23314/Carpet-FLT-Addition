// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.mixin;

import com.flt.carpetaddition.feature.survival.SurvivalRules;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin
{
	// 只改变流体移动分支，不改变实体的浸水、着火或受伤判定。
	@ModifyExpressionValue(method = "travelInFluid(Lnet/minecraft/world/phys/Vec3;)V", allow = 1,
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isInWater()Z"))
	private boolean flt$useWaterMovement(boolean inWater)
	{
		return inWater || SurvivalRules.useWaterMovementInLava((LivingEntity) (Object) this);
	}
}
