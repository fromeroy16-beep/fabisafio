package fabisafio.cliente;

import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.render.entity.model.SkeletonEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.AbstractSkeletonEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/**
 * El equipo del Rey Wither: corona de oro con gema cian y púas, hombreras negras con filo dorado y púas, capa morada hecha jirones y
 * un espadón negro con filos cian. Se dibuja sobre el esqueleto wither original (con su textura) solo en el jefe (tamaño grande).
 * La fase y el estado vienen en el nombre invisible de la entidad: "⁣F" + fase (1 rey, 2 heredero, 3 furia) + "G" si está en
 * guardia real + "X" si tiene el espadón clavado. En furia los ojos y las púas brillan cian.
 */
public final class ReyKit extends FeatureRenderer<AbstractSkeletonEntity, SkeletonEntityModel<AbstractSkeletonEntity>> {
	public static final EntityModelLayer CAPA = new EntityModelLayer(Identifier.of("fabisafio", "rey_kit"), "main");
	private static final Identifier TEX = Identifier.of("fabisafio", "textures/entity/rey_kit.png");

	/** Colores de la textura (bloques lisos de 40 x 18): índice -> esquina del bloque. */
	private static final int NEGRO = 0, ORO = 1, ORO_OSC = 2, MORADO = 3, MORADO_OSC = 4, CIAN = 5, GEMA = 6, ACERO = 7, HOMBRERA = 8, CUERO = 9;

	private final ModelPart corona;
	private final ModelPart gema;
	private final ModelPart puntasBrillo;
	private final ModelPart ojos;
	private final ModelPart hombreraD;
	private final ModelPart hombreraI;
	private final ModelPart capa;
	private final ModelPart espada;
	private final ModelPart filo;
	/** Cuánto está clavado el espadón (0 en la mano, 1 contra el suelo), por entidad, para que baje y suba suave. */
	private static final java.util.Map<Integer, float[]> CLAVADO = new java.util.HashMap<>();

	private ReyKit(FeatureRendererContext<AbstractSkeletonEntity, SkeletonEntityModel<AbstractSkeletonEntity>> contexto, ModelPart raiz) {
		super(contexto);
		this.corona = raiz.getChild("corona");
		this.gema = raiz.getChild("gema");
		this.puntasBrillo = raiz.getChild("puntas");
		this.ojos = raiz.getChild("ojos");
		this.hombreraD = raiz.getChild("hombreraD");
		this.hombreraI = raiz.getChild("hombreraI");
		this.capa = raiz.getChild("capa");
		this.espada = raiz.getChild("espada");
		this.filo = raiz.getChild("filo");
	}

	@SuppressWarnings("unchecked")
	public static void registrar() {
		EntityModelLayerRegistry.registerModelLayer(CAPA, ReyKit::datos);
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((tipo, renderer, ayuda, ctx) -> {
			if (tipo == EntityType.WITHER_SKELETON && ((LivingEntityRenderer<?, ?>) renderer).getModel() instanceof SkeletonEntityModel) {
				ayuda.register(new ReyKit(
					(FeatureRendererContext<AbstractSkeletonEntity, SkeletonEntityModel<AbstractSkeletonEntity>>) (Object) renderer, ctx.getPart(CAPA)));
			}
		});
	}

	/** Un cubo liso del color dado. */
	private static ModelPartBuilder c(ModelPartBuilder b, int color, float x, float y, float z, float dx, float dy, float dz) {
		return b.uv((color % 3) * 44, (color / 3) * 18).cuboid(x, y, z, dx, dy, dz);
	}

