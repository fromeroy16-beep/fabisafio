package fabisafio.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import net.minecraft.server.network.ServerCommonNetworkHandler;

/** Conexión más paciente: el servidor espera 45 s (antes 15 s) la respuesta del "sigues ahí?" antes de sacar al jugador por "Timed out". */
@Mixin(ServerCommonNetworkHandler.class)
public abstract class KeepAliveMixin {
	@ModifyConstant(method = "baseTick", constant = @Constant(longValue = 15000L), require = 0)
	private long fabisafio$paciencia(long original) {
		return 45000L;
	}
}
