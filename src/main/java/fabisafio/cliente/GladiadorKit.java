package fabisafio.cliente;

import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.PiglinEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.render.entity.model.PiglinEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PiglinBruteEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/**
 * El equipo de gladiador del Brute jefe: galea con cresta roja, coraza de bronce con faldón de cuero, hombreras, brazales,
 * grebas, capa y escudo rojo. Se dibuja sobre el modelo del piglin brute (el original, con su textura) solo cuando es el jefe
 * (tamaño de jefe); los demás piglin brute no cambian. Las piezas y su textura salen del boceto aprobado.
 */
public final class GladiadorKit extends FeatureRenderer<MobEntity, PiglinEntityModel<MobEntity>> {
	public static final EntityModelLayer CAPA = new EntityModelLayer(Identifier.of("fabisafio", "gladiador_kit"), "main");
	private static final Identifier TEX = Identifier.of("fabisafio", "textures/entity/gladiador_kit.png");

	private final ModelPart raiz;
	private final ModelPart cabeza;
	private final ModelPart cuerpo;
	private final ModelPart capa;
	private final ModelPart brazoD;
	private final ModelPart brazoI;
	private final ModelPart piernaD;
	private final ModelPart piernaI;
	private final ModelPart escudo;
	/** Cuánto lleva el escudo levantado (0 al costado, 1 delante), por entidad, para que suba y baje suave. */
	private static final java.util.Map<Integer, float[]> GUARDIA = new java.util.HashMap<>();

	private GladiadorKit(FeatureRendererContext<MobEntity, PiglinEntityModel<MobEntity>> contexto, ModelPart raiz) {
		super(contexto);
		this.raiz = raiz;
		this.cabeza = raiz.getChild("head");
		this.cuerpo = raiz.getChild("body");
		this.capa = this.cuerpo.getChild("cape");
		this.brazoD = raiz.getChild("rightArm");
		this.brazoI = raiz.getChild("leftArm");
		this.piernaD = raiz.getChild("rightLeg");
		this.piernaI = raiz.getChild("leftLeg");
		this.escudo = raiz.getChild("escudo");
	}

	public static void registrar() {
		EntityModelLayerRegistry.registerModelLayer(CAPA, GladiadorKit::datos);
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((tipo, renderer, ayuda, ctx) -> {
			if (tipo == EntityType.PIGLIN_BRUTE && renderer instanceof PiglinEntityRenderer pr) {
				ayuda.register(new GladiadorKit(pr, ctx.getPart(CAPA)));
			}
		});
	}

