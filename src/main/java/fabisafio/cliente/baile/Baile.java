package fabisafio.cliente.baile;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import fabisafio.cliente.Opciones;
import fabisafio.red.BaileS2C;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.resource.Resource;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Identifier;
import net.minecraft.util.Uuids;
import net.minecraft.util.math.random.Random;
import org.joml.Matrix4f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Momento Chamis: quien lanza abre el baile en grande y después los 16 en caleidoscopio (4 · 4 · 8). */
public final class Baile {
	private static final Logger LOG = LoggerFactory.getLogger("fabisafio");
	private static final float T_INI = 1.013F, T_F2 = 4.983F, T_B = 8.983F, T_C = 13.499F, T_SALE = 17.48F, FIN = 17.97F;
	private static final float BEAT = 0.4689F, FASE = 0.183F;
	private static final float W = 16.0F, H = 9.0F;
	private static final float PI = (float) Math.PI;
	private static final Identifier MUSICA = Identifier.of("fabisafio", "momento_chamis.musica");
	private static final Identifier ESTRELLA = Identifier.of("fabisafio", "textures/baile/estrella.png");
	private static final Identifier DATOS = Identifier.of("fabisafio", "baile/estrellas.json");
	private static final FiltroPantalla FILTRO = new FiltroPantalla(Identifier.of("fabisafio", "shaders/post/momento_chamis.json"));

	/** Lugar de cada bailarín del caleidoscopio. */
	private record Lugar(float x, float y, float dir, float esc, boolean espejo) {
	}

	private static final Lugar[][] ETAPAS = {
		{lugar(0.125F, 0.2F, Float.NaN, 0.255F), lugar(0.875F, 0.2F, Float.NaN, 0.255F), lugar(0.125F, 0.8F, Float.NaN, 0.255F),
			lugar(0.875F, 0.8F, Float.NaN, 0.255F)},
		{lugar(0.5F, 0.19F, -PI / 2, 0.235F), lugar(0.5F, 0.81F, PI / 2, 0.235F), lugar(0.15F, 0.5F, 0, 0.235F), lugar(0.85F, 0.5F, PI, 0.235F)},
		{lugar(0.5F, 0.18F, -PI / 2, 0.225F), lugar(0.5F, 0.82F, PI / 2, 0.225F), lugar(0.09F, 0.14F, 0, 0.21F), lugar(0.09F, 0.5F, 0, 0.21F),
			lugar(0.09F, 0.86F, 0, 0.21F), lugar(0.91F, 0.14F, PI, 0.21F), lugar(0.91F, 0.5F, PI, 0.21F), lugar(0.91F, 0.86F, PI, 0.21F)},
	};

	private static ShaderProgram shader;
	private static long inicio = -1L;
	private static SoundInstance sonando;
	private static Identifier skinAbre;
	private static boolean finoAbre;
	private static final Identifier[] SKINS = new Identifier[16];
	private static final boolean[] FINOS = new boolean[16];
	private static final Pose POSE = new Pose();
	private static final Bailarin MUNECO = new Bailarin();
	private static boolean cargado;
	private static float[] tiempos;
	private static int[] cuadros;
	private static int[] colores;
	private static int ultimoColor = -1;
	private static long cambio;
	/** Hasta cuándo dura el arcoíris rápido y cuántas vueltas de color por segundo (iguales al prototipo). */
	private static final float ARCO_HASTA = 17.49797F, VUELTAS_POR_SEGUNDO = 6.1F;
	private static float[][] estrellas;

	private Baile() {
	}

	private static Lugar lugar(float nx, float ny, float dir, float esc) {
		float x = (nx - 0.5F) * W, y = (0.5F - ny) * H;
		float d = Float.isNaN(dir) ? (float) Math.atan2(-y, -x) : dir;
		esc *= 0.75F;
		x += (float) Math.cos(d) * 0.55F;
		y += (float) Math.sin(d) * 0.55F;
		return new Lugar(x, y, d, esc, nx < 0.5F || (nx == 0.5F && ny < 0.5F));
	}

