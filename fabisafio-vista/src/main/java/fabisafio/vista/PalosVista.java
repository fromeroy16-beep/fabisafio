package fabisafio.vista;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

/** Los 5 palos del coliseo y del Peñis, registrados en el cliente con el mismo nombre que en el servidor (sin comportamiento: lo hace el servidor). */
public final class PalosVista {
	private PalosVista() {
	}

	private static Item palo() {
		return new Item(new Item.Settings().maxCount(1).rarity(Rarity.EPIC).component(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true));
	}

	public static void registrar() {
		Registry.register(Registries.ITEM, Identifier.of("fabisafio", "fragmento_emblema"), new Item(new Item.Settings().rarity(Rarity.UNCOMMON)));
		Registry.register(Registries.ITEM, Identifier.of("fabisafio", "emblema_gladiador"), new Item(new Item.Settings().rarity(Rarity.RARE)));
		Registry.register(Registries.ITEM, Identifier.of("fabisafio", "punta_jabalina"), new Item(new Item.Settings().rarity(Rarity.RARE)));
		Item jabalina = new fabisafio.coliseo.JabalinaItem(fabisafio.coliseo.JabalinaItem.ajustes());
		Registry.register(Registries.ITEM, Identifier.of("fabisafio", "jabalina"), jabalina);
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(g -> g.add(jabalina));
		Item brute = palo();
		Item golem = palo();
		Item rey = palo();
		Item penis = palo();
		Item purga = palo();
		Registry.register(Registries.ITEM, Identifier.of("fabisafio", "palo_brute"), brute);
		Registry.register(Registries.ITEM, Identifier.of("fabisafio", "palo_golem"), golem);
		Registry.register(Registries.ITEM, Identifier.of("fabisafio", "palo_rey"), rey);
		Registry.register(Registries.ITEM, Identifier.of("fabisafio", "palo_penis"), penis);
		Registry.register(Registries.ITEM, Identifier.of("fabisafio", "palo_purga"), purga);
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.OPERATOR).register(g -> {
			g.add(brute);
			g.add(golem);
			g.add(rey);
			g.add(penis);
			g.add(purga);
		});
	}
}
