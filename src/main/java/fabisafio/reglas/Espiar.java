package fabisafio.reglas;

import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.GameMode;

/**
 * /r tp jugador: para los roleplayers (y el dueño). Los pone en espectador y en el mismo instante los lleva junto al jugador,
 * sin avisarle a nadie. /r salir los devuelve al modo que tenían. /montana los lleva al spawn (la cima de la montaña).
 */
public final class Espiar {
	private static final Map<UUID, GameMode> ANTES = new HashMap<>();

	private Espiar() {
	}

	public static void registrar() {
		CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(CommandManager.literal("r")
			.requires(Espiar::puede)
			.then(CommandManager.literal("tp")
				.then(CommandManager.argument("jugador", StringArgumentType.word())
					.suggests((c, b) -> {
						c.getSource().getServer().getPlayerManager().getPlayerList().stream()
							.filter(p -> !Reglas.esDuenoJugador(p) || Reglas.esDuenoFuente(c.getSource()))
							.forEach(p -> b.suggest(p.getGameProfile().getName()));
						return b.buildFuture();
					})
					.executes(c -> ir(c.getSource(), StringArgumentType.getString(c, "jugador")))))
			.then(CommandManager.literal("salir").executes(c -> salir(c.getSource())))
			.then(CommandManager.literal("zonas").executes(c -> zonas(c.getSource())))));
		// /montana: los roleplayers (y el dueño) vuelven al spawn, arriba de la montaña
		CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(CommandManager.literal("montana")
			.requires(Espiar::puede)
			.executes(c -> montana(c.getSource()))));
	}

	private static int montana(ServerCommandSource f) {
		ServerPlayerEntity yo = f.getPlayer();
		if (yo == null) {
			return 0;
		}
		net.minecraft.server.world.ServerWorld w = f.getServer().getOverworld();
		net.minecraft.util.math.BlockPos s = w.getSpawnPos();
		yo.teleport(w, s.getX() + 0.5, s.getY(), s.getZ() + 0.5, yo.getYaw(), yo.getPitch());
		yo.fallDistance = 0.0F;
		return 1;
	}

	private static boolean puede(ServerCommandSource f) {
		ServerPlayerEntity p = f.getPlayer();
		return p != null && Reglas.puedeEspiar(p);
	}

	private static int ir(ServerCommandSource f, String nombre) {
		ServerPlayerEntity yo = f.getPlayer();
		ServerPlayerEntity otro = f.getServer().getPlayerManager().getPlayer(nombre);
		if (otro != null && Reglas.esDuenoJugador(otro) && !Reglas.esDuenoFuente(f)) {
			// al dueño nadie lo visita: para los demás, no está conectado
			otro = null;
		}
		if (yo == null || otro == null || otro == yo) {
			aviso(f, otro == yo && otro != null ? "Ese eres tú" : "No está conectado");
			return 0;
		}
		GameMode actual = yo.interactionManager.getGameMode();
		if (actual != GameMode.SPECTATOR) {
			ANTES.put(yo.getUuid(), actual);
		}
		// primero espectador, luego el tp, los dos en este mismo tick
		yo.changeGameMode(GameMode.SPECTATOR);
		yo.teleport(otro.getServerWorld(), otro.getX(), otro.getY(), otro.getZ(), otro.getYaw(), otro.getPitch());
		return 1;
	}

	/** Las zonas donde más se ha matado hace poco: blancos para los meteoritos y los sustos. */
	private static int zonas(ServerCommandSource f) {
		java.util.List<fabisafio.granjas.Granjas.Caliente> l = fabisafio.granjas.Granjas.calientes(f.getServer(), 5);
		if (l.isEmpty()) {
			f.sendFeedback(() -> Text.literal("Nada"), false);
			return 0;
		}
		for (fabisafio.granjas.Granjas.Caliente c : l) {
			String dim = c.dim().endsWith("the_nether") ? "Nether" : c.dim().endsWith("the_end") ? "End" : c.dim().endsWith("overworld") ? "Overworld" : c.dim();
			f.sendFeedback(() -> Text.literal(c.x() + ", " + c.z() + " · " + dim + " · " + c.puntaje()), false);
		}
		return l.size();
	}

	private static int salir(ServerCommandSource f) {
		ServerPlayerEntity yo = f.getPlayer();
		if (yo == null) {
			return 0;
		}
		GameMode modo = ANTES.remove(yo.getUuid());
		yo.changeGameMode(modo == null ? GameMode.SURVIVAL : modo);
		return 1;
	}

	private static void aviso(ServerCommandSource f, String texto) {
		f.sendFeedback(() -> Text.literal(texto).formatted(Formatting.RED), false);
	}
}