	public static void shader(ShaderProgram s) {
		shader = s;
	}

	public static boolean activo() {
		return inicio >= 0L;
	}

	public static void empezar(BaileS2C p) {
		cargar();
		parar();
		if (!Opciones.verChamis) {
			return;
		}
		MinecraftClient mc = MinecraftClient.getInstance();
		SkinTextures a = skin(mc, p.abre());
		skinAbre = a.texture();
		finoAbre = a.model() == SkinTextures.Model.SLIM;
		List<String> n = p.nombres();
		for (int i = 0; i < 16; i++) {
			SkinTextures s = skin(mc, n.isEmpty() ? p.abre() : n.get(i % n.size()));
			SKINS[i] = s.texture();
			FINOS[i] = s.model() == SkinTextures.Model.SLIM;
		}
		inicio = System.nanoTime();
		ultimoColor = -1;
		sonando = new PositionedSoundInstance(MUSICA, SoundCategory.MASTER, 1.0F, 1.0F, Random.create(), false, 0,
			SoundInstance.AttenuationType.NONE, 0.0, 0.0, 0.0, true);
		mc.getSoundManager().play(sonando);
	}

	public static void parar() {
		inicio = -1L;
		if (sonando != null) {
			MinecraftClient.getInstance().getSoundManager().stop(sonando);
			sonando = null;
		}
		FILTRO.cerrar();
	}

	private static SkinTextures skin(MinecraftClient mc, String nombre) {
		if (mc.getNetworkHandler() != null) {
			PlayerListEntry e = mc.getNetworkHandler().getPlayerListEntry(nombre);
			if (e != null) {
				return e.getSkinTextures();
			}
		}
		return DefaultSkinHelper.getSkinTextures(Uuids.getOfflinePlayerUuid(nombre));
	}

	private static void cargar() {
		if (cargado) {
			return;
		}
		cargado = true;
		Optional<Resource> res = MinecraftClient.getInstance().getResourceManager().getResource(DATOS);
		if (res.isEmpty()) {
			return;
		}
		try (InputStreamReader in = new InputStreamReader(res.get().getInputStream(), StandardCharsets.UTF_8)) {
			JsonObject j = JsonParser.parseReader(in).getAsJsonObject();
			JsonArray c = j.getAsJsonArray("cuadros");
			tiempos = new float[c.size()];
			cuadros = new int[c.size()];
			colores = new int[c.size()];
			for (int i = 0; i < c.size(); i++) {
				JsonArray e = c.get(i).getAsJsonArray();
				tiempos[i] = e.get(0).getAsFloat();
				cuadros[i] = e.get(1).getAsInt();
				colores[i] = e.size() > 2 ? e.get(2).getAsInt() : 0;
			}
			JsonArray es = j.getAsJsonArray("estrellas");
			estrellas = new float[es.size()][];
			for (int f = 0; f < es.size(); f++) {
				JsonArray l = es.get(f).getAsJsonArray();
				float[] v = new float[l.size()];
				for (int i = 0; i < v.length; i++) {
					v[i] = l.get(i).getAsFloat();
				}
				estrellas[f] = v;
			}
		} catch (Exception ex) {
			LOG.warn("No se pudieron leer las estrellas del baile", ex);
			tiempos = null;
			estrellas = null;
		}
	}

	private static float sal(float x) {
		return Math.min(1.0F, Math.max(0.0F, x));
	}

	/** Después del HUD: los bailarines y las estrellas encima de todo. */
	public static void dibujar(DrawContext ctx) {
		if (inicio < 0L) {
			return;
		}
		long ahora = System.nanoTime();
		float t = (ahora - inicio) / 1.0E9F;
		if (t >= FIN) {
			parar();
			return;
		}
		int n = indice(t);
		int col = n >= 0 && colores != null ? colores[n] : 0;
		if (col != 0) {
			if (ultimoColor < 0 || distancia(col, ultimoColor) > 0.35F) {
				cambio = ahora;
			}
			ultimoColor = col;
		}
		ctx.draw();
		if (shader != null) {
			bailarines(t);
		}
		estrellas(ctx, t);
		ctx.draw();
	}

