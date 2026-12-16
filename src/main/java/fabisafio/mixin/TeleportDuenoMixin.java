package fabisafio.mixin;

import fabisafio.reglas.Reglas;
import java.util.Collection;
import net.minecraft.entity.Entity;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.command.TeleportCommand;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nadie más que el dueño (o la consola) puede hacer /tp hacia el dueño ni mover al dueño con /tp. */
@Mixin(TeleportCommand.class)
public abstract class TeleportDuenoMixin {
	@Inject(method = "execute(Lnet/minecraft/server/command/ServerCommandSource;Ljava/util/Collection;Lnet/minecraft/entity/Entity;)I",
		at = @At("HEAD"), cancellable = true)
	private static void fabisafio$haciaDueno(ServerCommandSource fuente, Collection<? extends Entity> objetivos, Entity destino, CallbackInfoReturnable<Integer> cir) {
		if (destino instanceof ServerPlayerEntity p && Reglas.esDuenoJugador(p) && !Reglas.esDuenoFuente(fuente)) {
			fuente.sendError(Text.translatable("argument.entity.notfound.player"));
			cir.setReturnValue(0);
		}
	}

	@Inject(method = "teleport", at = @At("HEAD"), cancellable = true)
	private static void fabisafio$moverDueno(ServerCommandSource fuente, Entity objetivo, net.minecraft.server.world.ServerWorld mundo, double x, double y,
		double z, java.util.Set<net.minecraft.network.packet.s2c.play.PositionFlag> flags, float yaw, float pitch,
		@org.spongepowered.asm.mixin.injection.Coerce Object mirar, CallbackInfo ci) {
		if (objetivo instanceof ServerPlayerEntity p && Reglas.esDuenoJugador(p) && !Reglas.esDuenoFuente(fuente)) {
			ci.cancel();
		}
	}
}
