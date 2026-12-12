package fabisafio;

import fabisafio.red.PanelHolaC2S;
import fabisafio.red.PanelS2C;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

/**
 * Solo entra con el panel quien trae el de la versión vigente: el panel nuevo se presenta con una clave al entrar y,
 * si alguien tiene un panel (se nota porque escucha los paquetes del panel) y no se presenta, se le echa con un aviso.
 * Los paneles anteriores a la 2.42.0 no saben presentarse, así que quedan obsoletos.
 */
public final class PanelAcceso {
	/** Cuánto se espera la presentación (el cliente la manda apenas entra): 5 segundos. */
	private static final int ESPERA_TICKS = 100;
	/** jugador -> tick límite para presentarse. */
	private static final Map<UUID, Integer> PENDIENTES = new HashMap<>();
	private static int tick;

	private PanelAcceso() {
	}

	public static void registrar() {
		ServerPlayNetworking.registerGlobalReceiver(PanelHolaC2S.ID, (m, ctx) -> {
			if (PanelHolaC2S.CLAVE.equals(m.clave())) {
				PENDIENTES.remove(ctx.player().getUuid());
			}
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			if (ServerPlayNetworking.canSend(handler.player, PanelS2C.ID)) {
				PENDIENTES.put(handler.player.getUuid(), tick + ESPERA_TICKS);
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> PENDIENTES.remove(handler.player.getUuid()));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			tick++;
			if (PENDIENTES.isEmpty()) {
				return;
			}
			Iterator<Map.Entry<UUID, Integer>> it = PENDIENTES.entrySet().iterator();
			while (it.hasNext()) {
				Map.Entry<UUID, Integer> e = it.next();
				if (tick < e.getValue()) {
					continue;
				}
				it.remove();
				ServerPlayerEntity p = server.getPlayerManager().getPlayer(e.getKey());
				if (p != null) {
					p.networkHandler.disconnect(Text.literal("Tu panel de Fabisafío está desactualizado o no es para ti. Quita fabisafio-panel de la carpeta mods y vuelve a entrar."));
				}
			}
		});
	}
}