	private static float arco(float t) {
		return Math.min(sal(t / 0.08F), sal((ARCO_HASTA - t) / 0.08F));
	}

	private static float distancia(int a, int b) {
		float dr = ((a >> 16 & 0xFF) - (b >> 16 & 0xFF)) / 255.0F;
		float dg = ((a >> 8 & 0xFF) - (b >> 8 & 0xFF)) / 255.0F;
		float db = ((a & 0xFF) - (b & 0xFF)) / 255.0F;
		return (float) Math.sqrt(dr * dr + dg * dg + db * db);
	}

	private static void bailarines(float t) {
		MinecraftClient mc = MinecraftClient.getInstance();
		float aspecto = (float) mc.getWindow().getFramebufferWidth() / Math.max(1, mc.getWindow().getFramebufferHeight());
		// cámara del visor (fov 26°): en pantallas anchas encuadra el ancho 16:9 como el prototipo (recorta arriba/abajo);
		// si es más angosta se abre para que quepan los de los lados
		float tan = (float) Math.tan(Math.toRadians(13.0));
		float dist = (H / 2) / tan;
		float tanY = tan * (W / H) / aspecto;
		Matrix4f proy = new Matrix4f().perspective(2.0F * (float) Math.atan(tanY), aspecto, 0.1F, 400.0F).translate(0, 0, -dist);
		float b = (t - FASE) / BEAT;

		RenderSystem.clear(256, MinecraftClient.IS_SYSTEM_MAC);
		RenderSystem.enableDepthTest();
		RenderSystem.depthFunc(515);
		RenderSystem.depthMask(true);
		RenderSystem.disableCull();
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		shader.getUniformOrDefault("Proy").set(proy);
		shader.getUniformOrDefault("Pintura").set(0.35F);
		shader.getUniformOrDefault("Arco").set(arco(t));
		shader.getUniformOrDefault("Giro").set(t * VUELTAS_POR_SEGUNDO * 2.0F * PI);
		RenderSystem.setShader(() -> shader);

		if (t >= T_INI && t < T_F2 + 0.13F) {
			POSE.calcular(b);
			float sube = sal((t - T_INI) / 0.12F), vuela = sal((t - T_F2 + 0.02F) / 0.15F);
			float s = 0.32F * (1 - 0.35F * vuela);
			Matrix4f m = new Matrix4f().translate(POSE.dX * 0.8F - vuela * 5.5F, -3.1F + POSE.dY * 0.8F - (1 - sube) * 5.5F - vuela * 3, 0)
				.rotateXYZ(-0.2F + (1 - sube) * -1.2F, 0.22F, POSE.roll + vuela * 0.9F).scale(s);
			muneco(m, skinAbre, finoAbre);
		}
		int etapa = t >= T_F2 && t < T_SALE ? (t < T_B ? 0 : t < T_C ? 1 : 2) : -1;
		if (etapa >= 0) {
			int k0 = etapa == 0 ? 0 : etapa == 1 ? 4 : 8;
			Lugar[] lugares = ETAPAS[etapa];
			POSE.calcular(b);
			for (int i = 0; i < lugares.length; i++) {
				Lugar l = lugares[i];
				float giro = l.dir - PI / 2;
				float r = 10 * l.esc, ux = (float) Math.cos(l.dir), uy = (float) Math.sin(l.dir);
				float kk = l.esc / 0.37F, sg = l.espejo ? -1 : 1;
				float lat = POSE.dX * kk * sg, alo = POSE.dY * kk;
				Matrix4f m = new Matrix4f().translate(l.x - ux * r + ux * alo + uy * lat, l.y - uy * r + uy * alo - ux * lat, 0)
					.rotateXYZ(0.2F, 0.3F * sg, giro + POSE.roll * sg).scale(l.esc * sg, l.esc, l.esc);
				muneco(m, SKINS[k0 + i], FINOS[k0 + i]);
			}
		}

		RenderSystem.clear(256, MinecraftClient.IS_SYSTEM_MAC);
		RenderSystem.enableCull();
		RenderSystem.defaultBlendFunc();
		RenderSystem.disableBlend();
	}

