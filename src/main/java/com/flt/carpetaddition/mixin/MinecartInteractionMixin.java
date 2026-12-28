// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.mixin;

import com.flt.carpetaddition.feature.survival.MinecartLeash;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecartContainer;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.entity.vehicle.minecart.MinecartChest;
import net.minecraft.world.entity.vehicle.minecart.MinecartCommandBlock;
import net.minecraft.world.entity.vehicle.minecart.MinecartFurnace;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Minecart.class, AbstractMinecartContainer.class, MinecartChest.class, MinecartCommandBlock.class, MinecartFurnace.class})
abstract class MinecartInteractionMixin
{
	// 这些子类自行处理上车、开箱或加燃料，未调用 Entity.interact。只在原版拴绳交互已消费时拦下。
	@Inject(method = "interact", at = @At("HEAD"), cancellable = true, allow = 1)
	private void flt$interactBeforeMinecart(Player player, InteractionHand hand, Vec3 hit, CallbackInfoReturnable<InteractionResult> cir)
	{
		InteractionResult result = ((MinecartLeash) this).flt$interactLeash(player, hand, hit);
		if (result != InteractionResult.PASS)
			cir.setReturnValue(result);
	}
}
