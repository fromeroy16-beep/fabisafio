package fabisafio.cliente.reglas;

import fabisafio.red.ReglasS2C;
import fabisafio.reglas.Patrones;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;

/** Saca de las pestañas del creativo lo que el servidor le bloqueó a este jugador (se nota al volver a entrar si ya había abierto el creativo). */
public final class ReglasCliente {
	private static volatile List<String> bloqueados = List.of();

	private ReglasCliente() {
	}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(ReglasS2C.ID, (m, ctx) -> bloqueados = List.copyOf(m.bloqueados()));
		ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> bloqueados = List.of());
		ItemGroupEvents.MODIFY_ENTRIES_ALL.register((grupo, entradas) -> {
			List<String> b = bloqueados;
			if (b.isEmpty()) {
				return;
			}
			entradas.getDisplayStacks().removeIf(s -> Patrones.coincide(s, b));
			entradas.getSearchTabStacks().removeIf(s -> Patrones.coincide(s, b));
		});
	}
}
