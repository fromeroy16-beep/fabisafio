package fabisafio.bunker;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

/** La puerta del búnker (8×11), su hoja lateral y la puerta grande; mismos ids y propiedades que en la vista. */
public final class PuertaBunker {
	public static final SoundEvent SONIDO_ABRIR = SoundEvent.of(Identifier.of("fabisafio", "puerta_bunker.abrir"));
	public static final SoundEvent SONIDO_CERRAR = SoundEvent.of(Identifier.of("fabisafio", "puerta_bunker.cerrar"));
	public static final Block BLOQUE = new PuertaBunkerBloque(AbstractBlock.Settings.create()
		.mapColor(MapColor.GRAY).strength(20.0F, 1200.0F).sounds(BlockSoundGroup.NETHERITE).nonOpaque().pistonBehavior(PistonBehavior.BLOCK), false);
	public static final Block BLOQUE_HOJA = new PuertaBunkerHoja(AbstractBlock.Settings.create()
		.mapColor(MapColor.GRAY).strength(-1.0F, 3600000.0F).dropsNothing().nonOpaque()
		.blockVision((st, lv, p) -> false).suffocates((st, lv, p) -> false).pistonBehavior(PistonBehavior.BLOCK));
	public static final Block BLOQUE_GRANDE = new PuertaBunkerBloque(AbstractBlock.Settings.create()
		.mapColor(MapColor.GRAY).strength(20.0F, 1200.0F).sounds(BlockSoundGroup.NETHERITE).nonOpaque().pistonBehavior(PistonBehavior.BLOCK), true);
	public static final Item ITEM = new BlockItem(BLOQUE, new Item.Settings());
	public static final Item ITEM_GRANDE = new BlockItem(BLOQUE_GRANDE, new Item.Settings());
	public static BlockEntityType<PuertaBunkerBE> BE;

	private PuertaBunker() {
	}

	public static void registrar() {
		Identifier id = Identifier.of("fabisafio", "puerta_bunker");
		Registry.register(Registries.SOUND_EVENT, SONIDO_ABRIR.getId(), SONIDO_ABRIR);
		Registry.register(Registries.SOUND_EVENT, SONIDO_CERRAR.getId(), SONIDO_CERRAR);
		Registry.register(Registries.BLOCK, id, BLOQUE);
		Registry.register(Registries.BLOCK, Identifier.of("fabisafio", "puerta_bunker_hoja"), BLOQUE_HOJA);
		Registry.register(Registries.BLOCK, Identifier.of("fabisafio", "puerta_grande"), BLOQUE_GRANDE);
		Registry.register(Registries.ITEM, id, ITEM);
		Registry.register(Registries.ITEM, Identifier.of("fabisafio", "puerta_grande"), ITEM_GRANDE);
		BE = Registry.register(Registries.BLOCK_ENTITY_TYPE, id, BlockEntityType.Builder.create(PuertaBunkerBE::new, BLOQUE, BLOQUE_GRANDE).build(null));
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.OPERATOR).register(e -> {
			e.add(ITEM);
			e.add(ITEM_GRANDE);
		});
		BloquesBunker.registrar();
	}
}
