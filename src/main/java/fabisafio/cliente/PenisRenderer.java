package fabisafio.cliente;

import fabisafio.coliseo.PenisEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.feature.EyesFeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.util.Identifier;

/** Dibuja al Peñis gigante con su skin, las grietas encendidas y, cuando gira la ruleta, la varita en la mano. */
public final class PenisRenderer extends BipedEntityRenderer<PenisEntity, PenisModelo> {
	private static final Identifier SKIN = Identifier.of("fabisafio", "textures/entity/penis.png");
	private static final Identifier BRILLO = Identifier.of("fabisafio", "textures/entity/penis_brillo.png");

	public PenisRenderer(EntityRendererFactory.Context ctx) {
		super(ctx, new PenisModelo(ctx.getPart(EntityModelLayers.PLAYER)), 0.0F);
		this.addFeature(new Brillo(this));
	}

	@Override
	public Identifier getTexture(PenisEntity e) {
		return SKIN;
	}

	/** Las grietas y la boca brillan por encima de la luz del mundo. */
	private static final class Brillo extends EyesFeatureRenderer<PenisEntity, PenisModelo> {
		Brillo(FeatureRendererContext<PenisEntity, PenisModelo> contexto) {
			super(contexto);
		}

		@Override
		public RenderLayer getEyesTexture() {
			return RenderLayer.getEyes(BRILLO);
		}
	}
}
