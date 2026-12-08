package fabisafio.mercado;

import net.minecraft.block.CropBlock;
import net.minecraft.item.ItemConvertible;

/** La planta de hierba: crece como una zanahoria sobre tierra labrada y suelta hierba al cosecharla. */
public class HierbaCultivo extends CropBlock {
	public HierbaCultivo(Settings settings) {
		super(settings);
	}

	@Override
	public ItemConvertible getSeedsItem() {
		return Mercado.ITEMS.get("hierba");
	}
}
