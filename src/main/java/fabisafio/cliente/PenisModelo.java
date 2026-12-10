package fabisafio.cliente;

import fabisafio.coliseo.PenisEntity;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.util.math.MathHelper;

/**
 * El cuerpo del Peñis: el modelo de un jugador con su postura propia. Base agresiva y contenida (cuerpo inclinado, piernas abiertas,
 * un brazo atrás "viendo qué tocará"); levanta la varita al girar la ruleta, alza los brazos antes del aplauso y se ríe a pulsos
 * que siguen los "ja" de la risa.
 */
public final class PenisModelo extends PlayerEntityModel<PenisEntity> {
	/** Cuándo suena cada "ja" de la risa (en ticks desde que empieza) y cuánta fuerza tiene; medidos del propio sonido. */
	private static final float[] PULSO_T = {5, 10, 14, 21, 27, 32, 36, 43, 47, 52, 59, 63, 67, 72};
	private static final float[] PULSO_F = {0.38F, 1.0F, 0.91F, 0.54F, 0.47F, 0.34F, 0.43F, 0.22F, 0.21F, 0.22F, 0.18F, 0.16F, 0.19F, 0.13F};

	private float giro;
	private float aviso;
	private float risa;
	private float ultimo = -1.0F;

	public PenisModelo(ModelPart raiz) {
		super(raiz, false);
	}

	private static float suave(float actual, float meta, float dt, float velocidad) {
		return actual + (meta - actual) * (1.0F - (float) Math.exp(-dt * velocidad));
	}

	/** La fuerza del "ja" a esta altura de la risa (suma de pulsos que se apagan rápido). */
	private static float pulso(float t) {
		float v = 0.0F;
		for (int i = 0; i < PULSO_T.length; i++) {
			float d = t - PULSO_T[i];
			if (d >= -1.0F && d < 9.0F) {
				v += PULSO_F[i] * (d < 0.0F ? 1.0F + d : (float) Math.exp(-d / 2.6F));
			}
		}
		return Math.min(1.0F, v);
	}

	@Override
	public void setAngles(PenisEntity e, float limbAngle, float limbDistance, float edad, float headYaw, float headPitch) {
		super.setAngles(e, limbAngle, limbDistance, edad, headYaw, headPitch);
		float dt = ultimo < 0.0F ? 1.0F : MathHelper.clamp(Math.abs(edad - ultimo), 0.0F, 3.0F);
		ultimo = edad;
		boolean girando = e.tiene(PenisEntity.GIRANDO);
		boolean avisando = e.tiene(PenisEntity.AVISANDO);
		int rt = e.risaT();
		giro = suave(giro, girando ? 1.0F : 0.0F, dt, 0.28F);
		aviso = suave(aviso, avisando ? 1.0F : 0.0F, dt, 0.35F);
		float p = rt >= 0 ? pulso(rt + (edad - (float) Math.floor(edad))) : 0.0F;
		risa = suave(risa, rt >= 0 ? 1.0F : 0.0F, dt, 0.3F);

		float respira = MathHelper.sin(edad * 0.09F);
		float vaiven = MathHelper.sin(edad * 0.045F);

		// Postura base: cuerpo adelantado, cabeza baja y mirando fijo, piernas abiertas, un brazo atrás y el otro listo
		body.pitch = 0.14F + respira * 0.015F;
		body.yaw = vaiven * 0.05F;
		head.pitch = headPitch * 0.0174533F * 0.4F + 0.12F;
		head.yaw = headYaw * 0.0174533F * 0.5F + vaiven * 0.04F;
		rightLeg.pitch = -0.12F;
		leftLeg.pitch = 0.1F;
		rightLeg.roll = 0.16F;
		leftLeg.roll = -0.16F;
		rightLeg.yaw = 0.05F;
		leftLeg.yaw = -0.05F;
		rightArm.pitch = 0.55F + respira * 0.03F;
		rightArm.roll = 0.12F;
		rightArm.yaw = 0.0F;
		leftArm.pitch = -0.35F + respira * 0.03F;
		leftArm.roll = -0.14F;
		leftArm.yaw = 0.1F;

		// Ruleta: saca la varita con la mano derecha en alto y mira hacia arriba
		if (giro > 0.01F) {
			float g = giro;
			float temblor = MathHelper.sin(edad * 0.5F) * 0.12F;
			rightArm.pitch = lerp(rightArm.pitch, -2.45F + temblor, g);
			rightArm.roll = lerp(rightArm.roll, 0.35F + MathHelper.cos(edad * 0.5F) * 0.1F, g);
			leftArm.pitch = lerp(leftArm.pitch, 0.7F, g);
			leftArm.roll = lerp(leftArm.roll, -0.5F, g);
			head.pitch = lerp(head.pitch, -0.55F, g);
			body.pitch = lerp(body.pitch, -0.08F, g);
			body.yaw = lerp(body.yaw, MathHelper.sin(edad * 0.25F) * 0.12F, g);
		}

		// Aplauso: brazos arriba y abiertos, y se cierran de golpe hacia delante
		if (aviso > 0.01F) {
			float a = aviso;
			float resta = e.aplausoT();
			float cierre = resta <= 0 ? 1.0F : MathHelper.clamp(1.0F - (resta - 3.0F) / 12.0F, 0.0F, 1.0F);
			float c = cierre * cierre;
			rightArm.pitch = lerp(rightArm.pitch, lerp(-2.9F, -1.45F, c), a);
			leftArm.pitch = lerp(leftArm.pitch, lerp(-2.9F, -1.45F, c), a);
			rightArm.roll = lerp(rightArm.roll, lerp(0.75F, -0.12F, c), a);
			leftArm.roll = lerp(leftArm.roll, lerp(-0.75F, 0.12F, c), a);
			rightArm.yaw = lerp(rightArm.yaw, lerp(0.0F, -0.45F, c), a);
			leftArm.yaw = lerp(leftArm.yaw, lerp(0.0F, 0.45F, c), a);
			body.pitch = lerp(body.pitch, lerp(-0.12F, 0.32F, c), a);
			head.pitch = lerp(head.pitch, lerp(-0.2F, 0.25F, c), a);
		}

		// Risa: la cabeza se echa atrás a cada "ja", hombros que rebotan y manos al estómago
		if (risa > 0.01F) {
			float r = risa;
			body.pitch -= 0.22F * p * r;
			head.pitch -= 0.5F * p * r;
			rightArm.pitch = lerp(rightArm.pitch, -0.55F - p * 0.25F, r * (1.0F - giro) * (1.0F - aviso) * 0.8F);
			leftArm.pitch = lerp(leftArm.pitch, -0.6F - p * 0.25F, r * (1.0F - giro) * (1.0F - aviso) * 0.8F);
			rightArm.roll += 0.1F * p * r;
			leftArm.roll -= 0.1F * p * r;
			rightLeg.roll += 0.04F * p * r;
			leftLeg.roll -= 0.04F * p * r;
		}

		hat.copyTransform(head);
		jacket.copyTransform(body);
		leftSleeve.copyTransform(leftArm);
		rightSleeve.copyTransform(rightArm);
		leftPants.copyTransform(leftLeg);
		rightPants.copyTransform(rightLeg);
	}

	private static float lerp(float a, float b, float t) {
		return a + (b - a) * t;
	}
}
