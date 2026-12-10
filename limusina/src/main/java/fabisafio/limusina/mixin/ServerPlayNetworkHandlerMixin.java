package fabisafio.limusina.mixin;

import fabisafio.limusina.LimusinaEntity;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** La limusina vuela: que el servidor no la tome por un vehículo "flotando" (expulsa al conductor). */
@Mixin(ServerPlayNetworkHandler.class)
public abstract class ServerPlayNetworkHandlerMixin {
	@Inject(method = "isEntityOnAir", at = @At("HEAD"), cancellable = true)
	private void fabisafio$limusinaNoFlota(Entity entity, CallbackInfoReturnable<Boolean> cir) {
		if (entity instanceof LimusinaEntity) {
			cir.setReturnValue(false);
		}
	}
}
