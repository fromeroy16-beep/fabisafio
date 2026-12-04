package fabisafio.mixin;

import fabisafio.cliente.pool.PoolCamara;
import net.minecraft.client.Mouse;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** La rueda del mouse hace zoom en la vista libre (y no cambia de ranura). */
@Mixin(Mouse.class)
public abstract class PoolMouseMixin {
	@Shadow
	@Final
	private MinecraftClient client;

	@Inject(method = "onMouseScroll", at = @At("HEAD"), cancellable = true)
	private void fabisafio$poolRueda(long ventana, double horizontal, double vertical, CallbackInfo ci) {
		if (PoolCamara.activo() && this.client.currentScreen == null) {
			PoolCamara.rueda(vertical);
			ci.cancel();
		}
	}
}
