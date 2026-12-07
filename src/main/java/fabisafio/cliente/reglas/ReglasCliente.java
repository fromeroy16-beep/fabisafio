package fabisafio.cliente.reglas;

import fabisafio.red.ReglasS2C;
import fabisafio.reglas.Patrones;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;

/** Saca de las pestañas del creativo lo que el servidor le bloqueó a este jugador (se nota al volver a entrar si ya había abierto el creativo). */
public final class ReglasCliente {
	private static volatile ReglasS2C reglas = new ReglasS2C(false, List.of(), List.of());

	private ReglasCliente() {
	}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(ReglasS2C.ID, (m, ctx) -> reglas = m);
		ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> reglas = new ReglasS2C(false, List.of(), List.of()));
		ItemGroupEvents.MODIFY_ENTRIES_ALL.register((grupo, entradas) -> {
			ReglasS2C r = reglas;
			if (!r.soloEsos() && r.objetos().isEmpty()) {
				return;
			}
			entradas.getDisplayStacks().removeIf(s -> Patrones.prohibido(s, r.soloEsos(), r.objetos(), r.excepciones()));
			entradas.getSearchTabStacks().removeIf(s -> Patrones.prohibido(s, r.soloEsos(), r.objetos(), r.excepciones()));
		});
	}
}
