package fabisafio.mixin;

import fabisafio.reglas.Reglas;
import net.minecraft.server.command.ServerCommandSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Reglas de comandos: mientras un jugador ejecuta un comando de su lista, cuenta como operador de nivel 2 solo para ese comando.
 * Así le funcionan los selectores (@s, @p, @a...) y los atajos (/c, /s...) que por dentro corren otro comando.
 */
@Mixin(ServerCommandSource.class)
public abstract class ServerCommandSourceMixin {
	@Inject(method = "hasPermissionLevel", at = @At("HEAD"), cancellable = true, require = 0)
	private void fabisafio$reglasNivel(int nivel, CallbackInfoReturnable<Boolean> cir) {
		if (nivel <= 2 && Reglas.ejecutandoPermitido((ServerCommandSource) (Object) this)) {
			cir.setReturnValue(true);
		}
	}
}
