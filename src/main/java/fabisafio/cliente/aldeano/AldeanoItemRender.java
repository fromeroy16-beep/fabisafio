package fabisafio.cliente.aldeano;

import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;

/** El objeto "Aldeano Fabisafío" (inventario y mano) se dibuja con el mismo cuerpo apagado. */
final class AldeanoItemRender {
	private AldeanoItemRender() {
	}

	static void dibujar(MatrixStack ps, VertexConsumerProvider buf, int luz, int overlay) {
		ps.push();
		ps.translate(0.5, 0.0, 0.5);
		VertexConsumer vc = buf.getBuffer(RenderLayer.getEntityCutoutNoCull(ModeloAldeano.textura("apagado")));
		for (float[] parte : ModeloAldeano.obtener("aldeano_fabisafio").values()) {
			ModeloAldeano.dibujar(ps, vc, parte, luz, overlay);
		}
		ps.pop();
	}
}
