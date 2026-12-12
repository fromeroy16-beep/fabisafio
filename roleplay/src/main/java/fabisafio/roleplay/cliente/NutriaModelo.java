package fabisafio.roleplay.cliente;

import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.joml.Quaternionf;

/**
 * La nutria de traje: el modelo de la nutria del mod "Nutrias Dedsafio" (de fabri), más flaquita y con el pecho un píxel más alto,
 * con traje negro, camisa y corbata. Se dibuja en lugar del cuerpo humano y sigue las animaciones normales del jugador.
 * Las medidas están en píxeles del modelo original (la nutria mide 14,5); se agranda K veces para llenar el cuerpo del jugador
 * y el servidor la achica con su tamaño (FACTOR_NUTRIA), así que queda de medio bloque.
 * Los brazos cuelgan casi rectos (en el original iban abiertos), para que al caminar no los lleve separados del cuerpo.
 */
public final class NutriaModelo {
	public static final Identifier TEXTURA = Identifier.of("fabisafio_roleplay", "textures/entity/nutria_traje.png");
	/** Agrandado respecto al modelo original: con K = 2 el brazo de la nutria mide lo mismo que el de una persona (12 píxeles). */
	static final float K = 2.0F;
	/** El modelo original está medio píxel corrido hacia un lado: se centra sobre el jugador. */
	private static final float CENTRO_X = 0.45F;
	/** Altura de la cadera (donde se dobla al agacharse), en píxeles del modelo. */
	private static final float CADERA = 20.0F;
	/** Al agacharse se pone a 4 patas: el cuerpo se tumba hacia delante este ángulo (unos 57 grados) y los brazos pasan a ser patas. */
	private static final float A_CUATRO = 1.0F;

	private static ModelPart raiz;
	private static ModelPart cabeza;
	private static ModelPart cuerpo;
	private static ModelPart brazoI;
	private static ModelPart brazoD;
	private static ModelPart piernaI;
	private static ModelPart piernaD;
	private static ModelPart manoI;
	private static ModelPart manoD;
	private static float rollBI;
	private static float rollBD;
	private static float yawPI;
	private static float yawPD;

	private NutriaModelo() {
	}

