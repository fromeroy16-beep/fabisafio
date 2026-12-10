package fabisafio.coliseo;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;

/** Palo Peñis: invoca al Peñis gigante (evento final) en el bloque al que apuntas. Solo operadores. */
public final class PaloPenis extends Item {
	public PaloPenis(Settings settings) {
		super(settings);
	}

	@Override
	public ActionResult useOnBlock(ItemUsageContext ctx) {
		PlayerEntity p = ctx.getPlayer();
		if (p == null) {
			return ActionResult.PASS;
		}
		if (ctx.getWorld().isClient) {
			return ActionResult.SUCCESS;
		}
		if (!p.hasPermissionLevel(2) || !(ctx.getWorld() instanceof ServerWorld w)) {
			p.sendMessage(Text.literal("Solo los operadores pueden usar este palo.").formatted(Formatting.RED), true);
			return ActionResult.FAIL;
		}
		PenisFinal.invocar(w, Vec3d.ofBottomCenter(ctx.getBlockPos().offset(ctx.getSide())));
		return ActionResult.SUCCESS;
	}
}
