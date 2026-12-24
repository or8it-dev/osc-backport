package dev.or8it.osc_backport.mixin;

import net.minecraft.block.HoneyBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.TntEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(HoneyBlock.class)
public abstract class HoneyBlockMixin {

	@Unique
	private static double osc$oldToNewSpeed(double d) {
		return d / (double) 0.98F + 0.08;
	}

	@Unique
	private static double osc$newToOldSpeed(double d) {
		return (d - 0.08) * (double) 0.98F;
	}

	@Inject(method = "isSliding", at = @At("HEAD"), cancellable = true)
	private void osc$isSliding1214(BlockPos pos, Entity entity, CallbackInfoReturnable<Boolean> cir) {
		if (!(entity instanceof TntEntity)) {
			return;
		}
		if (entity.isOnGround()) {
			cir.setReturnValue(false);
		} else if (entity.getY() > (double) pos.getY() + (double) 0.9375F - 1.0E-7) {
			cir.setReturnValue(false);
		} else if (osc$oldToNewSpeed(entity.getVelocity().y) >= -0.08) {
			cir.setReturnValue(false);
		} else {
			double d = Math.abs((double) pos.getX() + (double) 0.5F - entity.getX());
			double e = Math.abs((double) pos.getZ() + (double) 0.5F - entity.getZ());
			double f = (double) 0.4375F + (double) (entity.getWidth() / 2.0F);
			cir.setReturnValue(d + 1.0E-7 > f || e + 1.0E-7 > f);
		}
	}

	@Inject(method = "updateSlidingVelocity", at = @At("HEAD"), cancellable = true)
	private void osc$updateSlidingVelocity1214(Entity entity, CallbackInfo ci) {
		if (!(entity instanceof TntEntity)) {
			return;
		}
		Vec3d vec3d = entity.getVelocity();
		if (osc$oldToNewSpeed(entity.getVelocity().y) < -0.13) {
			double d = -0.05 / osc$oldToNewSpeed(entity.getVelocity().y);
			entity.setVelocity(new Vec3d(vec3d.x * d, osc$newToOldSpeed(-0.05), vec3d.z * d));
		} else {
			entity.setVelocity(new Vec3d(vec3d.x, osc$newToOldSpeed(-0.05), vec3d.z));
		}

		entity.onLanding();
		ci.cancel();
	}
}