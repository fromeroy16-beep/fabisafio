package fabisafio.mercado;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.world.World;

/** Latas, sodas, botellas y tragos: se beben (1,6 s) y dan su efecto. */
public class BebidaItem extends Item implements ConDef {
	private final Catalogo.Def def;

	public BebidaItem(Item.Settings settings, Catalogo.Def def) {
		super(settings);
		this.def = def;
	}

	@Override
	public Catalogo.Def def() {
		return def;
	}

	@Override
	public UseAction getUseAction(ItemStack stack) {
		return UseAction.DRINK;
	}

	@Override
	public int getMaxUseTime(ItemStack stack, LivingEntity user) {
		return 32;
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity jugador, Hand mano) {
		ItemStack pila = jugador.getStackInHand(mano);
		if (!world.isClient() && jugador instanceof ServerPlayerEntity p) {
			if (!Config.bebidas) {
				p.sendMessage(Text.literal("Apagado"), true);
				return TypedActionResult.fail(pila);
			}
			if (def.tipo() == Catalogo.Tipo.LATA && Alcohol.energiaActiva(p)) {
				p.sendMessage(Text.literal("Todavía te dura la anterior"), true);
				return TypedActionResult.fail(pila);
			}
		}
		jugador.setCurrentHand(mano);
		return TypedActionResult.consume(pila);
	}

	@Override
	public ItemStack finishUsing(ItemStack stack, World world, LivingEntity quien) {
		if (!world.isClient() && quien instanceof ServerPlayerEntity p && Config.bebidas) {
			Alcohol.aplicar(p, def);
		}
		if (!(quien instanceof PlayerEntity pe) || !pe.getAbilities().creativeMode) {
			stack.decrement(1);
		}
		return stack;
	}
}
