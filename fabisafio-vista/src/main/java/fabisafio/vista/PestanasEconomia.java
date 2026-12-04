package fabisafio.vista;

import fabisafio.aldeano.Aldeano;
import fabisafio.economia.Cajero;
import fabisafio.economia.Fabitas;
import fabisafio.economia.Tragamonedas;
import fabisafio.economia.mesa.JuegoMesa;
import fabisafio.economia.mesa.Mesa;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemGroups;

/** Las monedas, el cajero y el aldeano también salen en "Bloques funcionales", pero solo para operadores. */
final class PestanasEconomia {
	private PestanasEconomia() {
	}

	static void registrar() {
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.FUNCTIONAL).register(e -> {
			ClientPlayerEntity jugador = MinecraftClient.getInstance().player;
			if (e.shouldShowOpRestrictedItems() || (jugador != null && jugador.hasPermissionLevel(2))) {
				e.add(Cajero.ITEM);
				e.add(Tragamonedas.ITEM);
				e.add(Aldeano.ITEM);
				e.add(Aldeano.LLAVE);
				e.add(fabisafio.pool.Pool.ITEM);
				for (JuegoMesa j : JuegoMesa.VALORES) {
					if (j.disponible) {
						e.add(Mesa.ITEMS.get(j));
					}
				}
				e.add(Fabitas.DE_1);
				e.add(Fabitas.DE_10);
				e.add(Fabitas.DE_100);
			}
		});
	}
}
