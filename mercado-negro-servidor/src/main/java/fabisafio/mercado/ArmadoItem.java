package fabisafio.mercado;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** El papel armado: se mantiene el clic derecho 3 s, pide un encendedor y suelta humo que ven los demás. */
public class ArmadoItem extends Item implements ConDef {
	private final Catalogo.Def def;

	public ArmadoItem(Item.Settings settings, Catalogo.Def def) {
		super(settings);
		this.def = def;
	}

	@Override
	public Catalogo.Def def() {
		return def;
	}

	@Override
	public UseAction getUseAction(ItemStack stack) {
		return UseAction.TOOT_HORN;
	}

	@Override
	public int getMaxUseTime(ItemStack stack, LivingEntity user) {
		return 60;
	}

	private static ItemStack encendedor(PlayerEntity p) {
		for (int i = 0; i < p.getInventory().size(); i++) {
			ItemStack s = p.getInventory().getStack(i);
			if (s.isOf(Items.FLINT_AND_STEEL)) {
				return s;
			}
		}
		return ItemStack.EMPTY;
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity jugador, Hand mano) {
		ItemStack pila = jugador.getStackInHand(mano);
		if (!world.isClient()) {
			if (!Config.hierba) {
				jugador.sendMessage(Text.literal("Apagado"), true);
				return TypedActionResult.fail(pila);
			}
			if (encendedor(jugador).isEmpty()) {
				jugador.sendMessage(Text.literal("Necesitas encendedor"), true);
				return TypedActionResult.fail(pila);
			}
			world.playSound(null, jugador.getBlockPos(), SoundEvents.ITEM_FLINTANDSTEEL_USE, SoundCategory.PLAYERS, 0.6F, 1.0F);
		}
		jugador.setCurrentHand(mano);
		return TypedActionResult.consume(pila);
	}

	private static void humo(ServerWorld mundo, LivingEntity quien, int cuanto, double fuerza) {
		Vec3d ojos = quien.getEyePos();
		Vec3d mira = quien.getRotationVec(1.0F);
		mundo.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, ojos.x + mira.x * 0.45, ojos.y - 0.12, ojos.z + mira.z * 0.45, cuanto, 0.05, 0.02, 0.05, fuerza);
	}

	@Override
	public void usageTick(World world, LivingEntity quien, ItemStack stack, int restante) {
		if (world instanceof ServerWorld sw && restante % 8 == 0) {
			humo(sw, quien, 1, 0.004);
		}
	}

	@Override
	public ItemStack finishUsing(ItemStack stack, World world, LivingEntity quien) {
		if (world instanceof ServerWorld sw && quien instanceof ServerPlayerEntity p && Config.hierba) {
			ItemStack enc = encendedor(p);
			if (!enc.isEmpty()) {
				enc.damage(1, sw, p, i -> {
				});
			}
			humo(sw, quien, 8, 0.012);
			Alcohol.aplicar(p, def);
		}
		if (!(quien instanceof PlayerEntity pe) || !pe.getAbilities().creativeMode) {
			stack.decrement(1);
		}
		return stack;
	}
}
