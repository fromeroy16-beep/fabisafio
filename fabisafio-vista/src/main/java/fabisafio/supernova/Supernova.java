package fabisafio.supernova;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

/** Solo el registro de la estrella y de su paquete (igual que el servidor) para que el cliente los reconozca. */
public final class Supernova {
	public static final Identifier ID = Identifier.of("fabisafio", "supernova");
	public static EntityType<SupernovaEntity> SUPERNOVA;

	private Supernova() {
	}

	public static void registrar() {
		SUPERNOVA = Registry.register(Registries.ENTITY_TYPE, ID, EntityType.Builder.<SupernovaEntity>create(SupernovaEntity::new, SpawnGroup.MISC)
			.dimensions(0.5F, 0.5F).maxTrackingRange(32).trackingTickInterval(20).makeFireImmune().disableSaving().build(ID.toString()));
		SupernovaNet.init();
	}
}
