package fabisafio;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;

/** Comandos cortos para operadores: /s /c /a /sp (modo de juego) y /dia /noche /sol /lluvia /tormenta. */
final class Atajos {
	private static final String[][] MODOS = {{"s", "survival"}, {"c", "creative"}, {"a", "adventure"}, {"sp", "spectator"}};
	private static final String[][] MUNDO = {
		{"dia", "time set day"}, {"noche", "time set night"},
		{"sol", "weather clear"}, {"lluvia", "weather rain"}, {"tormenta", "weather thunder"}
	};

	private Atajos() {
	}

	static void registrar(CommandDispatcher<ServerCommandSource> d) {
		for (String[] m : MODOS) {
			String modo = m[1];
			d.register(CommandManager.literal(m[0])
				.requires(s -> s.hasPermissionLevel(2))
				.executes(c -> correr(c.getSource(), "gamemode " + modo))
				.then(CommandManager.argument("jugadores", EntityArgumentType.players())
					.executes(c -> {
						int n = 0;
						for (ServerPlayerEntity p : EntityArgumentType.getPlayers(c, "jugadores")) {
							n += correr(c.getSource(), "gamemode " + modo + " " + p.getGameProfile().getName());
						}
						return n;
					})));
		}
		for (String[] m : MUNDO) {
			String cmd = m[1];
			d.register(CommandManager.literal(m[0])
				.requires(s -> s.hasPermissionLevel(2))
				.executes(c -> correr(c.getSource(), cmd)));
		}
	}

	private static int correr(ServerCommandSource src, String comando) {
		src.getServer().getCommandManager().executeWithPrefix(src, comando);
		return 1;
	}
}
