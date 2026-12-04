package fabisafio.cliente.economia;

import net.minecraft.item.ItemStack;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.world.World;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;
import net.minecraft.client.render.Camera;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import fabisafio.economia.FabitaItem;
import fabisafio.economia.TragamonedasBE;
import fabisafio.economia.TragamonedasBloque;
import org.joml.Vector3f;

/** Dibuja los tres rodillos y la palanca del tragamonedas (el modelo del bloque trae el resto). */
public class TragamonedasRenderer implements BlockEntityRenderer<TragamonedasBE> {
	private static final Identifier TEX_TAMBOR = Identifier.of("fabisafio", "textures/block/tragamonedas/drum.png");
	private static final Identifier TEX_BRAZO = Identifier.of("fabisafio", "textures/block/tragamonedas/lever_arm.png");
	private static final Identifier TEX_BOLA = Identifier.of("fabisafio", "textures/block/tragamonedas/red.png");
	private static final float[] RODILLO_X = new float[]{-6.7F, 0.0F, 6.7F};
	private static final float RODILLO_Y = 25.2F;
	private static final float RODILLO_Z = -1.0F;
	private static final float APOTEMA = 5.4F;
	private static final float MEDIO_ANCHO = 2.9F;
	private static final float MEDIA_CARA = 5.4F * (float)Math.tan(Math.PI / 8);
	private static final double DIST_ITEMS = 28.0;
	private static final float VELOCIDAD = 30.0F;
	private static final int[] FRENA_DESDE = new int[]{30, 35, 40};
	private static final float TICKS_REBOTE = 8.0F;
	private static final float PASADA = 14.0F;
	private static final double PIVOTE_Y = 18.785;
	private static final double PIVOTE_Z = -5.185;
	private static final double PIVOTE_X = 13.7;
	// NONE y GUI por su posición en el enum (NONE es la primera constante y GUI la séptima)
	private static final ModelTransformationMode MODO_SIN_AJUSTE = ModelTransformationMode.values()[0];
	private static final ModelTransformationMode MODO_ICONO = ModelTransformationMode.values()[6];

	public TragamonedasRenderer(BlockEntityRendererFactory.Context ctx) {
	}

	@Override
	public boolean rendersOutsideBoundingBox(TragamonedasBE be) {
		return true;
	}

	@Override
	public int getRenderDistance() {
		return 96;
	}

