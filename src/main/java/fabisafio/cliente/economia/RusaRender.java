package fabisafio.cliente.economia;

import fabisafio.economia.mesa.JuegoMesa;
import fabisafio.economia.mesa.MesaBloque;
import fabisafio.economia.mesa.RusaBE;
import java.util.UUID;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * La escena de la mesa de ruleta rusa: el revólver sobre la mesa y, cuando alguien juega, él mismo con sus brazos:
 * toma el revólver, abre el tambor, toma una bala de la bandeja con la otra mano, la mete, cierra y gira el tambor;
 * después se lo lleva junto a la oreja, amartilla, aguanta y dispara. Todo sale de lo guardado en {@link RusaBE}
 * (quién, cuándo y si sale la bala), así que lo ven igual todos los que están cerca.
 * Al que juega se le dibuja en primera persona, pegado a su cámara (sus manos y el revólver delante de sus ojos);
 * a los demás, con un brazo desde el hombro del jugador. No hay ningún pitido: el disparo es solo estruendo,
 * humo y un fogonazo.
 */
public class RusaRender implements BlockEntityRenderer<RusaBE> {
	private static final Identifier BLANCO = Identifier.of("fabisafio", "textures/mesa_ruleta/blanco.png");
	/** La altura del fieltro de la mesa. */
	private static final double Y0 = 13.0 / 16.0;
	/** El revólver se dibuja un tercio más grande que uno de verdad para que se vea bien. */
	private static final float SC = 1.5F;
	private static final float PI = (float) Math.PI;
	private static final int[] ACERO = {44, 48, 56};
	private static final int[] ACERO_C = {58, 63, 74};
	private static final int[] PAVON = {26, 28, 34};
	private static final int[] LATON = {217, 169, 58};
	private static final int[] LATON_C = {244, 214, 120};
	private static final int[] PLOMO = {154, 154, 162};
	private static final int[] NEGRO = {10, 10, 13};
	private static final int[] NOGAL = {146, 98, 60};
	private static final int[] MORADO = {88, 50, 150};
	private static final int[] MADERA_OSC = {70, 42, 24};
	private static final int[] PIEL = {222, 170, 130};
	private static final int[] CAMISA = {46, 108, 210};
	private static final int[] FOGONAZO = {255, 214, 120};
	private static final int[] FOGONAZO_B = {255, 250, 220};

	/** La mesa de ruleta rusa que el jugador abrió por última vez (para dibujarle sus manos sin depender de qué se ve). */
	public static BlockPos mesaActual;
	/** Cuándo (ms) fue el último fogonazo en la pantalla del que disparó. */
	private static long destelloDesde;
	/** Cuándo (ms) se dibujó por última vez la escena en primera persona (la mano de siempre se esconde mientras tanto). */
	private static long ultimaPrimera;
	private static boolean manoOculta;

	public RusaRender(BlockEntityRendererFactory.Context ctx) {
	}

	@Override
	public boolean rendersOutsideBoundingBox(RusaBE be) {
		return true;
	}

	@Override
	public int getRenderDistance() {
		return 48;
	}

	private static float suave(float x) {
		float v = Math.max(0.0F, Math.min(1.0F, x));
		return v * v * (3.0F - 2.0F * v);
	}

	/** Cuánto avanzó entre a y b (0 antes de a, 1 después de b), suavizado. */
	private static float tramo(float t, float a, float b) {
		return suave((t - a) / (b - a));
	}

	private static Vec3d mix(Vec3d a, Vec3d b, double u) {
		return a.add(b.subtract(a).multiply(u));
	}

	private static Quaternionf base(Vec3d x, Vec3d y, Vec3d z) {
		org.joml.Matrix3f m = new org.joml.Matrix3f((float) x.x, (float) x.y, (float) x.z, (float) y.x, (float) y.y, (float) y.z, (float) z.x, (float) z.y, (float) z.z);
		return new Quaternionf().setFromUnnormalized(m);
	}

	private static Vec3d rota(Quaternionf q, double x, double y, double z) {
		Vector3f v = new Vector3f((float) x, (float) y, (float) z);
		q.transform(v);
		return new Vec3d(v.x, v.y, v.z);
	}

	// ---- manos de siempre y destello de la pantalla ----

	/** Si la mano de siempre se escondió para la escena y ya terminó, la devuelve. */
	public static void alTick(MinecraftClient mc) {
		if (manoOculta && System.currentTimeMillis() - ultimaPrimera > 250L) {
			mc.gameRenderer.setRenderHand(true);
			manoOculta = false;
		}
	}

	/** El destello del disparo: blanco un instante y rojo que se apaga. */
	public static void hud(DrawContext g) {
		long dt = System.currentTimeMillis() - destelloDesde;
		if (dt < 0L || dt > 1600L) {
			return;
		}
		int w = g.getScaledWindowWidth();
		int h = g.getScaledWindowHeight();
		if (dt < 120L) {
			g.fill(0, 0, w, h, ((int) (230 * (1.0 - dt / 120.0)) << 24) | 0xFFFFFF);
		}
		int a = (int) (110 * Math.max(0.0, 1.0 - dt / 1600.0));
		g.fill(0, 0, w, h, (a << 24) | 0xB00010);
	}

	// ---- el cálculo de la escena ----

	/** Todo lo que hay que dibujar en este cuadro. */
	private static final class Esc {
		int escena;
		Vec3d reposo;
		Vec3d f;
		Vec3d der;
		Vec3d izq;
		Vec3d o;
		Quaternionf q;
		float cuna;
		float tam;
		float martillo;
		float flash;
		boolean sinUna;
		Vec3d hombroD;
		Vec3d hombroI;
		Vec3d manoD;
		Vec3d manoI;
		boolean verIzq;
		Vec3d balaPos;
		Quaternionf balaQ;
		PlayerEntity jug;
		Vec3d izqRef;
		Vec3d izqRefD;
	}

