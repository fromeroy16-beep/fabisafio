package fabisafio.economia;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

/** Las tres monedas físicas (1, 10 y 100). El saldo digital está en {@code Saldos}. */
public final class Fabitas {
	/** Valor de cada moneda, de la más grande a la más chica (el mismo orden de {@link #fichas()}). */
	public static final long[] VALOR = {100L, 10L, 1L};
	/** Lo máximo que puede tener un jugador en su saldo. */
	public static final long MAXIMO = 9_000_000_000_000L;
	public static final FabitaItem DE_100 = new FabitaItem(100L, Formatting.RED);
	public static final FabitaItem DE_10 = new FabitaItem(10L, Formatting.GREEN);
	public static final FabitaItem DE_1 = new FabitaItem(1L, Formatting.BLUE);

	private Fabitas() {
	}

	public static Item[] fichas() {
		return new Item[] {DE_100, DE_10, DE_1};
	}

	/** Cuántas de cada moneda forman este saldo (cientos, decenas y unidades). */
	public static long[] partes(long saldo) {
		return new long[] {saldo / 100L, saldo / 10L % 10L, saldo % 10L};
	}

	public static void registrar() {
		Registry.register(Registries.ITEM, Identifier.of("fabisafio", "fabita_1"), DE_1);
		Registry.register(Registries.ITEM, Identifier.of("fabisafio", "fabita_10"), DE_10);
		Registry.register(Registries.ITEM, Identifier.of("fabisafio", "fabita_100"), DE_100);
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.OPERATOR).register(e -> e.add(DE_1));
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.OPERATOR).register(e -> e.add(DE_10));
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.OPERATOR).register(e -> e.add(DE_100));
	}
}
