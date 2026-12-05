package fabisafio.meteoritos;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

/** Solo el registro del meteorito (igual que el servidor) para que el cliente lo reconozca. */
public final class Meteoritos {
	public static final Identifier ID = Identifier.of("fabisafio", "meteorito");
	public static EntityType<MeteoritoEntity> METEORITO;
	public static final Identifier ID_PALO = Identifier.of("fabisafio", "palo_meteorito");
	public static Item PALO;

	private Meteoritos() {
	}

	public static void registrar() {
		METEORITO = Registry.register(Registries.ENTITY_TYPE, ID, FabricEntityTypeBuilder.<MeteoritoEntity>create(SpawnGroup.MISC, MeteoritoEntity::new)
			.dimensions(EntityDimensions.fixed(2.0F, 2.0F)).trackRangeChunks(28).trackedUpdateRate(1).forceTrackedVelocityUpdates(true)
			.fireImmune().disableSaving().build());
		PALO = Registry.register(Registries.ITEM, ID_PALO, new PaloMeteorito(new Item.Settings().maxCount(1).rarity(Rarity.EPIC).fireproof()));
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.OPERATOR).register(e -> e.add(PALO));
	}
}
