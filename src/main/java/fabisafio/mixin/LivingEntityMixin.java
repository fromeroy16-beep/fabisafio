package fabisafio.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import fabisafio.cambios.Efectos;
import fabisafio.cambios.Recursos;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.component.type.FoodComponents;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Daño y visibilidad para los cambios de dificultad. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
	@ModifyVariable(method = "damage", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float fabisafio$dano(float dano, @Local(argsOnly = true) DamageSource fuente) {
		return Efectos.alRecibirDano((LivingEntity) (Object) this, fuente, dano);
	}

	/** Sin absorción: al terminar de aplicar los efectos de una manzana de oro se quita la Absorción. */
	@Inject(method = "applyFoodEffects", at = @At("TAIL"))
	private void fabisafio$comer(FoodComponent comida, CallbackInfo ci) {
		if ((Object) this instanceof ServerPlayerEntity j && (comida.equals(FoodComponents.GOLDEN_APPLE) || comida.equals(FoodComponents.ENCHANTED_GOLDEN_APPLE))) {
			Recursos.alComerManzana(j);
		}
	}

	/** Los creepers de los Momentos Peñis (también los de Fabisafío y sus hijos) no sueltan nada: ni loot, ni discos, ni experiencia. */
	@Inject(method = "drop", at = @At("HEAD"), cancellable = true)
	private void fabisafio$sinBotin(net.minecraft.server.world.ServerWorld mundo, DamageSource fuente, CallbackInfo ci) {
		if (((LivingEntity) (Object) this).getCommandTags().contains(fabisafio.momento.MomentoPenis.TAG_CREEPER)) {
			ci.cancel();
		}
	}

	/** Las maldiciones (la Luna y las demás) matan aunque tengas un tótem (ni el de Fabisafío ni el de Minecraft te salvan). */
	@Inject(method = "tryUseTotem", at = @At("HEAD"), cancellable = true)
	private void fabisafio$sinTotem(DamageSource fuente, CallbackInfoReturnable<Boolean> cir) {
		if (fabisafio.momento.MomentoPenis.FUENTE_MALDICION.equals(fuente.getName())) {
			cir.setReturnValue(false);
		}
	}

	/** Armadura rota: no cuenta como quitársela (Maldición de la Armadura). */
	@Inject(method = "sendEquipmentBreakStatus", at = @At("HEAD"))
	private void fabisafio$rota(net.minecraft.item.Item item, net.minecraft.entity.EquipmentSlot slot, CallbackInfo ci) {
		if ((Object) this instanceof ServerPlayerEntity p) {
			fabisafio.momento.Maldiciones.rota(p);
		}
	}

	@Inject(method = "getAttackDistanceScalingFactor", at = @At("RETURN"), cancellable = true)
	private void fabisafio$visible(Entity quien, CallbackInfoReturnable<Double> cir) {
		cir.setReturnValue(Efectos.visibilidad((LivingEntity) (Object) this, cir.getReturnValue()));
	}
}
