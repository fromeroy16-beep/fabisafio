package fabisafio.mixin;

import fabisafio.cambios.Cambios;
import fabisafio.granjas.Granjas;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;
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
 * Cambios contra granjas: sin saqueo y sin fortuna.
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

	/** Sin saqueo y sin fortuna: el nivel de esos encantamientos cuenta como 0 en cualquier tabla de botín. */
	@Inject(method = "getLevel", at = @At("HEAD"), cancellable = true)
	private static void fabisafio$sinNivel(RegistryEntry<Enchantment> encantamiento, ItemStack pila, CallbackInfoReturnable<Integer> cir) {
		if (Granjas.anulado(encantamiento)) {
			cir.setReturnValue(0);
		}
	}

	@Inject(method = "getEquipmentLevel", at = @At("HEAD"), cancellable = true)
	private static void fabisafio$sinNivelEquipo(RegistryEntry<Enchantment> encantamiento, LivingEntity quien, CallbackInfoReturnable<Integer> cir) {
		if (Granjas.anulado(encantamiento)) {
			cir.setReturnValue(0);
		}
	}

	/** El saqueo tampoco sube la probabilidad de que suelten su equipo. */
	@Inject(method = "getEquipmentDropChance", at = @At("HEAD"), cancellable = true)
	private static void fabisafio$sinSaqueoEquipo(ServerWorld mundo, LivingEntity quien, DamageSource fuente, float base, CallbackInfoReturnable<Float> cir) {
		if (Cambios.activo("sin-saqueo")) {
			cir.setReturnValue(base);
		}
	}
}