	private static TexturedModelData datos() {
		ModelData datos = new ModelData();
		ModelPartData raiz = datos.getRoot();
		// --- cabeza (espacio de la cabeza: y hacia abajo, el frente es -z; la cabeza va de y -8 a 0)
		ModelPartBuilder b = ModelPartBuilder.create();
		c(b, ORO, -4.5F, -9.4F, -4.5F, 9.0F, 1.8F, 9.0F);
		c(b, ORO_OSC, -4.6F, -8.2F, -4.6F, 9.2F, 0.5F, 9.2F);
		float[][] pu = {{-4.5F, -4.5F, 3.0F}, {3.5F, -4.5F, 3.0F}, {-4.5F, 3.5F, 3.0F}, {3.5F, 3.5F, 3.0F}, {-0.5F, -4.5F, 4.2F}, {-0.5F, 3.5F, 3.0F},
			{-4.5F, -0.5F, 3.0F}, {3.5F, -0.5F, 3.0F}};
		for (float[] p : pu) {
			c(b, ORO, p[0], -9.4F - p[2], p[1], 1.0F, p[2], 1.0F);
		}
		raiz.addChild("corona", b, ModelTransform.NONE);
		raiz.addChild("gema", c(ModelPartBuilder.create(), GEMA, -1.0F, -9.2F, -4.75F, 2.0F, 1.4F, 0.4F), ModelTransform.NONE);
		ModelPartBuilder pb = ModelPartBuilder.create();
		for (float[] p : pu) {
			c(pb, CIAN, p[0] + 0.15F, -9.4F - p[2] - 0.05F, p[1] + 0.15F, 0.7F, Math.min(1.2F, p[2]), 0.7F);
		}
		raiz.addChild("puntas", pb, ModelTransform.NONE);
		ModelPartBuilder ob = ModelPartBuilder.create();
		c(ob, CIAN, -3.2F, -5.3F, -4.2F, 2.2F, 1.3F, 0.3F);
		c(ob, CIAN, 1.0F, -5.3F, -4.2F, 2.2F, 1.3F, 0.3F);
		raiz.addChild("ojos", ob, ModelTransform.NONE);
		// --- hombreras (espacio del brazo: el brazo cuelga hacia +y desde el hombro)
		raiz.addChild("hombreraD", hombrera(-1), ModelTransform.NONE);
		raiz.addChild("hombreraI", hombrera(1), ModelTransform.NONE);
		// --- capa: jirones morados que cuelgan de la espalda (pivote en los hombros, por detrás del cuerpo)
		ModelPartBuilder cb = ModelPartBuilder.create();
		float[] largo = {13F, 16F, 12F, 17F, 12F, 16F, 13F};
		for (int i = 0; i < 7; i++) {
			c(cb, i % 2 == 0 ? MORADO : MORADO_OSC, -3.95F + i * 1.13F, 0.0F, 0.0F, 1.1F, largo[i], 0.45F);
		}
		c(cb, ORO_OSC, -4.3F, -0.6F, -0.2F, 8.6F, 0.9F, 0.8F);
		raiz.addChild("capa", cb, ModelTransform.pivot(0.0F, 0.6F, 2.3F));
		// --- espadón (espacio del brazo, pivote en la mano; la hoja sale hacia -y y se inclina con el pitch)
		ModelPartBuilder sb = ModelPartBuilder.create();
		c(sb, CUERO, -0.55F, -2.2F, -0.55F, 1.1F, 4.2F, 1.1F);
		c(sb, ORO, -0.9F, 2.0F, -0.9F, 1.8F, 1.0F, 1.8F);
		c(sb, ORO, -3.4F, -3.4F, -0.9F, 6.8F, 1.2F, 1.8F);
		c(sb, ORO_OSC, -0.7F, -3.8F, -0.7F, 1.4F, 0.4F, 1.4F);
		c(sb, NEGRO, -1.4F, -17.6F, -0.55F, 2.8F, 14.2F, 1.1F);
		c(sb, NEGRO, -0.9F, -19.2F, -0.45F, 1.8F, 1.6F, 0.9F);
		c(sb, ACERO, -0.3F, -19.8F, -0.35F, 0.6F, 0.6F, 0.7F);
		raiz.addChild("espada", sb, ModelTransform.pivot(0.0F, 10.5F, 0.0F));
		ModelPartBuilder fb = ModelPartBuilder.create();
		c(fb, CIAN, -1.5F, -17.4F, -0.2F, 0.3F, 13.8F, 0.4F);
		c(fb, CIAN, 1.2F, -17.4F, -0.2F, 0.3F, 13.8F, 0.4F);
		c(fb, GEMA, -0.25F, -3.3F, -0.95F, 0.5F, 0.5F, 0.2F);
		raiz.addChild("filo", fb, ModelTransform.pivot(0.0F, 10.5F, 0.0F));
		return TexturedModelData.of(datos, 128, 128);
	}

