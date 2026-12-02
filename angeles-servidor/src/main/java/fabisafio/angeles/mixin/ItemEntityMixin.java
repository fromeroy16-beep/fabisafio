package fabisafio.angeles.mixin;

import fabisafio.angeles.ModoFantasma;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
   @Inject(method = "onPlayerCollision", at = @At("HEAD"), cancellable = true, require = 0)
   private void fabisafio$fantasmaNoRecoge(PlayerEntity jugador, CallbackInfo ci) {
      if (ModoFantasma.esFantasma(jugador)) {
         ci.cancel();
      }
   }
}

