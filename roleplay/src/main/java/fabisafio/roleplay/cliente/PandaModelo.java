package fabisafio.roleplay.cliente;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.util.Identifier;
import org.joml.Quaternionf;

/**
 * El cuerpo del panda rojo: un modelo propio que se dibuja en lugar del cuerpo humano, siguiendo las animaciones normales del jugador
 * (caminar, correr, agacharse, nadar, atacar...). Las medidas están en "píxeles del boceto": el jugador mide 32 y el panda unos 24.
 * Se dibuja en coordenadas de boceto (Y hacia arriba, Z hacia el frente) y se pasa al espacio del modelo con una vuelta de 180 grados sobre X.
 */
public final class PandaModelo {
	public static final Identifier TEXTURA = Identifier.of("fabisafio_roleplay", "textures/entity/panda_rojo.png");
	/** Agrandado del panda respecto al boceto: con el tamaño de 0,72 que le pone el servidor queda de unos 1,3 bloques, justo como su caja de golpes. */
	private static final float K = 1.28F;
	private static final float K_MANO = 1.33F;
	private static Identifier transparente;

	private PandaModelo() {
	}

	/** Una textura de 64 x 64 totalmente transparente: es la "skin" del cuerpo humano, para que no se vea debajo del panda. */
	static Identifier transparente() {
		if (transparente == null) {
			NativeImage img = new NativeImage(64, 64, false);
			img.fillRect(0, 0, 64, 64, 0);
			Identifier id = Identifier.of("fabisafio_roleplay", "skin/transparente");
			MinecraftClient.getInstance().getTextureManager().registerTexture(id, new NativeImageBackedTexture(img));
			transparente = id;
		}
		return transparente;
	}

	/** Pone las articulaciones del modelo humano donde las tiene el panda, para que lo que se agarra a ellas (objetos en la mano, cabezas, etc.) quede bien. */
	static void ajustarPivotes(PlayerEntityModel<?> m) {
		m.head.pivotY = 24.0F - 14.0F * K;
		m.hat.pivotY = m.head.pivotY;
		m.rightArm.pivotX = -5.5F * K;
		m.leftArm.pivotX = 5.5F * K;
		m.rightArm.pivotY = 24.0F - 13.5F * K;
		m.leftArm.pivotY = m.rightArm.pivotY;
		m.rightLeg.pivotX = -2.0F * K;
		m.leftLeg.pivotX = 2.0F * K;
		m.rightLeg.pivotY = 24.0F - 6.0F * K;
		m.leftLeg.pivotY = m.rightLeg.pivotY;
	}

	/** Dibuja el panda entero. t = tiempo en segundos, paso = cuánto camina (0 quieto, 1 corriendo). */
	static void dibujar(PlayerEntityModel<?> m, MatrixStack ms, VertexConsumer vc, int luz, int sup, float t, float paso) {
		ms.push();
		ms.translate(0.0F, 24.0F / 16.0F, 0.0F);
		ms.scale(K / 16.0F, -K / 16.0F, -K / 16.0F);

		// piernas (la de la izquierda del modelo está en +X)
		pierna(ms, vc, luz, sup, "piernaI", -2.0F, m.rightLeg);
		pierna(ms, vc, luz, sup, "piernaD", 2.0F, m.leftLeg);

		// parte de arriba: se inclina desde la cadera cuando se agacha
		ms.push();
		ms.translate(0.0F, 6.0F, 0.0F);
		ms.multiply(new Quaternionf().rotationX(m.body.pitch));
		ms.translate(0.0F, -6.0F, 0.0F);
		pieza(ms, vc, luz, sup, "cuerpo", 0.0F, 10.0F, 0.0F);
		brazo(ms, vc, luz, sup, "brazoI", -5.5F, m.rightArm);
		brazo(ms, vc, luz, sup, "brazoD", 5.5F, m.leftArm);
		cabeza(ms, vc, luz, sup, m, t);
		ms.pop();

		cola(ms, vc, luz, sup, t, paso, m.riding);
		ms.pop();
	}

	private static void rotar(MatrixStack ms, ModelPart p) {
		// la vuelta de 180 grados sobre X invierte el giro en Y y en Z
		ms.multiply(new Quaternionf().rotationZYX(-p.roll, -p.yaw, p.pitch));
	}

	private static void pierna(MatrixStack ms, VertexConsumer vc, int luz, int sup, String nombre, float x, ModelPart p) {
		ms.push();
		ms.translate(x, 6.0F, 0.0F);
		rotar(ms, p);
		pieza(ms, vc, luz, sup, nombre, 0.0F, -3.0F, 0.0F);
		ms.pop();
	}

	private static void brazo(MatrixStack ms, VertexConsumer vc, int luz, int sup, String nombre, float x, ModelPart p) {
		ms.push();
		ms.translate(x, 13.5F, 0.0F);
		rotar(ms, p);
		pieza(ms, vc, luz, sup, nombre, 0.0F, -3.0F, 0.0F);
		ms.pop();
	}

	private static void cabeza(MatrixStack ms, VertexConsumer vc, int luz, int sup, PlayerEntityModel<?> m, float t) {
		ms.push();
		ms.translate(0.0F, 14.0F, 0.0F);
		rotar(ms, m.head);
		pieza(ms, vc, luz, sup, "cabeza", 0.0F, 4.5F, 0.0F);
		pieza(ms, vc, luz, sup, "hocico", 0.0F, 2.4F, 5.1F);
		oreja(ms, vc, luz, sup, "orejaI", -1.0F, 0.3F + (float) Math.sin(t * 2.1F) * 0.06F);
		oreja(ms, vc, luz, sup, "orejaD", 1.0F, -0.3F - (float) Math.sin(t * 2.3F) * 0.06F);
		ms.pop();
	}

