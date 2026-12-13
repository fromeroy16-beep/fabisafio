package fabisafio.casa.mixin;

import fabisafio.casa.CasaRodanteEntity;
import fabisafio.casa.Choques;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** La casa vuela y se camina en su techo: que el servidor no tome por "volando" ni a ella ni a quien está encima. */
@Mixin(ServerPlayNetworkHandler.class)
public abstract class ServerPlayNetworkHandlerMixin {
	@Inject(method = "isEntityOnAir", at = @At("HEAD"), cancellable = true)
	private void fabisafio$casaNoFlota(Entity entity, CallbackInfoReturnable<Boolean> cir) {
		if (entity instanceof CasaRodanteEntity || Choques.cerca(entity)) {
			cir.setReturnValue(false);
		}
	}
}
