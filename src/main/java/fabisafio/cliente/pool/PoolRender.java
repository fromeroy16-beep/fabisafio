package fabisafio.cliente.pool;

import fabisafio.pool.PoolBE;
import fabisafio.pool.PoolBloque;
import fabisafio.pool.PoolMedidas;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;

/** Dibuja la mesa de pool completa: la mesa, las bolas que ruedan y se hunden, el taco y la puntería. */
public class PoolRender implements BlockEntityRenderer<PoolBE> {
	private static final float R = (float) PoolMedidas.R;
	private static final float Y_BOLA = (float) (PoolMedidas.Y_PANO + PoolMedidas.R);
	private static final Identifier[] BOLAS = new Identifier[PoolMedidas.N];
	private static final int[] BLANCO = {255, 255, 255};
	private static final int[] LINEA = {255, 255, 255};
	private static final int[] FANTASMA = {255, 230, 120};

	static {
		for (int i = 0; i < BOLAS.length; i++) {
			BOLAS[i] = PoolGeometria.tex(String.format("bola_%02d", i));
		}
	}

	public PoolRender(BlockEntityRendererFactory.Context ctx) {
	}

	@Override
	public boolean rendersOutsideBoundingBox(PoolBE be) {
		return true;
	}

	@Override
	public int getRenderDistance() {
		return 128;
	}

