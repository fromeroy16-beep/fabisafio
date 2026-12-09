package fabisafio.cliente.reglas;

import fabisafio.Fabisafio;
import fabisafio.red.ReglasS2C;
import fabisafio.reglas.Patrones;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemGroups;
import net.minecraft.resource.featuretoggle.FeatureSet;

/** Saca de las pestañas del creativo lo que el servidor le bloqueó a este jugador; al cambiar las reglas las pestañas se rearman solas. */
public final class ReglasCliente {
	private static volatile ReglasS2C reglas = new ReglasS2C(false, List.of(), List.of());

	private ReglasCliente() {
	}

	/** Las pestañas del creativo se arman una vez y se guardan: para que un objeto vuelva (o se vaya) hay que pedir que se armen de nuevo. */
	private static void rearmar() {
		MinecraftClient mc = MinecraftClient.getInstance();
		ClientPlayerEntity p = mc.player;
		if (p == null || p.networkHandler == null) {
			return;
		}
		try {
			FeatureSet funciones = p.networkHandler.getEnabledFeatures();
			boolean op = mc.options.getOperatorItemsTab().getValue() && p.isCreativeLevelTwoOp();
			// el juego solo rearma si cambia algo del contexto: se cambia y se devuelve
			ItemGroups.updateDisplayContext(funciones, !op, p.networkHandler.getRegistryManager());
			ItemGroups.updateDisplayContext(funciones, op, p.networkHandler.getRegistryManager());
		} catch (RuntimeException e) {
			Fabisafio.LOG.warn("No se pudieron rearmar las pestañas del creativo", e);
		}
	}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(ReglasS2C.ID, (m, ctx) -> {
			boolean cambio = !m.equals(reglas);
			reglas = m;
			if (cambio) {
				rearmar();
			}
		});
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
