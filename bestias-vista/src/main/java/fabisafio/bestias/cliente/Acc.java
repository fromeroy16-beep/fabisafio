package fabisafio.bestias.cliente;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;

/** Los accesorios sobre el cuerpo de Minecraft (sombrero, mochila, hielo, lágrimas...): siguen cabeza, cuerpo, brazos y piernas. */
public class Acc<T extends LivingEntity, M extends BipedEntityModel<T>> extends FeatureRenderer<T, M> {
	public interface Ver {
		boolean ver(int estado, String parte);
	}

	private static final String[] PARTES = {"head", "body", "rightArm", "leftArm", "rightLeg", "leftLeg", "ojos", "farol", "monton"};
	private final ModelPart raiz;
	private final Identifier textura;
	private final Ver ver;
	private final boolean translucido;

	public Acc(FeatureRendererContext<T, M> ctx, ModelPart raiz, Identifier textura, Ver ver, boolean translucido) {
		super(ctx);
		this.raiz = raiz;
		this.textura = textura;
		this.ver = ver;
		this.translucido = translucido;
	}

	private static boolean brilla(String n) {
		return n.equals("ojos") || n.equals("farol");
	}

	@Override
	public void render(MatrixStack m, VertexConsumerProvider v, int luz, T e, float limb, float dist, float delta, float edad, float yaw, float pitch) {
		if (e.isInvisible()) {
			return;
		}
		int estado = e instanceof Vistas.ConEstado c ? c.estado() : 0;
		M mod = getContextModel();
		boolean hayBrillo = false;
		for (String n : PARTES) {
			if (!raiz.hasChild(n)) {
				continue;
			}
			ModelPart p = raiz.getChild(n);
			switch (n) {
				case "head", "ojos" -> p.copyTransform(mod.head);
				case "body", "farol" -> p.copyTransform(mod.body);
				case "rightArm" -> p.copyTransform(mod.rightArm);
				case "leftArm" -> p.copyTransform(mod.leftArm);
				case "rightLeg" -> p.copyTransform(mod.rightLeg);
				case "leftLeg" -> p.copyTransform(mod.leftLeg);
				default -> {
				}
			}
			p.visible = !n.equals("monton") && !brilla(n) && ver.ver(estado, n);
			hayBrillo |= brilla(n) && ver.ver(estado, n);
		}
		RenderLayer capa = translucido ? RenderLayer.getEntityTranslucent(textura) : RenderLayer.getEntityCutoutNoCull(textura);
		int overlay = LivingEntityRenderer.getOverlay(e, 0.0F);
		raiz.render(m, v.getBuffer(capa), luz, overlay, -1);
		if (hayBrillo) {
			for (String n : PARTES) {
				if (raiz.hasChild(n)) {
					raiz.getChild(n).visible = brilla(n) && ver.ver(estado, n);
				}
			}
			raiz.render(m, v.getBuffer(RenderLayer.getEntityCutoutNoCull(textura)), LightmapTextureManager.MAX_LIGHT_COORDINATE, overlay, -1);
		}
	}
}
