package fabisafio.mixin;

import fabisafio.reglas.OcultoTab;
import fabisafio.reglas.Reglas;
import net.minecraft.server.PlayerManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Con el camuflaje, los avisos de "entró", "salió", muertes y logros del dueño solo los ve el dueño. */
@Mixin(PlayerManager.class)
public abstract class CamuflajeAvisosMixin {
	@Inject(method = "broadcast(Lnet/minecraft/text/Text;Z)V", at = @At("HEAD"), cancellable = true)
	private void fabisafio$avisos(Text texto, boolean barra, CallbackInfo ci) {
		if (!OcultoTab.activo() || !(texto.getContent() instanceof TranslatableTextContent t)) {
			return;
		}
		String k = t.getKey();
		if (!(k.startsWith("multiplayer.player.") || k.startsWith("death.") || k.startsWith("chat.type.advancement."))) {
			return;
		}
		Object[] args = t.getArgs();
		if (args.length == 0 || !OcultoTab.nombra(args[0])) {
			return;
		}
		for (ServerPlayerEntity p : ((PlayerManager) (Object) this).getPlayerList()) {
			if (Reglas.esDuenoJugador(p)) {
				p.sendMessage(texto, barra);
			}
		}
		ci.cancel();
	}
}
