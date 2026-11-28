package fabisafio;

import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.BannedPlayerEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

/** Ruleta morada: expulsar o banear a un jugador 10 s después del anuncio. */
public final class Sanciones {
	public static final int EXPULSAR = 0;
	public static final int BAN = 1;
	private static final int TICKS_ESPERA = 200;
	private static final List<Pendiente> PENDIENTES = new ArrayList<>();
	private static long tick;

	private Sanciones() {
	}

	/** Los op de nivel 3 o más no se pueden sancionar. */
	public static boolean protegido(MinecraftServer server, ServerPlayerEntity p) {
		return server.getPermissionLevel(p.getGameProfile()) >= 3;
	}

	/** "30" = 30 min; también 30m, 2h, 1h30m, 1d. Devuelve segundos, 0 si no es válido. */
	public static long leerTiempo(String s) {
		if (s == null) {
			return 0L;
		}
		String t = s.trim().toLowerCase().replace(" ", "");
		if (t.isEmpty()) {
			return 0L;
		}
		try {
			if (t.matches("\\d+")) {
				return Long.parseLong(t) * 60L;
			}
			if (!t.matches("(\\d+d)?(\\d+h)?(\\d+m)?")) {
				return 0L;
			}
			long total = 0L;
			int d = t.indexOf('d');
			if (d >= 0) {
				total += Long.parseLong(t.substring(0, d)) * 86400L;
				t = t.substring(d + 1);
			}
			int h = t.indexOf('h');
			if (h >= 0) {
				total += Long.parseLong(t.substring(0, h)) * 3600L;
				t = t.substring(h + 1);
			}
			if (t.endsWith("m")) {
				total += Long.parseLong(t.substring(0, t.length() - 1)) * 60L;
			}
			return total;
		} catch (NumberFormatException e) {
			return 0L;
		}
	}

	public static String textoTiempo(long segundos) {
		long d = segundos / 86400L, h = segundos % 86400L / 3600L, m = segundos % 3600L / 60L;
		StringBuilder b = new StringBuilder();
		if (d > 0L) {
			b.append(d).append(d == 1L ? " día" : " días");
		}
		if (h > 0L) {
			if (!b.isEmpty()) {
				b.append(m > 0L ? ", " : " y ");
			}
			b.append(h).append(h == 1L ? " hora" : " horas");
		}
		if (m > 0L) {
			if (!b.isEmpty()) {
				b.append(" y ");
			}
			b.append(m).append(m == 1L ? " minuto" : " minutos");
		}
		return b.toString();
	}

	/** Se llama cuando sale el anuncio: la sanción se aplica 10 s después. */
	public static void programar(ServerPlayerEntity objetivo, int tipo, long segundos, String quien) {
		PENDIENTES.add(new Pendiente(tick + TICKS_ESPERA, objetivo.getUuid(), tipo, segundos, quien));
	}

	public static void tick(MinecraftServer server) {
		tick++;
		Iterator<Pendiente> it = PENDIENTES.iterator();
		while (it.hasNext()) {
			Pendiente s = it.next();
			if (tick < s.en) {
				continue;
			}
			it.remove();
			ServerPlayerEntity p = server.getPlayerManager().getPlayer(s.jugador);
			if (p == null || protegido(server, p)) {
				continue;
			}
			if (s.tipo == BAN) {
				Date ahora = new Date();
				Date hasta = new Date(ahora.getTime() + s.segundos * 1000L);
				String t = textoTiempo(s.segundos);
				server.getPlayerManager().getUserBanList().add(new BannedPlayerEntry(p.getGameProfile(), ahora, s.quien, hasta, "Ruleta morada: " + t + " de ban."));
				p.networkHandler.disconnect(Text.literal("Sanción de la ruleta morada.\n" + t + " de ban."));
			} else {
				p.networkHandler.disconnect(Text.literal("GG"));
			}
		}
	}

	public static void limpiar() {
		PENDIENTES.clear();
	}

	private record Pendiente(long en, UUID jugador, int tipo, long segundos, String quien) {
	}
}
