package fabisafio.economia.epica;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;

/** La puerta VIP (2 de ancho por 4 de alto con la corona): siempre cerrada, solo teletransporta a quien usa un pase. */
public final class PuertaVip {
	public static final Identifier ID = Identifier.of("fabisafio", "puerta_vip");
	public static final Block BLOQUE = new PuertaVipBloque(AbstractBlock.Settings.create()
		.mapColor(MapColor.PURPLE)
		.strength(-1.0F, 3600000.0F)
		.sounds(BlockSoundGroup.METAL)
		.nonOpaque()
		.luminance(s -> 5));
	public static final Item ITEM = new BlockItem(BLOQUE, new Item.Settings());

	private PuertaVip() {
	}

	public static void registrar() {
		Registry.register(Registries.BLOCK, ID, BLOQUE);
		Registry.register(Registries.ITEM, ID, ITEM);
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.OPERATOR).register(e -> e.add(ITEM));
	}
}
