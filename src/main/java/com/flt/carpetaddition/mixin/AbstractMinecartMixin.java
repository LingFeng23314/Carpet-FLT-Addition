// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.mixin;

import com.flt.carpetaddition.feature.survival.MinecartLeash;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractMinecart.class)
abstract class AbstractMinecartMixin extends VehicleEntity implements MinecartLeash
{
	@Unique private LeashData flt$leashData;

	protected AbstractMinecartMixin(EntityType<?> type, Level level)
	{
		super(type, level);
	}

	@Override
	public LeashData getLeashData()
	{
		return this.flt$leashData;
	}

	@Override
	public void setLeashData(LeashData data)
	{
		this.flt$leashData = data;
	}

	@Override
	public InteractionResult flt$interactLeash(Player player, InteractionHand hand, Vec3 hit)
	{
		return flt$shouldHandleLeash(player, hand) ? super.interact(player, hand, hit) : InteractionResult.PASS;
	}

	// TNT 和刷怪笼矿车沿用基类交互，也需要在客户端预测前检查开关。
	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 hit)
	{
		return flt$interactLeash(player, hand, hit);
	}

	@Inject(method = "tick()V", at = @At("TAIL"), allow = 1)
	private void flt$tickLeash(CallbackInfo ci)
	{
		// 矿车的 tick 不进入 Entity.baseTick，只有存在牵引关系才需要补跑原版逻辑。
		if (this.flt$leashData != null && level() instanceof ServerLevel server)
			Leashable.tickLeash(server, this);
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"), allow = 1)
	private void flt$loadLeash(ValueInput input, CallbackInfo ci)
	{
		readLeashData(input);
	}

	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"), allow = 1)
	private void flt$saveLeash(ValueOutput output, CallbackInfo ci)
	{
		if (this.flt$leashData != null)
			writeLeashData(output, this.flt$leashData);
	}

	@Override
	public void remove(RemovalReason reason)
	{
		if (this.flt$leashData != null && reason.shouldDestroy() && !isRemoved() && level() instanceof ServerLevel server)
			flt$releaseOnDestroy(server);
		super.remove(reason);
	}
}
