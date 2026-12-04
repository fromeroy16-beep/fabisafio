package fabisafio.cliente.aldeano;

import fabisafio.aldeano.AldeanoBE;
import fabisafio.aldeano.AldeanoBloque;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

/** El aldeano dormido: el mismo cuerpo, apagado, mirando hacia donde se puso el bloque. */
public class AldeanoBloqueRender implements BlockEntityRenderer<AldeanoBE> {
	public AldeanoBloqueRender(BlockEntityRendererFactory.Context ctx) {
	}

	@Override
	public boolean rendersOutsideBoundingBox(AldeanoBE be) {
		return true;
	}

	@Override
	public void render(AldeanoBE be, float parcial, MatrixStack ps, VertexConsumerProvider buf, int luz, int overlay) {
		BlockState s = be.getCachedState();
		if (!(s.getBlock() instanceof AldeanoBloque)) {
			return;
		}
		ps.push();
		ps.translate(0.5, 0.0, 0.5);
		ps.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - s.get(AldeanoBloque.FACING).asRotation()));
		VertexConsumer vc = buf.getBuffer(RenderLayer.getEntityCutoutNoCull(ModeloAldeano.textura("apagado")));
		for (float[] parte : ModeloAldeano.obtener("aldeano_fabisafio").values()) {
			ModeloAldeano.dibujar(ps, vc, parte, luz, OverlayTexture.DEFAULT_UV);
		}
		ps.pop();
	}
}
