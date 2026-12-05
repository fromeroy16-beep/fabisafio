package fabisafio.creepers.metal;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.CreeperEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/** El cuerpo de un creeper normal con piel de metal; se hincha y parpadea al encender la mecha como el de Minecraft. */
public class MetalCreeperRenderer extends MobEntityRenderer<MetalCreeperEntity, CreeperEntityModel<MetalCreeperEntity>> {
	private static final Identifier TEXTURA = Identifier.of("fabisafio_creepers", "textures/entity/metal_creeper.png");

	public MetalCreeperRenderer(EntityRendererFactory.Context ctx) {
		super(ctx, new CreeperEntityModel<>(ctx.getPart(EntityModelLayers.CREEPER)), 0.5F);
	}

	@Override
	public Identifier getTexture(MetalCreeperEntity e) {
		return TEXTURA;
	}

	@Override
	protected void scale(MetalCreeperEntity e, MatrixStack m, float delta) {
		float g = e.getClientFuseTime(delta);
		float h = 1.0F + MathHelper.sin(g * 100.0F) * g * 0.01F;
		g = MathHelper.clamp(g, 0.0F, 1.0F);
		g *= g;
		g *= g;
		m.scale((1.0F + g * 0.4F) * h, (1.0F + g * 0.1F) / h, (1.0F + g * 0.4F) * h);
	}

	@Override
	protected float getAnimationCounter(MetalCreeperEntity e, float delta) {
		float g = e.getClientFuseTime(delta);
		return (int) (g * 10.0F) % 2 == 0 ? 0.0F : MathHelper.clamp(g, 0.5F, 1.0F);
	}
}
