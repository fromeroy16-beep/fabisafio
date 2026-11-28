package fabisafio.cliente.cine;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.GlUniform;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gl.VertexBuffer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.BufferAllocator;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

/**
 * Reproduce una cinemática del Momento Peñis grabada del visor: la escena 3D (Peña y Peñis ya vienen modelados dentro de
 * la grabación) se dibuja en un framebuffer propio con las mismas luces que three.js, y encima/debajo van las capas 2D
 * del visor. Todo en un cuadro 16:9 que cubre la pantalla; los bordes se desvanecen para que el juego se siga viendo.
 */
public final class Cine {
	private static final int ANCHO = 480;
	private static final int ALTO = 270;
	private static final int GL_TEXTURE_2D = 3553;
	private static final int WRAP_S = 10242;
	private static final int WRAP_T = 10243;
	private static final int[] WRAP = {10497, 33071, 33648};
	/** La escena del centro (Peña y Peñis): casi opaca, para que se vean bien. */
	private static final float OPACIDAD = 0.9F;
	/** La misma escena, muy difuminada, estirada a toda la pantalla por detrás: el juego se sigue viendo a través. */
	private static final float OPACIDAD_FONDO = 0.5F;
	/** Velo rojo de toda la pantalla (más fuerte en los bordes). */
	private static final float VELO_ROJO = 0.5F;
	/** Ancho del recuadro de la escena respecto a la pantalla (solo el centro). */
	private static final float ANCHO_PANTALLA = 0.5F;
	/** Alto máximo del recuadro respecto a la pantalla. */
	private static final float ALTO_MAX = 0.6F;

	private static ShaderProgram sh3d;
	private static ShaderProgram shCapa;

	private static String pedido;
	private static volatile DatosCine datos;
	private static volatile String idDatos;
	/** La animación de muerte se queda leída (es pequeña): sale al instante. */
	private static volatile DatosCine muerteDatos;
	private static long inicio = -1L;
	private static Gpu gpu;

	private Cine() {
	}

	public static void shader3d(ShaderProgram s) {
		sh3d = s;
	}

	public static void shaderCapa(ShaderProgram s) {
		shCapa = s;
	}

	/** Lee la cinemática en otro hilo para que esté lista cuando toque. */
	public static synchronized void precargar(String id) {
		if (id == null || id.isEmpty() || id.equals(pedido)) {
			return;
		}
		pedido = id;
		if ("muerte".equals(id) && muerteDatos != null) {
			datos = muerteDatos;
			idDatos = id;
			return;
		}
		if (!id.equals(idDatos)) {
			datos = null;
			idDatos = null;
		}
		cargar(id);
	}

	/** Lee la animación de muerte y la guarda (sin mostrarla). */
	public static void cachear(String id) {
		if (muerteDatos == null) {
			cargar(id);
		}
	}

	private static void cargar(String id) {
		Thread h = new Thread(() -> {
			try (InputStream in = Cine.class.getResourceAsStream("/assets/fabisafio/cine/" + id + ".bin")) {
				if (in == null) {
					return;
				}
				DatosCine d = DatosCine.leer(in);
				synchronized (Cine.class) {
					if ("muerte".equals(id)) {
						muerteDatos = d;
					}
					if (id.equals(pedido)) {
						datos = d;
						idDatos = id;
					}
				}
			} catch (IOException | RuntimeException e) {
				System.err.println("[Fabisafío] no se pudo leer la cinemática " + id + ": " + e);
			}
		}, "Fabisafio-cine");
		h.setDaemon(true);
		// prioridad baja: que leerla no le quite tiempo al juego (ni al sonido) mientras gira la ruleta
		h.setPriority(Thread.MIN_PRIORITY);
		h.start();
	}

	/** Empieza (o programa) la cinemática: {@code inicioNanos} es el momento de su primer cuadro en System.nanoTime(). */
	public static void empezar(String id, long inicioNanos) {
		precargar(id);
		inicio = inicioNanos;
	}

	public static boolean esMuerte() {
		return "muerte".equals(pedido);
	}

	/** Borde de abajo del recuadro, en coordenadas del HUD (para poner el mensaje justo debajo). */
	public static float bordeAbajo(float w, float h) {
		float bw = w * ANCHO_PANTALLA;
		float bh = bw * 9.0F / 16.0F;
		if (bh > h * ALTO_MAX) {
			bh = h * ALTO_MAX;
		}
		return (h + bh) * 0.5F;
	}

	public static boolean activa() {
		return inicio >= 0L;
	}

	/** True mientras la cinemática se está viendo (ya empezó y no terminó). */
	public static boolean enPantalla() {
		DatosCine d = datos;
		if (inicio < 0L || d == null) {
			return false;
		}
		double t = (System.nanoTime() - inicio) / 1.0E9;
		return t >= 0.0 && t < d.fin;
	}

	public static synchronized void parar() {
		inicio = -1L;
		pedido = null;
		datos = null;
		idDatos = null;
		if (gpu != null) {
			gpu.cerrar();
			gpu = null;
		}
	}