	private static TexturedModelData datos() {
		ModelData datos = new ModelData();
		ModelPartData raiz = datos.getRoot();
		raiz.addChild("head", 
		ModelPartBuilder.create()
			.uv(0, 0).cuboid(-5.45F, -8.7F, -4.45F, 10.9F, 2.8F, 8.9F)
			.uv(0, 20).cuboid(-5.45F, -6.4F, -4.5F, 10.9F, 1F, 9F)
			.uv(0, 20).cuboid(-5.45F, -7.2F, -4.85F, 10.9F, 1.4F, 0.7F)
			.uv(0, 0).cuboid(5F, -5.4F, -4.4F, 0.8F, 4F, 2.6F)
			.uv(0, 0).cuboid(-5.8F, -5.4F, -4.4F, 0.8F, 4F, 2.6F)
			.uv(0, 20).cuboid(-1.5F, -9.6F, -5.1F, 3F, 1.2F, 9.4F)
			.uv(0, 40).cuboid(-1.38F, -13.85F, 3.25F, 2.75F, 4.25F, 1.9F)
			.uv(0, 40).cuboid(-1.38F, -15.85F, 1.25F, 2.75F, 6.25F, 1.9F)
			.uv(0, 40).cuboid(-1.38F, -16.6F, -0.75F, 2.75F, 7F, 1.9F)
			.uv(0, 40).cuboid(-1.38F, -15.85F, -2.75F, 2.75F, 6.25F, 1.9F)
			.uv(0, 40).cuboid(-1.38F, -14.35F, -4.55F, 2.75F, 4.75F, 1.9F)
			.uv(0, 20).cuboid(2.85F, -8.8F, 4.35F, 0.5F, 2.4F, 0.5F)
			.uv(0, 20).cuboid(-3.35F, -8.8F, 4.35F, 0.5F, 2.4F, 0.5F),
			ModelTransform.NONE);
		ModelPartData cuerpo = raiz.addChild("body", 
		ModelPartBuilder.create()
			.uv(0, 0).cuboid(-4.45F, 1.3F, -2.45F, 8.9F, 6.2F, 4.9F)
			.uv(0, 20).cuboid(-1.6F, 2.4F, -2.75F, 3.2F, 3.2F, 0.4F)
			.uv(0, 40).cuboid(-0.6F, 3.4F, -2.95F, 1.2F, 1.2F, 0.3F)
			.uv(0, 20).cuboid(-4.45F, 0.65F, -2.45F, 8.9F, 0.9F, 4.9F)
			.uv(0, 60).cuboid(-4.45F, 8.9F, -2.45F, 8.9F, 2F, 4.9F)
			.uv(0, 20).cuboid(-1.2F, 8.95F, -2.95F, 2.4F, 1.9F, 0.5F)
			.uv(0, 60).cuboid(-4.25F, 11F, -3.1F, 1.9F, 5.2F, 0.8F)
			.uv(0, 60).cuboid(-4.25F, 11F, 2.3F, 1.9F, 5.2F, 0.8F)
			.uv(0, 20).cuboid(-3.7F, 11.4F, -3.45F, 0.8F, 0.8F, 0.5F)
			.uv(0, 60).cuboid(-2.05F, 11F, -3.1F, 1.9F, 5.2F, 0.8F)
			.uv(0, 60).cuboid(-2.05F, 11F, 2.3F, 1.9F, 5.2F, 0.8F)
			.uv(0, 20).cuboid(-1.5F, 11.4F, -3.45F, 0.8F, 0.8F, 0.5F)
			.uv(0, 60).cuboid(0.15F, 11F, -3.1F, 1.9F, 5.2F, 0.8F)
			.uv(0, 60).cuboid(0.15F, 11F, 2.3F, 1.9F, 5.2F, 0.8F)
			.uv(0, 20).cuboid(0.7F, 11.4F, -3.45F, 0.8F, 0.8F, 0.5F)
			.uv(0, 60).cuboid(2.35F, 11F, -3.1F, 1.9F, 5.2F, 0.8F)
			.uv(0, 60).cuboid(2.35F, 11F, 2.3F, 1.9F, 5.2F, 0.8F)
			.uv(0, 20).cuboid(2.9F, 11.4F, -3.45F, 0.8F, 0.8F, 0.5F)
			.uv(0, 60).cuboid(-5.1F, 11F, -2.3F, 0.8F, 5.2F, 2.2F)
			.uv(0, 60).cuboid(-5.1F, 11F, 0.1F, 0.8F, 5.2F, 2.2F)
			.uv(0, 60).cuboid(4.3F, 11F, -2.3F, 0.8F, 5.2F, 2.2F)
			.uv(0, 60).cuboid(4.3F, 11F, 0.1F, 0.8F, 5.2F, 2.2F),
			ModelTransform.NONE);
		cuerpo.addChild("cape", 
		ModelPartBuilder.create()
			.uv(64, 0).cuboid(-4.5F, -0.1F, -0.5F, 9F, 17F, 1F)
			.uv(0, 20).cuboid(-4.7F, -0.9F, -1.05F, 2.6F, 2.6F, 0.9F)
			.uv(0, 20).cuboid(2.1F, -0.9F, -1.05F, 2.6F, 2.6F, 0.9F),
			ModelTransform.pivot(0F, 1.4F, 2.8F));
		raiz.addChild("rightArm", 
		ModelPartBuilder.create()
			.uv(0, 0).cuboid(-4.5F, -1.4F, -3.2F, 6.6F, 2.4F, 6.4F)
			.uv(0, 20).cuboid(-4.8F, 0.7F, -3.45F, 7.2F, 1.2F, 6.9F)
			.uv(0, 0).cuboid(-4.3F, 1.9F, -3F, 6.2F, 1F, 6F)
			.uv(0, 20).cuboid(-3.9F, -3.2F, -0.5F, 1F, 2.4F, 1F)
			.uv(0, 20).cuboid(-1.7F, -3.4F, -0.5F, 1F, 2.4F, 1F)
			.uv(0, 20).cuboid(0.5F, -3.2F, -0.5F, 1F, 2.4F, 1F)
			.uv(0, 60).cuboid(-3.45F, 3.8F, -2.45F, 4.9F, 5.2F, 4.9F)
			.uv(0, 20).cuboid(-3.55F, 3.55F, -2.55F, 5.1F, 0.9F, 5.1F)
			.uv(0, 20).cuboid(-3.55F, 8.35F, -2.55F, 5.1F, 0.9F, 5.1F),
			ModelTransform.NONE);
		raiz.addChild("leftArm", 
		ModelPartBuilder.create()
			.uv(0, 60).cuboid(-1.45F, 3.8F, -2.45F, 4.9F, 5.2F, 4.9F)
			.uv(0, 20).cuboid(-1.55F, 3.55F, -2.55F, 5.1F, 0.9F, 5.1F)
			.uv(0, 20).cuboid(-1.55F, 8.35F, -2.55F, 5.1F, 0.9F, 5.1F)
			.uv(0, 0).cuboid(-1.8F, -1.4F, -3F, 6F, 2.2F, 6F)
			.uv(0, 20).cuboid(-2F, 0.6F, -3.2F, 6.4F, 1F, 6.4F),
			ModelTransform.NONE);
		// El escudo va aparte del brazo: no se tumba cuando el brazo sube a atacar; se mueve solo (a un lado / delante del cuerpo).
		raiz.addChild("escudo",
		ModelPartBuilder.create()
			.uv(64, 20).cuboid(-6F, -8F, -1F, 12F, 16F, 2F)
			.uv(0, 20).cuboid(-1.6F, -3.4F, -1.4F, 3.2F, 3.2F, 0.8F),
			ModelTransform.NONE);
		raiz.addChild("rightLeg", 
		ModelPartBuilder.create()
			.uv(0, 0).cuboid(-2.4F, 5.9F, -2.4F, 4.8F, 5.6F, 4.8F)
			.uv(0, 20).cuboid(-2.5F, 5.3F, -2.5F, 5F, 0.8F, 5F)
			.uv(0, 60).cuboid(-2.3F, 10.8F, -2.3F, 4.6F, 0.8F, 4.6F)
			.uv(0, 60).cuboid(-2.3F, 2.1F, -2.3F, 4.6F, 0.8F, 4.6F),
			ModelTransform.NONE);
		raiz.addChild("leftLeg", 
		ModelPartBuilder.create()
			.uv(0, 0).cuboid(-2.4F, 5.9F, -2.4F, 4.8F, 5.6F, 4.8F)
			.uv(0, 20).cuboid(-2.5F, 5.3F, -2.5F, 5F, 0.8F, 5F)
			.uv(0, 60).cuboid(-2.3F, 10.8F, -2.3F, 4.6F, 0.8F, 4.6F)
			.uv(0, 60).cuboid(-2.3F, 2.1F, -2.3F, 4.6F, 0.8F, 4.6F),
			ModelTransform.NONE);
		return TexturedModelData.of(datos, 128, 128);
	}