	@Override
	public void render(PoolBE be, float delta, MatrixStack ps, VertexConsumerProvider buf, int luz, int overlay) {
		BlockState st = be.getCachedState();
		if (!(st.getBlock() instanceof PoolBloque)) {
			return;
		}
		long ahora = System.currentTimeMillis();
		BlockPos pos = be.getPos();
		MesaCli m = PoolCliente.mesa(pos);
		if (!m.fresca(ahora)) {
			m.poner(be.bx, be.bz, be.vivas);
		}
		m.actualizar(ahora);
		Direction u = PoolBloque.largo(st);
		Direction w = PoolBloque.ancho(st);
		ps.push();
		ps.translate(0.5 + u.getOffsetX() * 1.5 + w.getOffsetX() * 0.5, 0.0, 0.5 + u.getOffsetZ() * 1.5 + w.getOffsetZ() * 0.5);
		ps.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) Math.toDegrees(Math.atan2(-u.getOffsetZ(), u.getOffsetX()))));
		PoolGeometria.mesa(ps, buf, luz, be.fieltro);
		bolas(m, ps, buf, luz, ahora);
		boolean mio = pos.equals(PoolCliente.pos) && PoolCamara.modo() == PoolCamara.TIRO && PoolCliente.puedeTirar();
		if (mio) {
			taco(m, ps, buf, luz, PoolCamara.aim, 0.03F + PoolCamara.carga * 0.32F, 4.0F + PoolCamara.tilt * 9.0F);
			punteria(m, ps, buf);
		} else if (ahora - m.golpeT < 520L) {
			golpe(m, ps, buf, luz, ahora - m.golpeT);
		}
		ps.pop();
	}

	private static void bolas(MesaCli m, MatrixStack ps, VertexConsumerProvider buf, int luz, long ahora) {
		for (int i = 0; i < MesaCli.N; i++) {
			float x = m.dx[i];
			float z = m.dz[i];
			float y = Y_BOLA;
			float esc = 1.0F;
			if (!m.viva(i)) {
				long t0 = m.hunde[i];
				if (t0 == 0L) {
					continue;
				}
				float t = (ahora - t0) / (float) MesaCli.HUNDIR_MS;
				if (t >= 1.0F) {
					continue;
				}
				x = m.hx[i] + (m.tx[i] - m.hx[i]) * t;
				z = m.hz[i] + (m.tz[i] - m.hz[i]) * t;
				y = Y_BOLA - 0.13F * t * t;
				esc = 1.0F - 0.75F * t * t;
			}
			ps.push();
			ps.translate(x, y, z);
			ps.scale(esc, esc, esc);
			ps.multiply(m.giro[i]);
			VertexConsumer vc = buf.getBuffer(RenderLayer.getEntityCutoutNoCull(BOLAS[i]));
			PoolGeometria.bola(ps, vc, R, luz);
			ps.pop();
		}
	}

	/** El taco detrás de la blanca, mirando hacia {@code aim}, con la punta a {@code hueco} de la bola. */
	private static void taco(MesaCli m, MatrixStack ps, VertexConsumerProvider buf, int luz, float aim, float hueco, float inclinacion) {
		ps.push();
		ps.translate(m.dx[0], Y_BOLA, m.dz[0]);
		ps.multiply(RotationAxis.POSITIVE_Y.rotation(-aim));
		ps.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-inclinacion));
		ps.translate(-(R + hueco), 0.0, 0.0);
		VertexConsumer vc = buf.getBuffer(RenderLayer.getEntityCutoutNoCull(PoolGeometria.tex("taco")));
		PoolGeometria.taco(ps, vc, luz);
		ps.pop();
	}

	/** El golpe que ven todos: el taco va hacia atrás, pega y se retira. */
	private static void golpe(MesaCli m, MatrixStack ps, VertexConsumerProvider buf, int luz, long t) {
		float atras = 0.05F + 0.32F * Math.min(1.0F, m.golpeF);
		float hueco;
		if (t < 110L) {
			float k = t / 110.0F;
			hueco = 0.03F + (atras - 0.03F) * (1.0F - (1.0F - k) * (1.0F - k));
		} else if (t < 150L) {
			hueco = atras * (1.0F - (t - 110L) / 40.0F);
		} else {
			float k = Math.min(1.0F, (t - 150L) / 300.0F);
			hueco = 0.0F + 0.5F * k;
		}
		taco(m, ps, buf, luz, m.golpeAim, Math.max(0.0F, hueco), 6.0F);
	}

	/** La línea de puntería con la bola fantasma donde pegaría la blanca y hacia dónde se irían las dos bolas. */
	private static void punteria(MesaCli m, MatrixStack ps, VertexConsumerProvider buf) {
		float cx = m.dx[0];
		float cz = m.dz[0];
		float ax = (float) Math.cos(PoolCamara.aim);
		float az = (float) Math.sin(PoolCamara.aim);
		float tMin = 6.0F;
		int golpeada = -1;
		float lim = (float) PoolMedidas.HL - R;
		float limZ = (float) PoolMedidas.HW - R;
		if (ax > 1.0e-4F) {
			tMin = Math.min(tMin, (lim - cx) / ax);
		} else if (ax < -1.0e-4F) {
			tMin = Math.min(tMin, (-lim - cx) / ax);
		}
		if (az > 1.0e-4F) {
			tMin = Math.min(tMin, (limZ - cz) / az);
		} else if (az < -1.0e-4F) {
			tMin = Math.min(tMin, (-limZ - cz) / az);
		}
		for (int i = 1; i < MesaCli.N; i++) {
			if (!m.viva(i)) {
				continue;
			}
			float rx = m.dx[i] - cx;
			float rz = m.dz[i] - cz;
			float proy = rx * ax + rz * az;
			if (proy <= 0.0F) {
				continue;
			}
			float perp2 = rx * rx + rz * rz - proy * proy;
			float d2 = 4.0F * R * R - perp2;
			if (d2 < 0.0F) {
				continue;
			}
			float t = proy - (float) Math.sqrt(d2);
			if (t > 0.0F && t < tMin) {
				tMin = t;
				golpeada = i;
			}
		}
		MatrixStack.Entry p = ps.peek();
		VertexConsumer vc = buf.getBuffer(RenderLayer.getEntityCutoutNoCull(PoolGeometria.tex("perla")));
		int luz = LightmapTextureManager.MAX_LIGHT_COORDINATE;
		float y = (float) PoolMedidas.Y_PANO + R * 0.45F;
		float fx = cx + ax * tMin;
		float fz = cz + az * tMin;
		PoolGeometria.guiones(vc, p, cx + ax * R * 1.2F, cz + az * R * 1.2F, fx - ax * R, fz - az * R, y, 0.011F, luz, LINEA, 0.07F, 0.045F);
		PoolGeometria.aro(vc, p, fx, fz, R, y, 0.010F, luz, FANTASMA);
		if (golpeada >= 0) {
			float nx = m.dx[golpeada] - fx;
			float nz = m.dz[golpeada] - fz;
			float nl = (float) Math.sqrt(nx * nx + nz * nz);
			if (nl > 1.0e-5F) {
				nx /= nl;
				nz /= nl;
				float bx = m.dx[golpeada];
				float bz = m.dz[golpeada];
				PoolGeometria.guiones(vc, p, bx + nx * R, bz + nz * R, bx + nx * (R + 0.45F), bz + nz * (R + 0.45F), y, 0.009F, luz, LINEA, 0.05F, 0.04F);
				float dot = ax * nx + az * nz;
				float tx = ax - dot * nx;
				float tz = az - dot * nz;
				float tl = (float) Math.sqrt(tx * tx + tz * tz);
				if (tl > 0.05F) {
					tx /= tl;
					tz /= tl;
					PoolGeometria.guiones(vc, p, fx + tx * R, fz + tz * R, fx + tx * (R + 0.25F * tl), fz + tz * (R + 0.25F * tl), y, 0.009F, luz, LINEA, 0.05F, 0.04F);
				}
			}
		}
	}
}
