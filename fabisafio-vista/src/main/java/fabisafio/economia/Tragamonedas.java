package fabisafio.economia;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.MapColor;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

/** El tragamonedas (3 de alto, 3 rodillos). Lo ponen los operadores donde quieran. */
public final class Tragamonedas {
	public static final Identifier ID = Identifier.of("fabisafio", "tragamonedas");
	public static final Identifier ID_AURORITA = Identifier.of("fabisafio", "tragamonedas_aurorita");
	public static final Identifier ID_NEGRA = Identifier.of("fabisafio", "tragamonedas_negra");
	/** Nivel 0: la de siempre (gratis de entrar). Nivel 1: Aurorita. Nivel 2: Negra estrellada. Las dos últimas están en la zona épica. */
	public static final TragamonedasBloque BLOQUE = nueva(0, MapColor.LIGHT_GRAY);
	public static final TragamonedasBloque AURORITA = nueva(1, MapColor.PURPLE);
	public static final TragamonedasBloque NEGRA = nueva(2, MapColor.BLACK);
	public static final Item ITEM = new BlockItem(BLOQUE, new Item.Settings());
	public static final Item ITEM_AURORITA = new BlockItem(AURORITA, new Item.Settings());
	public static final Item ITEM_NEGRA = new BlockItem(NEGRA, new Item.Settings());
	public static final String[] NOMBRES = {"Clásica", "Aurorita", "Negra"};
	public static BlockEntityType<TragamonedasBE> BE;
	public static final SoundEvent SONIDO_PALANCA = SoundEvent.of(Identifier.of("fabisafio", "tragamonedas.palanca"));
	public static final SoundEvent SONIDO_GIRO = SoundEvent.of(Identifier.of("fabisafio", "tragamonedas.giro"));

	private Tragamonedas() {
	}

	private static TragamonedasBloque nueva(int nivel, MapColor color) {
		return new TragamonedasBloque(AbstractBlock.Settings.create()
			.mapColor(color)
			.strength(-1.0F, 3600000.0F)
			.sounds(BlockSoundGroup.METAL)
			.nonOpaque(), nivel);
	}

	public static void registrar() {
		Registry.register(Registries.BLOCK, ID, BLOQUE);
		Registry.register(Registries.ITEM, ID, ITEM);
		Registry.register(Registries.BLOCK, ID_AURORITA, AURORITA);
		Registry.register(Registries.ITEM, ID_AURORITA, ITEM_AURORITA);
		Registry.register(Registries.BLOCK, ID_NEGRA, NEGRA);
		Registry.register(Registries.ITEM, ID_NEGRA, ITEM_NEGRA);
		BE = Registry.register(Registries.BLOCK_ENTITY_TYPE, ID, BlockEntityType.Builder.create(TragamonedasBE::new, BLOQUE, AURORITA, NEGRA).build(null));
		Registry.register(Registries.SOUND_EVENT, SONIDO_PALANCA.getId(), SONIDO_PALANCA);
		Registry.register(Registries.SOUND_EVENT, SONIDO_GIRO.getId(), SONIDO_GIRO);
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.OPERATOR).register(e -> {
			e.add(ITEM);
			e.add(ITEM_AURORITA);
			e.add(ITEM_NEGRA);
		});
	}
}
