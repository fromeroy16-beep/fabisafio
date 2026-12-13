package fabisafio.mixin;

import fabisafio.momento.Desafios;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.LightType;
import net.minecraft.world.ServerWorldAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Niebla de Peñis: los monstruos también aparecen de día (cuenta solo la luz de antorchas y bloques, no la del sol). */
@Mixin(HostileEntity.class)
public abstract class NieblaMixin {
	@Inject(method = "isSpawnDark", at = @At("HEAD"), cancellable = true, require = 0)
	private static void fabisafio$niebla(ServerWorldAccess w, BlockPos pos, Random r, CallbackInfoReturnable<Boolean> cir) {
		if (Desafios.nieblaActiva()) {
			cir.setReturnValue(w.getLightLevel(LightType.BLOCK, pos) == 0);
		}
	}
}
