package fabisafio.bestias.cliente.mixin;

import fabisafio.bestias.cliente.Efectos;
import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Reflejo: adelante es atrás y la izquierda es la derecha. */
@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin {
	@Inject(method = "tick", at = @At("TAIL"))
	private void fabisafio_bestias$reflejo(boolean lento, float factor, CallbackInfo ci) {
		if (!Efectos.reflejo()) {
			return;
		}
		Input i = (Input) (Object) this;
		i.movementForward = -i.movementForward;
		i.movementSideways = -i.movementSideways;
		boolean a = i.pressingForward;
		i.pressingForward = i.pressingBack;
		i.pressingBack = a;
		boolean b = i.pressingLeft;
		i.pressingLeft = i.pressingRight;
		i.pressingRight = b;
	}
}
