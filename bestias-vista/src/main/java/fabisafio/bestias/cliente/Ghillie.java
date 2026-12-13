package fabisafio.bestias.cliente;

import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;

/** El traje de camuflaje del francotirador: mechones con la textura de hojas de roble de Minecraft, teñidos de verde. */
public class Ghillie<T extends LivingEntity, M extends BipedEntityModel<T>> extends FeatureRenderer<T, M> {
	private static final Identifier HOJAS = Identifier.ofVanilla("textures/block/oak_leaves.png");
	private static final int VERDE = 0xFF5C8A34;
	private final ModelPart raiz;

	public Ghillie(FeatureRendererContext<T, M> ctx, ModelPart raiz) {
		super(ctx);
		this.raiz = raiz;
	}

	/** Cubos de 4 de ancho y fondo para que la textura de 16x16 alcance justa en cada cara. */
	public static TexturedModelData datos() {
		ModelData md = new ModelData();
		ModelPartData r = md.getRoot();
		r.addChild("head", ModelPartBuilder.create()
			.uv(0, 0).cuboid(-4.0F, -9.0F, -4.0F, 4.0F, 4.0F, 4.0F, new Dilation(0.6F))
			.uv(0, 0).cuboid(0.0F, -9.0F, -4.0F, 4.0F, 4.0F, 4.0F, new Dilation(0.7F))
			.uv(0, 0).cuboid(-4.0F, -9.0F, 0.0F, 4.0F, 4.0F, 4.0F, new Dilation(0.7F))
			.uv(0, 0).cuboid(0.0F, -9.0F, 0.0F, 4.0F, 4.0F, 4.0F, new Dilation(0.6F))
			.uv(0, 0).cuboid(-4.5F, -6.0F, -1.0F, 4.0F, 6.0F, 4.0F, new Dilation(0.4F))
			.uv(0, 0).cuboid(0.5F, -6.0F, -1.0F, 4.0F, 6.0F, 4.0F, new Dilation(0.4F)), ModelTransform.NONE);
		r.addChild("body", ModelPartBuilder.create()
			.uv(0, 0).cuboid(-4.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, new Dilation(0.7F))
			.uv(0, 0).cuboid(0.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, new Dilation(0.8F))
			.uv(0, 0).cuboid(-4.0F, 6.0F, -2.0F, 4.0F, 6.0F, 4.0F, new Dilation(0.8F))
			.uv(0, 0).cuboid(0.0F, 6.0F, -2.0F, 4.0F, 6.0F, 4.0F, new Dilation(0.7F))
			.uv(0, 0).cuboid(-3.0F, 10.0F, -2.5F, 4.0F, 4.0F, 4.0F, new Dilation(0.5F))
			.uv(0, 0).cuboid(0.0F, 11.0F, -1.5F, 4.0F, 4.0F, 4.0F, new Dilation(0.5F)), ModelTransform.NONE);
		ModelPartBuilder brazo = ModelPartBuilder.create()
			.uv(0, 0).cuboid(-2.0F, -2.5F, -2.0F, 4.0F, 6.0F, 4.0F, new Dilation(0.2F))
			.uv(0, 0).cuboid(-2.0F, 3.5F, -2.0F, 4.0F, 5.0F, 4.0F, new Dilation(0.0F));
		r.addChild("rightArm", brazo, ModelTransform.NONE);
		r.addChild("leftArm", brazo, ModelTransform.NONE);
		ModelPartBuilder pierna = ModelPartBuilder.create()
			.uv(0, 0).cuboid(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, new Dilation(0.2F))
			.uv(0, 0).cuboid(-2.0F, 6.0F, -2.0F, 4.0F, 5.0F, 4.0F, new Dilation(0.0F));
		r.addChild("rightLeg", pierna, ModelTransform.NONE);
		r.addChild("leftLeg", pierna, ModelTransform.NONE);
		return TexturedModelData.of(md, 16, 16);
	}

	@Override
	public void render(MatrixStack m, VertexConsumerProvider v, int luz, T e, float limb, float dist, float delta, float edad, float yaw, float pitch) {
		if (e.isInvisible()) {
			return;
		}
		M mod = getContextModel();
		raiz.getChild("head").copyTransform(mod.head);
		raiz.getChild("body").copyTransform(mod.body);
		raiz.getChild("rightArm").copyTransform(mod.rightArm);
		raiz.getChild("leftArm").copyTransform(mod.leftArm);
		raiz.getChild("rightLeg").copyTransform(mod.rightLeg);
		raiz.getChild("leftLeg").copyTransform(mod.leftLeg);
		raiz.render(m, v.getBuffer(RenderLayer.getEntityCutoutNoCull(HOJAS)), luz, LivingEntityRenderer.getOverlay(e, 0.0F), VERDE);
	}
}
