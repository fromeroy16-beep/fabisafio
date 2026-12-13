package fabisafio.mixin;

import fabisafio.hermandad.Candados;
import net.minecraft.world.World;
import net.minecraft.world.explosion.Explosion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Las explosiones no destruyen mesas, hornos ni cofres cerrados, ni las zonas protegidas. */
@Mixin(Explosion.class)
public abstract class ExplosionCandadoMixin {
	@Shadow
	@Final
	private World world;

	@Inject(method = "affectWorld", at = @At("HEAD"))
	private void fabisafio$cerrados(boolean particulas, CallbackInfo ci) {
		Explosion yo = (Explosion) (Object) this;
		yo.getAffectedBlocks().removeIf(pos -> Candados.cerrado(world, pos) || fabisafio.zonas.Zonas.protegido(world, pos));
	}
}
