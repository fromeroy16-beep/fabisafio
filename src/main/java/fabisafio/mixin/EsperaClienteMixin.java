package fabisafio.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Cliente: aguanta hasta 120 s sin recibir nada del servidor (antes 30 s) antes de cortar con "Timed out". */
@Pseudo
@Mixin(targets = "net.minecraft.network.ClientConnection$1")
public abstract class EsperaClienteMixin {
	@ModifyArg(method = "initChannel(Lio/netty/channel/Channel;)V", at = @At(value = "INVOKE", target = "Lio/netty/handler/timeout/ReadTimeoutHandler;<init>(I)V"), index = 0, require = 0)
	private int fabisafio$espera(int segundos) {
		return Math.max(segundos, 120);
	}
}
