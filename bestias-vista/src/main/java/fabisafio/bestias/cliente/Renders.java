package fabisafio.bestias.cliente;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.CreeperEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.SkeletonEntityRenderer;
import net.minecraft.client.render.entity.SpiderEntityRenderer;
import net.minecraft.client.render.entity.ZombieEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.entity.model.CreeperEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.render.entity.model.SpiderEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.mob.AbstractSkeletonEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/** Cómo se dibuja cada bestia. */
public final class Renders {
	private Renders() {
	}

	static Identifier tex(String n) {
		return Identifier.of(BestiasVista.NS, "textures/entity/" + n + ".png");
	}

	private static float estado(Object e) {
		return e instanceof Vistas.ConEstado c ? c.estado() : 0;
	}

	/** Hongo, pulpo, nautilus, abejorro y erizo. */
	public static class Simple<T extends MobEntity> extends MobEntityRenderer<T, ModeloBestia<T>> {
		private final Identifier textura;

		public Simple(EntityRendererFactory.Context ctx, EntityModelLayer capa, String tipo, String textura, float sombra) {
			super(ctx, new ModeloBestia<>(ctx.getPart(capa), tipo), sombra);
			this.textura = tex(textura);
		}

		@Override
		public Identifier getTexture(T e) {
			return textura;
		}
	}

	/** Arañas de Minecraft con piel propia; la madre es más grande y lleva 3 crías en la espalda; la cría es chica. */
	public static class Arana extends SpiderEntityRenderer<SpiderEntity> {
		private final Identifier textura;
		private final float escala;

		public Arana(EntityRendererFactory.Context ctx, String textura, float escala, boolean crias) {
			super(ctx);
			this.textura = tex(textura);
			this.escala = escala;
			this.shadowRadius *= escala;
			if (crias) {
				addFeature(new FeatureRenderer<SpiderEntity, SpiderEntityModel<SpiderEntity>>(this) {
					@Override
					public void render(MatrixStack m, VertexConsumerProvider v, int luz, SpiderEntity e, float limb, float dist, float delta, float edad, float yaw, float pitch) {
						if (e.isInvisible()) {
							return;
						}
						float s = 0.3F;
						float[][] pos = {{-2.5F, 6.0F, 0.0F}, {2.5F, 9.5F, 0.6F}, {-0.5F, 13.0F, -0.4F}};
						for (float[] p : pos) {
							m.push();
							m.translate(p[0] / 16.0F, (11.0F - 24.0F * s) / 16.0F - 0.02F, p[1] / 16.0F);
							m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(p[2] * 90.0F + MathHelper.sin(edad * 0.1F + p[0]) * 8.0F));
							m.scale(s, s, s);
							getContextModel().render(m, v.getBuffer(RenderLayer.getEntityCutoutNoCull(Arana.this.textura)), luz, OverlayTexture.DEFAULT_UV, -1);
							m.pop();
						}
					}
				});
			}
		}

		@Override
		protected void scale(SpiderEntity e, MatrixStack m, float delta) {
			m.scale(escala, escala, escala);
		}