	private static void cargar() {
		if (raiz != null) {
			return;
		}
		ModelData datos = new ModelData();
		ModelPartData raiz = datos.getRoot();
		ModelPartData p_Cabeza = raiz.addChild("Cabeza", ModelPartBuilder.create().uv(24, 17).cuboid(-2.0169F, -1.982F, -3.75F, 4.0F, 2.0F, 1.0F, new Dilation(0.0F)).uv(0, 13).cuboid(-2.5169F, -3.982F, -2.75F, 5.0F, 4.0F, 5.0F, new Dilation(0.0F)), ModelTransform.pivot(-0.4831F, 13.482F, -1.75F));
		ModelPartData p_cube_r1 = p_Cabeza.addChild("cube_r1", ModelPartBuilder.create().uv(15, 0).cuboid(-1.0F, 0.1166F, 2.0F, 2.0F, 2.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(2.5808F, -3.5985F, -2.75F, 0.0F, 0.0F, 0.2618F));
		ModelPartData p_cube_r2 = p_Cabeza.addChild("cube_r2", ModelPartBuilder.create().uv(26, 26).cuboid(-1.0F, 0.0F, 2.0F, 2.0F, 2.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(-2.5169F, -3.482F, -2.75F, 0.0F, 0.0F, -0.2618F));
		ModelPartData p_Cuerpo = raiz.addChild("Cuerpo", ModelPartBuilder.create(), ModelTransform.pivot(-0.5F, 22.5358F, 2.4081F));
		ModelPartData p_cube_r3 = p_Cuerpo.addChild("cube_r3", ModelPartBuilder.create().uv(0, 0).cuboid(-0.5F, 0.4642F, 0.9919F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 1.0F, -1.0F, 1.2217F, 0.0F, 0.0F));
		ModelPartData p_cube_r4 = p_Cuerpo.addChild("cube_r4", ModelPartBuilder.create().uv(18, 22).cuboid(-1.0F, 2.0F, -0.6F, 3.0F, 3.0F, 1.0F, new Dilation(-0.03F)), ModelTransform.of(-0.5F, -3.5358F, -3.4081F, 0.829F, 0.0F, 0.0F));
		ModelPartData p_cube_r5 = p_Cuerpo.addChild("cube_r5", ModelPartBuilder.create().uv(40, 10).cuboid(-1.75F, -2.0F, -3.0F, 4.5F, 5.0F, 4.0F, new Dilation(0.0F)), ModelTransform.of(-0.5F, -3.5358F, -3.4081F, 0.3491F, 0.0F, 0.0F));
		ModelPartData p_cube_r6 = p_Cuerpo.addChild("cube_r6", ModelPartBuilder.create().uv(40, 0).cuboid(-2.0F, -6.7633F, 0.209F, 4.0F, 6.0F, 3.5F, new Dilation(0.0F)), ModelTransform.of(0.0F, -2.9806F, -6.8014F, -0.0873F, 0.0F, 0.0F));
		ModelPartData p_BI = raiz.addChild("BI", ModelPartBuilder.create(), ModelTransform.pivot(1.85F, 14.0F, -1.5F));
		ModelPartData p_BI_r1 = p_BI.addChild("BI_r1", ModelPartBuilder.create().uv(40, 30).cuboid(-1.7F, -1.0F, -0.5F, 2.0F, 6.0F, 2.0F, new Dilation(0.0F)), ModelTransform.of(1.0F, 1.0F, -1.0F, 0.0F, 0.0F, -0.15F));
		ModelPartData p_BD = raiz.addChild("BD", ModelPartBuilder.create(), ModelTransform.of(-2.85F, 14.0F, -1.5F, 0.0F, 0.0F, 0.22F));
		ModelPartData p_BD_r1 = p_BD.addChild("BD_r1", ModelPartBuilder.create().uv(48, 30).cuboid(-0.9993F, -0.0463F, 4.5F, 2.0F, 6.0F, 2.0F, new Dilation(0.0F)), ModelTransform.of(-0.3289F, 0.5163F, -6.0F, 0.0F, 0.0F, -0.1309F));
		ModelPartData p_PI = raiz.addChild("PI", ModelPartBuilder.create().uv(17, 19).cuboid(-1.0F, 0.25F, -1.5F, 2.0F, 4.0F, 3.0F, new Dilation(0.0F)).uv(0, 4).cuboid(-1.0F, 4.25F, -2.5F, 2.0F, 0.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(1.25F, 19.75F, -1.0F, 0.0F, -0.26F, 0.0F));
		ModelPartData p_PD = raiz.addChild("PD", ModelPartBuilder.create().uv(20, 0).cuboid(-1.5F, 0.0F, -1.5F, 2.0F, 4.0F, 3.0F, new Dilation(0.0F)).uv(14, 3).cuboid(-1.5F, 4.0F, -2.5F, 2.0F, 0.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(-1.75F, 20.0F, -1.0F, 0.0F, 0.26F, 0.0F));
		NutriaModelo.raiz = TexturedModelData.of(datos, 64, 64).createModel();
		cabeza = NutriaModelo.raiz.getChild("Cabeza");
		cuerpo = NutriaModelo.raiz.getChild("Cuerpo");
		brazoI = NutriaModelo.raiz.getChild("BI");
		brazoD = NutriaModelo.raiz.getChild("BD");
		piernaI = NutriaModelo.raiz.getChild("PI");
		piernaD = NutriaModelo.raiz.getChild("PD");
		rollBI = brazoI.roll;
		rollBD = brazoD.roll;
		yawPI = piernaI.yaw;
		yawPD = piernaD.yaw;

		// los brazos en primera persona: la misma manga, puesta donde va el brazo humano (que mide 4 x 12 x 4 = 2 x 6 x 2 por K)
		ModelData d1 = new ModelData();
		d1.getRoot().addChild("m", ModelPartBuilder.create().uv(40, 30).cuboid(-0.5F, -1.0F, -1.0F, 2.0F, 6.0F, 2.0F, new Dilation(0.0F)),
			ModelTransform.NONE);
		manoI = TexturedModelData.of(d1, 64, 64).createModel().getChild("m");
		ModelData d2 = new ModelData();
		d2.getRoot().addChild("m", ModelPartBuilder.create().uv(48, 30).cuboid(-1.5F, -1.0F, -1.0F, 2.0F, 6.0F, 2.0F, new Dilation(0.0F)),
			ModelTransform.NONE);
		manoD = TexturedModelData.of(d2, 64, 64).createModel().getChild("m");
	}

	/**
	 * Pone las articulaciones del modelo humano donde están los brazos de la nutria, para que lo que lleva en las manos (y lo demás
	 * que se agarra al cuerpo) quede en sus patitas. Se llama después de copiar los ángulos, porque les suma la abertura de los brazos.
	 */
	static void ajustarPivotes(PlayerEntityModel<?> m) {
		cargar();
		m.head.pivotY = 24.0F - (24.0F - cabeza.pivotY) * K;
		m.hat.pivotY = m.head.pivotY;
		m.leftArm.pivotX = (brazoI.pivotX + CENTRO_X) * K;
		m.rightArm.pivotX = (brazoD.pivotX + CENTRO_X) * K;
		m.leftArm.pivotY = 24.0F - (24.0F - 14.5F) * K;
		m.rightArm.pivotY = 24.0F - (24.0F - 14.0F) * K;
		m.leftArm.pivotZ = brazoI.pivotZ * K;
		m.rightArm.pivotZ = brazoD.pivotZ * K;
		// los brazos de la nutria van apenas abiertos: así el objeto queda en su patita
		m.leftArm.roll += -0.08F;
		m.rightArm.roll += 0.07F;
		m.leftLeg.pivotX = (piernaI.pivotX + CENTRO_X) * K;
		m.rightLeg.pivotX = (piernaD.pivotX + CENTRO_X) * K;
		m.leftLeg.pivotY = 24.0F - (24.0F - piernaI.pivotY) * K;
		m.rightLeg.pivotY = 24.0F - (24.0F - piernaD.pivotY) * K;
	}

	/** Copia los ángulos del jugador (caminar, correr, atacar, cabeza...) a la nutria. */
	static void copiarAngulos(PlayerEntityModel<?> m) {
		cargar();
		cabeza.yaw = m.head.yaw;
		cabeza.pitch = m.head.pitch;
		cabeza.roll = m.head.roll;
		if (m.sneaking) {
			// a 4 patas: los brazos apuntan al suelo y caminan cruzados con las piernas (brazo izquierdo con pierna derecha);
			// la cabeza se endereza para seguir mirando al frente
			cabeza.pitch = m.head.pitch - A_CUATRO;
			brazoI.pitch = -A_CUATRO + m.rightLeg.pitch * 0.6F;
			brazoI.yaw = 0.0F;
			brazoI.roll = rollBI;
			brazoD.pitch = -A_CUATRO + m.leftLeg.pitch * 0.6F;
			brazoD.yaw = 0.0F;
			brazoD.roll = rollBD;
		} else {
			brazoI.pitch = m.leftArm.pitch;
			brazoI.yaw = m.leftArm.yaw;
			brazoI.roll = rollBI + m.leftArm.roll;
			brazoD.pitch = m.rightArm.pitch;
			brazoD.yaw = m.rightArm.yaw;
			brazoD.roll = rollBD + m.rightArm.roll;
		}
		piernaI.pitch = m.leftLeg.pitch;
		piernaI.yaw = yawPI + m.leftLeg.yaw;
		piernaI.roll = m.leftLeg.roll;
		piernaD.pitch = m.rightLeg.pitch;
		piernaD.yaw = yawPD + m.rightLeg.yaw;
		piernaD.roll = m.rightLeg.roll;
	}

	/** Dibuja la nutria entera, en el espacio del modelo del jugador (pies en Y = 24). */
	static void dibujar(PlayerEntityModel<?> m, MatrixStack ms, VertexConsumer vc, int luz, int sup) {
		cargar();
		ms.push();
		ms.translate(0.0F, 24.0F / 16.0F, 0.0F);
		ms.scale(K, K, K);
		ms.translate(CENTRO_X / 16.0F, -24.0F / 16.0F, 0.0F);
		if (m.sneaking) {
			// el juego baja al jugador agachado; la nutria no dobla las rodillas, así que se sube para que no se hunda en el suelo
			ms.translate(0.0F, -1.0F / 16.0F, 0.0F);
		}
		piernaI.render(ms, vc, luz, sup);
		piernaD.render(ms, vc, luz, sup);
		// de la cadera para arriba: agachada se tumba hasta quedar a 4 patas
		ms.push();
		ms.translate(0.0F, CADERA / 16.0F, 0.0F);
		ms.multiply(new Quaternionf().rotationX(m.sneaking ? A_CUATRO : m.body.pitch));
		ms.translate(0.0F, -CADERA / 16.0F, 0.0F);
		cuerpo.render(ms, vc, luz, sup);
		brazoI.render(ms, vc, luz, sup);
		brazoD.render(ms, vc, luz, sup);
		cabeza.render(ms, vc, luz, sup);
		ms.pop();
		ms.pop();
	}

	/** El brazo de la nutria (manga, puño y patita) en primera persona, en lugar de la mano humana. */
	public static void brazoPrimeraPersona(PlayerEntityModel<AbstractClientPlayerEntity> m, AbstractClientPlayerEntity p, MatrixStack ms,
		VertexConsumerProvider vcp, int luz, ModelPart brazo) {
		cargar();
		m.handSwingProgress = 0.0F;
		m.sneaking = false;
		m.leaningPitch = 0.0F;
		m.setAngles(p, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
		brazo.pitch = 0.0F;
		VertexConsumer vc = vcp.getBuffer(RenderLayer.getEntityCutoutNoCull(TEXTURA));
		ms.push();
		brazo.rotate(ms);
		ms.scale(K, K, K);
		(brazo == m.rightArm ? manoD : manoI).render(ms, vc, luz, OverlayTexture.DEFAULT_UV);
		ms.pop();
	}
}
