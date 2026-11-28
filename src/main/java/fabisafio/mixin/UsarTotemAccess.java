package fabisafio.mixin;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** El tótem de Minecraft tal cual (consume el tótem, da sus efectos y su animación). */
@Mixin(LivingEntity.class)
public interface UsarTotemAccess {
	@Invoker("tryUseTotem")
	boolean fabisafio$usarTotem(DamageSource fuente);
}
