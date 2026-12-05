package fabisafio.meteoritos;

import java.util.List;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** El Palo de los meteoritos: clic derecho y cae un meteorito donde miras (igual que en el prototipo). */
public class PaloMeteorito extends Item {
	public PaloMeteorito(Item.Settings p) {
		super(p);
	}

	@Override
	public TypedActionResult<ItemStack> use(World nivel, PlayerEntity jugador, Hand mano) {
		ItemStack palo = jugador.getStackInHand(mano);
		if (!nivel.isClient && nivel instanceof ServerWorld sl) {
			Vec3d objetivo = MeteoritoEntity.dondeMira(jugador);
			MeteoritoEntity.lanzar(sl, objetivo, jugador.getRandom(), jugador.getPos());
			jugador.getItemCooldownManager().set(this, 20);
		}
		return TypedActionResult.success(palo, nivel.isClient);
	}

	@Override
	public boolean hasGlint(ItemStack s) {
		return true;
	}

	@Override
	public void appendTooltip(ItemStack s, Item.TooltipContext contexto, List<Text> lineas, TooltipType f) {
		lineas.add(Text.literal("Clic derecho: un meteorito cae donde miras").formatted(Formatting.GOLD));
	}
}
