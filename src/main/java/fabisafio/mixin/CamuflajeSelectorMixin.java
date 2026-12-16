package fabisafio.mixin;

import fabisafio.reglas.OcultoTab;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.command.EntitySelector;
import net.minecraft.entity.Entity;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Los comandos de otros jugadores (@a, @p, @r, @e o el nombre) no encuentran al dueño camuflado. */
@Mixin(EntitySelector.class)
public abstract class CamuflajeSelectorMixin {
	@Inject(method = "getEntities", at = @At("RETURN"), cancellable = true)
	private void fabisafio$entidades(ServerCommandSource f, CallbackInfoReturnable<List<? extends Entity>> cir) {
		if (OcultoTab.noVe(f) && cir.getReturnValue().stream().anyMatch(OcultoTab::camuflado)) {
			List<Entity> l = new ArrayList<>(cir.getReturnValue());
			l.removeIf(OcultoTab::camuflado);
			cir.setReturnValue(l);
		}
	}

	@Inject(method = "getPlayers", at = @At("RETURN"), cancellable = true)
	private void fabisafio$jugadores(ServerCommandSource f, CallbackInfoReturnable<List<ServerPlayerEntity>> cir) {
		if (OcultoTab.noVe(f) && cir.getReturnValue().stream().anyMatch(OcultoTab::camuflado)) {
			List<ServerPlayerEntity> l = new ArrayList<>(cir.getReturnValue());
			l.removeIf(OcultoTab::camuflado);
			cir.setReturnValue(l);
		}
	}
}
