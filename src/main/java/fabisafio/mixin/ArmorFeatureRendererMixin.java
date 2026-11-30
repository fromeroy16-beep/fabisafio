package fabisafio.mixin;

import fabisafio.cliente.AuroritaArmadura;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Después de la armadura de vanilla (con sus adornos y encantamiento), la de aurorita suma el brillo y los cristales. */
@Mixin(ArmorFeatureRenderer.class)
public abstract class ArmorFeatureRendererMixin {
	@Inject(method = "renderArmor", at = @At("RETURN"))
	private void fabisafio$aurorita(MatrixStack matrices, VertexConsumerProvider vertexConsumers, LivingEntity entity, EquipmentSlot slot, int light, BipedEntityModel<?> model, CallbackInfo ci) {
		AuroritaArmadura.dibujar(matrices, vertexConsumers, entity, slot, light, model);
	}
}
