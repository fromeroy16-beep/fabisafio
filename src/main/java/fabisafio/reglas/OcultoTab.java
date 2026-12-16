package fabisafio.reglas;

import fabisafio.mixin.PlayerListPacketAccessor;
import fabisafio.red.PenisS2C;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.packet.s2c.play.PlayerListS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

/**
 * El dueño y la lista del Tab: con /oculto si, los demás no lo ven en la lista; con /oculto no, sale normal, y en espectador
 * en blanco como cualquiera (la vista lo dibuja así).
 */
public final class OcultoTab {
	private static boolean oculto = true;
	private static String ultimo = "\u0000";
	/** Por cada jugador que mira: a qué dueño le mandamos "oculto" (true) o "visible" (false) la última vez. */
	private static final Map<UUID, Map<UUID, Boolean>> enviado = new HashMap<>();

	private OcultoTab() {
	}

	private static Path archivo() {
		return FabricLoader.getInstance().getConfigDir().resolve("fabisafio-oculto.txt");
	}

	public static void registrar() {
		try {
			Path a = archivo();
			if (Files.exists(a)) {
				oculto = !Files.readString(a).trim().equals("no");
			}
		} catch (IOException e) {
			oculto = true;
		}
		ServerTickEvents.END_SERVER_TICK.register(OcultoTab::tick);
		ServerPlayConnectionEvents.JOIN.register((h, s, server) -> {
			// al entrar, el servidor le manda la lista con todos visibles: hay que volver a ocultar
			enviado.remove(h.player.getUuid());
			// y si el que entra es el dueño, los demás lo acaban de recibir visible
			enviado.values().forEach(m -> m.remove(h.player.getUuid()));
			ServerPlayNetworking.send(h.player, new PenisS2C("tab_blanco", 0, nombres(server)));
		});
		ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> enviado.remove(h.player.getUuid()));
		CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(CommandManager.literal("oculto")
			.requires(Reglas::esDuenoFuente)
			.executes(c -> {
				c.getSource().sendFeedback(() -> Text.literal(oculto ? "Oculto en el Tab" : "Visible en el Tab"), false);
				return 1;
			})
			.then(CommandManager.literal("si").executes(c -> poner(c.getSource(), true)))
			.then(CommandManager.literal("no").executes(c -> poner(c.getSource(), false)))));
	}

	private static int poner(net.minecraft.server.command.ServerCommandSource f, boolean si) {
		oculto = si;
		try {
			Files.writeString(archivo(), si ? "si" : "no");
		} catch (IOException e) {
			// queda solo hasta que se reinicie
		}
		f.sendFeedback(() -> Text.literal(si ? "Oculto en el Tab" : "Visible en el Tab"), false);
		return 1;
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
		if (server.getTicks() % 10 != 0) {
			return;
		}
		List<ServerPlayerEntity> todos = server.getPlayerManager().getPlayerList();
		String ahora = nombres(server);
		if (!ahora.equals(ultimo)) {
			ultimo = ahora;
			PenisS2C p = new PenisS2C("tab_blanco", 0, ahora);
			for (ServerPlayerEntity j : todos) {
				ServerPlayNetworking.send(j, p);
			}
		}
		for (ServerPlayerEntity dueno : todos) {
			if (!Reglas.esDuenoJugador(dueno)) {
				continue;
			}
			for (ServerPlayerEntity otro : todos) {
				if (otro == dueno || Reglas.esDuenoJugador(otro)) {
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
