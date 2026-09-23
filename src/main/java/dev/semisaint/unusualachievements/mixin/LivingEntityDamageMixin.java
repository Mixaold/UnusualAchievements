package dev.semisaint.unusualachievements.mixin;

// 1.21.1 node (Minecraft 1.21-1.21.1) only: a stand-in for Fabric API's
// ServerLivingEntityEvents.AFTER_DAMAGE, which this node cannot call because it is compiled against
// (and declares) the Fabric API floor for Minecraft 1.21, 0.102.0+1.21 - and that build has no
// AFTER_DAMAGE (later 1.21.1 builds such as 0.116.17+1.21.1 do have it, but requiring them would
// raise the node's Fabric API floor - see docs/port-notes.md). BetterMobParticles hit the exact same
// gap; this mixin follows the same fix, verified the same way (javap against every 1.21/1.21.1
// fabric-api build's fabric-entity-events-v1 module).
//
// Injects at TAIL of LivingEntity.hurt(DamageSource, float) - confirmed via javap on the 1.21.1
// node's minecraft-common.jar (`public boolean hurt(DamageSource, float)`) - so it only fires for
// the code path that reaches the method's own final return, which vanilla's own early "return false"
// exits (invulnerable, client side, already dead, fire resistance, a weaker hit during invulnerability
// frames) never reach; unlike BetterMobParticles' version of this mixin, this one needs no captured
// locals (damageTaken/blocked), since CombatDeathAchievements.onDamage only reads the victim and the
// DamageSource, both already in scope as method parameters.
//
// This mod otherwise has zero mixins (see docs/parity/unusualachievements.md, "no injection
// conflicts by construction") - this is the sole, version-gated exception. Every other node ships
// NO mixin config at all (no "mixins" key in fabric.mod.json, no unusualachievements.mixins.json in
// the jar) - the same as the original, unported 26.2 mod - rather than an always-present-but-empty
// one, matching the approach BetterMobParticles' own review settled on.
//? if <1.21.2 {
/*import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import dev.semisaint.unusualachievements.fabric.listener.custom.CombatDeathAchievements;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityDamageMixin {
	@Inject(method = "hurt", at = @At("TAIL"))
	private void unusualachievements$afterDamage(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		// The killing blow is AFTER_DEATH's job (registered on every node); firing here too would
		// double-process it, exactly like Fabric API's own AFTER_DAMAGE avoids doing.
		if (self.isDeadOrDying()) {
			return;
		}
		CombatDeathAchievements.mixinAfterDamage(self, source);
	}
}
*///? }
