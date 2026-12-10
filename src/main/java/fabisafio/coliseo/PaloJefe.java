package fabisafio.coliseo;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Palo para invocar un jefe en el bloque al que apuntas (tipo != null) o, con tipo null, el palo que borra todos. Solo operadores. */
public final class PaloJefe extends Item {
	private final TipoJefe tipo;

	public PaloJefe(TipoJefe tipo, Settings settings) {
		super(settings);
		this.tipo = tipo;
	}

	private static boolean permitido(PlayerEntity p) {
		if (p.hasPermissionLevel(2)) {
			return true;
		}
		p.sendMessage(Text.literal("Solo los operadores pueden usar este palo.").formatted(Formatting.RED), true);
		return false;
	}

	@Override
	public ActionResult useOnBlock(ItemUsageContext ctx) {
		World mundo = ctx.getWorld();
		PlayerEntity p = ctx.getPlayer();
		if (tipo == null || p == null) {
			return ActionResult.PASS;
		}
		if (mundo.isClient) {
			return ActionResult.SUCCESS;
		}
		if (!permitido(p) || !(mundo instanceof ServerWorld w)) {
			return ActionResult.FAIL;
		}
		Vec3d pos = Vec3d.ofBottomCenter(ctx.getBlockPos().offset(ctx.getSide()));
		Jefes.invocar(w, pos, tipo);
		p.sendMessage(Text.literal(tipo.nombre + " invocado.").formatted(Formatting.GOLD), true);
		return ActionResult.SUCCESS;
	}

	@Override
	public TypedActionResult<ItemStack> use(World mundo, PlayerEntity p, Hand mano) {
		ItemStack s = p.getStackInHand(mano);
		if (tipo != null) {
			return TypedActionResult.pass(s);
		}
		if (mundo.isClient) {
			return TypedActionResult.success(s);
		}
		if (!permitido(p) || !(p instanceof ServerPlayerEntity sp)) {
			return TypedActionResult.fail(s);
		}
		int n = Jefes.purgar(sp.getServer());
		p.sendMessage(Text.literal("Coliseo limpio: " + n + " jefes y esbirros borrados.").formatted(Formatting.GOLD), true);
		return TypedActionResult.success(s);
	}
}
