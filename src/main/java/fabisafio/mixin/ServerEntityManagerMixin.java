package fabisafio.mixin;

import fabisafio.mobs.MobsNuevos;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerEntityManager;
import net.minecraft.world.entity.EntityLike;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Mobs nuevos apagados que estaban guardados en el mundo: al cargar el chunk no vuelven (así no "aparecen" estando apagados). */
@Mixin(ServerEntityManager.class)
public abstract class ServerEntityManagerMixin {
	@Inject(method = "addEntity(Lnet/minecraft/world/entity/EntityLike;Z)Z", at = @At("HEAD"), cancellable = true)
	private void fabisafio$guardado(EntityLike entidad, boolean existente, CallbackInfoReturnable<Boolean> cir) {
		if (existente && entidad instanceof MobEntity m && MobsNuevos.sobra(m)) {
			cir.setReturnValue(false);
		}
	}
}
