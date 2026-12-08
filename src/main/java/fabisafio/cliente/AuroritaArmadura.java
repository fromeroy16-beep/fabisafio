package fabisafio.cliente;

import fabisafio.aurorita.Aurorita;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.joml.Quaternionf;

/**
 * Lo que la armadura de aurorita dibuja encima de la de vanilla: las gemas que brillan en la oscuridad
 * y los cristales 3D (prismas hexagonales con punta), en los mismos lugares que en el boceto.
 */
public final class AuroritaArmadura {
	private static final Identifier BRILLO_1 = Identifier.of("fabisafio", "textures/models/armor/aurorita_layer_1_brillo.png");
	private static final Identifier BRILLO_2 = Identifier.of("fabisafio", "textures/models/armor/aurorita_layer_2_brillo.png");
	private static final Identifier E_BRILLO_1 = Identifier.of("fabisafio", "textures/models/armor/estelita_layer_1_brillo.png");
	private static final Identifier E_BRILLO_2 = Identifier.of("fabisafio", "textures/models/armor/estelita_layer_2_brillo.png");
	private static final Identifier CRISTAL = Identifier.of("fabisafio", "textures/models/armor/aurorita_cristal.png");
	private static final int ROSA = 0xFF9AD8;

	// parte (0 cabeza, 1 torso, 2 brazo der., 3 brazo izq., 4 pierna der., 5 pierna izq.), pieza (0 casco, 1 peto, 2 grebas, 3 botas),
	// posición en píxeles desde el pivote de la parte, giro (x, y, z, w), radio y alto del prisma
	private static final float[][] CRISTALES = {
		{0, 0, 4.8633f, -6.3709f, 1.0525f, 0.8398f, 0.5428f, 0f, -0.0129f, 0.4615f, 1.2954f},
		{0, 0, -4.8632f, -5.6215f, 0.6297f, 0.8335f, -0.5471f, 0f, 0.0771f, 0.4192f, 1.2147f},
		{1, 1, -3.421f, 3.4261f, 2.9094f, 0.94f, -0.1152f, 0f, 0.3212f, 0.5052f, 0.8098f},
		{1, 1, -3.504f, 3.0798f, 3.3965f, 0.8335f, 0.0688f, 0f, 0.5483f, 0.3983f, 1.0197f},
		{1, 1, 1.2749f, 0.2148f, 2.881f, 0.8851f, -0.1251f, 0f, 0.4482f, 0.3714f, 1.5868f},
		{1, 1, 0.0291f, 0.5975f, 2.9084f, 0.9341f, 0.1438f, 0f, 0.3267f, 0.4817f, 1.039f},
		{2, 1, -3.9303f, 0.3055f, -0.1692f, 0.9346f, -0.3554f, 0f, 0.016f, 0.3515f, 1.5804f},
		{2, 1, -3.8967f, 2.0171f, -1.8082f, 0.8489f, -0.5236f, 0f, -0.0727f, 0.5019f, 1.1409f},
		{2, 1, -3.9347f, 2.2718f, -1.2949f, 0.8852f, -0.4569f, 0f, 0.0873f, 0.3257f, 0.6754f},
		{2, 1, -3.9255f, 3.9194f, -0.6776f, 0.9219f, -0.378f, 0f, 0.0854f, 0.4837f, 1.3034f},
		{3, 1, 3.902f, 3.9069f, -0.9138f, 0.846f, 0.5044f, 0f, -0.1728f, 0.4678f, 1.3459f},
		{3, 1, 4.3821f, 3.3912f, -0.6522f, 0.9178f, 0.3888f, 0f, 0.0799f, 0.3694f, 1.0631f},
		{3, 1, 3.9013f, 3.4202f, 0.1252f, 0.8631f, 0.497f, 0f, -0.0894f, 0.4025f, 1.5323f},
		{3, 1, 3.9506f, 3.8868f, -0.3453f, 0.9043f, 0.3985f, 0f, -0.1532f, 0.3231f, 0.7799f},
		{4, 2, -2.3776f, 4.2476f, 1.007f, 0.8844f, -0.4613f, 0f, 0.0715f, 0.5334f, 0.8277f},
		{4, 2, -2.7716f, 4.2597f, 0.9277f, 0.8987f, -0.4353f, 0f, 0.0539f, 0.35f, 0.8599f},
		{4, 3, -2.8768f, 9.8834f, -0.9318f, 0.8857f, -0.4637f, 0f, 0.0236f, 0.4185f, 1.3715f},
		{4, 3, -2.9977f, 9.4908f, -0.8771f, 0.9359f, -0.3424f, 0f, -0.083f, 0.3278f, 0.9695f},
		{5, 2, 2.3656f, 5.253f, -1.369f, 0.837f, 0.5353f, 0f, -0.1137f, 0.4476f, 1.8491f},
		{5, 2, 2.4921f, 5.72f, -1.7759f, 0.9257f, 0.3731f, 0f, -0.0627f, 0.3797f, 1.0902f},
	};

