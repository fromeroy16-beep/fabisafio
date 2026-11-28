package fabisafio.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import fabisafio.cambios.Efectos;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Daño y visibilidad para los cambios de dificultad. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
	@ModifyVariable(method = "damage", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float fabisafio$dano(float dano, @Local(argsOnly = true) DamageSource fuente) {
		return Efectos.alRecibirDano((LivingEntity) (Object) this, fuente, dano);
	}

	@Inject(method = "getAttackDistanceScalingFactor", at = @At("RETURN"), cancellable = true)
	private void fabisafio$visible(Entity quien, CallbackInfoReturnable<Double> cir) {
		cir.setReturnValue(Efectos.visibilidad((LivingEntity) (Object) this, cir.getReturnValue()));
	}
}
