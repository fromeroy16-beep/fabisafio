package fabisafio.creepers.metal;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/**
 * Armadura apagada: las piezas siguen puestas y no se gastan, pero dan 0 de protección y de dureza mientras dura.
 * El modificador lleva un nombre fijo: Fabisafío (el mod principal) lo reconoce para quitar también la protección de los encantamientos.
 */
public final class ArmaduraApagada {
	public static final Identifier ID = Identifier.of("fabisafio_creepers", "armadura_apagada");
	private static final Map<UUID, Long> hasta = new HashMap<>();

	private ArmaduraApagada() {
	}

	private static List<RegistryEntry<EntityAttribute>> atributos() {
		return List.of(EntityAttributes.GENERIC_ARMOR, EntityAttributes.GENERIC_ARMOR_TOUGHNESS);
	}

	public static void apagar(ServerPlayerEntity p, int ticks) {
		if (p.getServer() == null) {
			return;
		}
		hasta.put(p.getUuid(), p.getServer().getTicks() + (long) ticks);
		for (RegistryEntry<EntityAttribute> a : atributos()) {
			EntityAttributeInstance i = p.getAttributeInstance(a);
			if (i != null && !i.hasModifier(ID)) {
				i.addTemporaryModifier(new EntityAttributeModifier(ID, -1024.0, EntityAttributeModifier.Operation.ADD_VALUE));
			}
		}
		ServerPlayNetworking.send(p, new ArmaduraPayload(ticks));
	}

	private static void quitar(ServerPlayerEntity p) {
		for (RegistryEntry<EntityAttribute> a : atributos()) {
			EntityAttributeInstance i = p.getAttributeInstance(a);
			if (i != null) {
				i.removeModifier(ID);
			}
		}
	}

	public static void registrar() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (hasta.isEmpty()) {
				return;
			}
			long ahora = server.getTicks();
			Iterator<Map.Entry<UUID, Long>> it = hasta.entrySet().iterator();
			while (it.hasNext()) {
				Map.Entry<UUID, Long> e = it.next();
				if (ahora >= e.getValue()) {
					ServerPlayerEntity p = server.getPlayerManager().getPlayer(e.getKey());
					if (p != null) {
						quitar(p);
					}
					it.remove();
				}
			}
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((viejo, nuevo, vivo) -> {
			if (!vivo) {
				quitar(nuevo);
				hasta.remove(nuevo.getUuid());
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> hasta.remove(handler.getPlayer().getUuid()));
	}
}