	@Override
	public void render(TragamonedasBE be, float parcial, MatrixStack ps, VertexConsumerProvider buf, int luz, int overlay) {
		World nivel = be.getWorld();
		if (nivel != null && be.getCachedState().getBlock() instanceof TragamonedasBloque) {
			Camera camara = MinecraftClient.getInstance().gameRenderer.getCamera();
			Vec3d pc = camara.getPos();
			Vector3f mira = camara.getHorizontalPlane();
			BlockPos bp = be.getPos();
			double dx = bp.getX() + 0.5 - pc.x;
			double dy = bp.getY() + 0.5 - pc.y;
			double dz = bp.getZ() + 0.5 - pc.z;
			double d2 = dx * dx + dy * dy + dz * dz;
			if (!(d2 > 25.0) || !(dx * mira.x() + dy * mira.y() + dz * mira.z() < -2.5)) {
				boolean conItems = d2 < 784.0;
				Direction frente = (Direction)be.getCachedState().get(TragamonedasBloque.FACING);
				float t = (float)(nivel.getTime() - be.inicio) + parcial;
				ps.push();
				ps.translate(0.5, 0.0, 0.5);
				ps.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - frente.asRotation()));
				ps.scale(0.0625F, 0.0625F, 0.0625F);
				ps.translate(0.0, -16.0, 0.0);

				for (int r = 0; r < 3; r++) {
					dibujarRodillo(be, r, angulo(be, r, t - 18.0F), ps, buf, luz, overlay, conItems);
				}

				dibujarPalanca(palanca(t), ps, buf, luz, overlay);
				ps.pop();
			}
		}
	}

	private static float angulo(TragamonedasBE be, int r, float t) {
		float fin = -45.0F * be.resultado[r];
		float antes = -45.0F * be.previo[r];
		float dur = be.duracion[r];
		if (t < 0.0F) {
			return antes;
		}

		if (t >= dur) {
			return fin;
		}

		float inicioFreno = FRENA_DESDE[r];
		float largoFreno = dur - 8.0F - inicioFreno;
		float faltaAlFrenar = 30.0F * largoFreno / 2.0F - 14.0F;
		float objetivo = antes - fin - faltaAlFrenar;
		float d1 = objetivo + 360.0F * Math.round((30.0F * inicioFreno - objetivo) / 360.0F);
		float falta;
		if (t < inicioFreno) {
			falta = faltaAlFrenar + d1 * (inicioFreno - t) / inicioFreno;
		} else if (t < inicioFreno + largoFreno) {
			float s = (t - inicioFreno) / largoFreno;
			falta = faltaAlFrenar - 30.0F * largoFreno * (s - 0.5F * s * s);
		} else {
			float u = (t - inicioFreno - largoFreno) / 8.0F;
			falta = -14.0F * (1.0F - suave(u));
		}

		return fin + falta;
	}

	private static float palanca(float t) {
		float bajada = 5.0F;
		if (t < 0.0F || t >= 18.0F) {
			return 0.0F;
		} else {
			return t < bajada ? -95.0F * suave(t / bajada) : -95.0F * (1.0F - suave((t - bajada) / (18.0F - bajada)));
		}
	}

	private static float suave(float x) {
		x = MathHelper.clamp(x, 0.0F, 1.0F);
		return x * x * (3.0F - 2.0F * x);
	}

	private static void dibujarRodillo(TragamonedasBE be, int r, float grados, MatrixStack ps, VertexConsumerProvider buf, int luz, int overlay, boolean conItems) {
		float cx = RODILLO_X[r];
		ps.push();
		ps.translate(cx, 25.2F, -1.0F);
		MatrixStack.Entry pose = ps.peek();
		VertexConsumer vc = buf.getBuffer(RenderLayer.getEntityCutoutNoCull(TEX_TAMBOR));

		for (int k = 0; k < 8; k++) {
			float a = (float)Math.toRadians(k * 45.0F + grados);
			float ny = MathHelper.sin(a);
			float nz = -MathHelper.cos(a);
			float ty = MathHelper.cos(a);
			float tz = MathHelper.sin(a);
			float cy = 5.4F * ny;
			float cz = 5.4F * nz;
			float y1 = cy - ty * MEDIA_CARA;
			float z1 = cz - tz * MEDIA_CARA;
			float y2 = cy + ty * MEDIA_CARA;
			float z2 = cz + tz * MEDIA_CARA;
			float sombra = 0.78F + 0.22F * MathHelper.clamp(-nz, 0.0F, 1.0F) + 0.1F * MathHelper.clamp(ny, 0.0F, 1.0F);
			quad(vc, pose, -2.9F, y1, z1, 2.9F, y1, z1, 2.9F, y2, z2, -2.9F, y2, z2, 0.0F, ny, nz, Math.min(1.0F, sombra), luz, overlay);
		}

		float radio = 5.4F / (float)Math.cos(Math.PI / 8);

		for (int lado = 0; lado < 2; lado++) {
			float x = lado == 0 ? -2.9F : 2.9F;
			float nx = lado == 0 ? -1.0F : 1.0F;

			for (int k = 0; k < 8; k++) {
				float b1 = (float)Math.toRadians(k * 45.0F + grados - 22.5F);
				float b2 = (float)Math.toRadians((k + 1) * 45.0F + grados - 22.5F);
				quad(
					vc,
					pose,
					x,
					0.0F,
					0.0F,
					x,
					radio * MathHelper.sin(b1),
					-radio * MathHelper.cos(b1),
					x,
					radio * MathHelper.sin(b2),
					-radio * MathHelper.cos(b2),
					x,
					0.0F,
					0.0F,
					nx,
					0.0F,
					0.0F,
					0.7F,
					luz,
					overlay
				);
			}
		}

		ItemStack[] pilas = be.pilas();

		for (int k = 0; k < 8 && conItems; k++) {
			float grad = k * 45.0F + grados;
			float c = MathHelper.cos((float)Math.toRadians(grad));
			if (!(c < 0.05F)) {
				ps.push();
				ps.multiply(RotationAxis.POSITIVE_X.rotationDegrees(grad));
				ps.translate(0.0, 0.0, -5.65F);
				ps.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F));
				ps.scale(4.3F, 4.3F, 0.6F);
				if (pilas[k].getItem() instanceof FabitaItem) {
					ps.translate(0.0, 0.0, 0.171875);
					ps.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0F));
					MinecraftClient.getInstance().getItemRenderer().renderItem(pilas[k], MODO_SIN_AJUSTE, luz, overlay, ps, buf, be.getWorld(), 0);
				} else {
					MinecraftClient.getInstance().getItemRenderer().renderItem(pilas[k], MODO_ICONO, luz, overlay, ps, buf, be.getWorld(), 0);
				}

				ps.pop();
			}
		}

		ps.pop();
	}

	private static void dibujarPalanca(float extra, MatrixStack ps, VertexConsumerProvider buf, int luz, int overlay) {
		ps.push();
		ps.translate(13.7, 18.785, -5.185);
		ps.multiply(RotationAxis.POSITIVE_X.rotationDegrees(extra));
		ps.translate(-13.7, -18.785, 5.185);
		ps.push();
		ps.translate(13.7, 20.8, -7.2);
		ps.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-45.0F));
		ps.translate(-13.7, -20.8, 7.2);
		caja(buf.getBuffer(RenderLayer.getEntityCutoutNoCull(TEX_BRAZO)), ps.peek(), 12.85F, 17.95F, -8.05F, 14.55F, 23.65F, -6.35F, luz, overlay);
		ps.pop();
		ps.push();
		ps.translate(13.7, 23.8, -9.8);
		ps.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-45.0F));
		ps.translate(-13.7, -23.8, 9.8);
		caja(buf.getBuffer(RenderLayer.getEntityCutoutNoCull(TEX_BOLA)), ps.peek(), 12.2F, 22.3F, -11.3F, 15.2F, 25.3F, -8.3F, luz, overlay);
		ps.pop();
		ps.pop();
	}

	private static void caja(VertexConsumer vc, MatrixStack.Entry p, float x1, float y1, float z1, float x2, float y2, float z2, int luz, int ovl) {
		quad(vc, p, x1, y1, z1, x2, y1, z1, x2, y2, z1, x1, y2, z1, 0.0F, 0.0F, -1.0F, 0.8F, luz, ovl);
		quad(vc, p, x2, y1, z2, x1, y1, z2, x1, y2, z2, x2, y2, z2, 0.0F, 0.0F, 1.0F, 0.8F, luz, ovl);
		quad(vc, p, x2, y1, z1, x2, y1, z2, x2, y2, z2, x2, y2, z1, 1.0F, 0.0F, 0.0F, 0.65F, luz, ovl);
		quad(vc, p, x1, y1, z2, x1, y1, z1, x1, y2, z1, x1, y2, z2, -1.0F, 0.0F, 0.0F, 0.65F, luz, ovl);
		quad(vc, p, x1, y2, z1, x2, y2, z1, x2, y2, z2, x1, y2, z2, 0.0F, 1.0F, 0.0F, 1.0F, luz, ovl);
		quad(vc, p, x1, y1, z2, x2, y1, z2, x2, y1, z1, x1, y1, z1, 0.0F, -1.0F, 0.0F, 0.5F, luz, ovl);
	}

	private static void quad(
		VertexConsumer vc,
		MatrixStack.Entry p,
		float ax,
		float ay,
		float az,
		float bx,
		float by,
		float bz,
		float cx,
		float cy,
		float cz,
		float dx,
		float dy,
		float dz,
		float nx,
		float ny,
		float nz,
		float brillo,
		int luz,
		int ovl
	) {
		int c = Math.round(255.0F * brillo);
		v(vc, p, ax, ay, az, c, nx, ny, nz, luz, ovl);
		v(vc, p, bx, by, bz, c, nx, ny, nz, luz, ovl);
		v(vc, p, cx, cy, cz, c, nx, ny, nz, luz, ovl);
		v(vc, p, dx, dy, dz, c, nx, ny, nz, luz, ovl);
	}

	private static void v(VertexConsumer vc, MatrixStack.Entry p, float x, float y, float z, int c, float nx, float ny, float nz, int luz, int ovl) {
		vc.vertex(p, x, y, z)
			.color(c, c, c, 255)
			.texture(0.03F, 0.03F)
			.overlay(OverlayTexture.DEFAULT_UV)
			.light(luz)
			.normal(p, nx, ny, nz);
	}
}

