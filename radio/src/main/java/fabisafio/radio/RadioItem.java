package fabisafio.radio;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** La radio en la mano. Agachado y clic derecho al aire: escribir la dirección que sonará mientras la lleves. */
public class RadioItem extends BlockItem {
	public RadioItem(RadioBloque bloque, Settings s) {
		super(bloque, s);
	}

	@Override
	public TypedActionResult<ItemStack> use(World mundo, PlayerEntity jugador, Hand mano) {
		ItemStack s = jugador.getStackInHand(mano);
		if (!jugador.isSneaking() || jugador.isSpectator()) {
			return TypedActionResult.pass(s);
		}
		if (mundo.isClient && Radio.abrirPantallaMano != null) {
			Radio.abrirPantallaMano.accept(mano);
		}
		return TypedActionResult.success(s);
	}
}