	private static void oreja(MatrixStack ms, VertexConsumer vc, int luz, int sup, String nombre, float lado, float giro) {
		ms.push();
		ms.translate(lado * 3.6F, 10.3F, -0.2F);
		ms.multiply(new Quaternionf().rotationZ(giro));
		pieza(ms, vc, luz, sup, nombre, 0.0F, 0.0F, 0.0F);
		ms.pop();
	}

	/** La cola: 12 tramos que se curvan un poco hacia arriba y se mecen. Sentado o montado, queda más baja. */
	private static void cola(MatrixStack ms, VertexConsumer vc, int luz, int sup, float t, float paso, boolean sentado) {
		ms.push();
		ms.translate(0.0F, 8.0F, -2.0F);
		float amp = 0.08F + 0.04F * Math.min(1.0F, paso * 2.0F);
		for (int i = 0; i < 12; i++) {
			float angulo = i == 0 ? (sentado ? -0.1F : 0.15F) : (sentado ? 0.06F : 0.04F);
			if (i > 0) {
				ms.translate(0.0F, 0.0F, -1.5F);
			}
			ms.multiply(new Quaternionf().rotationX(angulo));
			ms.multiply(new Quaternionf().rotationY((float) Math.sin(t * 1.6F - i * 0.45F) * amp));
			pieza(ms, vc, luz, sup, "cola" + i, 0.0F, 0.0F, -0.75F);
		}
		ms.pop();
	}

	/** El brazo del panda en primera persona (en lugar de la mano humana). */
	public static void brazoPrimeraPersona(PlayerEntityModel<AbstractClientPlayerEntity> m, AbstractClientPlayerEntity p, MatrixStack ms,
		VertexConsumerProvider vcp, int luz, ModelPart brazo) {
		m.handSwingProgress = 0.0F;
		m.sneaking = false;
		m.leaningPitch = 0.0F;
		m.setAngles(p, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
		brazo.pitch = 0.0F;
		VertexConsumer vc = vcp.getBuffer(RenderLayer.getEntityCutoutNoCull(TEXTURA));
		ms.push();
		brazo.rotate(ms);
		ms.scale(K_MANO / 16.0F, -K_MANO / 16.0F, -K_MANO / 16.0F);
		pieza(ms, vc, luz, OverlayTexture.DEFAULT_UV, brazo == m.rightArm ? "brazoI" : "brazoD", 0.0F, -3.0F, 0.0F);
		ms.pop();
	}

	// ------------------------------------------------------------------ cajas

	private static void pieza(MatrixStack ms, VertexConsumer vc, int luz, int sup, String nombre, float x, float y, float z) {
		ms.push();
		ms.translate(x, y, z);
		caja(ms.peek(), vc, luz, sup, PandaUV.indice(nombre));
		ms.pop();
	}

	/** Una caja con la textura de su recorte. Las caras y esquinas siguen el mismo orden que el boceto. */
	private static void caja(MatrixStack.Entry e, VertexConsumer vc, int luz, int sup, int i) {
		float w = PandaUV.TAM[i][0];
		float h = PandaUV.TAM[i][1];
		float d = PandaUV.TAM[i][2];
		for (int cara = 0; cara < 6; cara++) {
			int[] uv = PandaUV.UV[i][cara];
			float nx = 0;
			float ny = 0;
			float nz = 0;
			switch (cara) {
				case 0 -> nx = 1;
				case 1 -> nx = -1;
				case 2 -> ny = 1;
				case 3 -> ny = -1;
				case 4 -> nz = 1;
				default -> nz = -1;
			}
			// esquinas en orden: arriba-izq, arriba-der, abajo-der, abajo-izq (vistas desde fuera)
			int[][] orden = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
			for (int[] c : orden) {
				int ix = c[0];
				int iy = c[1];
				float px;
				float py;
				float pz;
				switch (cara) {
					case 0 -> {
						px = w / 2;
						py = -(iy * h - h / 2);
						pz = -(ix * d - d / 2);
					}
					case 1 -> {
						px = -w / 2;
						py = -(iy * h - h / 2);
						pz = ix * d - d / 2;
					}
					case 2 -> {
						px = ix * w - w / 2;
						py = h / 2;
						pz = iy * d - d / 2;
					}
					case 3 -> {
						px = ix * w - w / 2;
						py = -h / 2;
						pz = -(iy * d - d / 2);
					}
					case 4 -> {
						px = ix * w - w / 2;
						py = -(iy * h - h / 2);
						pz = d / 2;
					}
					default -> {
						px = -(ix * w - w / 2);
						py = -(iy * h - h / 2);
						pz = -d / 2;
					}
				}
				float u = (uv[0] + ix * uv[2]) / (float) PandaUV.ANCHO;
				float v = (uv[1] + iy * uv[3]) / (float) PandaUV.ALTO;
				vc.vertex(e.getPositionMatrix(), px, py, pz).color(255, 255, 255, 255).texture(u, v).overlay(sup).light(luz)
					.normal(e, nx, ny, nz);
			}
		}
	}

	/** Para el mixin de la capa: el desborde de overlay del jugador. */
	static int superposicion(AbstractClientPlayerEntity p) {
		return LivingEntityRenderer.getOverlay(p, 0.0F);
	}
}
