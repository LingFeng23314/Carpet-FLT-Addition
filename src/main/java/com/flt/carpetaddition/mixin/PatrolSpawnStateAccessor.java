// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.mixin;

import com.flt.carpetaddition.feature.survival.PatrolSpawnCap;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(NaturalSpawner.SpawnState.class)
public interface PatrolSpawnStateAccessor extends PatrolSpawnCap
{
	@Override
	@Invoker("canSpawnForCategoryGlobal")
	boolean flt$canSpawnGlobal(MobCategory category);

	@Override
	@Invoker("canSpawnForCategoryLocal")
	boolean flt$canSpawnLocal(MobCategory category, ChunkPos pos);

	@Override
	@Invoker("afterSpawn")
	void flt$afterSpawn(Mob mob, ChunkAccess chunk);
}
