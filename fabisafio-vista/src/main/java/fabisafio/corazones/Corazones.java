package fabisafio.corazones;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

/** Los tres corazones como objetos comestibles; lo que hacen lo decide el servidor. */
public final class Corazones {
	public static final Item ROJO = new Item(new Item.Settings()
		.food(new FoodComponent.Builder().nutrition(0).saturationModifier(0.0F).alwaysEdible().build()));
	public static final Item ABSORCION = new Item(new Item.Settings().maxCount(16)
		.food(new FoodComponent.Builder().nutrition(0).saturationModifier(0.0F).alwaysEdible().build()));
	public static final Item ECUADOR = new Item(new Item.Settings().maxCount(16)
		.food(new FoodComponent.Builder().nutrition(0).saturationModifier(0.0F).alwaysEdible().build()));

	private Corazones() {
	}

	public static void registrar() {
		Registry.register(Registries.ITEM, Identifier.of("fabisafio", "corazon_rojo"), ROJO);
		Registry.register(Registries.ITEM, Identifier.of("fabisafio", "corazon_absorcion"), ABSORCION);
		Registry.register(Registries.ITEM, Identifier.of("fabisafio", "corazon_ecuador"), ECUADOR);
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.FOOD_AND_DRINK).register(e -> e.addAfter(Items.ENCHANTED_GOLDEN_APPLE, ROJO, ABSORCION, ECUADOR));
	}
}
