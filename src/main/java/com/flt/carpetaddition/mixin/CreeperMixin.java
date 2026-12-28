// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.mixin;

import com.flt.carpetaddition.feature.survival.SurvivalRules;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.Level.ExplosionInteraction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Creeper.class)
abstract class CreeperMixin
{
	@ModifyArg(method = "explodeCreeper()V", index = 5, allow = 1,
			at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;explode(Lnet/minecraft/world/entity/Entity;DDDFLnet/minecraft/world/level/Level$ExplosionInteraction;)V"))
	private ExplosionInteraction flt$creeperInteraction(ExplosionInteraction original)
	{
		return SurvivalRules.creeperInteraction(original);
	}
}
