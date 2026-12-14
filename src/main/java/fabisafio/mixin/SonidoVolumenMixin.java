package fabisafio.mixin;

import fabisafio.cliente.Opciones;
import net.minecraft.client.sound.AbstractSoundInstance;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** El volumen de la ruleta (opciones del jugador) baja la ruleta, la campana de los anuncios y los sonidos de los Momentos Peñis. */
@Mixin(AbstractSoundInstance.class)
public abstract class SonidoVolumenMixin {
	@Shadow
	@Final
	protected Identifier id;

	@Inject(method = "getVolume", at = @At("RETURN"), cancellable = true)
	private void fabisafio$volumenRuleta(CallbackInfoReturnable<Float> cir) {
		if (Opciones.volumenRuleta < 100 && Opciones.deRuleta(id)) {
			cir.setReturnValue(cir.getReturnValueF() * Opciones.volumenRuleta / 100.0F);
		}
	}
}
