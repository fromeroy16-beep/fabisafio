package fabisafio.economia.mesa;

import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.MapColor;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;

/** Una mesa por juego (mesa_blackjack, mesa_dados...). Las ponen los operadores donde quieran. */
public final class Mesa {
	public static final Map<JuegoMesa, MesaBloque> BLOQUES = new EnumMap<>(JuegoMesa.class);
	public static final Map<JuegoMesa, Item> ITEMS = new EnumMap<>(JuegoMesa.class);
	/** El giro de la mesa de ruleta (en la pieza maestra). */
	public static BlockEntityType<RuletaBE> BE_RULETA;
	/** La escena de la mesa de ruleta rusa (en la pieza maestra). */
	public static BlockEntityType<RusaBE> BE_RUSA;

	static {
		for (JuegoMesa j : JuegoMesa.VALORES) {
			MesaBloque b = new MesaBloque(AbstractBlock.Settings.create()
				.mapColor(MapColor.GREEN)
				.strength(-1.0F, 3600000.0F)
				.sounds(BlockSoundGroup.WOOD)
				.nonOpaque()
				.pistonBehavior(PistonBehavior.BLOCK), j);
			BLOQUES.put(j, b);
			ITEMS.put(j, new MesaItem(b, new Item.Settings()));
		}
	}

	private Mesa() {
	}

	public static void registrar() {
		for (JuegoMesa j : JuegoMesa.VALORES) {
			Identifier id = Identifier.of("fabisafio", "mesa_" + j.id);
			Registry.register(Registries.BLOCK, id, BLOQUES.get(j));
			Registry.register(Registries.ITEM, id, ITEMS.get(j));
			if (j.disponible) {
				ItemGroupEvents.modifyEntriesEvent(ItemGroups.OPERATOR).register(e -> e.add(ITEMS.get(j)));
			}
		}
		BE_RULETA = Registry.register(Registries.BLOCK_ENTITY_TYPE, Identifier.of("fabisafio", "mesa_ruleta"),
			BlockEntityType.Builder.create(RuletaBE::new, BLOQUES.get(JuegoMesa.RULETA)).build(null));
		BE_RUSA = Registry.register(Registries.BLOCK_ENTITY_TYPE, Identifier.of("fabisafio", "mesa_rusa"),
			BlockEntityType.Builder.create(RusaBE::new, BLOQUES.get(JuegoMesa.RULETA_RUSA)).build(null));
	}
}
