package fabisafio.casa.cliente;

import fabisafio.casa.CasaRodante;
import fabisafio.casa.CasaRodanteEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

public class CasaRenderer extends EntityRenderer<CasaRodanteEntity> {
	private static final Identifier TEXTURA = Identifier.of(CasaRodante.ID_MOD, "textures/entity/casa_rodante.png");

	public CasaRenderer(EntityRendererFactory.Context ctx) {
		super(ctx);
		this.shadowRadius = 2.6f;
	}

	@Override
	public Identifier getTexture(CasaRodanteEntity e) {
		return TEXTURA;
	}

	@Override
	public void render(CasaRodanteEntity e, float yaw, float delta, MatrixStack m, VertexConsumerProvider vp, int luz) {
		float alas = MathHelper.lerp(delta, e.alasAnt, e.alas);
		float rodado = MathHelper.lerp(delta, e.rodadoAnt, e.rodado);
		m.push();
		m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
		// primero lo opaco (dos caras) y después los cristales (una cara, así se ve hacia fuera desde dentro)
		for (boolean unaCara : new boolean[] {false, true}) {
			VertexConsumer vc = vp.getBuffer(unaCara ? RenderLayer.getEntityCutout(TEXTURA) : RenderLayer.getEntityCutoutNoCull(TEXTURA));
			Malla.dibujar(m.peek(), vc, 0, luz, unaCara);
			if (!unaCara) {
				// ruedas: giran al rodar y se encogen hasta desaparecer en el arco al volar
				float esc = 1f - alas;
				if (esc > 0.02f) {
					for (int g = 1; g <= 4; g++) {
						float[] c = Malla.CENTROS.get(g);
						m.push();
						m.translate(c[0], c[1], c[2]);
						m.scale(esc, esc, esc);
						m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(rodado));
						Malla.dibujar(m.peek(), vc, g, luz, false);
						m.pop();
					}
				}
				// almohadillas de vuelo
				if (alas > 0.3f) {
					Malla.dibujar(m.peek(), vc, 5, luz, false);
				}
			}
		}
		m.pop();
		super.render(e, yaw, delta, m, vp, luz);
	}
}
