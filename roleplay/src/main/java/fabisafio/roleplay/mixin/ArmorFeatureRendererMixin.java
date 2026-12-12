package fabisafio.roleplay.mixin;

import fabisafio.roleplay.cliente.SkinsCliente;
import net.minecraft.client.network.AbstractClientPlayerEntity;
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

/** La armadura está hecha para el cuerpo humano y no le queda al panda ni a la nutria, así que mientras llevan puesta su forma no se dibuja (sigue protegiendo igual). */
@Mixin(ArmorFeatureRenderer.class)
public abstract class ArmorFeatureRendererMixin {
	@Inject(method = "renderArmor", at = @At("HEAD"), cancellable = true)
	private void fabisafio$sinArmaduraPanda(MatrixStack ms, VertexConsumerProvider vcp, LivingEntity entidad, EquipmentSlot ranura, int luz,
		BipedEntityModel<?> modelo, CallbackInfo ci) {
		if (entidad instanceof AbstractClientPlayerEntity p && SkinsCliente.llevaForma(p.getUuid())) {
			ci.cancel();
		}
	}
}
