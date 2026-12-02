package fabisafio.angeles.mixin;

import fabisafio.angeles.ModoFantasma;
import java.util.List;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.SleepManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(SleepManager.class)
public abstract class SleepManagerMixin {
   @ModifyVariable(method = "update", at = @At("HEAD"), argsOnly = true, require = 0)
   private List<ServerPlayerEntity> fabisafio$sinFantasmas(List<ServerPlayerEntity> jugadores) {
      return ModoFantasma.sinFantasmas(jugadores);
   }
}