	public static void dibujar(DrawContext ctx) {
		if (inicio < 0L) {
			return;
		}
		DatosCine d = datos;
		double t = (System.nanoTime() - inicio) / 1.0E9;
		if (d == null || t < 0.0 || sh3d == null || shCapa == null) {
			return;
		}
		if (t >= d.fin) {
			parar();
			return;
		}
		// lo que el HUD tenga pendiente se dibuja antes, para que quede debajo de la cinemática
		ctx.draw();
		if (gpu == null || gpu.d != d) {
			if (gpu != null) {
				gpu.cerrar();
			}
			gpu = new Gpu(d);
		}
		if (!dibujarSeguro(t)) {
			parar();
		}
	}

	/** Solo para la prueba automática (CI): dibuja la cinemática {@code d} en el segundo {@code t}. */
	static boolean probar(DatosCine d, double t) {
		if (sh3d == null || shCapa == null) {
			return false;
		}
		if (gpu == null || gpu.d != d) {
			if (gpu != null) {
				gpu.cerrar();
			}
			gpu = new Gpu(d);
		}
		return dibujarSeguro(t);
	}

	private static boolean dibujarSeguro(double t) {
		try {
			gpu.dibujar(t);
			return true;
		} catch (RuntimeException e) {
			fabisafio.Fabisafio.LOG.error("[cine] error dibujando {} en {} s", idDatos, t, e);
			// dejar el juego como estaba: su framebuffer y el estado de dibujo
			MinecraftClient.getInstance().getFramebuffer().beginWrite(true);
			GL11.glFrontFace(GL11.GL_CCW);
			GL11.glCullFace(GL11.GL_BACK);
			RenderSystem.colorMask(true, true, true, true);
			RenderSystem.defaultBlendFunc();
			RenderSystem.disableBlend();
			RenderSystem.depthMask(true);
			RenderSystem.enableDepthTest();
			RenderSystem.depthFunc(515);
			RenderSystem.enableCull();
			return false;
		}
	}

	// ------------------------------------------------------------------------------------------------------------

	private static final class Gpu {
		final DatosCine d;
		final NativeImageBackedTexture[] tex;
		final int[] texUso;
		final VertexBuffer[] geoVbo;
		final boolean[] geoVacia;
		final LinkedHashMap<Long, VertexBuffer> mezclas = new LinkedHashMap<>(64, 0.75F, true);
		final NativeImageBackedTexture[] capas = new NativeImageBackedTexture[3];
		final boolean[] capaVacia = {true, true, true};
		final boolean[] capaSucia = new boolean[3];
		NativeImageBackedTexture[] degr;
		NativeImageBackedTexture blanco;
		Framebuffer fbo;
		Framebuffer comp;
		/** Copias cada vez más pequeñas de la escena: así sale el difuminado casi gratis. */
		final Framebuffer[] borr = new Framebuffer[3];
		VertexBuffer quad;
		BufferAllocator alloc = new BufferAllocator(1 << 16);
		int aplicado = -1;
		int cuadroUso;
		final Matrix4f m4 = new Matrix4f();
		final Matrix4f m4b = new Matrix4f();
		final float[] f4 = new float[4];

		Gpu(DatosCine d) {
			this.d = d;
			this.tex = new NativeImageBackedTexture[d.tex.length];
			this.texUso = new int[d.tex.length];
			this.geoVbo = new VertexBuffer[d.geo.length];
			this.geoVacia = new boolean[d.geo.length];
		}

		void cerrar() {
			for (int i = 0; i < tex.length; i++) {
				if (tex[i] != null) {
					tex[i].close();
					tex[i] = null;
				}
			}
			for (int i = 0; i < geoVbo.length; i++) {
				if (geoVbo[i] != null) {
					geoVbo[i].close();
					geoVbo[i] = null;
				}
			}
			for (VertexBuffer v : mezclas.values()) {
				if (v != null) {
					v.close();
				}
			}
			mezclas.clear();
			for (int i = 0; i < 3; i++) {
				if (capas[i] != null) {
					capas[i].close();
					capas[i] = null;
				}
			}
			if (degr != null) {
				for (NativeImageBackedTexture g : degr) {
					g.close();
				}
				degr = null;
			}
			if (blanco != null) {
				blanco.close();
				blanco = null;
			}
			if (fbo != null) {
				fbo.delete();
				fbo = null;
			}
			if (comp != null) {
				comp.delete();
				comp = null;
			}
			for (int i = 0; i < borr.length; i++) {
				if (borr[i] != null) {
					borr[i].delete();
					borr[i] = null;
				}
			}
			if (quad != null) {
				quad.close();
				quad = null;
			}
			if (alloc != null) {
				alloc.close();
				alloc = null;
			}
		}

		// ---------------- texturas ----------------

		NativeImageBackedTexture nueva(NativeImage img, boolean suave, int ws, int wt) {
			NativeImageBackedTexture t = new NativeImageBackedTexture(img);
			subir(t, suave, ws, wt);
			return t;
		}

		void subir(NativeImageBackedTexture t, boolean suave, int ws, int wt) {
			NativeImage img = t.getImage();
			GlStateManager._bindTexture(t.getGlId());
			img.upload(0, 0, 0, 0, 0, img.getWidth(), img.getHeight(), suave, false, false, false);
			GlStateManager._texParameter(GL_TEXTURE_2D, WRAP_S, WRAP[Math.max(0, Math.min(2, ws))]);
			GlStateManager._texParameter(GL_TEXTURE_2D, WRAP_T, WRAP[Math.max(0, Math.min(2, wt))]);
		}

