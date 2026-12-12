package fabisafio.roleplay.mixin;

import fabisafio.roleplay.cliente.SkinsCliente;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.player.SkinTextures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** La skin de un roleplayer: si eligió una en su panel, se dibuja esa en vez de la que trae el juego (cuerpo, brazos y lista de jugadores). */
@Mixin(value = PlayerListEntry.class, priority = 2000)
public abstract class PlayerListEntryMixin {
	@Inject(method = "getSkinTextures", at = @At("RETURN"), cancellable = true)
	private void fabisafio$skinRoleplay(CallbackInfoReturnable<SkinTextures> cir) {
		PlayerListEntry self = (PlayerListEntry) (Object) this;
		cir.setReturnValue(SkinsCliente.aplicar(self.getProfile().getId(), cir.getReturnValue()));
	}
}
