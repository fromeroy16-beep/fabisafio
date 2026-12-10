package fabisafio.limusina;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Al usarlo sobre un bloque deja la limusina mirando hacia donde miras. */
public class LimusinaItem extends Item {
	public LimusinaItem(Settings settings) {
		super(settings);
	}

	@Override
	public ActionResult useOnBlock(ItemUsageContext ctx) {
		World mundo = ctx.getWorld();
		if (mundo.isClient) {
			return ActionResult.SUCCESS;
		}
		PlayerEntity jugador = ctx.getPlayer();
		BlockPos pos = ctx.getBlockPos().offset(ctx.getSide());
		LimusinaEntity limo = Limusina.TIPO.create(mundo);
		if (limo == null) {
			return ActionResult.FAIL;
		}
		Vec3d sitio = Vec3d.ofBottomCenter(pos);
		limo.refreshPositionAndAngles(sitio.x, sitio.y, sitio.z, jugador != null ? jugador.getYaw() : 0f, 0f);
		if (!mundo.isSpaceEmpty(limo, limo.getBoundingBox())) {
			if (jugador != null) {
				jugador.sendMessage(Text.literal("No hay sitio"), true);
			}
			return ActionResult.FAIL;
		}
		mundo.spawnEntity(limo);
		if (jugador == null || !jugador.isCreative()) {
			ctx.getStack().decrement(1);
		}
		return ActionResult.CONSUME;
	}
}
