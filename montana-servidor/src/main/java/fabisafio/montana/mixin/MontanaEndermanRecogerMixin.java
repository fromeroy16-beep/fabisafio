package fabisafio.montana.mixin;

import fabisafio.montana.Montana;
import net.minecraft.entity.mob.EndermanEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Los endermen no levantan bloques de la montaña. */
@Pseudo
@Mixin(targets = "net.minecraft.entity.mob.EndermanEntity$PickUpBlockGoal")
public abstract class MontanaEndermanRecogerMixin {
	@Shadow
	@Final
	private EndermanEntity enderman;

	// nombre intermediario a propósito: este método se hereda y el compilador no lo traduce solo en una clase interna
	@Inject(method = "method_6264", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
	private void fabisafio$montana(CallbackInfoReturnable<Boolean> cir) {
		if (Montana.activa && Montana.protegido(enderman.getWorld(), enderman.getBlockPos())) {
			cir.setReturnValue(false);
		}
	}
}
