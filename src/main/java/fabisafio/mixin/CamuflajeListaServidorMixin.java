package fabisafio.mixin;

import com.mojang.authlib.GameProfile;
import fabisafio.reglas.OcultoTab;
import fabisafio.reglas.Reglas;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerMetadata;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** En la lista de servidores, el dueño camuflado no cuenta ni sale en los nombres. */
@Mixin(MinecraftServer.class)
public abstract class CamuflajeListaServidorMixin {
	@Inject(method = "createMetadataPlayers", at = @At("RETURN"), cancellable = true, require = 0)
	private void fabisafio$sinDueno(CallbackInfoReturnable<ServerMetadata.Players> cir) {
		if (!OcultoTab.activo() || cir.getReturnValue() == null || ((MinecraftServer) (Object) this).getPlayerManager() == null) {
			return;
		}
		int duenos = 0;
		List<String> nombres = new ArrayList<>();
		for (ServerPlayerEntity p : ((MinecraftServer) (Object) this).getPlayerManager().getPlayerList()) {
			if (Reglas.esDuenoJugador(p)) {
				duenos++;
				nombres.add(p.getGameProfile().getName());
			}
		}
		if (duenos == 0) {
			return;
		}
		ServerMetadata.Players v = cir.getReturnValue();
		List<GameProfile> muestra = new ArrayList<>();
		for (GameProfile g : v.sample()) {
			if (!nombres.contains(g.getName())) {
				muestra.add(g);
			}
		}
		cir.setReturnValue(new ServerMetadata.Players(v.max(), Math.max(0, v.online() - duenos), muestra));
	}
}
