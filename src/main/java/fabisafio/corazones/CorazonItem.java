package fabisafio.corazones;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** Se come como comida (1,6 s, aunque tengas el hambre llena) y no alimenta. */
public class CorazonItem extends Item {
	public CorazonItem(Item.Settings settings) {
		super(settings);
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity jugador, Hand mano) {
		if (Corazones.comidos(jugador) >= Corazones.MAX) {
			if (!world.isClient()) {
				jugador.sendMessage(Text.literal("Ya no te hace efecto"), true);
			}
			return TypedActionResult.fail(jugador.getStackInHand(mano));
		}
		return super.use(world, jugador, mano);
	}

	@Override
	public ItemStack finishUsing(ItemStack stack, World world, LivingEntity quien) {
		if (!world.isClient() && quien instanceof ServerPlayerEntity p && Corazones.comidos(p) < Corazones.MAX) {
			Corazones.sumar(p);
		}
		return super.finishUsing(stack, world, quien);
	}
}
