package fabisafio.mercado;

import net.minecraft.block.Block;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AliasedBlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** La hierba suelta: sobre tierra labrada se planta; en el aire se masca. */
public class HierbaItem extends AliasedBlockItem implements ConDef {
	private final Catalogo.Def def;

	public HierbaItem(Block planta, Settings settings, Catalogo.Def def) {
		super(planta, settings);
		this.def = def;
	}

	@Override
	public Catalogo.Def def() {
		return def;
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity jugador, Hand mano) {
		if (!world.isClient() && !Config.hierba) {
			jugador.sendMessage(net.minecraft.text.Text.literal("Apagado"), true);
			return TypedActionResult.fail(jugador.getStackInHand(mano));
		}
		return super.use(world, jugador, mano);
	}

	@Override
	public ItemStack finishUsing(ItemStack stack, World world, LivingEntity quien) {
		if (!world.isClient() && quien instanceof ServerPlayerEntity p && Config.hierba) {
			Alcohol.aplicar(p, def);
		}
		return super.finishUsing(stack, world, quien);
	}
}