	private AuroritaArmadura() {
	}

	public static void dibujar(MatrixStack m, VertexConsumerProvider vcp, LivingEntity e, EquipmentSlot slot, int luz, BipedEntityModel<?> modelo) {
		ItemStack st = e.getEquippedStack(slot);
		if (!(st.getItem() instanceof ArmorItem ai) || ai.getSlotType() != slot) return;
		boolean estelita = ai.getMaterial().matchesId(fabisafio.estelita.Estelita.ARMADURA_ID);
		if (!estelita && !ai.getMaterial().matchesId(Aurorita.ARMADURA_ID)) return;
		int pieza = switch (slot) {
			case HEAD -> 0;
			case CHEST -> 1;
			case LEGS -> 2;
			case FEET -> 3;
			default -> -1;
		};
		if (pieza < 0) return;
		float noche = noche(e.getWorld(), luz);

		// gemas: aparecen a medida que oscurece, sin depender de la luz del lugar
		if (noche > 0.02F) {
			int a = Math.round(noche * 255.0F);
			Identifier brillo = estelita ? (slot == EquipmentSlot.LEGS ? E_BRILLO_2 : E_BRILLO_1) : (slot == EquipmentSlot.LEGS ? BRILLO_2 : BRILLO_1);
			modelo.render(m, vcp.getBuffer(RenderLayer.getEntityTranslucentEmissive(brillo)),
				LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV, (a << 24) | 0xFFFFFF);
		}
		// la estelita no lleva cristales 3D: solo el brillo de las estrellas y constelaciones
		if (estelita) return;

		// cristales (en los bebés el modelo se escala distinto: ahí no van)
		if (modelo.child) return;
		VertexConsumer base = vcp.getBuffer(RenderLayer.getEntityCutoutNoCull(CRISTAL));
		cristales(m, base, modelo, pieza, luz, 0xFFFFFFFF);
		if (noche > 0.02F) {
			int a = Math.round(noche * 0.45F * 255.0F);
			cristales(m, vcp.getBuffer(RenderLayer.getEntityTranslucentEmissive(CRISTAL)), modelo, pieza,
				LightmapTextureManager.MAX_LIGHT_COORDINATE, (a << 24) | ROSA);
		}
	}

	/** 0 de día o con luz, 1 en la oscuridad (misma cuenta que usa el juego para oscurecer el cielo). */
	private static float noche(World w, int luz) {
		float bloque = LightmapTextureManager.getBlockLightCoordinates(luz);
		float cielo = 0.0F;
		if (w.getDimension().hasSkyLight()) {
			float d = 1.0F - w.getRainGradient(1.0F) * 5.0F / 16.0F;
			float t = 1.0F - w.getThunderGradient(1.0F) * 5.0F / 16.0F;
			float dia = 0.5F + 2.0F * MathHelper.clamp(MathHelper.cos(w.getSkyAngle(1.0F) * ((float) Math.PI * 2.0F)), -0.25F, 0.25F);
			cielo = Math.max(0.0F, LightmapTextureManager.getSkyLightCoordinates(luz) - (1.0F - dia * d * t) * 11.0F);
		}
		return MathHelper.clamp((11.0F - Math.max(bloque, cielo)) / 8.0F, 0.0F, 1.0F);
	}

