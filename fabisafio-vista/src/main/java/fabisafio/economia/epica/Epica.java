package fabisafio.economia.epica;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.MapColor;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;

/** De la zona épica el cliente solo conoce la taquilla; el pase, la zona y los comandos son del servidor. */
public final class Epica {
	public static final Identifier ID_TAQUILLA = Identifier.of("fabisafio", "taquilla");
	public static final TaquillaBloque TAQUILLA = new TaquillaBloque(AbstractBlock.Settings.create()
		.mapColor(MapColor.PURPLE)
		.strength(-1.0F, 3600000.0F)
		.sounds(BlockSoundGroup.METAL));
	public static final Item ITEM_TAQUILLA = new BlockItem(TAQUILLA, new Item.Settings());

	private Epica() {
	}

	public static void registrar() {
		Registry.register(Registries.BLOCK, ID_TAQUILLA, TAQUILLA);
		Registry.register(Registries.ITEM, ID_TAQUILLA, ITEM_TAQUILLA);
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.OPERATOR).register(e -> e.add(ITEM_TAQUILLA));
		PaseVip.registrar();
		PuertaVip.registrar();
	}
}
