package fabisafio.mixin;

import fabisafio.reglas.OcultoTab;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Los mobs no toman al dueño camuflado como objetivo (los que usan cerebro, como piglins o warden, pueden igual). */
@Mixin(MobEntity.class)
public abstract class CamuflajeMobMixin {
	@Inject(method = "setTarget", at = @At("HEAD"), cancellable = true, require = 0)
	private void fabisafio$noAlDueno(LivingEntity objetivo, CallbackInfo ci) {
		if (OcultoTab.camuflado(objetivo)) {
			ci.cancel();
		}
	}
}
