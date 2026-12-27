package dev.semisaint.unusualachievements.mixin;

//? if fabric && <=1.21.1 {
/*import dev.semisaint.unusualachievements.compat.PlatformEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityDamageMixin {
	//? if <=1.18.2 {
	@Inject(method = "hurt", at = @At("HEAD"))
	private void unusualachievements$allowDamage(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		PlatformEvents.fireLivingAllowDamage(self, source);
	}

	@Inject(method = "die", at = @At("TAIL"))
	private void unusualachievements$afterDeath(DamageSource source, CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		PlatformEvents.fireLivingDeath(self, source);
	}
	//? }

	@Inject(method = "hurt", at = @At("TAIL"))
	private void unusualachievements$afterDamage(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (self.isDeadOrDying()) {
			return;
		}
		PlatformEvents.fireLivingAfterDamage(self, source);
	}
}
*///? }