	/** Calcula en qué punto de la secuencia está la mesa y dónde quedan el revólver y las manos. {@code cam} != null = primera persona del que juega. */
	private static Esc calcular(RusaBE be, World w, float parcial, Camera cam, MinecraftClient mc) {
		BlockState st = be.getCachedState();
		if (!(st.getBlock() instanceof MesaBloque mb) || mb.juego != JuegoMesa.RULETA_RUSA) {
			return null;
		}
		BlockPos bp = be.getPos();
		Direction u = MesaBloque.largo(st);
		Direction a = MesaBloque.ancho(st);
		double mesaY = bp.getY() + Y0;
		double minX = Double.MAX_VALUE;
		double maxX = -Double.MAX_VALUE;
		double minZ = Double.MAX_VALUE;
		double maxZ = -Double.MAX_VALUE;
		for (int i = 0; i < 2; i++) {
			for (int j = 0; j < 2; j++) {
				double cx = bp.getX() + u.getOffsetX() * i + a.getOffsetX() * j;
				double cz = bp.getZ() + u.getOffsetZ() * i + a.getOffsetZ() * j;
				minX = Math.min(minX, cx);
				maxX = Math.max(maxX, cx + 1.0);
				minZ = Math.min(minZ, cz);
				maxZ = Math.max(maxZ, cz + 1.0);
			}
		}
		Vec3d arriba = new Vec3d(0.0, 1.0, 0.0);
		Vec3d frente0 = new Vec3d(u.getOffsetX(), 0.0, u.getOffsetZ());
		// dónde queda el revólver sobre la mesa: del lado de quien jugó por última vez (o en el centro la primera vez)
		double rx = (minX + maxX) * 0.5;
		double rz = (minZ + maxZ) * 0.5;
		Vec3d frente = frente0;
		if (be.inicio > -50000L) {
			rx = Math.max(minX + 0.14, Math.min(maxX - 0.14, be.px));
			rz = Math.max(minZ + 0.14, Math.min(maxZ - 0.14, be.pz));
			Vec3d d = new Vec3d(rx - be.px, 0.0, rz - be.pz);
			if (d.lengthSquared() > 0.0004) {
				frente = d.normalize();
			}
		}
		Vec3d reposo = new Vec3d(rx, mesaY + 0.019, rz);

		float t = (float) ((w.getTime() - be.inicio) + parcial) / 20.0F;
		if (t < 0.0F && t > -3.0F) {
			t = 0.0F;
		}
		int modo = be.modo;
		boolean bang = be.bang;
		float durCarga = RusaBE.CARGA / 20.0F;
		float durDisparo = RusaBE.DISPARO / 20.0F;
		float durGuardar = RusaBE.GUARDAR / 20.0F;
		int escena;
		if (modo == RusaBE.CARGANDO) {
			escena = t < durCarga ? 1 : 2;
		} else if (modo == RusaBE.DISPARANDO) {
			escena = t < durDisparo ? 3 : (bang ? (t < durDisparo + durGuardar ? 4 : 0) : 2);
		} else if (modo == RusaBE.GUARDANDO) {
			escena = t < durGuardar ? 4 : 0;
		} else {
			escena = 0;
		}
		if (escena == 2 && t > 200.0F) {
			escena = 0;
		}
		PlayerEntity jug = null;
		if (escena != 0 && !be.jugador.isEmpty()) {
			try {
				jug = w.getPlayerByUuid(UUID.fromString(be.jugador));
			} catch (IllegalArgumentException ex) {
				jug = null;
			}
		}
		if (jug == null) {
			escena = 0;
		}
		boolean primera = cam != null && jug != null;

		Vec3d pie = jug == null ? reposo : jug.getLerpedPos(parcial);
		Vec3d f = frente;
		if (jug != null) {
			Vec3d d = new Vec3d(rx - pie.x, 0.0, rz - pie.z);
			f = d.lengthSquared() > 0.0004 ? d.normalize() : frente0;
		}
		Vec3d der = f.crossProduct(arriba);
		Vec3d izq = der.multiply(-1.0);

		// el marco de quien juega: sus ojos y hacia dónde mira (en primera persona, el de la cámara)
		Vec3d ojos = pie.add(0.0, 1.62, 0.0);
		Vec3d fh = f;
		Vec3d derC = der;
		Vec3d mira = f;
		Vec3d arribaC = arriba;
		if (primera) {
			ojos = cam.getPos();
			double yaw = Math.toRadians(cam.getYaw());
			double pit = Math.toRadians(cam.getPitch());
			fh = new Vec3d(-Math.sin(yaw), 0.0, Math.cos(yaw));
			derC = fh.crossProduct(arriba);
			mira = new Vec3d(-Math.sin(yaw) * Math.cos(pit), -Math.sin(pit), Math.cos(yaw) * Math.cos(pit));
			arribaC = derC.crossProduct(mira);
		}
		Vec3d izqC = derC.multiply(-1.0);

		Vec3d oReposo = reposo;
		Quaternionf qReposo = base(f, izq, arriba);
		Vec3d oPecho;
		Quaternionf qPecho;
		if (primera) {
			// delante de los ojos, un poco abajo y a la derecha, con la parte de atrás del tambor mirando al jugador
			double cp = Math.cos(0.30);
			double sp = Math.sin(0.30);
			oPecho = ojos.add(mira.multiply(0.50)).add(derC.multiply(0.05)).add(arribaC.multiply(-0.17));
			qPecho = base(mira.multiply(cp).add(arribaC.multiply(sp)), mira.multiply(-sp).add(arribaC.multiply(cp)), derC);
		} else {
			double cp = Math.cos(0.95);
			double sp = Math.sin(0.95);
			oPecho = pie.add(0.0, 1.12, 0.0).add(f.multiply(0.42)).add(der.multiply(0.14));
			qPecho = base(f.multiply(cp).add(arriba.multiply(sp)), f.multiply(-sp).add(arriba.multiply(cp)), der);
		}
		Vec3d oOreja = primera
			? ojos.add(derC.multiply(0.50)).add(fh.multiply(0.18)).add(0.0, -0.05, 0.0)
			: ojos.add(der.multiply(0.61)).add(0.0, -0.02, 0.0);
		Quaternionf qOreja = base(derC.multiply(-1.0), arriba, primera ? fh : f);

		Esc r = new Esc();
		r.escena = escena;
		r.reposo = reposo;
		r.f = f;
		r.der = der;
		r.izq = izq;
		r.jug = jug;
		Vec3d o = oReposo;
		Quaternionf q = qReposo;
		float cuna = 0.0F;
		float tam = be.vis * PI / 3.0F;
		float martillo = 0.0F;
		float flash = 0.0F;
		float kick = 0.0F;
		boolean sinUna = false;
		boolean verIzq = false;
		Vec3d izqMano = null;
		Vec3d balaPos = null;
		Quaternionf balaQ = null;
		boolean suena = false;

		switch (escena) {
			case 1 -> {
				suena = true;
				float s = tramo(t, 0.0F, 1.2F);
				o = mix(oReposo, oPecho, s).add(0.0, Math.sin(s * PI) * 0.10, 0.0);
				q = new Quaternionf(qReposo).slerp(qPecho, s);
				cuna = -1.5F * tramo(t, 1.4F, 2.0F) + 1.5F * tramo(t, 5.0F, 5.5F);
				float giro = tramo(t, 5.6F, 7.6F);
				float e = 1.0F - (1.0F - giro) * (1.0F - giro) * (1.0F - giro);
				tam = e * (PI * 10.0F + be.vis * PI / 3.0F);
				// la bandeja: a la izquierda del jugador; se toma la bala que queda más a su izquierda
				Vec3d bandeja = reposo.add(izq.multiply(0.26)).add(f.multiply(0.02));
				Vec3d primeraBala = bandeja.add(der.multiply(-2.5 * 0.045)).add(0.0, 0.034 + 0.0165 - 0.019, 0.0);
				Vec3d manoReposo = primera
					? ojos.add(izqC.multiply(0.30)).add(arribaC.multiply(-0.62)).add(mira.multiply(0.10))
					: pie.add(0.0, 0.80, 0.0).add(izq.multiply(0.34)).add(f.multiply(0.10));
				Vec3d atras = puntoRevolver(o, q, cuna, -0.085, 0.0165, 0.0);
				Vec3d adentro = puntoRevolver(o, q, cuna, -0.004, 0.0165, 0.0);
				Quaternionf giroBala = new Quaternionf(q).rotateZ(-PI * 0.5F);
				// la punta de los dedos queda justo en la bala (el brazo se acomoda detrás)
				Vec3d sobreBala = Vec3d.ZERO;
				Vec3d barridoAbajo = puntoRevolver(o, q, 0.0F, 0.002, -0.035, -0.05);
				Vec3d barridoArriba = puntoRevolver(o, q, 0.0F, 0.002, 0.035, -0.05);
				if (t < 1.6F) {
					izqMano = manoReposo;
				} else if (t < 2.5F) {
					izqMano = mix(manoReposo, primeraBala.add(sobreBala), tramo(t, 1.6F, 2.5F));
				} else if (t < 3.8F) {
					float p = tramo(t, 2.5F, 3.8F);
					Vec3d pos = mix(primeraBala, atras, p).add(0.0, Math.sin(p * PI) * 0.07, 0.0);
					izqMano = pos.add(sobreBala);
					balaPos = pos;
					balaQ = new Quaternionf().slerp(giroBala, p);
					sinUna = true;
				} else if (t < 4.4F) {
					float p = tramo(t, 3.8F, 4.4F);
					Vec3d pos = mix(atras, adentro, p);
					izqMano = pos.add(sobreBala);
					balaPos = pos;
					balaQ = giroBala;
					sinUna = true;
				} else if (t < 5.0F) {
					izqMano = mix(adentro.add(sobreBala), barridoAbajo, tramo(t, 4.4F, 5.0F));
					sinUna = true;
				} else if (t < 5.5F) {
					izqMano = barridoAbajo;
					sinUna = true;
				} else if (t < 5.9F) {
					// el golpe de la mano que hace girar el tambor
					izqMano = mix(barridoAbajo, barridoArriba, tramo(t, 5.5F, 5.9F));
					sinUna = true;
				} else if (t < 6.6F) {
					izqMano = mix(barridoArriba, manoReposo, tramo(t, 5.9F, 6.6F));
					sinUna = true;
				} else {
					sinUna = true;
				}
				verIzq = izqMano != null && t >= 1.5F && t < 6.6F;
			}
			case 2 -> {
				o = oPecho;
				q = qPecho;
				tam = (be.vis + (modo == RusaBE.DISPARANDO ? be.k + 1 : be.k)) * PI / 3.0F;
				sinUna = true;
			}
			case 3 -> {
				suena = true;
				float s = tramo(t, 0.0F, 1.2F);
				o = mix(oPecho, oOreja, s).add(0.0, Math.sin(s * PI) * 0.08, 0.0);
				q = new Quaternionf(qPecho).slerp(qOreja, s);
				float amartilla = tramo(t, 1.2F, 1.7F);
				martillo = 0.8F * amartilla;
				tam = (be.vis + be.k + amartilla) * PI / 3.0F;
				if (t >= 2.8F) {
					martillo = 0.0F;
				}
				if (t >= 1.7F && t < 2.8F) {
					float p = (t - 1.7F) / 1.1F;
					float amp = 0.0035F * p;
					o = o.add(Math.sin(t * 70.0F) * amp, Math.cos(t * 63.0F) * amp, Math.sin(t * 57.0F) * amp);
				}
				if (t >= 2.8F) {
					if (bang) {
						kick = 1.0F - tramo(t, 2.8F, 3.5F);
						flash = t < 2.92F ? 1.0F - (t - 2.8F) / 0.12F : 0.0F;
					} else {
						float s2 = tramo(t, 2.9F, durDisparo);
						o = mix(oOreja, oPecho, s2).add(0.0, Math.sin(s2 * PI) * 0.06, 0.0);
						q = new Quaternionf(qOreja).slerp(qPecho, s2);
					}
				}
				if (kick > 0.0F) {
					o = o.add(arriba.multiply(0.10 * kick)).add(derC.multiply(0.04 * kick));
					q = new Quaternionf(q).rotateZ(0.7F * kick);
				}
				sinUna = true;
			}
			case 4 -> {
				Vec3d desde = oPecho;
				Quaternionf qd = qPecho;
				float t4 = t;
				if (modo == RusaBE.DISPARANDO) {
					t4 = t - durDisparo;
					desde = oOreja;
					qd = qOreja;
				}
				float s = tramo(t4, 0.0F, durGuardar);
				o = mix(desde, oReposo, s).add(0.0, Math.sin(s * PI) * 0.10, 0.0);
				q = new Quaternionf(qd).slerp(qReposo, s);
				tam = (be.vis + (modo == RusaBE.DISPARANDO ? be.k + 1 : be.k)) * PI / 3.0F;
				sinUna = true;
			}
			default -> {
			}
		}

		r.o = o;
		r.q = q;
		r.cuna = cuna;
		r.tam = tam;
		r.martillo = martillo;
		r.flash = flash;
		r.sinUna = sinUna;
		r.balaPos = balaPos;
		r.balaQ = balaQ;
		r.verIzq = verIzq;
		r.manoI = izqMano;
		r.hombroD = primera ? ojos.add(derC.multiply(0.31)).add(0.0, -0.26, 0.0).add(fh.multiply(-0.02)) : pie.add(0.0, 1.38, 0.0).add(der.multiply(0.31));
		r.hombroI = primera ? ojos.add(izqC.multiply(0.31)).add(0.0, -0.26, 0.0).add(fh.multiply(-0.02)) : pie.add(0.0, 1.38, 0.0).add(izq.multiply(0.31));
		r.manoD = o.add(rota(q, -0.075, -0.05, 0.0));
		r.izqRef = primera ? izqC : izq;
		r.izqRefD = primera ? derC : der;
		if (suena) {
			sonidos(be, w, escena, t, o, q, tam, bang, jug, mc);
		}
		return r;
	}

