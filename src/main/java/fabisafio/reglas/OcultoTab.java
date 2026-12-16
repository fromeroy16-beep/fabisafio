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
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * Camuflaje del dueño (/camuflaje si|no, se guarda entre reinicios). Con el camuflaje puesto, para los demás el dueño no está
 * en el servidor: fuera del Tab y de /list, sin cuerpo, sin sonidos, sin mensajes de entrar/salir/morir/logros, fuera del
 * contador de la lista de servidores, y sus comandos (@a, por nombre, /tp, /msg…) no lo encuentran. Los mixins preguntan a
 * {@link #camuflado}.
 */
public final class OcultoTab {
	private static boolean activo = false;
	private static String ultimo = "\u0000";
	/** Por cada jugador que mira: a qué dueño le mandamos "oculto" (true) o "visible" (false) la última vez. */
	private static final Map<UUID, Map<UUID, Boolean>> enviado = new HashMap<>();

	private OcultoTab() {
	}

	public static boolean activo() {
		return activo;
	}

	/** Este jugador es el dueño y está camuflado. */
	public static boolean camuflado(Object e) {
		return activo && e instanceof ServerPlayerEntity p && Reglas.esDuenoJugador(p);
	}

	/** Este que mira (jugador o comando) no tiene que ver al dueño camuflado. */
	public static boolean noVe(ServerCommandSource f) {
		return activo && !Reglas.esDuenoFuente(f);
	}

	public static boolean noVe(ServerPlayerEntity quien) {
		return activo && !Reglas.esDuenoJugador(quien);
	}

	/** El texto lleva el nombre del dueño (para los avisos de entrar, salir, morir y logros). */
	public static boolean nombra(Object arg) {
		String n = Reglas.nombreDueno();
		if (n == null || arg == null) {
			return false;
		}
		String s = arg instanceof Text t ? t.getString() : String.valueOf(arg);
		return s.toLowerCase().contains(n.toLowerCase());
	}

	private static Path archivo() {
		return FabricLoader.getInstance().getConfigDir().resolve("fabisafio-camuflaje.txt");
	}

	public static void registrar() {
		try {
			Path a = archivo();
			activo = Files.exists(a) && Files.readString(a).trim().equals("si");
		} catch (IOException e) {
			activo = false;
		}
		ServerTickEvents.END_SERVER_TICK.register(OcultoTab::tick);
		ServerPlayConnectionEvents.JOIN.register((h, s, server) -> {
			// al entrar, el servidor le manda la lista con todos visibles (y a los demás, al que entra): ocultar al tiro
			enviado.remove(h.player.getUuid());
			enviado.values().forEach(m -> m.remove(h.player.getUuid()));
			ServerPlayNetworking.send(h.player, new PenisS2C("tab_blanco", 0, nombres(server)));
			sincronizar(server);
		});
		ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> enviado.remove(h.player.getUuid()));
		CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(CommandManager.literal("camuflaje")
			.requires(Reglas::esDuenoFuente)
			.executes(c -> {
				c.getSource().sendFeedback(() -> Text.literal(activo ? "Camuflaje: activado" : "Camuflaje: desactivado"), false);
				return 1;
			})
			.then(CommandManager.literal("si").executes(c -> poner(c.getSource(), true)))
			.then(CommandManager.literal("no").executes(c -> poner(c.getSource(), false)))));
	}

	private static int poner(ServerCommandSource f, boolean si) {
		MinecraftServer server = f.getServer();
		if (si != activo) {
			// para los demás, el dueño "se va" o "llega" como si saliera o entrara de verdad
			for (ServerPlayerEntity dueno : server.getPlayerManager().getPlayerList()) {
				if (!Reglas.esDuenoJugador(dueno)) {
					continue;
				}
				Text aviso = Text.translatable(si ? "multiplayer.player.left" : "multiplayer.player.joined", dueno.getDisplayName())
					.formatted(Formatting.YELLOW);
				for (ServerPlayerEntity otro : server.getPlayerManager().getPlayerList()) {
					if (!Reglas.esDuenoJugador(otro)) {
						otro.sendMessage(aviso, false);
					}
				}
			}
		}
		activo = si;
		try {
			Files.writeString(archivo(), si ? "si" : "no");
		} catch (IOException e) {
			// queda solo hasta que se reinicie
		}
		sincronizar(server);
		// que el cuerpo desaparezca o vuelva a aparecer para los que están cerca
		for (ServerPlayerEntity dueno : server.getPlayerManager().getPlayerList()) {
			if (Reglas.esDuenoJugador(dueno)) {
				dueno.getServerWorld().getChunkManager().updatePosition(dueno);
			}
		}
		f.sendFeedback(() -> Text.literal(si ? "Camuflaje activado: para los demás no estás en el servidor" : "Camuflaje desactivado"), false);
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
		String ahora = nombres(server);
		if (!ahora.equals(ultimo)) {
			ultimo = ahora;
			PenisS2C p = new PenisS2C("tab_blanco", 0, ahora);
			for (ServerPlayerEntity j : server.getPlayerManager().getPlayerList()) {
				ServerPlayNetworking.send(j, p);
			}
		}
		sincronizar(server);
		if (activo && server.getTicks() % 40 == 0) {
			for (ServerPlayerEntity d : server.getPlayerManager().getPlayerList()) {
				if (Reglas.esDuenoJugador(d)) {
					d.sendMessage(Text.literal("Camuflaje activo").formatted(Formatting.GRAY), true);
				}
			}
		}
	}

	private static void sincronizar(MinecraftServer server) {
		List<ServerPlayerEntity> todos = server.getPlayerManager().getPlayerList();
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
				if (antes == null ? !activo : antes == activo) {
					continue;
				}
				otro.networkHandler.sendPacket(paquete(dueno, !activo));
				m.put(dueno.getUuid(), activo);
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
