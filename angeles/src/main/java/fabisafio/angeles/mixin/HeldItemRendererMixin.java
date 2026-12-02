package fabisafio.angeles.mixin;

import fabisafio.angeles.ModoFantasma;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.item.HeldItemRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
   @Redirect(
      method = "renderFirstPersonItem",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/AbstractClientPlayerEntity;isInvisible()Z"),
      require = 0
   )
   private boolean fabisafio$manoDelFantasma(AbstractClientPlayerEntity jugador) {
      return jugador.isInvisible() && !ModoFantasma.esFantasmaEquipo(jugador);
   }
}

