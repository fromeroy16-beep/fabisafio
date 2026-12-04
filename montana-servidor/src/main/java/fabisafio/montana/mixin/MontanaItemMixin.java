package fabisafio.montana.mixin;

import fabisafio.montana.Montana;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** En la montaña no se pone nada con un objeto (bloques, fuego, azada, hacha, hueso en polvo...), salvo los operadores. */
@Mixin(ItemStack.class)
public abstract class MontanaItemMixin {
	@Inject(method = "useOnBlock", at = @At("HEAD"), cancellable = true, require = 0)
	private void fabisafio$montana(ItemUsageContext ctx, CallbackInfoReturnable<ActionResult> cir) {
		World w = ctx.getWorld();
		if (w.isClient || !Montana.activa) {
			return;
		}
		PlayerEntity p = ctx.getPlayer();
		if (p != null && Montana.puedeEditar(p)) {
			return;
		}
		BlockPos a = ctx.getBlockPos();
		if (Montana.protegido(w, a) || Montana.protegido(w, a.offset(ctx.getSide()))) {
			cir.setReturnValue(ActionResult.FAIL);
		}
	}
}
