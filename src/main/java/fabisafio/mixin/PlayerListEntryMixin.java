package fabisafio.mixin;

import com.mojang.authlib.GameProfile;
import fabisafio.cliente.SkinsCliente;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.util.SkinTextures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerListEntry.class)
public abstract class PlayerListEntryMixin {
	@Shadow
	public abstract GameProfile getProfile();

	@Inject(method = "getSkinTextures", at = @At("HEAD"), cancellable = true)
	private void fabisafio$skin(CallbackInfoReturnable<SkinTextures> cir) {
		SkinTextures s = SkinsCliente.de(getProfile().getName());
		if (s != null) {
			cir.setReturnValue(s);
		}
	}
}
