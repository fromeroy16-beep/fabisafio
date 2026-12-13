package fabisafio.mixin;

import fabisafio.mobs.MobsNuevos;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Ruleta amarilla: los mobs nuevos apagados no llegan a existir (igual que fabisafio-mobs). */
@Mixin(MobEntity.class)
public abstract class MobEntityMixin {
	@Inject(method = "initialize", at = @At("TAIL"))
	private void fabisafio$mobNuevo(ServerWorldAccess w, LocalDifficulty dif, SpawnReason motivo, EntityData datos, CallbackInfoReturnable<EntityData> cir) {
		MobEntity m = (MobEntity) (Object) this;
		if (SpawnReason.isAnySpawner(motivo)) {
			m.addCommandTag(fabisafio.granjas.Granjas.TAG_SPAWNER);
		}
		if (MobsNuevos.bloquea(m, motivo) || fabisafio.mobs.SinAparicion.bloquea(m, motivo)) {
			m.discard();
		} else if (fabisafio.mobs.Reemplazos.alAparecer(m, w, motivo)) {
			// nació uno nuevo en su lugar (probabilidades del panel)
			m.discard();
		}
	}

	/** Niebla de Peñis: los que se queman con el sol no se queman mientras dura. */
	@Inject(method = "isAffectedByDaylight", at = @At("HEAD"), cancellable = true, require = 0)
	private void fabisafio$nieblaSinSol(CallbackInfoReturnable<Boolean> cir) {
		if (fabisafio.momento.Desafios.nieblaActiva()) {
			cir.setReturnValue(false);
		}
	}
}
