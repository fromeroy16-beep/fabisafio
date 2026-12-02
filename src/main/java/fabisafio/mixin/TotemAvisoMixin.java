package fabisafio.mixin;

import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Cuando un jugador gasta un tótem de inmortalidad, avisa a todos en dorado (antes lo hacía el datapack desafio). */
@Mixin(LivingEntity.class)
public abstract class TotemAvisoMixin {
	@Inject(method = "tryUseTotem", at = @At("RETURN"))
	private void fabisafio$avisoTotem(net.minecraft.entity.damage.DamageSource fuente, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ() && (Object) this instanceof ServerPlayerEntity p && p.getServer() != null) {
			p.getServer().getPlayerManager().broadcast(
				Text.literal(p.getName().getString() + " ha usado un tótem de inmortalidad").formatted(Formatting.GOLD), false);
		}
	}
}