	private static void muneco(Matrix4f m, Identifier skin, boolean fino) {
		RenderSystem.setShaderTexture(0, skin);
		BufferBuilder bb = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
		MUNECO.dibujar(bb, m, POSE, fino);
		BufferRenderer.drawWithGlobalProgram(bb.end());
	}

	private static int cuadro(float t) {
		int i = indice(t);
		return i < 0 ? -1 : cuadros[i];
	}

	private static int indice(float t) {
		if (tiempos == null || tiempos.length == 0 || t < tiempos[0]) {
			return -1;
		}
		int lo = 0, hi = tiempos.length - 1;
		while (lo < hi) {
			int m = (lo + hi + 1) >>> 1;
			if (tiempos[m] <= t) {
				lo = m;
			} else {
				hi = m - 1;
			}
		}
		return lo;
	}

	private static void estrellas(DrawContext ctx, float t) {
		int f = cuadro(t);
		if (estrellas == null || f < 0 || f >= estrellas.length || estrellas[f].length == 0) {
			return;
		}
		float[] e = estrellas[f];
		int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
		float esc = Math.max(w / 640.0F, h / 360.0F);
		float x0 = (w - 640.0F * esc) / 2.0F, y0 = (h - 360.0F * esc) / 2.0F;
		RenderSystem.disableDepthTest();
		RenderSystem.enableBlend();
		RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
		RenderSystem.setShader(GameRenderer::getPositionTexProgram);
		RenderSystem.setShaderTexture(0, ESTRELLA);
		Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
		BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
		for (int i = 0; i + 2 < e.length; i += 3) {
			float sem = e[i] * 0.137F + e[i + 1] * 0.271F;
			float r = e[i + 2] * 2.6F * (0.8F + 0.35F * (float) Math.sin(t * 11.0F + sem * 7.0F)) * esc;
			float ang = (float) Math.sin(t * 2.0F + sem) * 0.35F;
			float cx = x0 + e[i] * esc, cy = y0 + e[i + 1] * esc;
			float c = (float) Math.cos(ang) * r, s = (float) Math.sin(ang) * r;
			b.vertex(m, cx - c + s, cy - s - c, 0.0F).texture(0.0F, 0.0F);
			b.vertex(m, cx - c - s, cy - s + c, 0.0F).texture(0.0F, 1.0F);
			b.vertex(m, cx + c - s, cy + s + c, 0.0F).texture(1.0F, 1.0F);
			b.vertex(m, cx + c + s, cy + s - c, 0.0F).texture(1.0F, 0.0F);
		}
		BufferRenderer.drawWithGlobalProgram(b.end());
		RenderSystem.defaultBlendFunc();
		RenderSystem.disableBlend();
		RenderSystem.enableDepthTest();
	}

	/** Antes del HUD: el mundo se deforma (zigzag, ondas, desenfoque, colores separados en cada golpe y arcoíris), igual que el prototipo. */
	public static void filtro(float parcial) {
		if (inicio < 0L) {
			return;
		}
		long ahora = System.nanoTime();
		float t = (ahora - inicio) / 1.0E9F;
		if (t >= FIN) {
			return;
		}
		float fuerza = Math.min(sal((t - 0.6F) / 0.5F), sal((FIN - t) / 0.8F));
		float arco = arco(t);
		if ((fuerza > 0.0F || arco > 0.0F) && FILTRO.preparar()) {
			float golpe = ultimoColor < 0 ? 0.0F : (float) Math.exp(-((ahora - cambio) / 1.0E9F) / 0.16F);
			FILTRO.fijar("Arco", arco);
			FILTRO.fijar("Tiempo", t);
			FILTRO.fijar("Fuerza", fuerza);
			FILTRO.fijar("Golpe", golpe);
			FILTRO.pasar(parcial);
		}
	}
}
