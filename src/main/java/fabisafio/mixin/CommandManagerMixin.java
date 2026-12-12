package fabisafio.mixin;

import com.mojang.brigadier.ParseResults;
import fabisafio.reglas.Reglas;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Reglas de comandos: frena los que un jugador no tiene permitidos y le saca del autocompletado los que no puede usar. */
@Mixin(CommandManager.class)
public abstract class CommandManagerMixin {
	@Inject(method = "execute", at = @At("HEAD"), cancellable = true, require = 0)
	private void fabisafio$reglas(ParseResults<ServerCommandSource> resultados, String comando, CallbackInfo ci) {
		if (Reglas.bloquear(resultados.getContext().getSource(), comando)) {
			ci.cancel();
			return;
		}
		Reglas.empezarComando(resultados.getContext().getSource(), comando);
	}

	@Inject(method = "execute", at = @At("RETURN"), require = 0)
	private void fabisafio$reglasFin(ParseResults<ServerCommandSource> resultados, String comando, CallbackInfo ci) {
		Reglas.terminarComando();
	}

	@Inject(method = "sendCommandTree", at = @At("HEAD"), require = 0)
	private void fabisafio$arbolInicio(ServerPlayerEntity jugador, CallbackInfo ci) {
		Reglas.ARBOL.set(jugador);
	}

	@Inject(method = "sendCommandTree", at = @At("RETURN"), require = 0)
	private void fabisafio$arbolFin(ServerPlayerEntity jugador, CallbackInfo ci) {
		Reglas.ARBOL.remove();
	}
}
