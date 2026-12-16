package fabisafio.mixin;

import fabisafio.reglas.Reglas;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.c2s.play.SpectatorTeleportC2SPacket;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** El menú de espectador (teclas numéricas) tampoco lleva hasta el dueño. */
@Mixin(ServerPlayNetworkHandler.class)
public abstract class EspectadorTpMixin {
	@Shadow
	public ServerPlayerEntity player;

	@Inject(method = "onSpectatorTeleport", at = @At("HEAD"), cancellable = true)
	private void fabisafio$noAlDueno(SpectatorTeleportC2SPacket paquete, CallbackInfo ci) {
		// llega primero en el hilo de red y se vuelve a llamar en el del servidor: se revisa en ese
		if (Reglas.esDuenoJugador(player) || player.getServer() == null || !player.getServer().isOnThread()) {
			return;
		}
		for (ServerWorld w : player.getServer().getWorlds()) {
			Entity e = paquete.getTarget(w);
			if (e instanceof ServerPlayerEntity p && Reglas.esDuenoJugador(p)) {
				ci.cancel();
				return;
			}
		}
	}
}
