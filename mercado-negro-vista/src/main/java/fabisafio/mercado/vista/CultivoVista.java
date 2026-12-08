package fabisafio.mercado.vista;

import net.minecraft.block.CropBlock;
import net.minecraft.item.ItemConvertible;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

public class CultivoVista extends CropBlock {
	public CultivoVista(Settings s) {
		super(s);
	}

	@Override
	public ItemConvertible getSeedsItem() {
		return Registries.ITEM.get(Identifier.of(MercadoVista.ID, "hierba"));
	}
}
