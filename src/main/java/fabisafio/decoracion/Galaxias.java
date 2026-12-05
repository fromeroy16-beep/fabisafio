package fabisafio.decoracion;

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

/**
 * Bloques y alfombras VIP con la nebulosa del cielo morado y ocho tipos de galaxia (cada uno con su textura suave de 256 px).
 * Son de decoración: los operadores los sacan de la pestaña de operador, no se rompen en supervivencia y dan algo de luz.
 */
public final class Galaxias {
	/** Nombre de archivo de la textura, nombre en español y en inglés. */
	public static final String[][] TIPOS = {
		{"nebulosa", "nebulosa", "nebula"},
		{"espiral_azul", "espiral azul", "blue spiral"},
		{"espiral_rosa", "espiral rosa", "pink spiral"},
		{"barrada_dorada", "barrada dorada", "golden barred spiral"},
		{"eliptica_naranja", "elíptica", "elliptical"},
		{"canto_dorada", "de canto", "edge-on"},
		{"irregular_cian", "irregular", "irregular"},
		{"anillo_azul", "anillo", "ring"},
		{"campo_lejano", "campo profundo", "deep field"},
	};

	public static final Block[] BLOQUES = new Block[TIPOS.length];
	public static final Block[] ALFOMBRAS = new Block[TIPOS.length];
	public static final Item[] ITEMS_BLOQUE = new Item[TIPOS.length];
	public static final Item[] ITEMS_ALFOMBRA = new Item[TIPOS.length];

	static {
		for (int i = 0; i < TIPOS.length; i++) {
			BLOQUES[i] = new Block(AbstractBlock.Settings.create()
				.mapColor(MapColor.PURPLE).strength(-1.0F, 3600000.0F).sounds(BlockSoundGroup.AMETHYST_BLOCK).luminance(s -> 8));
			ALFOMBRAS[i] = new AlfombraGalaxia(AbstractBlock.Settings.create()
				.mapColor(MapColor.PURPLE).strength(-1.0F, 3600000.0F).sounds(BlockSoundGroup.WOOL).luminance(s -> 6).nonOpaque());
			ITEMS_BLOQUE[i] = new BlockItem(BLOQUES[i], new Item.Settings());
			ITEMS_ALFOMBRA[i] = new BlockItem(ALFOMBRAS[i], new Item.Settings());
		}
	}

	private Galaxias() {
	}

	public static void registrar() {
		for (int i = 0; i < TIPOS.length; i++) {
			Identifier idB = Identifier.of("fabisafio", "galaxia_" + TIPOS[i][0]);
			Identifier idA = Identifier.of("fabisafio", "alfombra_galaxia_" + TIPOS[i][0]);
			Registry.register(Registries.BLOCK, idB, BLOQUES[i]);
			Registry.register(Registries.ITEM, idB, ITEMS_BLOQUE[i]);
			Registry.register(Registries.BLOCK, idA, ALFOMBRAS[i]);
			Registry.register(Registries.ITEM, idA, ITEMS_ALFOMBRA[i]);
		}
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.OPERATOR).register(e -> {
			for (int i = 0; i < TIPOS.length; i++) {
				e.add(ITEMS_BLOQUE[i]);
				e.add(ITEMS_ALFOMBRA[i]);
			}
		});
	}
}