		static NativeImage png(byte[] b) {
			try {
				return NativeImage.read(NativeImage.Format.RGBA, new ByteArrayInputStream(b));
			} catch (IOException e) {
				throw new IllegalStateException(e);
			}
		}

		int textura(int i) {
			if (i < 0 || i >= tex.length) {
				return blanco().getGlId();
			}
			texUso[i] = cuadroUso;
			if (tex[i] == null) {
				DatosCine.Tex t = d.tex[i];
				tex[i] = nueva(png(t.png()), !t.cerca(), t.wrapS(), t.wrapT());
			}
			return tex[i].getGlId();
		}

		NativeImageBackedTexture blanco() {
			if (blanco == null) {
				NativeImage img = new NativeImage(NativeImage.Format.RGBA, 1, 1, false);
				img.setColor(0, 0, -1);
				blanco = nueva(img, false, 1, 1);
			}
			return blanco;
		}

		/** Las texturas que cambian (la tele) se sueltan si llevan 2 s sin usarse. */
		void limpiarTexturas() {
			for (int i = 0; i < tex.length; i++) {
				if (tex[i] != null && cuadroUso - texUso[i] > 60) {
					tex[i].close();
					tex[i] = null;
				}
			}
		}

		// ---------------- geometría ----------------

		VertexBuffer geometria(int g, int inst, boolean colVert) {
			if (inst < 0 && !colVert) {
				if (geoVbo[g] == null && !geoVacia[g]) {
					geoVbo[g] = construir(d.geo[g], null, false);
					geoVacia[g] = geoVbo[g] == null;
				}
				return geoVbo[g];
			}
			long clave = ((long) g << 33) | ((long) (inst + 1) << 1) | (colVert ? 1L : 0L);
			if (mezclas.containsKey(clave)) {
				return mezclas.get(clave);
			}
			VertexBuffer v = construir(d.geo[g], inst >= 0 ? d.inst[inst] : null, colVert);
			mezclas.put(clave, v);
			if (mezclas.size() > 48) {
				Iterator<Map.Entry<Long, VertexBuffer>> it = mezclas.entrySet().iterator();
				Map.Entry<Long, VertexBuffer> viejo = it.next();
				if (viejo.getValue() != null) {
					viejo.getValue().close();
				}
				it.remove();
			}
			return v;
		}

		VertexBuffer construir(DatosCine.Geo g, DatosCine.Inst in, boolean colVert) {
			boolean lineas = esLineas(g);
			VertexFormat.DrawMode modo = lineas ? VertexFormat.DrawMode.DEBUG_LINES : VertexFormat.DrawMode.TRIANGLES;
			int por = lineas ? 2 : 3;
			int total = g.idx().length > 0 ? g.idx().length : g.nv();
			int desde = Math.max(0, g.desde());
			int hasta = g.cuantos() < 0 ? total : Math.min(total, desde + g.cuantos());
			desde -= desde % por;
			hasta -= (hasta - desde) % por;
			alloc.clear();
			BufferBuilder b = new BufferBuilder(alloc, modo, VertexFormats.POSITION_TEXTURE_COLOR_NORMAL);
			int veces = in == null ? 1 : in.n();
			Matrix4f mi = new Matrix4f();
			Matrix3f ni = new Matrix3f();
			Vector3f p = new Vector3f();
			Vector3f n = new Vector3f();
			for (int k = 0; k < veces; k++) {
				float cr = 1.0F, cg = 1.0F, cb = 1.0F;
				if (in != null) {
					mi.set(in.m(), k * 16);
					mi.normal(ni);
					if (in.col() != null) {
						cr = in.col()[k * 3];
						cg = in.col()[k * 3 + 1];
						cb = in.col()[k * 3 + 2];
					}
				}
				for (int q = desde; q < hasta; q++) {
					int v = g.idx().length > 0 ? g.idx()[q] : q;
					p.set(g.pos()[v * 3], g.pos()[v * 3 + 1], g.pos()[v * 3 + 2]);
					if (g.nor() != null) {
						n.set(g.nor()[v * 3], g.nor()[v * 3 + 1], g.nor()[v * 3 + 2]);
					} else {
						n.set(0.0F, 0.0F, 1.0F);
					}
					if (in != null) {
						mi.transformPosition(p);
						ni.transform(n);
						n.normalize();
					}
					float u = 0.0F, w = 0.0F;
					if (g.uv() != null) {
						u = g.uv()[v * 2];
						w = g.uv()[v * 2 + 1];
					}
					float r = cr, gg = cg, bb = cb;
					if (colVert && g.col() != null) {
						r *= g.col()[v * 3];
						gg *= g.col()[v * 3 + 1];
						bb *= g.col()[v * 3 + 2];
					}
					b.vertex(p.x, p.y, p.z).texture(u, w).color(clamp(r), clamp(gg), clamp(bb), 1.0F).normal(n.x, n.y, n.z);
				}
			}
			BuiltBuffer hecho = b.endNullable();
			if (hecho == null) {
				// sin triángulos (p. ej. una grieta que todavía no crece): no se dibuja nada
				return null;
			}
			VertexBuffer vb = new VertexBuffer(VertexBuffer.Usage.STATIC);
			vb.bind();
			vb.upload(hecho);
			VertexBuffer.unbind();
			return vb;
		}

