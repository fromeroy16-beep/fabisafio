package fabisafio.mixin;

import fabisafio.cliente.pool.PoolCamara;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** El mouse no gira al jugador mientras se juega al pool: mueve la puntería o la vista libre. */
@Mixin(Entity.class)
public abstract class PoolEntityMixin {
	@Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
	private void fabisafio$poolMouse(double dx, double dy, CallbackInfo ci) {
		if (PoolCamara.activo() && (Object) this == MinecraftClient.getInstance().player) {
			PoolCamara.mouse(dx * 0.15, dy * 0.15);
			ci.cancel();
		}
	}
}
