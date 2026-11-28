package fabisafio.mixin;

import fabisafio.cambios.Efectos;
import net.minecraft.entity.mob.ZombieEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Zombies trepadores e inteligentes (cambios de dificultad). */
@Mixin(ZombieEntity.class)
public abstract class ZombieEntityMixin {
	@Inject(method = "tick", at = @At("TAIL"))
	private void fabisafio$tick(CallbackInfo ci) {
		Efectos.tickZombie((ZombieEntity) (Object) this);
	}
}
