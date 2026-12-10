package fabisafio.limusina;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

/** Limusina voladora para 8 personas (rueda en el suelo, vuela en el aire). */
public class Limusina implements ModInitializer {
	public static final String ID_MOD = "fabisafio_limusina";

	public static final EntityType<LimusinaEntity> TIPO = Registry.register(Registries.ENTITY_TYPE,
		Identifier.of(ID_MOD, "limusina"),
		EntityType.Builder.<LimusinaEntity>create(LimusinaEntity::new, SpawnGroup.MISC)
			.dimensions(5.0f, 2.2f).maxTrackingRange(10).trackingTickInterval(2).build("limusina"));

	public static final Item ITEM = Registry.register(Registries.ITEM, Identifier.of(ID_MOD, "limusina"),
		new LimusinaItem(new Item.Settings().maxCount(1)));

	@Override
	public void onInitialize() {
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(e -> e.add(ITEM));
	}
}
