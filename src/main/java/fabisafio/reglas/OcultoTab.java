package fabisafio.reglas;

import fabisafio.mixin.PlayerListPacketAccessor;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.packet.s2c.play.PlayerListS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

/** Mientras el dueño está en espectador, los demás no lo ven en la lista del Tab. Vuelve a salir al dejar el espectador. */
public final class OcultoTab {
	/** Por cada jugador que mira: a qué dueño le mandamos "oculto" (true) o "visible" (false) la última vez. */
	private static final Map<UUID, Map<UUID, Boolean>> enviado = new HashMap<>();

	private OcultoTab() {
	}

	public static void registrar() {
		ServerTickEvents.END_SERVER_TICK.register(OcultoTab::tick);
		// al entrar, el servidor le manda a cada uno la lista con todos visibles: hay que volver a ocultar
		ServerPlayConnectionEvents.JOIN.register((h, s, server) -> enviado.remove(h.player.getUuid()));
		ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> enviado.remove(h.player.getUuid()));
	}

	private static void tick(MinecraftServer server) {
		if (server.getTicks() % 10 != 0) {
			return;
		}
		List<ServerPlayerEntity> todos = server.getPlayerManager().getPlayerList();
		for (ServerPlayerEntity dueno : todos) {
			if (!Reglas.esDuenoJugador(dueno)) {
				continue;
			}
			boolean oculto = dueno.isSpectator();
			for (ServerPlayerEntity otro : todos) {
				if (otro == dueno) {
					continue;
				}
				Map<UUID, Boolean> m = enviado.computeIfAbsent(otro.getUuid(), k -> new HashMap<>());
				Boolean antes = m.get(dueno.getUuid());
				// sin registro y visible: el cliente ya lo tiene en la lista, no hace falta mandar nada
				if (antes == null ? !oculto : antes == oculto) {
					continue;
				}
				otro.networkHandler.sendPacket(paquete(dueno, !oculto));
				m.put(dueno.getUuid(), oculto);
			}
		}
	}

	private static PlayerListS2CPacket paquete(ServerPlayerEntity p, boolean listado) {
		PlayerListS2CPacket pk = new PlayerListS2CPacket(EnumSet.of(PlayerListS2CPacket.Action.UPDATE_LISTED), List.of(p));
		((PlayerListPacketAccessor) pk).fabisafio$setEntries(List.of(new PlayerListS2CPacket.Entry(p.getUuid(), p.getGameProfile(), listado,
			p.networkHandler.getLatency(), p.interactionManager.getGameMode(), p.getPlayerListName(), null)));
		return pk;
	}
}