		boolean esLineas(DatosCine.Geo g) {
			for (DatosCine.Cuadro c : d.cuadros) {
				if (c.render() != null) {
					for (DatosCine.Obj o : c.render().objs()) {
						if (o.tipo() == 2 && d.geo[o.geo()] == g) {
							return true;
						}
					}
				}
			}
			return false;
		}

		static float clamp(float v) {
			return Math.max(0.0F, Math.min(1.0F, v));
		}

		// ---------------- capas 2D ----------------

		void aplicarCapas(int hasta) {
			if (hasta < aplicado) {
				aplicado = -1;
				for (int k = 0; k < 3; k++) {
					limpiar(k);
				}
			}
			for (int f = aplicado + 1; f <= hasta; f++) {
				DatosCine.Cuadro c = d.cuadros[f];
				for (int k = 0; k < 3; k++) {
					int op = c.ops()[k];
					if (op == 1 || op == 2) {
						limpiar(k);
					}
					if (op == 2 || op == 3) {
						NativeImage dst = capa(k).getImage();
						for (int ix : c.parches()[k]) {
							DatosCine.Img im = d.img[ix];
							try (NativeImage src = png(im.png())) {
								int w = Math.min(src.getWidth(), ANCHO - im.x());
								int h = Math.min(src.getHeight(), ALTO - im.y());
								if (w > 0 && h > 0) {
									src.copyRect(dst, 0, 0, im.x(), im.y(), w, h, false, false);
								}
							}
						}
						capaVacia[k] = false;
						capaSucia[k] = true;
					}
				}
			}
			aplicado = hasta;
			for (int k = 0; k < 3; k++) {
				if (capaSucia[k] && capas[k] != null) {
					subir(capas[k], k == 1, 1, 1);
					capaSucia[k] = false;
				}
			}
		}

		NativeImageBackedTexture capa(int k) {
			if (capas[k] == null) {
				capas[k] = nueva(new NativeImage(NativeImage.Format.RGBA, ANCHO, ALTO, true), k == 1, 1, 1);
			}
			return capas[k];
		}

		void limpiar(int k) {
			if (!capaVacia[k] && capas[k] != null) {
				capas[k].getImage().fillRect(0, 0, ANCHO, ALTO, 0);
				capaSucia[k] = true;
			}
			capaVacia[k] = true;
		}

		// ---------------- cuadro ----------------

