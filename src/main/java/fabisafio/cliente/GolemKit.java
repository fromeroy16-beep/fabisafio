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
import net.minecraft.client.render.entity.MagmaCubeEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.render.entity.model.MagmaCubeEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MagmaCubeEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/**
 * La coraza del Gólem de magma: una jaula de obsidiana con cuernos de basalto sobre el cubo de magma original. Se va rompiendo con
 * las fases (66 % y 33 %) y en la última el cubo brilla al rojo blanco con llamas arriba. La fase y si está agotado vienen en el
 * nombre invisible de la entidad ("\u2063F" + fase + "X" si está agotado). Solo se dibuja en el jefe (tamaño grande).
 */
public final class GolemKit extends FeatureRenderer<MagmaCubeEntity, MagmaCubeEntityModel<MagmaCubeEntity>> {
	public static final EntityModelLayer CAPA = new EntityModelLayer(Identifier.of("fabisafio", "golem_kit"), "main");
	private static final Identifier TEX = Identifier.of("fabisafio", "textures/entity/golem_kit.png");

	private final ModelPart[] vert = new ModelPart[4];
	private final ModelPart[] cinta = new ModelPart[4];
	private final ModelPart[] cuerno = new ModelPart[4];
	private final ModelPart[] llama = new ModelPart[7];
	private final ModelPart[] grieta = new ModelPart[10];
	private final ModelPart arriba;
	private final ModelPart abajo;
	private final ModelPart brillo;

	private GolemKit(FeatureRendererContext<MagmaCubeEntity, MagmaCubeEntityModel<MagmaCubeEntity>> contexto, ModelPart raiz) {
		super(contexto);
		for (int i = 0; i < 4; i++) {
			this.vert[i] = raiz.getChild("vert" + i);
			this.cinta[i] = raiz.getChild("cinta" + i);
			this.cuerno[i] = raiz.getChild("horn" + i);
		}
		for (int i = 0; i < 7; i++) {
			this.llama[i] = raiz.getChild("llama" + i);
		}
		for (int i = 0; i < 10; i++) {
			this.grieta[i] = raiz.getChild("grieta" + i);
		}
		this.arriba = raiz.getChild("top");
		this.abajo = raiz.getChild("base");
		this.brillo = raiz.getChild("brillo");
	}

	public static void registrar() {
		EntityModelLayerRegistry.registerModelLayer(CAPA, GolemKit::datos);
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((tipo, renderer, ayuda, ctx) -> {
			if (tipo == EntityType.MAGMA_CUBE && renderer instanceof MagmaCubeEntityRenderer mr) {
				ayuda.register(new GolemKit(mr, ctx.getPart(CAPA)));
			}
		});
	}

