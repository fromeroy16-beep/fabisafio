package fabisafio.mixin;

import fabisafio.hermandad.Candados;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Quien coloca una mesa, un horno o un cofre queda como su dueño. */
@Mixin(BlockItem.class)
public abstract class BlockItemCandadoMixin {
	@Inject(method = "place(Lnet/minecraft/item/ItemPlacementContext;)Lnet/minecraft/util/ActionResult;", at = @At("RETURN"))
	private void fabisafio$dueno(ItemPlacementContext contexto, CallbackInfoReturnable<ActionResult> cir) {
		if (cir.getReturnValue().isAccepted() && contexto.getWorld() instanceof ServerWorld sw && contexto.getPlayer() instanceof ServerPlayerEntity p) {
			Candados.alColocar(sw, contexto.getBlockPos(), p);
		}
	}
}
