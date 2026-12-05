package fabisafio.totem;

import net.minecraft.item.Item;

/** Un tótem de Fabisafío; lo que hace al salvarte está en {@link Totems}. */
public class TotemItem extends Item {
	private final Totems.Tipo tipo;

	public TotemItem(Totems.Tipo tipo, Item.Settings settings) {
		super(settings);
		this.tipo = tipo;
	}

	public Totems.Tipo tipo() {
		return tipo;
	}
}
