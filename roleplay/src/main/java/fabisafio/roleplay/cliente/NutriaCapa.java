package fabisafio.roleplay.cliente;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;

/** La capa que dibuja la nutria de traje sobre los jugadores que la llevan puesta (el cuerpo humano se vuelve transparente). */
public final class NutriaCapa extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
	public NutriaCapa(FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> contexto) {
		super(contexto);
	}

	@Override
	public void render(MatrixStack ms, VertexConsumerProvider vcp, int luz, AbstractClientPlayerEntity p, float limbAngle, float limbDistance,
		float tickDelta, float animationProgress, float headYaw, float headPitch) {
		if (!SkinsCliente.esNutria(p.getUuid())) {
			return;
		}
		PlayerEntityModel<AbstractClientPlayerEntity> m = this.getContextModel();
		NutriaModelo.copiarAngulos(m);
		NutriaModelo.ajustarPivotes(m);
		if (p.isInvisible()) {
			return;
		}
		VertexConsumer vc = vcp.getBuffer(RenderLayer.getEntityCutoutNoCull(NutriaModelo.TEXTURA));
		NutriaModelo.dibujar(m, ms, vc, luz, PandaModelo.superposicion(p));
	}
}
