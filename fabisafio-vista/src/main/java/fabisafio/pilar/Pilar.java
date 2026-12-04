package fabisafio.pilar;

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

/** El Pilar de misiones en la vista (lo que pasa al usarlo lo decide el servidor). */
public final class Pilar {
	public static final Identifier ID = Identifier.of("fabisafio", "pilar_misiones");
	public static final PilarBloque BLOQUE = new PilarBloque(AbstractBlock.Settings.create()
		.mapColor(MapColor.GRAY)
		.strength(-1.0F, 3600000.0F)
		.sounds(BlockSoundGroup.STONE)
		.nonOpaque()
		.pistonBehavior(PistonBehavior.BLOCK));
	public static final Item ITEM = new BlockItem(BLOQUE, new Item.Settings());
	public static BlockEntityType<PilarBE> BE;
	public static final SoundEvent SONIDO = SoundEvent.of(Identifier.of("fabisafio", "pilar_misiones.uso"));

	private Pilar() {
	}

	public static void registrar() {
		Registry.register(Registries.BLOCK, ID, BLOQUE);
		Registry.register(Registries.ITEM, ID, ITEM);
		BE = Registry.register(Registries.BLOCK_ENTITY_TYPE, ID, BlockEntityType.Builder.create(PilarBE::new, BLOQUE).build(null));
		Registry.register(Registries.SOUND_EVENT, SONIDO.getId(), SONIDO);
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.OPERATOR).register(e -> e.add(ITEM));
		// también en "Bloques funcionales", pero solo para operadores (la pestaña de operador viene apagada por defecto)
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.FUNCTIONAL).register(e -> {
			net.minecraft.client.network.ClientPlayerEntity jugador = net.minecraft.client.MinecraftClient.getInstance().player;
			if (e.shouldShowOpRestrictedItems() || (jugador != null && jugador.hasPermissionLevel(2))) {
				e.add(ITEM);
			}
		});
	}
}
