package fabisafio.agujero;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

/** El registro del agujero negro (la entidad que jala a los jugadores) y de su paquete. */
public final class AgujeroNegro {
	public static final Identifier ID = Identifier.of("fabisafio", "agujero_negro");
	public static EntityType<AgujeroNegroEntity> TIPO;

	private AgujeroNegro() {
	}

	public static void registrar() {
		TIPO = Registry.register(Registries.ENTITY_TYPE, ID, EntityType.Builder.<AgujeroNegroEntity>create(AgujeroNegroEntity::new, SpawnGroup.MISC)
			.dimensions(1.0F, 1.0F).maxTrackingRange(32).trackingTickInterval(20).makeFireImmune().disableSaving().build(ID.toString()));
		AgujeroNet.init();
	}
}
