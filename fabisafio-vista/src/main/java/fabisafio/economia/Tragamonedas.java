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
	public static final TragamonedasBloque BLOQUE = new TragamonedasBloque(AbstractBlock.Settings.create()
		.mapColor(MapColor.LIGHT_GRAY)
		.strength(-1.0F, 3600000.0F)
		.sounds(BlockSoundGroup.METAL)
		.nonOpaque());
	public static final Item ITEM = new BlockItem(BLOQUE, new Item.Settings());
	public static BlockEntityType<TragamonedasBE> BE;
	public static final SoundEvent SONIDO_PALANCA = SoundEvent.of(Identifier.of("fabisafio", "tragamonedas.palanca"));
	public static final SoundEvent SONIDO_GIRO = SoundEvent.of(Identifier.of("fabisafio", "tragamonedas.giro"));

	private Tragamonedas() {
	}

	public static void registrar() {
		Registry.register(Registries.BLOCK, ID, BLOQUE);
		Registry.register(Registries.ITEM, ID, ITEM);
		BE = Registry.register(Registries.BLOCK_ENTITY_TYPE, ID, BlockEntityType.Builder.create(TragamonedasBE::new, BLOQUE).build(null));
		Registry.register(Registries.SOUND_EVENT, SONIDO_PALANCA.getId(), SONIDO_PALANCA);
		Registry.register(Registries.SOUND_EVENT, SONIDO_GIRO.getId(), SONIDO_GIRO);
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.OPERATOR).register(e -> e.add(ITEM));
	}
}
