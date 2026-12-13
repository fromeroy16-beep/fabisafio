package fabisafio.mixin;

import fabisafio.cambios.Recursos;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Entidades nuevas que algunos cambios no dejan aparecer (brotes, gólems, animales). */
@Mixin(ServerWorld.class)
public abstract class ServerWorldMixin {
	@Inject(method = "spawnEntity", at = @At("HEAD"), cancellable = true)
	private void fabisafio$aparecer(Entity e, CallbackInfoReturnable<Boolean> cir) {
		if (Recursos.bloquear(e)) {
			cir.setReturnValue(false);
		}
	}

	/** Mobs con la aparición apagada (nuevos o con /aparicion): ya los borró MobEntityMixin; al intentar agregarlos el juego avisaba en la consola. Aquí se salta el aviso. */
	@Inject(method = "addEntity(Lnet/minecraft/entity/Entity;)Z", at = @At("HEAD"), cancellable = true, require = 0)
	private void fabisafio$sinAviso(Entity e, CallbackInfoReturnable<Boolean> cir) {
		if (e.isRemoved() && e instanceof MobEntity) {
			cir.setReturnValue(false);
		}
	}
}