	/** Hombrera negra con borde dorado y dos púas. lado: -1 derecha (hacia -x), 1 izquierda (hacia +x). */
	private static ModelPartBuilder hombrera(int lado) {
		ModelPartBuilder b = ModelPartBuilder.create();
		float x0 = lado < 0 ? -3.6F : -0.8F;
		c(b, HOMBRERA, x0, -3.2F, -2.5F, 4.4F, 2.4F, 5.0F);
		c(b, ORO, x0 - 0.1F, -3.5F, -2.6F, 4.6F, 0.6F, 5.2F);
		c(b, ORO_OSC, x0 - 0.1F, -1.1F, -2.6F, 4.6F, 0.4F, 5.2F);
		float px = lado < 0 ? -3.0F : 1.6F;
		c(b, HOMBRERA, px, -7.0F, -1.9F, 1.2F, 3.6F, 1.2F);
		c(b, ORO, px + 0.2F, -7.9F, -1.7F, 0.8F, 1.0F, 0.8F);
		c(b, HOMBRERA, px, -6.2F, 0.8F, 1.2F, 2.8F, 1.2F);
		c(b, ORO, px + 0.2F, -7.0F, 1.0F, 0.8F, 0.9F, 0.8F);
		return b;
	}

	@Override
	public void render(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, AbstractSkeletonEntity entity, float limbAngle,
		float limbDistance, float tickDelta, float animationProgress, float headYaw, float headPitch) {
		if (entity.getScale() < 2.5F || entity.isInvisible()) {
			return;
		}
		Text n = entity.getCustomName();
		String s = n == null ? "" : n.getString();
		int k = s.indexOf("⁣F");
		int fase = 1;
		boolean clavado = false;
		if (k >= 0 && k + 2 < s.length()) {
			fase = MathHelper.clamp(s.charAt(k + 2) - '0', 1, 3);
			clavado = s.indexOf('X', k + 3) >= 0;
		}
		SkeletonEntityModel<AbstractSkeletonEntity> m = this.getContextModel();
		float[] g = CLAVADO.computeIfAbsent(entity.getId(), q -> new float[] {0.0F, 0.0F});
		long ahora = net.minecraft.util.Util.getMeasuringTimeMs();
		if (g[1] != 0.0F) {
			float dt = Math.min(0.2F, (ahora - (long) g[1]) / 1000.0F);
			g[0] = MathHelper.clamp(g[0] + (clavado ? 1.0F : -1.0F) * dt * 6.0F, 0.0F, 1.0F);
		}
		g[1] = ahora;
		if (CLAVADO.size() > 64) {
			CLAVADO.clear();
		}
		float a = g[0] * g[0] * (3.0F - 2.0F * g[0]);
		// en la mano la hoja apunta adelante y arriba; clavada, apunta al suelo
		float pitch = MathHelper.lerp(a, 1.15F, 3.0F);
		this.espada.pitch = pitch;
		this.filo.pitch = pitch;
		this.capa.pitch = 0.08F + MathHelper.clamp(limbDistance, 0.0F, 1.0F) * 0.5F + MathHelper.sin(animationProgress * 0.09F) * 0.05F;
		VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(TEX));
		int ov = LivingEntityRenderer.getOverlay(entity, 0.0F);
		pieza(matrices, vc, light, ov, m.head, this.corona);
		pieza(matrices, vc, light, ov, m.rightArm, this.hombreraD);
		pieza(matrices, vc, light, ov, m.leftArm, this.hombreraI);
		pieza(matrices, vc, light, ov, m.body, this.capa);
		pieza(matrices, vc, light, ov, m.rightArm, this.espada);
		// lo que brilla (gema, filos y, en furia, ojos y púas) va con la luz máxima
		VertexConsumer brillo = vertexConsumers.getBuffer(RenderLayer.getEyes(TEX));
		pieza(matrices, brillo, light, ov, m.head, this.gema);
		pieza(matrices, brillo, light, ov, m.rightArm, this.filo);
		if (fase >= 3) {
			pieza(matrices, brillo, light, ov, m.head, this.ojos);
			pieza(matrices, brillo, light, ov, m.head, this.puntasBrillo);
		}
	}

	/** Dibuja nuestra pieza con la misma posición y giro que la del esqueleto. */
	private static void pieza(MatrixStack matrices, VertexConsumer vc, int light, int overlay, ModelPart del, ModelPart nuestra) {
		matrices.push();
		del.rotate(matrices);
		nuestra.render(matrices, vc, light, overlay);
		matrices.pop();
	}
}