		void dibujar(double t) {
			MinecraftClient mc = MinecraftClient.getInstance();
			int sw = mc.getWindow().getFramebufferWidth();
			int shh = mc.getWindow().getFramebufferHeight();
			if (sw <= 0 || shh <= 0) {
				return;
			}
			double ff = t * d.fps;
			int f = Math.max(0, Math.min(d.n - 1, (int) Math.floor(ff)));
			int f2 = Math.min(d.n - 1, f + 1);
			float a = (float) Math.max(0.0, Math.min(1.0, ff - f));
			DatosCine.Cuadro c = d.cuadros[f];
			DatosCine.Cuadro c2 = d.cuadros[f2];
			cuadroUso = f;
			if (f % 30 == 0) {
				limpiarTexturas();
			}
			aplicarCapas(f);

			float esc = lerp(c.escala(), c2.escala(), a);
			float capaOp = lerp(c.capaOp(), c2.capaOp(), a);
			float lienzoOp = lerp(c.lienzoOp(), c2.lienzoOp(), a);
			float bw = sw * ANCHO_PANTALLA;
			float bh = bw * 9.0F / 16.0F;
			if (bh > shh * ALTO_MAX) {
				bh = shh * ALTO_MAX;
				bw = bh * 16.0F / 9.0F;
			}
			if (esMuerte()) {
				// la muerte viene grabada alejada (Peñis ya va pequeño en el centro): ocupa toda la pantalla, así los rayos
				// y efectos llegan hasta los bordes y no se ve ningún marco
				bw = Math.max(sw, shh * 16.0F / 9.0F);
				bh = bw * 9.0F / 16.0F;
			}
			float rw = bw * esc;
			float rh = bh * esc;
			float rx = (sw - rw) * 0.5F;
			float ry = (shh - rh) * 0.5F;
			// dentro de la imagen aparte no hay máscara: se aplica al final, al ponerla en el centro
			float mascTodo = 0.0F;
			float masc3d = 0.0F;

			// la escena 3D va primero, a su framebuffer
			boolean hay3d = c.render() != null && lienzoOp * capaOp > 0.001F;
			if (hay3d) {
				render3d(c, c2.render() != null ? c2 : c, a, bw, bh);
			}
			// todas las capas se juntan primero en una imagen aparte; después va entera, translúcida, sobre el juego
			if (comp == null) {
				comp = new SimpleFramebuffer(sw, shh, false, MinecraftClient.IS_SYSTEM_MAC);
			} else if (comp.textureWidth != sw || comp.textureHeight != shh) {
				comp.resize(sw, shh, MinecraftClient.IS_SYSTEM_MAC);
			}
			comp.setTexFilter(GL11.GL_LINEAR);
			comp.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
			comp.clear(MinecraftClient.IS_SYSTEM_MAC);
			comp.beginWrite(true);

			Matrix4f orto = new Matrix4f().setOrtho(0.0F, sw, shh, 0.0F, -1.0F, 1.0F);
			// el cuadro en píxeles de pantalla para la máscara (gl_FragCoord tiene el origen abajo)
			float[] rect = {rx, shh - ry - rh, rw, rh};
			RenderSystem.disableDepthTest();
			RenderSystem.depthMask(false);
			RenderSystem.disableCull();
			RenderSystem.enableBlend();

			if (c.fondo() >= 0.0F && d.degradados.length == 2) {
				NativeImageBackedTexture[] g = degradados();
				float mezcla = c2.fondo() >= 0.0F ? lerp(c.fondo(), c2.fondo(), a) : c.fondo();
				normal();
				capa(orto, rect, 2, mascTodo, mezcla, 0.0F, g[0].getGlId(), g[1].getGlId(), rx, ry, rw, rh, 0, 0, 1, 1, 1, 1, 1, capaOp);
			}
			// brillo: mezcla "pantalla"
			if (!capaVacia[1]) {
				pantalla();
				capa(orto, rect, 5, mascTodo, 0.0F, 0.0F, capas[1].getGlId(), 0, rx, ry, rw, rh, 0, 0, 1, 1, 1, 1, 1, capaOp);
			}
			extras(c, 1, orto, rect, mascTodo, capaOp, rx, ry, rw, rh, true);
			if (!capaVacia[0]) {
				normal();
				capa(orto, rect, 0, mascTodo, 0.0F, 0.0F, capas[0].getGlId(), 0, rx, ry, rw, rh, 0, 0, 1, 1, 1, 1, 1, capaOp);
			}
			extras(c, 0, orto, rect, mascTodo, capaOp, rx, ry, rw, rh, false);
			if (hay3d) {
				RenderSystem.blendFuncSeparate(1, 771, 1, 771);
				capa(orto, rect, 1, masc3d, 0.0F, 0.0F, fbo.getColorAttachment(), 0, rx, ry, rw, rh, 0, 1, 1, 0, 1, 1, 1,
					lienzoOp * capaOp);
			}
			if (!capaVacia[2]) {
				normal();
				capa(orto, rect, 0, mascTodo, 0.0F, 0.0F, capas[2].getGlId(), 0, rx, ry, rw, rh, 0, 0, 1, 1, 1, 1, 1, capaOp);
			}
			extras(c, 2, orto, rect, mascTodo, capaOp, rx, ry, rw, rh, false);

			// el recuadro dentro de la imagen aparte (las texturas de framebuffer tienen el origen abajo)
			float u0 = rx / sw, u1 = (rx + rw) / sw;
			float vArr = 1.0F - ry / shh, vAba = 1.0F - (ry + rh) / shh;
			// la animación de muerte va nítida y opaca: sin fondo difuminado, sin velo y sin bordes desvanecidos
			boolean nitida = esMuerte();
			int borroso = nitida ? 0 : difuminar(comp.getColorAttachment(), u0, vArr, u1, vAba, rw, rh);

			mc.getFramebuffer().beginWrite(true);
			// 1) velo rojo en toda la pantalla, más fuerte hacia los bordes
			float[] pantallaRect = {0.0F, 0.0F, sw, shh};
			RenderSystem.blendFuncSeparate(770, 771, 0, 1);
			if (!nitida) {
				capa(orto, pantallaRect, 7, 0.0F, 0.0F, 0.0F, blanco().getGlId(), 0, 0, 0, sw, shh, 0, 0, 1, 1, 0.6F, 0.03F, 0.06F,
					VELO_ROJO * capaOp);
			}
			// 2) la escena difuminada estirada a toda la pantalla
			float cw = Math.max(sw, shh * 16.0F / 9.0F) * 1.08F;
			float ch = cw * 9.0F / 16.0F;
			RenderSystem.blendFuncSeparate(1, 771, 0, 1);
			if (borroso != 0) {
				capa(orto, pantallaRect, 6, 0.0F, 0.0F, 0.0F, borroso, 0, (sw - cw) * 0.5F, (shh - ch) * 0.5F, cw, ch, 0, 1, 1, 0, 1, 1, 1,
					OPACIDAD_FONDO);
			}
			// 3) la escena nítida en el centro, con los bordes suaves
			capa(orto, rect, 1, nitida ? 0.0F : 1.0F, 0.0F, 0.0F, comp.getColorAttachment(), 0, rx, ry, rw, rh, u0, vArr, u1, vAba, 1, 1,
				1, nitida ? 1.0F : OPACIDAD);

			RenderSystem.defaultBlendFunc();
			RenderSystem.disableBlend();
			RenderSystem.depthMask(true);
			RenderSystem.enableDepthTest();
			RenderSystem.enableCull();
			RenderSystem.setShaderTexture(0, 0);
			RenderSystem.setShaderTexture(1, 0);
		}

