package fabisafio.economia;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Una moneda física: vale lo mismo que su número y se ve del color de su ficha. */
public class FabitaItem extends Item {
	private final long valor;
	private final Formatting color;

	public FabitaItem(long valor, Formatting color) {
		super(new Item.Settings());
		this.valor = valor;
		this.color = color;
	}

	public long valor() {
		return valor;
	}

	@Override
	public Text getName(ItemStack pila) {
		return Text.translatable(getTranslationKey(pila)).formatted(color);
	}
}
