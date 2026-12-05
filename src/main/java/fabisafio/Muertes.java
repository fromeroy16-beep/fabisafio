package fabisafio;

import fabisafio.red.PenisS2C;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * Muertes de jugadores:
 *  - el tótem se revisa antes que nada (antes que el mod de ángeles): con un tótem en la mano te salva como siempre;
 *  - al morir alguien, a todos les sale la animación de muerte de Peñis con su risa y el mensaje de muerte.
 */
public final class Muertes {
	private static final Identifier FASE_TOTEM = Identifier.of("fabisafio", "totem");

	private Muertes() {
	}

	public static void registrar() {
		ServerLivingEntityEvents.ALLOW_DEATH.addPhaseOrdering(FASE_TOTEM, Event.DEFAULT_PHASE);
		ServerLivingEntityEvents.ALLOW_DEATH.register(FASE_TOTEM, (e, fuente, cuanto) -> {
			if (e instanceof ServerPlayerEntity p && !p.isSpectator()) {
				try {
					// primero los tótems de Fabisafío, después el de Minecraft (ninguno sirve contra /kill ni el vacío)
					if (fabisafio.totem.Totems.usar(p, fuente)
						|| ((fabisafio.mixin.UsarTotemAccess) p).fabisafio$usarTotem(fuente)) {
						return false;
					}
					fabisafio.corazones.Corazones.quitar(p);
				} catch (RuntimeException ex) {
					Fabisafio.LOG.error("[muerte] falló el tótem", ex);
				}
			}
			return true;
		});
		// sin el mod de ángeles (o con él apagado) la muerte es la normal de Minecraft
		ServerLivingEntityEvents.AFTER_DEATH.register((e, fuente) -> {
			if (e instanceof ServerPlayerEntity p && p.getServer() != null) {
				anunciar(p.getServer(), p);
			}
		});
	}

	public static void anunciar(MinecraftServer server, ServerPlayerEntity muerto) {
		// va como texto de Minecraft (no ya traducido): así cada uno lo lee en el idioma de su juego
		String msg;
		try {
			Text t = muerto.getDamageTracker().getDeathMessage();
			msg = Text.Serialization.toJsonString(t, muerto.getRegistryManager());
		} catch (RuntimeException ex) {
			msg = Text.Serialization.toJsonString(Text.literal(muerto.getName().getString() + " murió"), muerto.getRegistryManager());
		}
		PenisS2C carga = new PenisS2C("muerte", 0, msg);
		for (ServerPlayerEntity q : server.getPlayerManager().getPlayerList()) {
			ServerPlayNetworking.send(q, carga);
		}
	}
}
