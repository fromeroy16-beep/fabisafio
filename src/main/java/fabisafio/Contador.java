package fabisafio;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import fabisafio.red.PenisS2C;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

/** /contador <tiempo> y /contador parar: el contador de arriba al centro (solo números), para todos. */
final class Contador {
	private static long finMs = -1L;

	private Contador() {
	}

	static void registrar(CommandDispatcher<ServerCommandSource> d) {
		d.register(CommandManager.literal("contador")
			.requires(s -> s.hasPermissionLevel(2))
			.then(CommandManager.literal("parar").executes(c -> {
				parar(c.getSource().getServer());
				c.getSource().sendFeedback(() -> Text.literal("Contador quitado."), false);
				return 1;
			}))
			.then(CommandManager.argument("tiempo", StringArgumentType.word()).executes(c -> {
				int s = segundos(StringArgumentType.getString(c, "tiempo"));
				if (s <= 0) {
					c.getSource().sendError(Text.literal("Tiempo no válido. Ej.: 5:00, 90s, 5m, 1h"));
					return 0;
				}
				empezar(c.getSource().getServer(), s);
				c.getSource().sendFeedback(() -> Text.literal("Contador: " + reloj(s)), false);
				return 1;
			})));
	}

	static void empezar(MinecraftServer server, int segundos) {
		finMs = System.currentTimeMillis() + segundos * 1000L;
		enviar(server, segundos);
	}

	static void parar(MinecraftServer server) {
		finMs = -1L;
		enviar(server, -1);
	}

	/** Al entrar: el que llega ve lo que queda del contador. */
	static void alEntrar(ServerPlayerEntity p) {
		if (finMs > System.currentTimeMillis()) {
			ServerPlayNetworking.send(p, new PenisS2C("contador", (int) ((finMs - System.currentTimeMillis() + 999L) / 1000L)));
		}
	}

	private static void enviar(MinecraftServer server, int segundos) {
		PenisS2C c = new PenisS2C("contador", segundos);
		for (ServerPlayerEntity j : server.getPlayerManager().getPlayerList()) {
			ServerPlayNetworking.send(j, c);
		}
	}

	/** "5" (minutos), "90s", "5m", "1h", "1:30" (mm:ss) o "1:00:00" (hh:mm:ss). 0 si no se entiende. */
	static int segundos(String t) {
		String s = t.trim().toLowerCase();
		try {
			if (s.matches("\\d+")) {
				return Integer.parseInt(s) * 60;
			}
			if (s.matches("\\d+[smh]")) {
				int n = Integer.parseInt(s.substring(0, s.length() - 1));
				char u = s.charAt(s.length() - 1);
				return u == 's' ? n : u == 'm' ? n * 60 : n * 3600;
			}
			if (s.matches("\\d+(:\\d{1,2}){1,2}")) {
				String[] p = s.split(":");
				int total = 0;
				for (String x : p) {
					total = total * 60 + Integer.parseInt(x);
				}
				return total;
			}
		} catch (NumberFormatException e) {
			return 0;
		}
		return 0;
	}

	private static String reloj(int s) {
		return s >= 3600 ? String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60) : String.format("%d:%02d", s / 60, s % 60);
	}
}
