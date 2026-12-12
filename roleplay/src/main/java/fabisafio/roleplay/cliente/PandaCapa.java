package fabisafio.roleplay.cliente;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;

/** La capa que dibuja el cuerpo de panda rojo sobre los jugadores que lo llevan puesto (el cuerpo humano se vuelve transparente). */
public final class PandaCapa extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
	public PandaCapa(FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> contexto) {
		super(contexto);
	}

	@Override
	public void render(MatrixStack ms, VertexConsumerProvider vcp, int luz, AbstractClientPlayerEntity p, float limbAngle, float limbDistance,
		float tickDelta, float animationProgress, float headYaw, float headPitch) {
		if (!SkinsCliente.esPanda(p.getUuid())) {
			return;
		}
		PlayerEntityModel<AbstractClientPlayerEntity> m = this.getContextModel();
		PandaModelo.ajustarPivotes(m);
		if (p.isInvisible()) {
			return;
		}
		VertexConsumer vc = vcp.getBuffer(RenderLayer.getEntityCutoutNoCull(PandaModelo.TEXTURA));
		PandaModelo.dibujar(m, ms, vc, luz, PandaModelo.superposicion(p), (p.age + tickDelta) / 20.0F, limbDistance);
	}
}
