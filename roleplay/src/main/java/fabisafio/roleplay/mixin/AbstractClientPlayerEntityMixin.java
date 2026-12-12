package fabisafio.roleplay.mixin;

import fabisafio.roleplay.cliente.SkinsCliente;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.SkinTextures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * La skin (o la forma de panda o nutria) de un roleplayer, puesta sobre el jugador mismo. El mod Fabisafío reemplaza la skin de
 * todos en la lista de jugadores y corta ahí, así que el cambio de la lista no alcanzaba a llegar: este va después de todo eso.
 */
@Mixin(value = AbstractClientPlayerEntity.class, priority = 2000)
public abstract class AbstractClientPlayerEntityMixin {
	@Inject(method = "getSkinTextures", at = @At("RETURN"), cancellable = true)
	private void fabisafio$skinRoleplayJugador(CallbackInfoReturnable<SkinTextures> cir) {
		AbstractClientPlayerEntity self = (AbstractClientPlayerEntity) (Object) this;
		cir.setReturnValue(SkinsCliente.aplicar(self.getUuid(), cir.getReturnValue()));
	}
}
