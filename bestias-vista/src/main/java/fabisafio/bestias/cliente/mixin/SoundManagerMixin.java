package fabisafio.bestias.cliente.mixin;

import fabisafio.bestias.cliente.BestiasVista;
import fabisafio.bestias.cliente.Efectos;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Con la pantalla azul no suena nada más que el pantallazo. */
@Mixin(SoundManager.class)
public abstract class SoundManagerMixin {
	@Inject(method = "play(Lnet/minecraft/client/sound/SoundInstance;)V", at = @At("HEAD"), cancellable = true)
	private void fabisafio_bestias$silencio(SoundInstance s, CallbackInfo ci) {
		if (Efectos.silencio() && !s.getId().getNamespace().equals(BestiasVista.NS)) {
			ci.cancel();
		}
	}
}
