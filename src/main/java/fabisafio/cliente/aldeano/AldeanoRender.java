package fabisafio.cliente.aldeano;

import fabisafio.aldeano.AldeanoEntity;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/**
 * El aldeano activo: sube del suelo, levanta la cabeza y se queda mirando. Al volver a ser bloque baja, y en los últimos
 * ticks se deshace en fragmentos. Mismos tiempos que el Phora del prototipo.
 */
public class AldeanoRender extends EntityRenderer<AldeanoEntity> {
	private static final float ALTURA = 0.5F;
	private static final int TICKS_CABEZA = 8;
	private static final int TICKS_SUBIDA = 16;
	private static final int TICKS_FRAGMENTOS = 34;

	public AldeanoRender(EntityRendererFactory.Context ctx) {
		super(ctx);
		shadowRadius = 0.4F;
	}

	@Override
	public Identifier getTexture(AldeanoEntity e) {
		return ModeloAldeano.textura("activo");
	}

	private static float suave(float k) {
		k = MathHelper.clamp(k, 0.0F, 1.0F);
		return k * k * (3.0F - 2.0F * k);
	}

	@Override
	public void render(AldeanoEntity e, float yaw, float parcial, MatrixStack ps, VertexConsumerProvider buf, int luz) {
		float t = e.estaApagando()
			? Math.max(0.0F, TICKS_FRAGMENTOS - ((float) (e.getWorld().getTime() - e.apagandoEn()) + parcial))
			: Math.max(0.0F, (float) (e.getWorld().getTime() - e.activadoEn()) + parcial);
		float cuerpo = MathHelper.lerpAngleDegrees(parcial, e.prevBodyYaw, e.bodyYaw);
		float cabeza = MathHelper.lerpAngleDegrees(parcial, e.prevHeadYaw, e.headYaw);
		int overlay = OverlayTexture.getUv(0.0F, e.hurtTime > 0 || e.deathTime > 0);
		ps.push();
		ps.translate(0.0, ALTURA * suave(t / TICKS_SUBIDA), 0.0);
		ps.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - cuerpo));
		if (e.deathTime > 0) {
			ps.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(90.0F * suave((e.deathTime + parcial) / 20.0F)));
		}
		VertexConsumer vc = buf.getBuffer(RenderLayer.getEntityCutoutNoCull(getTexture(e)));
		for (Map.Entry<String, float[]> parte : ModeloAldeano.obtener("aldeano_fabisafio_activo").entrySet()) {
			ps.push();
			if (parte.getKey().equals("cabeza")) {
				ps.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-MathHelper.clamp(MathHelper.wrapDegrees(cabeza - cuerpo), -60.0F, 60.0F)));
				ps.translate(0.0, 0.8125, -0.3125);
				ps.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-50.0F * (1.0F - suave(t / TICKS_CABEZA))));
				ps.translate(0.0, -0.8125, 0.3125);
			}
			ModeloAldeano.dibujar(ps, vc, parte.getValue(), luz, overlay);
			ps.pop();
		}
		ps.pop();
		if (t < TICKS_FRAGMENTOS) {
			fragmentos(ps, buf, luz, e.getId(), t);
		}
		super.render(e, yaw, parcial, ps, buf, luz);
	}

	private static void fragmentos(MatrixStack ps, VertexConsumerProvider buf, int luz, int semilla, float t) {
		Random azar = new Random(semilla * 31L);
		VertexConsumer vc = buf.getBuffer(RenderLayer.getEntityTranslucent(ModeloAldeano.textura("blanco")));
		int alfa = (int) (255.0F * (1.0F - MathHelper.clamp((t - 14.0F) / 20.0F, 0.0F, 1.0F)));
		float avance = 1.0F - (float) Math.exp(-t / 6.0F);
		for (int i = 0; i < 40; i++) {
			double angulo = azar.nextDouble() * Math.PI * 2.0;
			float alto = 0.1F + azar.nextFloat() * 0.9F;
			float fuerza = 0.35F + azar.nextFloat() * 0.65F;
			float lado = 0.04F + azar.nextFloat() * 0.07F;
			int tono = azar.nextBoolean() ? 18 + azar.nextInt(20) : 80 + azar.nextInt(50);
			float x = (float) Math.cos(angulo) * (0.3F + fuerza * avance);
			float z = (float) Math.sin(angulo) * (0.3F + fuerza * avance);
			float y = Math.max(lado / 2.0F, alto + azar.nextFloat() * 0.5F * avance - 0.0016F * t * t);
			ps.push();
			ps.translate(x, y, z);
			ps.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(azar.nextFloat() * 90.0F + t * 8.0F * fuerza));
			ps.multiply(RotationAxis.POSITIVE_X.rotationDegrees(t * 6.0F * fuerza));
			cubo(ps, vc, lado / 2.0F, tono, alfa, luz);
			ps.pop();
		}
	}

	private static void cubo(MatrixStack ps, VertexConsumer vc, float m, int tono, int alfa, int luz) {
		MatrixStack.Entry p = ps.peek();
		float[][][] caras = {
			{{-m, -m, -m}, {m, -m, -m}, {m, m, -m}, {-m, m, -m}},
			{{-m, -m, m}, {-m, m, m}, {m, m, m}, {m, -m, m}},
			{{-m, -m, -m}, {-m, m, -m}, {-m, m, m}, {-m, -m, m}},
			{{m, -m, -m}, {m, -m, m}, {m, m, m}, {m, m, -m}},
			{{-m, m, -m}, {m, m, -m}, {m, m, m}, {-m, m, m}},
			{{-m, -m, -m}, {-m, -m, m}, {m, -m, m}, {m, -m, -m}}
		};
		for (float[][] cara : caras) {
			for (float[] v : cara) {
				vc.vertex(p, v[0], v[1], v[2])
					.color(tono, tono, tono, alfa)
					.texture(0.5F, 0.5F)
					.overlay(OverlayTexture.DEFAULT_UV)
					.light(luz)
					.normal(p, 0.0F, 1.0F, 0.0F);
			}
		}
	}
}
