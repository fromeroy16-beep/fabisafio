package fabisafio.mixin;

import fabisafio.reglas.OcultoTab;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Los pasos, golpes, bloques rotos y demás ruidos del dueño camuflado no les llegan a los demás. */
@Mixin(ServerWorld.class)
public abstract class CamuflajeSonidoMixin {
	@Inject(method = "playSound(Lnet/minecraft/entity/player/PlayerEntity;DDDLnet/minecraft/registry/entry/RegistryEntry;Lnet/minecraft/sound/SoundCategory;FFJ)V",
		at = @At("HEAD"), cancellable = true, require = 0)
	private void fabisafio$sonido(PlayerEntity fuente, double x, double y, double z, RegistryEntry<SoundEvent> s, SoundCategory c, float v, float t,
		long semilla, CallbackInfo ci) {
		if (OcultoTab.camuflado(fuente)) {
			ci.cancel();
		}
	}

	@Inject(method = "playSoundFromEntity(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/entity/Entity;Lnet/minecraft/registry/entry/RegistryEntry;Lnet/minecraft/sound/SoundCategory;FFJ)V",
		at = @At("HEAD"), cancellable = true, require = 0)
	private void fabisafio$sonidoEntidad(PlayerEntity fuente, Entity e, RegistryEntry<SoundEvent> s, SoundCategory c, float v, float t, long semilla,
		CallbackInfo ci) {
		if (OcultoTab.camuflado(fuente) || OcultoTab.camuflado(e)) {
			ci.cancel();
		}
	}

	@Inject(method = "syncWorldEvent(Lnet/minecraft/entity/player/PlayerEntity;ILnet/minecraft/util/math/BlockPos;I)V", at = @At("HEAD"),
		cancellable = true, require = 0)
	private void fabisafio$evento(PlayerEntity fuente, int id, BlockPos pos, int dato, CallbackInfo ci) {
		if (OcultoTab.camuflado(fuente)) {
			ci.cancel();
		}
	}

	@Inject(method = "setBlockBreakingInfo", at = @At("HEAD"), cancellable = true, require = 0)
	private void fabisafio$grietas(int entidad, BlockPos pos, int avance, CallbackInfo ci) {
		if (OcultoTab.activo() && OcultoTab.camuflado(((ServerWorld) (Object) this).getEntityById(entidad))) {
			ci.cancel();
		}
	}
}
