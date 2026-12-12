package fabisafio.roleplay.mixin;

import fabisafio.roleplay.cliente.NutriaCapa;
import fabisafio.roleplay.cliente.NutriaModelo;
import fabisafio.roleplay.cliente.PandaCapa;
import fabisafio.roleplay.cliente.PandaModelo;
import fabisafio.roleplay.cliente.SkinsCliente;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Le agrega al dibujo de los jugadores las capas del panda rojo y de la nutria (las primeras, para que lo que se agarra al cuerpo siga al panda) y sus brazos en primera persona. */
@Mixin(PlayerEntityRenderer.class)
public abstract class PlayerEntityRendererMixin extends LivingEntityRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
	protected PlayerEntityRendererMixin(EntityRendererFactory.Context ctx, PlayerEntityModel<AbstractClientPlayerEntity> modelo, float sombra) {
		super(ctx, modelo, sombra);
	}

	@Inject(method = "<init>", at = @At("TAIL"))
	private void fabisafio$capaPanda(EntityRendererFactory.Context ctx, boolean delgado, CallbackInfo ci) {
		this.features.add(0, new PandaCapa(this));
		this.features.add(1, new NutriaCapa(this));
	}

	@Inject(method = "renderArm", at = @At("HEAD"), cancellable = true)
	private void fabisafio$brazoPanda(MatrixStack ms, VertexConsumerProvider vcp, int luz, AbstractClientPlayerEntity p, ModelPart brazo,
		ModelPart manga, CallbackInfo ci) {
		if (SkinsCliente.esPanda(p.getUuid())) {
			PandaModelo.brazoPrimeraPersona(this.model, p, ms, vcp, luz, brazo);
			ci.cancel();
		} else if (SkinsCliente.esNutria(p.getUuid())) {
			NutriaModelo.brazoPrimeraPersona(this.model, p, ms, vcp, luz, brazo);
			ci.cancel();
		}
	}
}
