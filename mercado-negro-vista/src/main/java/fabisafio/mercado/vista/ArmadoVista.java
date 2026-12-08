package fabisafio.mercado.vista;

import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import net.minecraft.util.UseAction;

public class ArmadoVista extends Item {
	public ArmadoVista(Item.Settings s) {
		super(s);
	}

	@Override
	public UseAction getUseAction(ItemStack stack) {
		return UseAction.TOOT_HORN;
	}

	@Override
	public int getMaxUseTime(ItemStack stack, LivingEntity user) {
		return 60;
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity jugador, Hand mano) {
		jugador.setCurrentHand(mano);
		return TypedActionResult.consume(jugador.getStackInHand(mano));
	}
}