		@Override
		public Identifier getTexture(SpiderEntity e) {
			return textura;
		}
	}

	/** Esqueletos de Minecraft con sus accesorios. */
	public static class Esqueleto extends SkeletonEntityRenderer<AbstractSkeletonEntity> {
		private final ModelPart monton;
		private final Identifier texMonton;

		public Esqueleto(EntityRendererFactory.Context ctx, String tipo) {
			super(ctx);
			ModelPart m = null;
			Identifier t = null;
			switch (tipo) {
				case "pirata" -> {
					sinObjetos();
					addFeature(new Acc<>(this, ctx.getPart(BestiasCliente.capa("acc_pirata")), tex("acc_pirata"), (s, p) -> true, false));
				}
				case "francotirador" -> {
					sinObjetos();
					addFeature(new Ghillie<>(this, ctx.getPart(BestiasCliente.capa("ghillie"))));
					addFeature(new Acc<>(this, ctx.getPart(BestiasCliente.capa("acc_arco")), tex("acc_arco"), (s, p) -> true, false));
				}
				case "armado" -> {
					ModelPart r = ctx.getPart(BestiasCliente.capa("acc_armado"));
					addFeature(new Acc<>(this, r, tex("acc_armado"), (s, p) -> s == 2, false));
					m = r.getChild("monton");
					t = tex("acc_armado");
				}
				default -> {
				}
			}
			this.monton = m;
			this.texMonton = t;
		}

		private void sinObjetos() {
			this.features.removeIf(f -> f instanceof HeldItemFeatureRenderer);
		}

		@Override
		public void render(AbstractSkeletonEntity e, float yaw, float delta, MatrixStack m, VertexConsumerProvider v, int luz) {
			if (monton != null && estado(e) == 1) {
				// el montón de huesos en el suelo mientras se rearma
				m.push();
				m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - yaw));
				m.scale(-1.0F, -1.0F, 1.0F);
				m.translate(0.0F, -1.501F, 0.0F);
				monton.visible = true;
				monton.render(m, v.getBuffer(RenderLayer.getEntityCutoutNoCull(texMonton)), luz, OverlayTexture.DEFAULT_UV, -1);
				monton.visible = false;
				m.pop();
				return;
			}
			super.render(e, yaw, delta, m, v, luz);
		}
	}

	/** Zombies de Minecraft con sus accesorios; el hinchado es más ancho y se infla y parpadea antes de reventar. */
	public static class Zombie extends ZombieEntityRenderer {
		private final String tipo;

		public Zombie(EntityRendererFactory.Context ctx, String tipo) {
			super(ctx);
			this.tipo = tipo;
			switch (tipo) {
				case "hinchado" -> addFeature(new Acc<>(this, ctx.getPart(BestiasCliente.capa("acc_hinchado")), tex("acc_hinchado"), (s, p) -> true, false));
				case "mochilero" -> addFeature(new Acc<>(this, ctx.getPart(BestiasCliente.capa("acc_mochilero")), tex("acc_mochilero"), (s, p) -> true, false));
				case "lloron" -> addFeature(new Acc<>(this, ctx.getPart(BestiasCliente.capa("acc_lloron")), tex("acc_lloron"),
					(s, p) -> p.equals("ojos") ? s == 1 : s != 1, false));
				case "congelado" -> addFeature(new Acc<>(this, ctx.getPart(BestiasCliente.capa("acc_congelado")), tex("acc_congelado"), (s, p) -> true, true));
				default -> {
				}
			}
		}

		@Override
		protected void scale(ZombieEntity e, MatrixStack m, float delta) {
			if (!tipo.equals("hinchado")) {
				return;
			}
			float s = 1.0F;
			if (estado(e) == 1) {
				s = 1.12F + 0.06F * MathHelper.sin((e.age + delta) * 0.9F);
			}
			m.scale(s, s, s);
		}

		@Override
		protected float getAnimationCounter(ZombieEntity e, float delta) {
			if (tipo.equals("hinchado") && estado(e) == 1) {
				return (e.age / 3) % 2 == 0 ? 0.0F : 0.7F;
			}
			return super.getAnimationCounter(e, delta);
		}
	}

	/** Creeper espejo: el creeper de Minecraft con piel de espejo y un brillo encima. */
	public static class Espejo extends CreeperEntityRenderer {
		private static final Identifier TEX = tex("creeper_espejo");

		public Espejo(EntityRendererFactory.Context ctx) {
			super(ctx);
			addFeature(new FeatureRenderer<CreeperEntity, CreeperEntityModel<CreeperEntity>>(this) {
				@Override
				public void render(MatrixStack m, VertexConsumerProvider v, int luz, CreeperEntity e, float limb, float dist, float delta, float edad, float yaw, float pitch) {
					if (!e.isInvisible()) {
						getContextModel().render(m, v.getBuffer(RenderLayer.getEntityGlint()), luz, OverlayTexture.DEFAULT_UV, -1);
					}
				}
			});
		}

		@Override
		public Identifier getTexture(CreeperEntity e) {
			return TEX;
		}
	}

	/** Creeper rojo del prototipo: su modelo y textura, se hincha y parpadea al encenderse como el de Minecraft. */
	public static class Rojo extends MobEntityRenderer<CreeperEntity, ModeloRojo> {
		private static final Identifier TEX = tex("creeper_rojo");

		public Rojo(EntityRendererFactory.Context ctx) {
			super(ctx, new ModeloRojo(ctx.getPart(BestiasCliente.capa("creeper_rojo"))), 0.5F);
		}

		@Override
		public Identifier getTexture(CreeperEntity e) {
			return TEX;
		}

		@Override
		protected void scale(CreeperEntity e, MatrixStack m, float delta) {
			float g = e.getClientFuseTime(delta);
			float h = 1.0F + MathHelper.sin(g * 100.0F) * g * 0.01F;
			g = MathHelper.clamp(g, 0.0F, 1.0F);
			g *= g;
			g *= g;
			m.scale((1.0F + g * 0.4F) * h, (1.0F + g * 0.1F) / h, (1.0F + g * 0.4F) * h);
		}

		@Override
		protected float getAnimationCounter(CreeperEntity e, float delta) {
			float g = e.getClientFuseTime(delta);
			return (int) (g * 10.0F) % 2 == 0 ? 0.0F : MathHelper.clamp(g, 0.5F, 1.0F);
		}
	}
}
