package fabisafio.estelita;

import java.util.List;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Una pieza de la armadura de estelita: lleva la descripción del bonus del set completo (el bonus está en {@link Estelita}). */
public class PiezaEstelita extends ArmorItem {
	public PiezaEstelita(RegistryEntry<ArmorMaterial> material, ArmorItem.Type tipo, Item.Settings settings) {
		super(material, tipo, settings);
	}

	@Override
	public void appendTooltip(ItemStack s, Item.TooltipContext contexto, List<Text> lineas, TooltipType f) {
		lineas.add(Text.literal("Set completo (4 piezas):").formatted(Formatting.GOLD));
		lineas.add(Text.literal("Fuerza I, Regeneración I y Visión nocturna I").formatted(Formatting.GRAY));
	}
}
