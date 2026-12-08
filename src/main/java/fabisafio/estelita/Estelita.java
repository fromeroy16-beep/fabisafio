package fabisafio.estelita;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

/** Estelita: fragmento, parte y cristal (9 a 1 a 1). No se genera en el mundo: solo se consigue por tradeo con el Aldeano Fabisafío. */
public final class Estelita {
	public static final Item FRAGMENTO = new Item(new Item.Settings());
	public static final Item PARTE = new Item(new Item.Settings());
	public static final Item CRISTAL = new Item(new Item.Settings());

	private Estelita() {
	}

	private static Identifier id(String n) {
		return Identifier.of("fabisafio", n);
	}

	public static void registrar() {
		Registry.register(Registries.ITEM, id("estelita_fragmento"), FRAGMENTO);
		Registry.register(Registries.ITEM, id("estelita_parte"), PARTE);
		Registry.register(Registries.ITEM, id("estelita_cristal"), CRISTAL);
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.INGREDIENTS).register(e -> e.addAfter(Items.NETHERITE_INGOT, FRAGMENTO, PARTE, CRISTAL));
	}
}
