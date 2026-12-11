package fabisafio.coliseo;

import fabisafio.red.SacudidaS2C;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

/** El coliseo del Nether: jefes, palos para invocarlos y borrarlos, y la estructura con sus cofres (ver {@link ColiseoObra}). */
public final class Coliseo {
	public static final Item PALO_BRUTE = palo(TipoJefe.BRUTE);
	public static final Item PALO_GOLEM = palo(TipoJefe.GOLEM);
	public static final Item PALO_REY = palo(TipoJefe.REY);
	public static final Item PALO_PENIS = new PaloPenis(ajustes());
	public static final Item PALO_PURGA = new PaloJefe(null, ajustes());

	private Coliseo() {
	}

	private static Item.Settings ajustes() {
		return new Item.Settings().maxCount(1).rarity(Rarity.EPIC).component(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
	}

	private static Item palo(TipoJefe t) {
		return new PaloJefe(t, ajustes());
	}

	public static void registrar() {
		PayloadTypeRegistry.playS2C().register(SacudidaS2C.ID, SacudidaS2C.CODEC);
		PenisEntity.registrar();
		reg("palo_brute", PALO_BRUTE);
		reg("palo_golem", PALO_GOLEM);
		reg("palo_rey", PALO_REY);
		reg("palo_penis", PALO_PENIS);
		reg("palo_purga", PALO_PURGA);
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.OPERATOR).register(g -> {
			g.add(PALO_BRUTE);
			g.add(PALO_GOLEM);
			g.add(PALO_REY);
			g.add(PALO_PENIS);
			g.add(PALO_PURGA);
		});
		PayloadTypeRegistry.playS2C().register(fabisafio.red.PenisFinalS2C.ID, fabisafio.red.PenisFinalS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(fabisafio.red.JabalinaS2C.ID, fabisafio.red.JabalinaS2C.CODEC);
		Jefes.registrar();
		Jabalinas.registrar();
		PenisFinal.registrar();
		ColiseoObra.registrar();
	}

	private static void reg(String id, Item item) {
		Registry.register(Registries.ITEM, Identifier.of("fabisafio", id), item);
	}
}
