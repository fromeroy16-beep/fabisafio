package fabisafio.economia;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.MapColor;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;

/** El cajero (2 de alto): ahí se ingresan y se sacan las monedas. Lo ponen los operadores. */
public final class Cajero {
	public static final Identifier ID = Identifier.of("fabisafio", "cajero");
	public static final CajeroBloque BLOQUE = new CajeroBloque(AbstractBlock.Settings.create()
		.mapColor(MapColor.LIGHT_GRAY)
		.strength(-1.0F, 3600000.0F)
		.sounds(BlockSoundGroup.METAL)
		.nonOpaque()
		.pistonBehavior(PistonBehavior.BLOCK));
	public static final Item ITEM = new BlockItem(BLOQUE, new Item.Settings());

	private Cajero() {
	}

	public static void registrar() {
		Registry.register(Registries.BLOCK, ID, BLOQUE);
		Registry.register(Registries.ITEM, ID, ITEM);
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.OPERATOR).register(e -> e.add(ITEM));
	}
}
