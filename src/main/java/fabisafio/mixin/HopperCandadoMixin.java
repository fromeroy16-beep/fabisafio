package fabisafio.mixin;

import fabisafio.hermandad.Candados;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.HopperBlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Los embudos (y lo que use su mismo camino: tolvas, vagonetas, dispensadores) no ven el inventario de un bloque cerrado. */
@Mixin(HopperBlockEntity.class)
public abstract class HopperCandadoMixin {
	@Inject(method = "getInventoryAt(Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/inventory/Inventory;", at = @At("RETURN"), cancellable = true)
	private static void fabisafio$a(World mundo, BlockPos pos, CallbackInfoReturnable<Inventory> cir) {
		if (cir.getReturnValue() != null && Candados.cerrado(mundo, pos)) {
			cir.setReturnValue(null);
		}
	}

	@Inject(method = "getInventoryAt(Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/BlockState;DDD)Lnet/minecraft/inventory/Inventory;", at = @At("RETURN"), cancellable = true)
	private static void fabisafio$b(World mundo, BlockPos pos, BlockState estado, double x, double y, double z, CallbackInfoReturnable<Inventory> cir) {
		if (cir.getReturnValue() != null && Candados.cerrado(mundo, pos)) {
			cir.setReturnValue(null);
		}
	}

	@Inject(method = "getBlockInventoryAt(Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/BlockState;)Lnet/minecraft/inventory/Inventory;", at = @At("RETURN"), cancellable = true)
	private static void fabisafio$c(World mundo, BlockPos pos, BlockState estado, CallbackInfoReturnable<Inventory> cir) {
		if (cir.getReturnValue() != null && Candados.cerrado(mundo, pos)) {
			cir.setReturnValue(null);
		}
	}
}
