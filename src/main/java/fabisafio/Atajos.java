package fabisafio;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;

/** Comandos cortos para operadores: /s /c /a /sp (modo de juego, solo para uno mismo) y /dia /noche /sol /lluvia /tormenta. */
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
				// solo para uno mismo: no se le puede cambiar el modo a otro jugador
				.executes(c -> {
					c.getSource().getPlayerOrThrow();
					return correr(c.getSource(), "gamemode " + modo);
				}));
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
