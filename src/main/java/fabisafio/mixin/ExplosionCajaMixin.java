package fabisafio.mixin;

import fabisafio.caja.CajaNegra;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;
import net.minecraft.world.explosion.Explosion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Caja negra: toda explosión del servidor (creeper, TNT, cristal, cama, ancla, ghast, otros mods…) pasa por aquí antes de tocar el mundo. */
@Mixin(Explosion.class)
public abstract class ExplosionCajaMixin {
	@Shadow
	@Final
	private World world;

	@Inject(method = "affectWorld", at = @At("HEAD"), require = 0)
	private void fabisafio$caja(boolean particulas, CallbackInfo ci) {
		if (world instanceof ServerWorld sw) {
			Explosion yo = (Explosion) (Object) this;
			try {
				CajaNegra.explosion(sw, yo.getPosition().x, yo.getPosition().y, yo.getPosition().z, yo.getPower(), yo.getEntity(),
					yo.getCausingEntity(), yo.getAffectedBlocks().size());
			} catch (RuntimeException ex) {
				// la caja negra nunca debe tumbar una explosión
			}
		}
	}
}
