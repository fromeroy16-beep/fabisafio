package fabisafio.totem;

import java.util.List;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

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

	@Override
	public void appendTooltip(ItemStack s, Item.TooltipContext contexto, List<Text> lineas, TooltipType f) {
		lineas.add(Text.literal("En la mano: te salva de la muerte").formatted(Formatting.GRAY));
		switch (tipo) {
			case ECUADOR -> lineas.add(Text.literal("Además: Fuerza I mientras dura la regeneración").formatted(Formatting.GOLD));
			case FABI -> lineas.add(Text.literal("Además: repara toda tu armadura").formatted(Formatting.GOLD));
			default -> {
			}
		}
	}
}
