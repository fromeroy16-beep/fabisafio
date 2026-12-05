package fabisafio.totem;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

/** Los tótems como objetos; lo que hacen al salvarte lo decide el servidor. */
public final class Totems {
	public static final Item NUTRI = new Item(nuevo());
	public static final Item ECUADOR = new Item(nuevo());
	public static final Item FABI = new Item(nuevo());

	private Totems() {
	}

	private static Item.Settings nuevo() {
		return new Item.Settings().maxCount(1).rarity(Rarity.UNCOMMON);
	}

	public static void registrar() {
		Registry.register(Registries.ITEM, Identifier.of("fabisafio", "totem_nutri"), NUTRI);
		Registry.register(Registries.ITEM, Identifier.of("fabisafio", "totem_ecuador"), ECUADOR);
		Registry.register(Registries.ITEM, Identifier.of("fabisafio", "totem_fabi"), FABI);
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(e -> e.addAfter(Items.TOTEM_OF_UNDYING, NUTRI, ECUADOR, FABI));
	}
}
