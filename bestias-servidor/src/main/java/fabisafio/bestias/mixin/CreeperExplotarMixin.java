package fabisafio.bestias.mixin;

import fabisafio.bestias.Creepers;
import net.minecraft.entity.mob.CreeperEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Los creepers espejo y rojo no explotan como un creeper normal: hacen lo suyo. */
@Mixin(CreeperEntity.class)
public abstract class CreeperExplotarMixin {
	@Inject(method = "explode", at = @At("HEAD"), cancellable = true)
	private void fabisafio_bestias$explotar(CallbackInfo ci) {
		Object yo = this;
		if (yo instanceof Creepers.Espejo e) {
			e.explotar();
			ci.cancel();
		} else if (yo instanceof Creepers.Rojo r) {
			r.explotar();
			ci.cancel();
		}
	}
}