	// ---- dibujo ----

	@Override
	public void render(RusaBE be, float parcial, MatrixStack ps, VertexConsumerProvider buf, int luz, int overlay) {
		World w = be.getWorld();
		if (w == null) {
			return;
		}
		MinecraftClient mc = MinecraftClient.getInstance();
		Esc e = calcular(be, w, parcial, null, mc);
		if (e == null) {
			return;
		}
		BlockPos bp = be.getPos();
		// el que juega, mirando en primera persona, se ve a sí mismo en su propio cuadro de dibujo del mundo
		boolean propio = e.escena != 0 && e.jug != null && mc.player != null && e.jug.getUuid().equals(mc.player.getUuid()) && mc.options.getPerspective().isFirstPerson();
		ps.push();
		ps.translate(-bp.getX(), -bp.getY(), -bp.getZ());
		VertexConsumer vc = buf.getBuffer(RenderLayer.getEntityCutoutNoCull(BLANCO));
		bandeja(vc, ps, e.reposo, e.f, e.der, e.izq, luz, e.sinUna ? 5 : 6);
		if (!propio) {
			jugador(vc, buf, ps, e, luz);
		}
		ps.pop();
	}

	/** El que juega, en primera persona: el revólver y sus manos pegados a su cámara. */
	public static void alDibujarMundo(WorldRenderContext ctx) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null || mc.player == null || mesaActual == null || !mc.options.getPerspective().isFirstPerson()) {
			return;
		}
		if (!(mc.world.getBlockEntity(mesaActual) instanceof RusaBE be) || !be.jugador.equals(mc.player.getUuidAsString())) {
			return;
		}
		Camera cam = ctx.camera();
		Esc e = calcular(be, mc.world, ctx.tickCounter().getTickDelta(false), cam, mc);
		if (e == null || e.escena == 0) {
			return;
		}
		ultimaPrimera = System.currentTimeMillis();
		if (!manoOculta) {
			mc.gameRenderer.setRenderHand(false);
			manoOculta = true;
		}
		Vec3d c = cam.getPos();
		MatrixStack ps = new MatrixStack();
		ps.multiply(RotationAxis.POSITIVE_X.rotationDegrees(cam.getPitch()));
		ps.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(cam.getYaw() + 180.0F));
		ps.translate(-c.x, -c.y, -c.z);
		VertexConsumerProvider.Immediate im = mc.getBufferBuilders().getEntityVertexConsumers();
		RenderLayer capa = RenderLayer.getEntityCutoutNoCull(BLANCO);
		VertexConsumer vc = im.getBuffer(capa);
		int luz = WorldRenderer.getLightmapCoordinates(mc.world, BlockPos.ofFloored(c));
		jugador(vc, im, ps, e, luz);
		im.draw();
	}

	/** El revólver, la bala en la mano, los brazos del propio jugador (con su piel) y el fogonazo de este cuadro, con el origen del mundo ya puesto. */
	private static void jugador(VertexConsumer vc, VertexConsumerProvider cons, MatrixStack ps, Esc e, int luz) {
		if (e.balaPos != null && e.balaQ != null) {
			pieza(vc, ps, e.balaPos, e.balaQ, luz, () -> bala(vc, ps, luz));
		}
		final float fc = e.cuna;
		final float ft = e.tam;
		final float fm = e.martillo;
		pieza(vc, ps, e.o, e.q, luz, () -> {
			ps.scale(SC, SC, SC);
			ps.translate(0.064F, 0.062F, 0.0F);
			revolver(vc, ps.peek(), luz, fc, ft, fm);
		});
		if (e.flash > 0.0F) {
			Vec3d boca = puntoRevolver(e.o, e.q, 0.0F, 0.215, 0.0175, 0.0);
			float r = 0.05F + 0.07F * (1.0F - e.flash);
			cuboMundo(vc, ps, boca, r * 1.6F, luz, FOGONAZO);
			cuboMundo(vc, ps, boca, r * 0.9F, luz, FOGONAZO_B);
			cuboMundo(vc, ps, boca.add(rota(e.q, 0.06, 0.0, 0.0)), r * 0.6F, luz, FOGONAZO);
		}
		if (e.escena != 0 && e.jug instanceof AbstractClientPlayerEntity ap) {
			brazoJugador(cons, ps, ap, true, e.manoD, e.hombroD, e.izqRef, luz);
			if (e.verIzq && e.manoI != null) {
				brazoJugador(cons, ps, ap, false, e.manoI, e.hombroI, e.izqRef, luz);
			}
		}
	}

	/**
	 * El brazo del propio jugador (su piel y su manga, el mismo modelo que se ve en primera persona), recto, con la punta de
	 * los dedos en {@code punta} y saliendo desde el lado de su hombro.
	 */
	private static void brazoJugador(VertexConsumerProvider cons, MatrixStack ps, AbstractClientPlayerEntity ap, boolean derecho, Vec3d punta, Vec3d hombro, Vec3d izq, int luz) {
		Vec3d d = punta.subtract(hombro);
		if (d.lengthSquared() < 1.0e-6) {
			return;
		}
		Vec3d dir = d.normalize();
		// el puño queda un poco antes de la punta para que lo que se sostiene asome entre los dedos
		Vec3d fin = punta.subtract(dir.multiply(derecho ? 0.0 : 0.05));
		Vec3d lado = izq.subtract(dir.multiply(izq.dotProduct(dir)));
		if (lado.lengthSquared() < 1.0e-4) {
			lado = new Vec3d(1.0, 0.0, 0.0);
		}
		lado = lado.normalize();
		Vec3d z = lado.crossProduct(dir);
		Quaternionf q = base(lado, dir, z);
		EntityRenderer<?> er = MinecraftClient.getInstance().getEntityRenderDispatcher().getRenderer(ap);
		if (!(er instanceof PlayerEntityRenderer pr)) {
			return;
		}
		// en el modelo el brazo cuelga hacia +y desde el hombro: su extremo (la mano) está en (±0,375; 0,75; 0)
		ps.push();
		ps.translate(fin.x, fin.y, fin.z);
		ps.multiply(q);
		ps.translate(derecho ? 0.375 : -0.375, -0.75, 0.0);
		if (derecho) {
			pr.renderRightArm(ps, cons, luz, ap);
		} else {
			pr.renderLeftArm(ps, cons, luz, ap);
		}
		ps.pop();
	}

	/** Un punto del revólver (en sus medidas de dibujo) llevado al mundo; con el tambor abierto, las piezas del tambor giran con él. */
	private static Vec3d puntoRevolver(Vec3d o, Quaternionf q, float cuna, double x, double y, double z) {
		// el tambor cuelga de una bisagra bajo el armazón (y = -0,034) y se abre hacia la izquierda
		double py = y + 0.034;
		double ry = py * Math.cos(cuna) - z * Math.sin(cuna);
		double rz = py * Math.sin(cuna) + z * Math.cos(cuna);
		double lx = x;
		double ly = ry - 0.034;
		double lz = rz;
		return o.add(rota(q, lx * SC, ly * SC, lz * SC));
	}

	// ---- sonidos y efectos ----

	private static void toca(World w, Vec3d p, SoundEvent s, float vol, float tono) {
		w.playSound(p.x, p.y, p.z, s, SoundCategory.BLOCKS, vol, tono, false);
	}

	private static void sonidos(RusaBE be, World w, int escena, float t, Vec3d o, Quaternionf q, float tam, boolean bang, PlayerEntity jug, MinecraftClient mc) {
		if (t > (escena == 1 ? 12.0F : 6.0F)) {
			return;
		}
		float[] cues = escena == 1
			? new float[] {0.9F, 1.4F, 2.5F, 4.3F, 5.5F}
			: new float[] {1.25F, 1.8F, 1.95F, 2.3F, 2.45F, 2.8F};
		while (be.sonido < cues.length && t >= cues[be.sonido]) {
			int i = be.sonido++;
			if (t - cues[i] > 1.0F) {
				continue;
			}
			if (escena == 1) {
				switch (i) {
					case 0 -> toca(w, o, SoundEvents.BLOCK_CHAIN_PLACE, 0.7F, 1.4F);
					case 1 -> toca(w, o, SoundEvents.BLOCK_IRON_TRAPDOOR_OPEN, 0.5F, 1.7F);
					case 2 -> toca(w, o, SoundEvents.ENTITY_ITEM_PICKUP, 0.4F, 1.6F);
					case 3 -> toca(w, o, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.6F, 1.8F);
					default -> toca(w, o, SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE, 0.6F, 1.9F);
				}
			} else {
				switch (i) {
					case 0 -> {
						toca(w, o, SoundEvents.BLOCK_LEVER_CLICK, 0.8F, 1.1F);
						toca(w, o, SoundEvents.BLOCK_CHAIN_PLACE, 0.5F, 1.8F);
					}
					case 1, 2, 3, 4 -> toca(w, o, SoundEvents.BLOCK_NOTE_BLOCK_BASEDRUM.value(), 0.9F, 0.55F);
					default -> disparo(w, o, q, bang, jug, mc);
				}
			}
		}
		// los clics del tambor al girar
		if (escena == 1 && t >= 5.6F && t < 7.7F) {
			int c = (int) Math.floor(tam / (PI / 3.0F));
			if (c != be.ultimoClic) {
				be.ultimoClic = c;
				toca(w, o, SoundEvents.BLOCK_NOTE_BLOCK_HAT.value(), 0.45F, 1.8F);
			}
		}
	}

	private static void disparo(World w, Vec3d o, Quaternionf q, boolean bang, PlayerEntity jug, MinecraftClient mc) {
		if (!bang) {
			// el martillo cae sobre la recámara vacía
			toca(w, o, SoundEvents.BLOCK_LEVER_CLICK, 1.0F, 1.9F);
			toca(w, o, SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE, 0.5F, 2.0F);
			return;
		}
		Vec3d boca = puntoRevolver(o, q, 0.0F, 0.215, 0.0175, 0.0);
		toca(w, boca, SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, 1.0F, 0.7F);
		toca(w, boca, SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 0.8F, 0.6F);
		for (int i = 0; i < 10; i++) {
			double vx = (Math.random() - 0.5) * 0.04;
			double vy = 0.01 + Math.random() * 0.04;
			double vz = (Math.random() - 0.5) * 0.04;
			w.addParticle(i < 7 ? ParticleTypes.SMOKE : ParticleTypes.FLAME, boca.x, boca.y, boca.z, vx, vy, vz);
		}
		w.addParticle(ParticleTypes.LARGE_SMOKE, boca.x, boca.y, boca.z, 0.0, 0.03, 0.0);
		if (mc.player != null && jug != null && jug.getUuid().equals(mc.player.getUuid())) {
			destelloDesde = System.currentTimeMillis();
			fabisafio.cliente.Sacudida.golpe(2.6F);
		}
	}

	// ---- piezas ----

	/** Dibuja algo colocado en el mundo (posición y giro). */
	private static void pieza(VertexConsumer vc, MatrixStack ps, Vec3d pos, Quaternionf q, int luz, Runnable dibujo) {
		ps.push();
		ps.translate(pos.x, pos.y, pos.z);
		ps.multiply(q);
		dibujo.run();
		ps.pop();
	}

	/** La bandeja con las balas paradas (las que quedan). */
	private static void bandeja(VertexConsumer vc, MatrixStack ps, Vec3d reposo, Vec3d f, Vec3d der, Vec3d izq, int luz, int cuantas) {
		Vec3d c = reposo.add(izq.multiply(0.26)).add(f.multiply(0.02)).add(0.0, 0.017 - 0.019, 0.0);
		Quaternionf giro = new Quaternionf().rotationY((float) Math.atan2(-f.z, f.x));
		pieza(vc, ps, c, giro, luz, () -> caja(vc, ps.peek(), 0.0F, 0.0F, 0.0F, 0.045F, 0.017F, 0.15F, luz, MADERA_OSC));
		for (int i = 0; i < 6; i++) {
			if (i >= 6 - cuantas) {
				Vec3d p = c.add(0.0, 0.017 + 0.0165, 0.0).add(der.multiply((i - 2.5) * 0.045));
				pieza(vc, ps, p, new Quaternionf(), luz, () -> bala(vc, ps, luz));
			}
		}
	}

	/** Una bala parada (latón, culote y punta de plomo), a escala del revólver. */
	private static void bala(VertexConsumer vc, MatrixStack ps, int luz) {
		ps.push();
		ps.scale(SC, SC, SC);
		MatrixStack.Entry e = ps.peek();
		cilY(vc, e, -0.011F, 0.011F, 0.0046F, 8, luz, LATON);
		cilY(vc, e, -0.0125F, -0.0105F, 0.0053F, 8, luz, LATON_C);
		cilY(vc, e, 0.011F, 0.0165F, 0.0040F, 8, luz, PLOMO);
		ps.pop();
	}

	private static void cuboMundo(VertexConsumer vc, MatrixStack ps, Vec3d c, float m, int luz, int[] col) {
		pieza(vc, ps, c, new Quaternionf(), luz, () -> caja(vc, ps.peek(), 0.0F, 0.0F, 0.0F, m, m, m, luz, col));
	}

	/** El revólver entero, con el origen en el agarre y la boca del cañón hacia +x. */
	private static void revolver(VertexConsumer vc, MatrixStack.Entry e, int luz, float cuna, float tam, float martillo) {
		// el armazón con la ventana del tambor
		caja(vc, e, -0.0525F, 0.005F, 0.0F, 0.0255F, 0.035F, 0.0105F, luz, ACERO);
		caja(vc, e, 0.0105F, 0.036F, 0.0F, 0.0375F, 0.005F, 0.0105F, luz, ACERO);
		caja(vc, e, 0.0395F, 0.0025F, 0.0F, 0.0085F, 0.0385F, 0.0105F, luz, ACERO);
		caja(vc, e, 0.002F, -0.0355F, 0.0F, 0.029F, 0.0045F, 0.0105F, luz, ACERO);
		prisma(vc, e, new float[][] {{0.006F, -0.039F}, {-0.012F, -0.062F}, {-0.030F, -0.068F}, {-0.052F, -0.064F}, {-0.062F, -0.040F}}, -0.0035F, 0.0035F, luz, ACERO_C);
		// la culata de nogal con su medallón
		prisma(vc, e, new float[][] {{-0.042F, -0.040F}, {-0.074F, -0.022F}, {-0.088F, -0.068F}, {-0.098F, -0.112F}, {-0.068F, -0.124F}, {-0.048F, -0.066F}}, -0.013F, 0.013F, luz, NOGAL);
		caja(vc, e, -0.076F, -0.119F, 0.0F, 0.007F, 0.005F, 0.0135F, luz, ACERO_C);
		for (int s = -1; s <= 1; s += 2) {
			caja(vc, e, -0.070F, -0.070F, s * 0.0138F, 0.0085F, 0.0085F, 0.0008F, luz, LATON);
			caja(vc, e, -0.070F, -0.070F, s * 0.0144F, 0.0050F, 0.0050F, 0.0008F, luz, MORADO);
			caja(vc, e, -0.046F, 0.012F, s * 0.0108F, 0.004F, 0.004F, 0.0006F, luz, LATON);
		}
		// el cañón, la varilla, la mira y la boca
		cilX(vc, e, 0.048F, 0.207F, 0.0092F, 0.0078F, 8, 0.0175F, 0.0F, luz, PAVON);
		caja(vc, e, 0.1265F, 0.0285F, 0.0F, 0.08F, 0.00175F, 0.0035F, luz, ACERO_C);
		cilX(vc, e, 0.051F, 0.146F, 0.0055F, 0.0055F, 10, 0.0035F, 0.0F, luz, ACERO_C);
		cilX(vc, e, 0.143F, 0.150F, 0.0072F, 0.0072F, 10, 0.0035F, 0.0F, luz, PAVON);
		cilX(vc, e, 0.204F, 0.210F, 0.0098F, 0.0098F, 8, 0.0175F, 0.0F, luz, ACERO_C);
		caja(vc, e, 0.2F, 0.034F, 0.0F, 0.002F, 0.0045F, 0.00125F, luz, PAVON);
		caja(vc, e, -0.066F, 0.049F, 0.0F, 0.006F, 0.0035F, 0.0014F, luz, PAVON);
		// el martillo (gira sobre su eje al amartillar)
		MatrixStack.Entry m = e;
		org.joml.Matrix4f pos = new org.joml.Matrix4f(m.getPositionMatrix());
		org.joml.Matrix3f nor = new org.joml.Matrix3f(m.getNormalMatrix());
		pos.translate(-0.074F, 0.02F, 0.0F).rotateZ(martillo);
		nor.rotateZ(martillo);
		prisma(vc, new MatrixEntry(pos, nor), new float[][] {{0.0F, 0.0F}, {-0.006F, 0.004F}, {-0.017F, 0.016F}, {-0.023F, 0.020F}, {-0.020F, 0.027F}, {-0.010F, 0.026F}, {-0.002F, 0.016F}, {0.003F, 0.008F}}, -0.004F, 0.004F, luz, ACERO_C);
		// el tambor, colgado de su bisagra: se abre hacia la izquierda (-z)
		org.joml.Matrix4f pt = new org.joml.Matrix4f(e.getPositionMatrix());
		org.joml.Matrix3f nt = new org.joml.Matrix3f(e.getNormalMatrix());
		pt.translate(0.0F, -0.034F, 0.0F).rotateX(cuna).translate(0.0F, 0.034F, 0.0F);
		nt.rotateX(cuna);
		caja(new MatrixEntry(pt, nt), vc, 0.002F, -0.034F, 0.0F, 0.0225F, 0.002F, 0.004F, luz, ACERO_C);
		pt.rotateX(tam);
		nt.rotateX(tam);
		MatrixEntry te = new MatrixEntry(pt, nt);
		cilX(vc, te, -0.021F, 0.025F, 0.0275F, 0.0275F, 18, 0.0F, 0.0F, luz, ACERO_C);
		cilX(vc, te, -0.0225F, -0.0185F, 0.0282F, 0.0282F, 18, 0.0F, 0.0F, luz, ACERO);
		cilX(vc, te, 0.0205F, 0.0245F, 0.0282F, 0.0282F, 18, 0.0F, 0.0F, luz, ACERO);
		for (int i = 0; i < 6; i++) {
			double an = i * Math.PI / 3.0;
			float cy = (float) (0.0165 * Math.cos(an));
			float cz = (float) (0.0165 * Math.sin(an));
			discoX(vc, te, 0.0258F, cy, cz, 0.0058F, 6, 1.0F, luz, NEGRO);
			discoX(vc, te, -0.0233F, cy, cz, 0.0058F, 6, -1.0F, luz, NEGRO);
		}
	}

	// ---- geometría ----

	/** Posición y normales ya compuestas (para dibujar piezas que giran sobre su propio eje). */
	private record MatrixEntry(org.joml.Matrix4f pos, org.joml.Matrix3f nor) {
	}

	private static void v(VertexConsumer vc, Object en, float x, float y, float z, float nx, float ny, float nz, int luz, int[] c) {
		if (en instanceof MatrixStack.Entry e) {
			vc.vertex(e, x, y, z).color(c[0], c[1], c[2], 255).texture(0.5F, 0.5F).overlay(OverlayTexture.DEFAULT_UV).light(luz).normal(e, nx, ny, nz);
		} else {
			MatrixEntry m = (MatrixEntry) en;
			org.joml.Vector3f p = m.pos().transformPosition(x, y, z, new org.joml.Vector3f());
			org.joml.Vector3f n = m.nor().transform(nx, ny, nz, new org.joml.Vector3f());
			vc.vertex(p.x, p.y, p.z).color(c[0], c[1], c[2], 255).texture(0.5F, 0.5F).overlay(OverlayTexture.DEFAULT_UV).light(luz).normal(n.x, n.y, n.z);
		}
	}

	private static void cuad(VertexConsumer vc, Object e, float[] a, float[] b, float[] c, float[] d, float nx, float ny, float nz, int luz, int[] col) {
		v(vc, e, a[0], a[1], a[2], nx, ny, nz, luz, col);
		v(vc, e, b[0], b[1], b[2], nx, ny, nz, luz, col);
		v(vc, e, c[0], c[1], c[2], nx, ny, nz, luz, col);
		v(vc, e, d[0], d[1], d[2], nx, ny, nz, luz, col);
	}

	private static void caja(VertexConsumer vc, Object e, float cx, float cy, float cz, float hx, float hy, float hz, int luz, int[] col) {
		float x0 = cx - hx;
		float x1 = cx + hx;
		float y0 = cy - hy;
		float y1 = cy + hy;
		float z0 = cz - hz;
		float z1 = cz + hz;
		cuad(vc, e, new float[] {x0, y1, z0}, new float[] {x1, y1, z0}, new float[] {x1, y1, z1}, new float[] {x0, y1, z1}, 0.0F, 1.0F, 0.0F, luz, col);
		cuad(vc, e, new float[] {x0, y0, z1}, new float[] {x1, y0, z1}, new float[] {x1, y0, z0}, new float[] {x0, y0, z0}, 0.0F, -1.0F, 0.0F, luz, col);
		cuad(vc, e, new float[] {x0, y0, z0}, new float[] {x1, y0, z0}, new float[] {x1, y1, z0}, new float[] {x0, y1, z0}, 0.0F, 0.0F, -1.0F, luz, col);
		cuad(vc, e, new float[] {x1, y0, z1}, new float[] {x0, y0, z1}, new float[] {x0, y1, z1}, new float[] {x1, y1, z1}, 0.0F, 0.0F, 1.0F, luz, col);
		cuad(vc, e, new float[] {x0, y0, z1}, new float[] {x0, y0, z0}, new float[] {x0, y1, z0}, new float[] {x0, y1, z1}, -1.0F, 0.0F, 0.0F, luz, col);
		cuad(vc, e, new float[] {x1, y0, z0}, new float[] {x1, y0, z1}, new float[] {x1, y1, z1}, new float[] {x1, y1, z0}, 1.0F, 0.0F, 0.0F, luz, col);
	}

	private static void caja(MatrixEntry e, VertexConsumer vc, float cx, float cy, float cz, float hx, float hy, float hz, int luz, int[] col) {
		caja(vc, e, cx, cy, cz, hx, hy, hz, luz, col);
	}

	/** Un polígono convexo (en el plano x-y) con grosor en z. */
	private static void prisma(VertexConsumer vc, Object e, float[][] poly, float z0, float z1, int luz, int[] col) {
		int n = poly.length;
		float area = 0.0F;
		for (int i = 0; i < n; i++) {
			float[] a = poly[i];
			float[] b = poly[(i + 1) % n];
			area += a[0] * b[1] - b[0] * a[1];
		}
		float[][] p = new float[n][];
		for (int i = 0; i < n; i++) {
			p[i] = area >= 0.0F ? poly[i] : poly[n - 1 - i];
		}
		for (int s = 0; s < 2; s++) {
			float z = s == 0 ? z1 : z0;
			float nz = s == 0 ? 1.0F : -1.0F;
			for (int i = 1; i < n - 1; i += 2) {
				float[] a = p[0];
				float[] b = p[i];
				float[] c = p[i + 1];
				float[] d = p[Math.min(i + 2, n - 1)];
				cuad(vc, e, new float[] {a[0], a[1], z}, new float[] {b[0], b[1], z}, new float[] {c[0], c[1], z}, new float[] {d[0], d[1], z}, 0.0F, 0.0F, nz, luz, col);
			}
		}
		for (int i = 0; i < n; i++) {
			float[] a = p[i];
			float[] b = p[(i + 1) % n];
			float dx = b[0] - a[0];
			float dy = b[1] - a[1];
			float l = (float) Math.sqrt(dx * dx + dy * dy);
			if (l < 1.0e-6F) {
				continue;
			}
			cuad(vc, e, new float[] {a[0], a[1], z0}, new float[] {b[0], b[1], z0}, new float[] {b[0], b[1], z1}, new float[] {a[0], a[1], z1}, dy / l, -dx / l, 0.0F, luz, col);
		}
	}

	/** Un cilindro (o cono cortado) a lo largo de x. */
	private static void cilX(VertexConsumer vc, Object e, float x0, float x1, float r0, float r1, int seg, float cy, float cz, int luz, int[] col) {
		for (int i = 0; i < seg; i++) {
			double a0 = Math.PI * 2.0 * i / seg;
			double a1 = Math.PI * 2.0 * (i + 1) / seg;
			float c0 = (float) Math.cos(a0);
			float s0 = (float) Math.sin(a0);
			float c1 = (float) Math.cos(a1);
			float s1 = (float) Math.sin(a1);
			float nm = (float) Math.cos((a0 + a1) / 2.0);
			float ns = (float) Math.sin((a0 + a1) / 2.0);
			cuad(vc, e, new float[] {x0, cy + r0 * c0, cz + r0 * s0}, new float[] {x1, cy + r1 * c0, cz + r1 * s0}, new float[] {x1, cy + r1 * c1, cz + r1 * s1},
				new float[] {x0, cy + r0 * c1, cz + r0 * s1}, 0.0F, nm, ns, luz, col);
		}
		tapa(vc, e, x0, cy, cz, r0, seg, -1.0F, luz, col);
		tapa(vc, e, x1, cy, cz, r1, seg, 1.0F, luz, col);
	}

	private static void tapa(VertexConsumer vc, Object e, float x, float cy, float cz, float r, int seg, float nx, int luz, int[] col) {
		for (int i = 0; i < seg; i += 2) {
			float[][] p = new float[3][];
			for (int k = 0; k < 3; k++) {
				double a = Math.PI * 2.0 * (i + k) / seg;
				p[k] = new float[] {x, cy + r * (float) Math.cos(a), cz + r * (float) Math.sin(a)};
			}
			cuad(vc, e, new float[] {x, cy, cz}, p[0], p[1], p[2], nx, 0.0F, 0.0F, luz, col);
		}
	}

	private static void discoX(VertexConsumer vc, Object e, float x, float cy, float cz, float r, int seg, float nx, int luz, int[] col) {
		tapa(vc, e, x, cy, cz, r, seg, nx, luz, col);
	}

	/** Un cilindro a lo largo de y (las balas paradas). */
	private static void cilY(VertexConsumer vc, Object e, float y0, float y1, float r, int seg, int luz, int[] col) {
		for (int i = 0; i < seg; i++) {
			double a0 = Math.PI * 2.0 * i / seg;
			double a1 = Math.PI * 2.0 * (i + 1) / seg;
			float c0 = r * (float) Math.cos(a0);
			float s0 = r * (float) Math.sin(a0);
			float c1 = r * (float) Math.cos(a1);
			float s1 = r * (float) Math.sin(a1);
			float nx = (float) Math.cos((a0 + a1) / 2.0);
			float nz = (float) Math.sin((a0 + a1) / 2.0);
			cuad(vc, e, new float[] {c0, y0, s0}, new float[] {c0, y1, s0}, new float[] {c1, y1, s1}, new float[] {c1, y0, s1}, nx, 0.0F, nz, luz, col);
		}
		for (int s = 0; s < 2; s++) {
			float y = s == 0 ? y1 : y0;
			float ny = s == 0 ? 1.0F : -1.0F;
			for (int i = 0; i < seg; i += 2) {
				float[][] p = new float[3][];
				for (int k = 0; k < 3; k++) {
					double a = Math.PI * 2.0 * (i + k) / seg;
					p[k] = new float[] {r * (float) Math.cos(a), y, r * (float) Math.sin(a)};
				}
				cuad(vc, e, new float[] {0.0F, y, 0.0F}, p[0], p[1], p[2], 0.0F, ny, 0.0F, luz, col);
			}
		}
	}
}