	private static TexturedModelData datos() {
		ModelData datos = new ModelData();
		ModelPartData raiz = datos.getRoot();
		raiz.addChild("vert0",
		ModelPartBuilder.create()
			.uv(0, 0).cuboid(-4.6F, 15.8F, 3.7F, 0.9F, 8.4F, 0.9F),
			ModelTransform.NONE);
		raiz.addChild("vert1",
		ModelPartBuilder.create()
			.uv(0, 0).cuboid(3.7F, 15.8F, 3.7F, 0.9F, 8.4F, 0.9F),
			ModelTransform.NONE);
		raiz.addChild("vert2",
		ModelPartBuilder.create()
			.uv(0, 0).cuboid(3.7F, 15.8F, -4.6F, 0.9F, 8.4F, 0.9F),
			ModelTransform.NONE);
		raiz.addChild("vert3",
		ModelPartBuilder.create()
			.uv(0, 0).cuboid(-4.6F, 15.8F, -4.6F, 0.9F, 8.4F, 0.9F),
			ModelTransform.NONE);
		raiz.addChild("top",
		ModelPartBuilder.create()
			.uv(0, 0).cuboid(-4.65F, 15.3F, -4.6F, 9.3F, 0.9F, 0.9F)
			.uv(0, 0).cuboid(-4.65F, 15.3F, 3.7F, 9.3F, 0.9F, 0.9F)
			.uv(0, 0).cuboid(3.7F, 15.3F, -4.65F, 0.9F, 0.9F, 9.3F)
			.uv(0, 0).cuboid(-4.6F, 15.3F, -4.65F, 0.9F, 0.9F, 9.3F)
			.uv(0, 30).cuboid(1.4F, 15.25F, -4.3F, 2.2F, 0.6F, 8.6F)
			.uv(0, 30).cuboid(-3.6F, 15.25F, -4.3F, 2.2F, 0.6F, 8.6F),
			ModelTransform.NONE);
		raiz.addChild("base",
		ModelPartBuilder.create()
			.uv(0, 0).cuboid(-4.65F, 23.3F, -4.6F, 9.3F, 0.9F, 0.9F)
			.uv(0, 0).cuboid(-4.65F, 23.3F, 3.7F, 9.3F, 0.9F, 0.9F)
			.uv(0, 0).cuboid(3.7F, 23.3F, -4.65F, 0.9F, 0.9F, 9.3F)
			.uv(0, 0).cuboid(-4.6F, 23.3F, -4.65F, 0.9F, 0.9F, 9.3F),
			ModelTransform.NONE);
		raiz.addChild("cinta0",
		ModelPartBuilder.create()
			.uv(0, 30).cuboid(-4.65F, 20.65F, -4.55F, 9.3F, 0.7F, 0.5F),
			ModelTransform.NONE);
		raiz.addChild("cinta1",
		ModelPartBuilder.create()
			.uv(0, 30).cuboid(-4.65F, 20.65F, 4.05F, 9.3F, 0.7F, 0.5F),
			ModelTransform.NONE);
		raiz.addChild("cinta2",
		ModelPartBuilder.create()
			.uv(0, 30).cuboid(4.05F, 20.65F, -4.65F, 0.5F, 0.7F, 9.3F),
			ModelTransform.NONE);
		raiz.addChild("cinta3",
		ModelPartBuilder.create()
			.uv(0, 30).cuboid(-4.55F, 20.65F, -4.65F, 0.5F, 0.7F, 9.3F),
			ModelTransform.NONE);
		raiz.addChild("horn0",
		ModelPartBuilder.create()
			.uv(0, 30).cuboid(-4.3F, 14.22F, 2.5F, 1.8F, 1.28F, 1.8F)
			.uv(0, 30).cuboid(-4F, 13.1F, 2.8F, 1.2F, 1.12F, 1.2F)
			.uv(0, 30).cuboid(-3.7F, 12.3F, 3.1F, 0.6F, 0.8F, 0.6F),
			ModelTransform.NONE);
		raiz.addChild("horn1",
		ModelPartBuilder.create()
			.uv(0, 30).cuboid(2.5F, 14.54F, 2.5F, 1.8F, 0.96F, 1.8F)
			.uv(0, 30).cuboid(2.8F, 13.7F, 2.8F, 1.2F, 0.84F, 1.2F)
			.uv(0, 30).cuboid(3.1F, 13.1F, 3.1F, 0.6F, 0.6F, 0.6F),
			ModelTransform.NONE);
		raiz.addChild("horn2",
		ModelPartBuilder.create()
			.uv(0, 30).cuboid(2.5F, 14.3F, -4.3F, 1.8F, 1.2F, 1.8F)
			.uv(0, 30).cuboid(2.8F, 13.25F, -4F, 1.2F, 1.05F, 1.2F)
			.uv(0, 30).cuboid(3.1F, 12.5F, -3.7F, 0.6F, 0.75F, 0.6F),
			ModelTransform.NONE);
		raiz.addChild("horn3",
		ModelPartBuilder.create()
			.uv(0, 30).cuboid(-4.3F, 14.62F, -4.3F, 1.8F, 0.88F, 1.8F)
			.uv(0, 30).cuboid(-4F, 13.85F, -4F, 1.2F, 0.77F, 1.2F)
			.uv(0, 30).cuboid(-3.7F, 13.3F, -3.7F, 0.6F, 0.55F, 0.6F),
			ModelTransform.NONE);
		raiz.addChild("llama0",
		ModelPartBuilder.create()
			.uv(0, 42).cuboid(-0.6F, -0.9F, -0.6F, 1.2F, 0.9F, 1.2F)
			.uv(0, 42).cuboid(-0.4F, -1.7F, -0.4F, 0.8F, 0.8F, 0.8F)
			.uv(0, 42).cuboid(-0.2F, -2.4F, -0.2F, 0.4F, 0.7F, 0.4F),
			ModelTransform.pivot(2.6F, 15.7F, -0.0F));
		raiz.addChild("llama1",
		ModelPartBuilder.create()
			.uv(0, 42).cuboid(-0.6F, -0.9F, -0.6F, 1.2F, 0.9F, 1.2F)
			.uv(0, 42).cuboid(-0.4F, -1.7F, -0.4F, 0.8F, 0.8F, 0.8F)
			.uv(0, 42).cuboid(-0.2F, -2.4F, -0.2F, 0.4F, 0.7F, 0.4F),
			ModelTransform.pivot(1.621F, 15.7F, -2.033F));
		raiz.addChild("llama2",
		ModelPartBuilder.create()
			.uv(0, 42).cuboid(-0.6F, -0.9F, -0.6F, 1.2F, 0.9F, 1.2F)
			.uv(0, 42).cuboid(-0.4F, -1.7F, -0.4F, 0.8F, 0.8F, 0.8F)
			.uv(0, 42).cuboid(-0.2F, -2.4F, -0.2F, 0.4F, 0.7F, 0.4F),
			ModelTransform.pivot(-0.579F, 15.7F, -2.535F));
		raiz.addChild("llama3",
		ModelPartBuilder.create()
			.uv(0, 42).cuboid(-0.6F, -0.9F, -0.6F, 1.2F, 0.9F, 1.2F)
			.uv(0, 42).cuboid(-0.4F, -1.7F, -0.4F, 0.8F, 0.8F, 0.8F)
			.uv(0, 42).cuboid(-0.2F, -2.4F, -0.2F, 0.4F, 0.7F, 0.4F),
			ModelTransform.pivot(-2.343F, 15.7F, -1.128F));
		raiz.addChild("llama4",
		ModelPartBuilder.create()
			.uv(0, 42).cuboid(-0.6F, -0.9F, -0.6F, 1.2F, 0.9F, 1.2F)
			.uv(0, 42).cuboid(-0.4F, -1.7F, -0.4F, 0.8F, 0.8F, 0.8F)
			.uv(0, 42).cuboid(-0.2F, -2.4F, -0.2F, 0.4F, 0.7F, 0.4F),
			ModelTransform.pivot(-2.343F, 15.7F, 1.128F));
		raiz.addChild("llama5",
		ModelPartBuilder.create()
			.uv(0, 42).cuboid(-0.6F, -0.9F, -0.6F, 1.2F, 0.9F, 1.2F)
			.uv(0, 42).cuboid(-0.4F, -1.7F, -0.4F, 0.8F, 0.8F, 0.8F)
			.uv(0, 42).cuboid(-0.2F, -2.4F, -0.2F, 0.4F, 0.7F, 0.4F),
			ModelTransform.pivot(-0.579F, 15.7F, 2.535F));
		raiz.addChild("llama6",
		ModelPartBuilder.create()
			.uv(0, 42).cuboid(-0.6F, -0.9F, -0.6F, 1.2F, 0.9F, 1.2F)
			.uv(0, 42).cuboid(-0.4F, -1.7F, -0.4F, 0.8F, 0.8F, 0.8F)
			.uv(0, 42).cuboid(-0.2F, -2.4F, -0.2F, 0.4F, 0.7F, 0.4F),
			ModelTransform.pivot(1.621F, 15.7F, 2.033F));
		raiz.addChild("grieta0",
		ModelPartBuilder.create()
			.uv(0, 42).cuboid(-2.85F, 17.2F, -4.13F, 0.5F, 2.6F, 0.12F),
			ModelTransform.NONE);
		raiz.addChild("grieta1",
		ModelPartBuilder.create()
			.uv(0, 42).cuboid(-3.2F, 20.85F, -4.13F, 2.2F, 0.5F, 0.12F),
			ModelTransform.NONE);
		raiz.addChild("grieta2",
		ModelPartBuilder.create()
			.uv(0, 42).cuboid(0.95F, 15.6F, -4.13F, 0.5F, 3.2F, 0.12F),
			ModelTransform.NONE);
		raiz.addChild("grieta3",
		ModelPartBuilder.create()
			.uv(0, 42).cuboid(-0.3F, 20.55F, -4.13F, 3F, 0.5F, 0.12F),
			ModelTransform.NONE);
		raiz.addChild("grieta4",
		ModelPartBuilder.create()
			.uv(0, 42).cuboid(4.01F, 16.6F, 1.25F, 0.12F, 2.8F, 0.5F),
			ModelTransform.NONE);
		raiz.addChild("grieta5",
		ModelPartBuilder.create()
			.uv(0, 42).cuboid(4.01F, 18.9F, -1.05F, 0.12F, 3.4F, 0.5F),
			ModelTransform.NONE);
		raiz.addChild("grieta6",
		ModelPartBuilder.create()
			.uv(0, 42).cuboid(-1.75F, 16.3F, 4.01F, 0.5F, 3F, 0.12F),
			ModelTransform.NONE);
		raiz.addChild("grieta7",
		ModelPartBuilder.create()
			.uv(0, 42).cuboid(0.2F, 20.35F, 4.01F, 3.2F, 0.5F, 0.12F),
			ModelTransform.NONE);
		raiz.addChild("grieta8",
		ModelPartBuilder.create()
			.uv(0, 42).cuboid(-4.13F, 17.3F, -1.25F, 0.12F, 3F, 0.5F),
			ModelTransform.NONE);
		raiz.addChild("grieta9",
		ModelPartBuilder.create()
			.uv(0, 42).cuboid(-4.13F, 20.1F, 1.35F, 0.12F, 3F, 0.5F),
			ModelTransform.NONE);
		raiz.addChild("brillo",
		ModelPartBuilder.create()
			.uv(0, 42).cuboid(-4.06F, 15.94F, -4.06F, 8.12F, 8.12F, 8.12F),
			ModelTransform.NONE);
		return TexturedModelData.of(datos, 64, 64);
	}

