package fabisafio.mixin;

import fabisafio.reglas.OcultoTab;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.server.PlayerManager;
import net.minecraft.server.command.ListCommand;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** /list sin el dueño camuflado. */
@Mixin(ListCommand.class)
public abstract class CamuflajeListMixin {
	@Redirect(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/PlayerManager;getPlayerList()Ljava/util/List;"),
		require = 0)
	private static List<ServerPlayerEntity> fabisafio$sinDueno(PlayerManager pm, ServerCommandSource f, Function<ServerPlayerEntity, Text> nombre) {
		List<ServerPlayerEntity> l = pm.getPlayerList();
		if (!OcultoTab.noVe(f)) {
			return l;
		}
		List<ServerPlayerEntity> c = new ArrayList<>(l);
		c.removeIf(OcultoTab::camuflado);
		return c;
	}
}
