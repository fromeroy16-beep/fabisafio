package fabisafio.angeles.mixin;

import fabisafio.angeles.ModoFantasma;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
   @Inject(method = "canHit", at = @At("HEAD"), cancellable = true, require = 0)
   private void fabisafio$fantasmaNoSeGolpea(CallbackInfoReturnable<Boolean> cir) {
      if (ModoFantasma.esFantasmaEquipo((Entity)(Object)this)) {
         cir.setReturnValue(false);
      }
   }
}