		/** Tintes de pantalla completa y destellos de una capa. */
		void extras(DatosCine.Cuadro c, int k, Matrix4f orto, float[] rect, float masc, float capaOp, float rx, float ry, float rw,
			float rh, boolean brillo) {
			for (int argb : c.tintes()[k]) {
				float al = ((argb >>> 24) & 255) / 255.0F;
				float r = ((argb >> 16) & 255) / 255.0F, g = ((argb >> 8) & 255) / 255.0F, b = (argb & 255) / 255.0F;
				if (brillo) {
					pantalla();
				} else {
					normal();
				}
				capa(orto, rect, 4, masc, 0.0F, brillo ? 1.36F : 0.0F, blanco().getGlId(), 0, rx, ry, rw, rh, 0, 0, 1, 1, r, g, b,
					al * capaOp);
			}
			float sx = rw / ANCHO, sy = rh / ALTO;
			for (DatosCine.Destello de : c.destellos()) {
				if (de.capa() != k) {
					continue;
				}
				if (brillo) {
					pantalla();
				} else if (de.aditivo()) {
					RenderSystem.blendFuncSeparate(770, 1, 0, 1);
				} else {
					normal();
				}
				int rgb = de.rgb();
				float r = ((rgb >> 16) & 255) / 255.0F, g = ((rgb >> 8) & 255) / 255.0F, b = (rgb & 255) / 255.0F;
				float x = rx + de.x() * sx, y = ry + de.y() * sy, rr = de.r();
				capa(orto, rect, 3, masc, 0.0F, brillo ? 1.36F : 0.0F, blanco().getGlId(), 0, x - rr * sx, y - rr * sy, 2 * rr * sx,
					2 * rr * sy, 0, 0, 1, 1, r, g, b, de.a() * de.alfaGlobal() * capaOp);
			}
		}

		static void normal() {
			RenderSystem.blendFuncSeparate(770, 771, 1, 771);
		}

		static void pantalla() {
			RenderSystem.blendFuncSeparate(1, 769, 0, 1);
		}

		NativeImageBackedTexture[] degradados() {
			if (degr == null) {
				degr = new NativeImageBackedTexture[] {nueva(png(d.degradados[0]), true, 1, 1), nueva(png(d.degradados[1]), true, 1, 1)};
			}
			return degr;
		}

		/** Reduce el recuadro de la escena a 1/2, 1/4 y 1/8 con un filtro suave; devuelve la textura más pequeña (0 si no hay). */
		int difuminar(int fuente, float u0, float v0, float u1, float v1, float rw, float rh) {
			float[] nada = {0.0F, 0.0F, 1.0F, 1.0F};
			int tex = fuente;
			float a0 = u0, b0 = v0, a1 = u1, b1 = v1;
			for (int i = 0; i < borr.length; i++) {
				int w = Math.max(4, Math.round(rw / (2 << i)));
				int h = Math.max(4, Math.round(rh / (2 << i)));
				if (borr[i] == null) {
					borr[i] = new SimpleFramebuffer(w, h, false, MinecraftClient.IS_SYSTEM_MAC);
				} else if (borr[i].textureWidth != w || borr[i].textureHeight != h) {
					borr[i].resize(w, h, MinecraftClient.IS_SYSTEM_MAC);
				}
				borr[i].setTexFilter(GL11.GL_LINEAR);
				borr[i].setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
				borr[i].clear(MinecraftClient.IS_SYSTEM_MAC);
				borr[i].beginWrite(true);
				RenderSystem.blendFuncSeparate(1, 771, 1, 771);
				capa(new Matrix4f().setOrtho(0.0F, w, h, 0.0F, -1.0F, 1.0F), nada, 6, 0.0F, 0.0F, 0.0F, tex, 0, 0, 0, w, h, a0, b0, a1, b1,
					1, 1, 1, 1);
				tex = borr[i].getColorAttachment();
				a0 = 0.0F;
				b0 = 1.0F;
				a1 = 1.0F;
				b1 = 0.0F;
			}
			return tex;
		}