	private static ModelPart parte(BipedEntityModel<?> mo, int p) {
		return switch (p) {
			case 0 -> mo.head;
			case 1 -> mo.body;
			case 2 -> mo.rightArm;
			case 3 -> mo.leftArm;
			case 4 -> mo.rightLeg;
			default -> mo.leftLeg;
		};
	}

	private static void cristales(MatrixStack m, VertexConsumer vc, BipedEntityModel<?> mo, int pieza, int luz, int color) {
		for (float[] c : CRISTALES) {
			if ((int) c[1] != pieza) continue;
			ModelPart p = parte(mo, (int) c[0]);
			if (!p.visible) continue;
			m.push();
			p.rotate(m);
			m.translate(c[2] / 16.0F, c[3] / 16.0F, c[4] / 16.0F);
			m.multiply(new Quaternionf(c[5], c[6], c[7], c[8]));
			prisma(m.peek(), vc, c[9] / 16.0F, c[10] / 16.0F, luz, color);
			m.pop();
		}
	}

	/** prisma de seis caras a lo largo de +Y con punta de seis caras (alto de la punta = 1.5 × radio); una columna de la textura por cara. */
	private static void prisma(MatrixStack.Entry en, VertexConsumer vc, float r, float h, int luz, int color) {
		float[] x = new float[7], z = new float[7];
		for (int i = 0; i <= 6; i++) {
			double a = i * Math.PI / 3.0;
			x[i] = (float) (r * Math.sin(a));
			z[i] = (float) (r * Math.cos(a));
		}
		float punta = h + r * 1.5F;
		for (int i = 0; i < 6; i++) {
			float u0 = i / 6.0F, u1 = (i + 1) / 6.0F;
			double mid = (i + 0.5) * Math.PI / 3.0;
			float nx = (float) Math.sin(mid), nz = (float) Math.cos(mid);
			// costado
			v(en, vc, x[i], 0, z[i], u0, 1, nx, 0, nz, luz, color);
			v(en, vc, x[i + 1], 0, z[i + 1], u1, 1, nx, 0, nz, luz, color);
			v(en, vc, x[i + 1], h, z[i + 1], u1, 0, nx, 0, nz, luz, color);
			v(en, vc, x[i], h, z[i], u0, 0, nx, 0, nz, luz, color);
			// punta (cuadrilátero con el vértice de arriba repetido)
			float ny = 0.8660254F / 1.5F; // apotema / alto de la punta
			float l = MathHelper.sqrt(1 + ny * ny);
			v(en, vc, x[i], h, z[i], u0, 1, nx / l, ny / l, nz / l, luz, color);
			v(en, vc, x[i + 1], h, z[i + 1], u1, 1, nx / l, ny / l, nz / l, luz, color);
			v(en, vc, 0, punta, 0, (u0 + u1) / 2, 0, nx / l, ny / l, nz / l, luz, color);
			v(en, vc, 0, punta, 0, (u0 + u1) / 2, 0, nx / l, ny / l, nz / l, luz, color);
		}
		// base
		for (int[] q : new int[][] { { 0, 1, 2, 3 }, { 0, 3, 4, 5 } })
			for (int i : q)
				v(en, vc, x[i], 0, z[i], 0.5F + 0.5F * x[i] / r, 0.5F + 0.5F * z[i] / r, 0, -1, 0, luz, color);
	}

	private static void v(MatrixStack.Entry en, VertexConsumer vc, float x, float y, float z, float u, float v, float nx, float ny, float nz, int luz, int color) {
		vc.vertex(en, x, y, z).color(color).texture(u, v).overlay(OverlayTexture.DEFAULT_UV).light(luz).normal(en, nx, ny, nz);
	}
}
