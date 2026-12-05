package fabisafio.bunker;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.block.StairsBlock;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;

/** Los bloques del edificio del búnker: ladrillo, escalera, piso y bloque de peligro. */
public final class BloquesBunker {
	public static final Block LADRILLO = new LadrilloBunkerBloque(AbstractBlock.Settings.create()
		.mapColor(MapColor.GRAY).strength(3.0F, 12.0F).sounds(BlockSoundGroup.DEEPSLATE_BRICKS).requiresTool());
	public static final Block ESCALERA = new StairsBlock(LADRILLO.getDefaultState(), AbstractBlock.Settings.create()
		.mapColor(MapColor.GRAY).strength(3.0F, 12.0F).sounds(BlockSoundGroup.DEEPSLATE_BRICKS).requiresTool());
	public static final Block PISO = new Block(AbstractBlock.Settings.create()
		.mapColor(MapColor.BROWN).strength(2.0F, 8.0F).sounds(BlockSoundGroup.STONE).requiresTool());
	public static final Block PELIGRO = new Block(AbstractBlock.Settings.create()
		.mapColor(MapColor.YELLOW).strength(3.0F, 12.0F).sounds(BlockSoundGroup.DEEPSLATE_BRICKS).requiresTool());

	private BloquesBunker() {
	}

	static void registrar() {
		Block[] bloques = {LADRILLO, ESCALERA, PISO, PELIGRO};
		String[] nombres = {"ladrillo_bunker", "escalera_bunker", "piso_bunker", "peligro_bunker"};
		for (int i = 0; i < bloques.length; i++) {
			Identifier id = Identifier.of("fabisafio", nombres[i]);
			Registry.register(Registries.BLOCK, id, bloques[i]);
			Item item = new BlockItem(bloques[i], new Item.Settings());
			Registry.register(Registries.ITEM, id, item);
			ItemGroupEvents.modifyEntriesEvent(ItemGroups.OPERATOR).register(e -> e.add(item));
		}
	}
}