		void capa(Matrix4f orto, float[] rect, int modo, float masc, float mezcla, float extra, int t0, int t1, float x, float y, float w,
			float h, float u0, float v0, float u1, float v1, float r, float g, float b, float al) {
			if (al <= 0.0F) {
				return;
			}
			ShaderProgram sh = shCapa;
			fijar(sh, "Modo", modo, masc, mezcla, extra);
			fijar(sh, "Rect", rect[0], rect[1], rect[2], rect[3]);
			RenderSystem.setShaderTexture(0, t0);
			RenderSystem.setShaderTexture(1, t1 != 0 ? t1 : t0);
			alloc.clear();
			BufferBuilder bb = new BufferBuilder(alloc, VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
			bb.vertex(x, y + h, 0.0F).texture(u0, v1).color(r, g, b, al);
			bb.vertex(x + w, y + h, 0.0F).texture(u1, v1).color(r, g, b, al);
			bb.vertex(x + w, y, 0.0F).texture(u1, v0).color(r, g, b, al);
			bb.vertex(x, y, 0.0F).texture(u0, v0).color(r, g, b, al);
			if (quad == null) {
				quad = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
			}
			quad.bind();
			quad.upload(bb.end());
			quad.draw(new Matrix4f(), orto, sh);
			VertexBuffer.unbind();
		}

		// ---------------- 3D ----------------

		void render3d(DatosCine.Cuadro c, DatosCine.Cuadro c2, float a, float bw, float bh) {
			float ss = bw <= 1366 ? 2.0F : bw <= 2048 ? 1.5F : 1.0F;
			int fw = Math.min(4096, Math.round(bw * ss));
			int fh = Math.min(4096, Math.round(bh * ss));
			if (fbo == null) {
				fbo = new SimpleFramebuffer(fw, fh, true, MinecraftClient.IS_SYSTEM_MAC);
				fbo.setTexFilter(GL11.GL_LINEAR);
			} else if (fbo.textureWidth != fw || fbo.textureHeight != fh) {
				fbo.resize(fw, fh, MinecraftClient.IS_SYSTEM_MAC);
				fbo.setTexFilter(GL11.GL_LINEAR);
			}
			RenderSystem.depthMask(true);
			RenderSystem.colorMask(true, true, true, true);
			fbo.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
			fbo.clear(MinecraftClient.IS_SYSTEM_MAC);
			fbo.beginWrite(true);

			DatosCine.Render r = c.render();
			DatosCine.Render r2 = c2.render();
			Matrix4f vista = new Matrix4f().set(lerp(r.vista(), r2.vista(), a));
			Matrix4f proy = new Matrix4f().set(lerp(r.proy(), r2.proy(), a));
			ShaderProgram sh = sh3d;
			luces(sh, r, r2, a);

			HashMap<Integer, DatosCine.Obj> siguientes = new HashMap<>();
			for (DatosCine.Obj o : r2.objs()) {
				siguientes.put(o.id(), o);
			}
			float[] m = new float[12];
			for (DatosCine.Obj o : r.objs()) {
				if (o.mat() < 0 || o.mat() >= d.mat.length || o.geo() < 0 || o.geo() >= d.geo.length) {
					continue;
				}
				DatosCine.Obj o2 = siguientes.get(o.id());
				for (int i = 0; i < 12; i++) {
					m[i] = o2 == null || o2 == o ? o.m()[i] : o.m()[i] + (o2.m()[i] - o.m()[i]) * a;
				}
				// fila mayor 3x4 -> columna mayor 4x4
				Matrix4f modelo = m4.set(m[0], m[4], m[8], 0.0F, m[1], m[5], m[9], 0.0F, m[2], m[6], m[10], 0.0F, m[3], m[7], m[11], 1.0F);
				DatosCine.Mat mt = d.mat[o.mat()];
				VertexBuffer vb = geometria(o.geo(), o.tipo() == 1 ? o.inst() : -1, mt.colVert());
				if (vb == null) {
					continue;
				}
				material(sh, mt, modelo);
				boolean espejo = modelo.determinant3x3() < 0.0F;
				GL11.glFrontFace(espejo ? GL11.GL_CW : GL11.GL_CCW);
				if (mt.transp() && mt.lado() == 2) {
					lado(1);
					dibujarVb(vb, vista, proy, sh);
					lado(0);
					dibujarVb(vb, vista, proy, sh);
				} else {
					lado(mt.lado());
					dibujarVb(vb, vista, proy, sh);
				}
			}
			GL11.glFrontFace(GL11.GL_CCW);
			GL11.glCullFace(GL11.GL_BACK);
			RenderSystem.enableCull();
			RenderSystem.colorMask(true, true, true, true);
			RenderSystem.depthMask(true);
			RenderSystem.enableDepthTest();
			RenderSystem.depthFunc(515);
			RenderSystem.defaultBlendFunc();
			RenderSystem.disableBlend();
		}

		static void dibujarVb(VertexBuffer vb, Matrix4f vista, Matrix4f proy, ShaderProgram sh) {
			vb.bind();
			vb.draw(vista, proy, sh);
			VertexBuffer.unbind();
		}

		static void lado(int l) {
			if (l == 2) {
				RenderSystem.disableCull();
			} else {
				RenderSystem.enableCull();
				GL11.glCullFace(l == 1 ? GL11.GL_FRONT : GL11.GL_BACK);
			}
		}

		void material(ShaderProgram sh, DatosCine.Mat mt, Matrix4f modelo) {
			GlUniform u = sh.getUniform("Modelo");
			if (u != null) {
				u.set(modelo);
			}
			fijar(sh, "Mat0", mt.r(), mt.g(), mt.b(), mt.op());
			fijar(sh, "Mat1", mt.er(), mt.eg(), mt.eb(), mt.alphaTest());
			boolean hayMapa = mt.mapa() >= 0 && mt.mapa() < d.tex.length;
			boolean hayEmis = mt.mapaEmis() >= 0 && mt.mapaEmis() < d.tex.length;
			fijar(sh, "Mat2", mt.tipo(), mt.lado(), hayMapa ? 1 : 0, hayEmis ? 1 : 0);
			fijar(sh, "Mat3", hayMapa && d.tex[mt.mapa()].srgb() ? 1 : 0, hayMapa && d.tex[mt.mapa()].voltear() ? 1 : 0,
				hayEmis && d.tex[mt.mapaEmis()].srgb() ? 1 : 0, hayEmis && d.tex[mt.mapaEmis()].voltear() ? 1 : 0);
			float[] uv = mt.uv(), eu = mt.euv();
			fijar(sh, "Uv0", uv[0], uv[1], uv[2], uv[3]);
			fijar(sh, "Uv1", uv[4], uv[5], 0, 0);
			fijar(sh, "Ue0", eu[0], eu[1], eu[2], eu[3]);
			fijar(sh, "Ue1", eu[4], eu[5], 0, 0);
			float[] cl = mt.corte();
			if (cl != null) {
				fijar(sh, "Clip", cl[0], cl[1], cl[2], cl[3]);
			} else {
				fijar(sh, "Clip", 0, 0, 0, 0);
			}
			RenderSystem.setShaderTexture(0, hayMapa ? textura(mt.mapa()) : blanco().getGlId());
			RenderSystem.setShaderTexture(1, hayEmis ? textura(mt.mapaEmis()) : blanco().getGlId());
			if (mt.pruebaProf()) {
				RenderSystem.enableDepthTest();
				RenderSystem.depthFunc(515);
			} else {
				RenderSystem.disableDepthTest();
			}
			RenderSystem.depthMask(mt.escribeProf());
			RenderSystem.colorMask(mt.escribeColor(), mt.escribeColor(), mt.escribeColor(), mt.escribeColor());
			if (mt.mezcla() == 2) {
				RenderSystem.enableBlend();
				RenderSystem.blendFuncSeparate(770, 1, 770, 1);
			} else if (mt.transp()) {
				RenderSystem.enableBlend();
				RenderSystem.blendFuncSeparate(770, 771, 1, 771);
			} else {
				RenderSystem.disableBlend();
			}
		}

		void luces(ShaderProgram sh, DatosCine.Render r, DatosCine.Render r2, float a) {
			HashMap<Integer, DatosCine.Luz> sig = new HashMap<>();
			for (DatosCine.Luz l : r2.luces()) {
				sig.put(l.id(), l);
			}
			float[] amb = new float[3];
			int nd = 0, np = 0;
			boolean foco = false, hemi = false;
			for (DatosCine.Luz l : r.luces()) {
				DatosCine.Luz l2 = sig.getOrDefault(l.id(), l);
				float[] c = lerp(l.c(), l2.c(), a), p = lerp(l.p(), l2.p(), a), dd = lerp(l.d(), l2.d(), a);
				switch (l.tipo()) {
					case 0 -> {
						amb[0] += c[0];
						amb[1] += c[1];
						amb[2] += c[2];
					}
					case 1 -> {
						if (nd < 3) {
							Vector3f v = new Vector3f(dd[0], dd[1], dd[2]);
							if (v.lengthSquared() > 0) {
								v.normalize();
							}
							fijar(sh, "Dir" + nd, v.x, v.y, v.z, 0);
							fijar(sh, "DirC" + nd, c[0], c[1], c[2], 0);
							nd++;
						}
					}
					case 2 -> {
						if (np < 8) {
							fijar(sh, "Pt" + np, p[0], p[1], p[2], l.dist());
							fijar(sh, "PtC" + np, c[0], c[1], c[2], l.decae());
							np++;
						}
					}
					case 3 -> {
						if (!foco) {
							Vector3f v = new Vector3f(dd[0], dd[1], dd[2]);
							if (v.lengthSquared() > 0) {
								v.normalize();
							}
							fijar(sh, "SpP", p[0], p[1], p[2], l.dist());
							fijar(sh, "SpC", c[0], c[1], c[2], l.decae());
							fijar(sh, "SpD", v.x, v.y, v.z, l.cono());
							fijar(sh, "SpE", l.pen(), 0, 0, 0);
							foco = true;
						}
					}
					case 4 -> {
						if (!hemi) {
							float[] s = lerp(l.suelo(), l2.suelo(), a);
							Vector3f v = new Vector3f(dd[0], dd[1], dd[2]);
							if (v.lengthSquared() > 0) {
								v.normalize();
							} else {
								v.set(0, 1, 0);
							}
							fijar(sh, "HemiC", c[0], c[1], c[2], 0);
							fijar(sh, "HemiG", s[0], s[1], s[2], 0);
							fijar(sh, "HemiD", v.x, v.y, v.z, 0);
							hemi = true;
						}
					}
					default -> {
					}
				}
			}
			fijar(sh, "Amb", amb[0], amb[1], amb[2], 0);
			for (int i = nd; i < 3; i++) {
				fijar(sh, "DirC" + i, 0, 0, 0, 0);
			}
			for (int i = np; i < 8; i++) {
				fijar(sh, "PtC" + i, 0, 0, 0, 0);
			}
			if (!foco) {
				fijar(sh, "SpC", 0, 0, 0, 0);
			}
			if (!hemi) {
				fijar(sh, "HemiC", 0, 0, 0, 0);
				fijar(sh, "HemiG", 0, 0, 0, 0);
				fijar(sh, "HemiD", 0, 1, 0, 0);
			}
		}

		void fijar(ShaderProgram sh, String nombre, float x, float y, float z, float w) {
			GlUniform u = sh.getUniform(nombre);
			if (u != null) {
				f4[0] = x;
				f4[1] = y;
				f4[2] = z;
				f4[3] = w;
				u.set(f4);
			}
		}

		static float lerp(float x, float y, float a) {
			return x + (y - x) * a;
		}

		static float[] lerp(float[] x, float[] y, float a) {
			float[] o = new float[x.length];
			for (int i = 0; i < x.length; i++) {
				o[i] = x[i] + (y[i] - x[i]) * a;
			}
			return o;
		}
	}
}
