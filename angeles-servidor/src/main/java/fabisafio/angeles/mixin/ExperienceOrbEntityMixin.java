package fabisafio.angeles.mixin;

import fabisafio.angeles.ModoFantasma;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ExperienceOrbEntity.class)
public abstract class ExperienceOrbEntityMixin {
   @Inject(method = "onPlayerCollision", at = @At("HEAD"), cancellable = true, require = 0)
   private void fabisafio$fantasmaNoRecogeExperiencia(PlayerEntity jugador, CallbackInfo ci) {
      if (ModoFantasma.esFantasma(jugador)) {
         ci.cancel();
      }
   }
}

