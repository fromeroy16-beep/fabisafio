package fabisafio.mixin;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Creeper metálico: con la armadura apagada tampoco cuentan los encantamientos de protección.
 * Se reconoce por el modificador que el creeper le pone al atributo de armadura.
 */
@Mixin(EnchantmentHelper.class)
public abstract class EnchantmentHelperMixin {
	@Inject(method = "getProtectionAmount", at = @At("HEAD"), cancellable = true)
	private static void fabisafio$sinProteccion(ServerWorld world, LivingEntity user, DamageSource source, CallbackInfoReturnable<Float> cir) {
		EntityAttributeInstance armadura = user.getAttributeInstance(EntityAttributes.GENERIC_ARMOR);
		if (armadura != null && armadura.hasModifier(Identifier.of("fabisafio_creepers", "armadura_apagada"))) {
			cir.setReturnValue(0.0F);
		}
	}
}
