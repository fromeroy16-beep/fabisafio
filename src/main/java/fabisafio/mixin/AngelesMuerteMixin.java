package fabisafio.mixin;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mod de ángeles: cuando alguien muere y queda de fantasma, en vez de su aviso (la calavera) sale la animación de muerte
 * de Peñis para todos. Si el mod de ángeles no está, esto no hace nada.
 */
@Pseudo
@Mixin(targets = "fabisafio.angeles.Red", remap = false)
public abstract class AngelesMuerteMixin {
	@Inject(method = "muerteGlobal", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
	private static void fabisafio$animacionMuerte(MinecraftServer server, ServerPlayerEntity muerto, int segEspera, CallbackInfo ci) {
		fabisafio.Muertes.anunciar(server, muerto);
		ci.cancel();
	}
}