	@Override
	public void render(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, MagmaCubeEntity entity, float limbAngle,
		float limbDistance, float tickDelta, float animationProgress, float headYaw, float headPitch) {
		if (entity.getSize() < 12 || entity.isInvisible()) {
			return;
		}
		Text n = entity.getCustomName();
		String s = n == null ? "" : n.getString();
		int k = s.indexOf("\u2063F");
		int fase = 1;
		boolean agotado = false;
		if (k >= 0 && k + 2 < s.length()) {
			fase = MathHelper.clamp(s.charAt(k + 2) - '0', 1, 3);
			agotado = s.length() > k + 3 && s.charAt(k + 3) == 'X';
		}
		VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(TEX));
		int ov = OverlayTexture.DEFAULT_UV;
		if (fase == 1) {
			for (int i = 0; i < 4; i++) {
				this.vert[i].render(matrices, vc, light, ov);
				this.cinta[i].render(matrices, vc, light, ov);
				this.cuerno[i].render(matrices, vc, light, ov);
			}
			this.arriba.render(matrices, vc, light, ov);
			this.abajo.render(matrices, vc, light, ov);
		} else if (fase == 2) {
			for (int i = 0; i < 4; i += 2) {
				this.vert[i].render(matrices, vc, light, ov);
				this.cinta[i].render(matrices, vc, light, ov);
				this.cuerno[i].render(matrices, vc, light, ov);
			}
			this.abajo.render(matrices, vc, light, ov);
		}
		// lo que brilla (sin sombra): grietas, llamas y el resplandor del núcleo
		VertexConsumer luz = vertexConsumers.getBuffer(RenderLayer.getEyes(TEX));
		if (fase >= 2) {
			for (int i = 0; i < 10; i++) {
				if (fase == 3 || i % 2 == 0) {
					this.grieta[i].render(matrices, luz, light, ov, 0xFFFFE9B0);
				}
			}
			float pulso = 0.07F + 0.07F * MathHelper.sin(animationProgress * 0.2F);
			float op = pulso * (fase == 3 ? 2.2F : 1.0F) * (agotado ? 2.0F : 1.0F);
			int alfa = MathHelper.clamp((int) (op * 255.0F), 0, 255);
			this.brillo.render(matrices, luz, light, ov, (alfa << 24) | 0xFFA040);
		}
		if (fase == 3) {
			for (int i = 0; i < 7; i++) {
				this.llama[i].yScale = 0.8F + 0.5F * MathHelper.sin(animationProgress * 0.4F + i * 1.7F);
				this.llama[i].render(matrices, luz, light, ov, 0xE0FF9A2A);
			}
		}
	}
}
