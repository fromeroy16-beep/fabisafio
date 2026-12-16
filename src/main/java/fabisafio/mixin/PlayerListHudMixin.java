package fabisafio.mixin;

import fabisafio.cliente.MomentoCliente;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.world.GameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** En el Tab, el dueño en espectador se dibuja como un jugador normal (blanco, sin cursiva). */
@Mixin(PlayerListHud.class)
public abstract class PlayerListHudMixin {
	@Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/PlayerListEntry;getGameMode()Lnet/minecraft/world/GameMode;"), require = 0)
	private GameMode fabisafio$colorDueno(PlayerListEntry e) {
		return MomentoCliente.modoEnTab(e);
	}

	@Redirect(method = "applyGameModeFormatting", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/PlayerListEntry;getGameMode()Lnet/minecraft/world/GameMode;"), require = 0)
	private GameMode fabisafio$cursivaDueno(PlayerListEntry e) {
		return MomentoCliente.modoEnTab(e);
	}
}