	@Override
	public void render(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, MobEntity entity, float limbAngle,
		float limbDistance, float tickDelta, float animationProgress, float headYaw, float headPitch) {
		if (!(entity instanceof PiglinBruteEntity) || entity.getScale() < 2.5F || entity.isInvisible()) {
			return;
		}
		PiglinEntityModel<MobEntity> m = this.getContextModel();
		this.capa.pitch = 0.1F + MathHelper.clamp(limbDistance, 0.0F, 1.0F) * 0.55F + MathHelper.sin(animationProgress * 0.09F) * 0.05F;
		VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(TEX));
		int overlay = LivingEntityRenderer.getOverlay(entity, 0.0F);
		pieza(matrices, vc, light, overlay, m.head, this.cabeza);
		pieza(matrices, vc, light, overlay, m.body, this.cuerpo);
		pieza(matrices, vc, light, overlay, m.rightArm, this.brazoD);
		pieza(matrices, vc, light, overlay, m.leftArm, this.brazoI);
		pieza(matrices, vc, light, overlay, m.rightLeg, this.piernaD);
		pieza(matrices, vc, light, overlay, m.leftLeg, this.piernaI);
		escudo(matrices, vc, light, overlay, entity, m, tickDelta);
	}

	/** El escudo: al costado izquierdo, vertical, mientras camina; delante del cuerpo cuando el jefe lo alza (nombre invisible «G»). */
	private void escudo(MatrixStack matrices, VertexConsumer vc, int light, int overlay, MobEntity entity, PiglinEntityModel<MobEntity> m, float tickDelta) {
		net.minecraft.text.Text n = entity.getCustomName();
		boolean alzado = n != null && n.getString().startsWith("\u2063G");
		float[] g = GUARDIA.computeIfAbsent(entity.getId(), k -> new float[] {0.0F, 0.0F});
		long ahora = net.minecraft.util.Util.getMeasuringTimeMs();
		if (g[1] != 0.0F) {
			float dt = Math.min(0.2F, (ahora - (long) g[1]) / 1000.0F);
			g[0] = MathHelper.clamp(g[0] + (alzado ? 1.0F : -1.0F) * dt * 5.0F, 0.0F, 1.0F);
		}
		g[1] = ahora;
		if (GUARDIA.size() > 64) {
			GUARDIA.clear();
		}
		float a = g[0] * g[0] * (3.0F - 2.0F * g[0]);
		// pivote del escudo (centro de la placa): costado -> delante del pecho
		this.escudo.setPivot(MathHelper.lerp(a, 6.0F, 2.0F), MathHelper.lerp(a, 8.2F, 6.5F), MathHelper.lerp(a, -4.6F, -8.0F));
		this.escudo.pitch = 0.0F;
		this.escudo.yaw = 0.0F;
		this.escudo.roll = 0.0F;
		matrices.push();
		this.escudo.render(matrices, vc, light, overlay);
		matrices.pop();
	}

	/** Dibuja nuestra pieza con la misma posición y giro que la del piglin. */
	private static void pieza(MatrixStack matrices, VertexConsumer vc, int light, int overlay, ModelPart del, ModelPart nuestra) {
		matrices.push();
		del.rotate(matrices);
		nuestra.render(matrices, vc, light, overlay);
		matrices.pop();
	}
}
