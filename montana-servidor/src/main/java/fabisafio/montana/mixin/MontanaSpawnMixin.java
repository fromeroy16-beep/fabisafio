package fabisafio.montana.mixin;

import fabisafio.montana.Montana;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.SpawnHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * En la montaña no aparecen mobs hostiles por sí solos (sombras de árboles, parte baja...). Esto solo corta la aparición natural:
 * los mobs que ponen los eventos de la ruleta, los comandos y los huevos no pasan por aquí y siguen apareciendo.
 */
@Mixin(SpawnHelper.class)
public abstract class MontanaSpawnMixin {
	@Inject(method = "isValidSpawn", at = @At("HEAD"), cancellable = true, require = 0)
	private static void fabisafio$montana(ServerWorld w, MobEntity mob, double distancia, CallbackInfoReturnable<Boolean> cir) {
		if (mob.getType().getSpawnGroup() == SpawnGroup.MONSTER && Montana.sinSpawnNatural(w, mob.getBlockPos())) {
			Montana.frenados++;
			cir.setReturnValue(false);
		}
	}
}
