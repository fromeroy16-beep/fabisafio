package fabisafio.reglas;

import fabisafio.red.PenisS2C;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * El dueño en espectador se ve en el Tab como cualquier jugador (en blanco, no en gris cursiva). El servidor le dice a cada
 * jugador cuál es el nombre del dueño y la vista lo dibuja normal.
 */
public final class OcultoTab {
	private static String ultimo = "";

	private OcultoTab() {
	}

	public static void registrar() {
		ServerTickEvents.END_SERVER_TICK.register(OcultoTab::tick);
		ServerPlayConnectionEvents.JOIN.register((h, s, server) -> ServerPlayNetworking.send(h.player, new PenisS2C("tab_blanco", 0, nombres(server))));
	}

	private static String nombres(MinecraftServer server) {
		StringBuilder b = new StringBuilder();
		for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
			if (Reglas.esDuenoJugador(p)) {
				b.append(b.length() == 0 ? "" : ",").append(p.getGameProfile().getName());
			}
		}
		return b.toString();
	}

	private static void tick(MinecraftServer server) {
		if (server.getTicks() % 40 != 0) {
			return;
		}
		String ahora = nombres(server);
		if (ahora.equals(ultimo)) {
			return;
		}
		ultimo = ahora;
		PenisS2C p = new PenisS2C("tab_blanco", 0, ahora);
		List<ServerPlayerEntity> todos = server.getPlayerManager().getPlayerList();
		for (ServerPlayerEntity j : todos) {
			ServerPlayNetworking.send(j, p);
		}
	}
}
