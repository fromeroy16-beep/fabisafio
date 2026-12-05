package fabisafio.mixin;

import fabisafio.cliente.MomentoCliente;
import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sin nubes mientras dura el Momento Peñis (como NubesReviil del prototipo) y para quien eligió el cielo morado. */
@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {
	@Inject(method = "renderClouds", at = @At("HEAD"), cancellable = true)
	private void fabisafio$sinNubes(CallbackInfo ci) {
		if (MomentoCliente.activo() || fabisafio.cliente.CieloMorado.sinNubes() || fabisafio.cliente.agujero.AgujeroCliente.nivel() > 0.0F) {
			ci.cancel();
		}
	}
}
