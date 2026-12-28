// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.mixin;

import com.flt.carpetaddition.feature.survival.PatrolSpawnCap;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.PatrollingMonster;
import net.minecraft.world.level.levelgen.PatrolSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PatrolSpawner.class)
abstract class PatrolSpawnerMixin
{
	@ModifyExpressionValue(method = "spawnPatrolMember", allow = 1, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/monster/PatrollingMonster;checkPatrollingMonsterSpawnRules(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/EntitySpawnReason;Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/RandomSource;)Z"))
	private boolean flt$checkPatrolCap(boolean valid, ServerLevel level, BlockPos pos)
	{
		return valid && PatrolSpawnCap.allows(level, pos);
	}

	@Inject(method = "spawnPatrolMember", allow = 1, at = @At(value = "INVOKE", shift = At.Shift.AFTER,
			target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)V"))
	private void flt$countPatrolMember(CallbackInfoReturnable<Boolean> cir,
			@Local(argsOnly = true) ServerLevel level, @Local PatrollingMonster member)
	{
		PatrolSpawnCap.count(level, member);
	}
}
