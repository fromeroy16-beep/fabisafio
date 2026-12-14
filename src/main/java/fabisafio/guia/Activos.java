package fabisafio.guia;

import fabisafio.cambios.Cambios;
import fabisafio.cambios.Catalogo;
import fabisafio.momento.MomentoPenis;
import fabisafio.momento.Momentos;
import fabisafio.red.PenisS2C;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * Lo que está activo para la guía (G): los cambios de dificultad (naranja) y los Momentos Peñis (rojo), con su título y el
 * mensaje con que salieron. Se manda a todos cuando cambia y a quien entra.
 */
public final class Activos {
	/** Separa entradas y campos (tipo␟título␟mensaje). */
	public static final String ENTRE = "\u001e", CAMPO = "\u001f";
	private static String ultimo = "";
	private static long tick;

	private Activos() {
	}

	public static void registrar() {
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			if (++tick % 20L != 0L) {
				return;
			}
			String ahora = armar(s);
			if (!ahora.equals(ultimo)) {
				ultimo = ahora;
				PenisS2C p = new PenisS2C("activos", 0, ahora);
				// de paso, qué fabitas circulan (el cajero no ofrece las que aún no salen)
				PenisS2C f = new PenisS2C("fabitas", fabisafio.economia.Pago.bloqueadas(), "");
				for (ServerPlayerEntity j : s.getPlayerManager().getPlayerList()) {
					ServerPlayNetworking.send(j, p);
					ServerPlayNetworking.send(j, f);
				}
			}
		});
		ServerPlayConnectionEvents.JOIN.register((h, sender, s) -> {
			ServerPlayNetworking.send(h.player, new PenisS2C("activos", 0, armar(s)));
			ServerPlayNetworking.send(h.player, new PenisS2C("fabitas", fabisafio.economia.Pago.bloqueadas(), ""));
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> ultimo = "");
	}

	private static String armar(MinecraftServer s) {
		StringBuilder b = new StringBuilder();
		for (String id : MomentoPenis.activos()) {
			Momentos.Momento m = Momentos.de(id);
			if (m != null) {
				agregar(b, "rojo", m.nombre(), MomentoPenis.texto(id));
			}
		}
		for (String id : Cambios.activos()) {
			Catalogo.Cambio c = Catalogo.de(id);
			if (c != null) {
				agregar(b, "naranja", c.nombre(), Cambios.mensaje(s, id));
			}
		}
		return b.toString();
	}

	private static void agregar(StringBuilder b, String tipo, String titulo, String texto) {
		if (b.length() > 0) {
			b.append(ENTRE);
		}
		b.append(tipo).append(CAMPO).append(limpio(titulo)).append(CAMPO).append(limpio(texto));
	}

	private static String limpio(String t) {
		return t == null ? "" : t.replace(ENTRE, " ").replace(CAMPO, " ");
	}
}
