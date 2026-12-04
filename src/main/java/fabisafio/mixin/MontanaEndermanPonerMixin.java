package fabisafio.mixin;

import fabisafio.montana.Montana;
import net.minecraft.entity.mob.EndermanEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Los endermen no dejan bloques en la montaña. */
@Pseudo
@Mixin(targets = "net.minecraft.entity.mob.EndermanEntity$PlaceBlockGoal")
public abstract class MontanaEndermanPonerMixin {
	@Shadow
	@Final
	private EndermanEntity enderman;

	@Inject(method = "canStart", at = @At("HEAD"), cancellable = true, require = 0)
	private void fabisafio$montana(CallbackInfoReturnable<Boolean> cir) {
		if (Montana.activa && Montana.protegido(enderman.getWorld(), enderman.getBlockPos())) {
			cir.setReturnValue(false);
		}
	}
}
