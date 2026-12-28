// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.feature.survival;

import com.flt.carpetaddition.integration.carpet.FltSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;

// 由当前维度的原版 SpawnState 实现。自然刷怪和巡逻队共用同一刻的计数。
public interface PatrolSpawnCap
{
	boolean flt$canSpawnGlobal(MobCategory category);

	boolean flt$canSpawnLocal(MobCategory category, ChunkPos pos);

	void flt$afterSpawn(Mob mob, ChunkAccess chunk);

	static boolean allows(ServerLevel level, BlockPos pos)
	{
		if (!FltSettings.limitPillagerPatrolSpawn)
			return true;

		var source = level.getChunkSource();
		var state = (PatrolSpawnCap) source.getLastSpawnState();
		if (state == null || !state.flt$canSpawnGlobal(MobCategory.MONSTER))
			return false;

		// 隐藏区块中的实体入场后无法立即查到，不能让同一波巡逻队漏计名额。
		ChunkPos chunk = ChunkPos.containing(pos);
		return level.canSpawnEntitiesInChunk(chunk) && source.getChunkNow(chunk.x(), chunk.z()) != null
				&& state.flt$canSpawnLocal(MobCategory.MONSTER, chunk);
	}

	static void count(ServerLevel level, Mob member)
	{
		// 原版加实体调用没有返回值，不能只凭生成尝试扣掉名额。
		if (!FltSettings.limitPillagerPatrolSpawn || level.getEntity(member.getId()) != member)
			return;

		var source = level.getChunkSource();
		var state = (PatrolSpawnCap) source.getLastSpawnState();
		ChunkPos pos = member.chunkPosition();
		var chunk = source.getChunkNow(pos.x(), pos.z());
		if (state != null && chunk != null)
			state.flt$afterSpawn(member, chunk);
	}
}
