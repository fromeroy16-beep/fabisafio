package fabisafio.cliente.agujero;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.VertexSorter;
import fabisafio.agujero.AgujeroNet;
import fabisafio.cliente.Opciones;
import fabisafio.cliente.baile.FiltroPantalla;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

/**
 * Los agujeros negros en el cliente (mismo dibujo que el prototipo): el cielo cambia a uno estrellado y oscuro, el mundo se vuelve
 * gris, y cada agujero se dibuja con un trazado de rayos de verdad que dobla lo que hay detrás. Todo sale de los datos que manda
 * {@link AgujeroNet}.
 */
public final class AgujeroCliente {
	private static final FiltroPantalla FILTRO = new FiltroPantalla(Identifier.of("fabisafio", "shaders/post/agujero_tinte.json"));
	/** Segundos que tarda el cielo en cambiarse (y en volver). */
	private static final float FUNDIDO = 2.0F;
	/** Un agujero de radio R en el juego tiene un horizonte de R / 2,598 y el cuadrado mide 9 horizontes por lado (a cada lado). */
	private static final double SOMBRA = 2.598;
	private static final double MEDIO_CUADRADO = 9.0;
	private static ShaderProgram shader;
	private static ShaderProgram shaderObjeto;
	private static boolean activo;
	private static final List<AgujeroNet.Agujero> AGUJEROS = new ArrayList<>();
	private static float nivel;
	private static long ultimo = -1L;
	private static Framebuffer copia;
	private static boolean profundidadGuardada;

	private AgujeroCliente() {
	}

	public static void registrarShaders(CoreShaderRegistrationCallback.RegistrationContext ctx) throws java.io.IOException {
		ctx.register(Identifier.of("fabisafio", "agujero_cielo"), VertexFormats.POSITION, s -> shader = s);
		ctx.register(Identifier.of("fabisafio", "agujero_objeto"), VertexFormats.POSITION_TEXTURE, s -> shaderObjeto = s);
		ctx.register(Identifier.of("fabisafio", "agujero_bake"), VertexFormats.POSITION, CieloBake::shader);
	}

	public static void recibir(AgujeroNet p) {
		activo = p.activo();
		AGUJEROS.clear();
		AGUJEROS.addAll(p.agujeros());
	}

	/** 0 = el cielo normal, 1 = el cielo del agujero negro completo. */
	public static float nivel() {
		return nivel;
	}

	private static boolean overworld(MinecraftClient mc) {
		return mc.world != null && mc.world.getRegistryKey() == World.OVERWORLD;
	}

	private static void avanzar(boolean listo) {
		long ahora = System.nanoTime();
		float dt = ultimo < 0L ? 0.0F : Math.min(0.25F, (ahora - ultimo) / 1.0E9F);
		ultimo = ahora;
		float paso = activo ? (listo ? dt : 0.0F) : -dt;
		nivel = MathHelper.clamp(nivel + paso / FUNDIDO, 0.0F, 1.0F);
	}

	public static void alDibujarMundo(WorldRenderContext e) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null) {
			return;
		}
		boolean overworld = overworld(mc);
		boolean listo = true;
		if (activo && overworld) {
			listo = CieloBake.avanzar() && !CieloBake.fallo();
		}
		avanzar(listo);
		if (nivel > 0.0F && overworld) {
			CameraSubmersionType dentro = e.camera().getSubmersionType();
			if (shader != null && CieloBake.listo() && dentro == CameraSubmersionType.NONE) {
				cielo(e, mc);
			}
			asegurarCopia(mc);
			copia.copyDepthFrom(mc.getFramebuffer());
			mc.getFramebuffer().beginWrite(true);
			if (FILTRO.preparar()) {
				FILTRO.fijar("Fuerza", nivel);
				float[] nb = colorNeblina();
				Matrix4f pr = e.projectionMatrix();
				float cerca = pr.m32() / (pr.m22() - 1.0F);
				float lejos = pr.m32() / (pr.m22() + 1.0F);
				FILTRO.fijar("Neblina", nb[0], nb[1], nb[2], 1.0F);
				FILTRO.fijar("Rango", cerca, lejos, mc.options.getClampedViewDistance() * 16.0F, 0.0F);
				FILTRO.pasar(e.tickCounter().getTickDelta(false));
				RenderSystem.enableDepthTest();
			}
			mc.getFramebuffer().copyDepthFrom(copia);
			mc.getFramebuffer().beginWrite(true);
			profundidadGuardada = true;
			dibujarAgujeros(e, mc);
			profundidadGuardada = false;
		} else {
			if (nivel <= 0.0F) {
				FILTRO.cerrar();
				if (!activo) {
					CieloBake.liberar();
				}
			}
			dibujarAgujeros(e, mc);
		}
	}

	private static void dibujarAgujeros(WorldRenderContext e, MinecraftClient mc) {
		if (shaderObjeto == null || mc.world == null || AGUJEROS.isEmpty()) {
			return;
		}
		Camera camara = e.camera();
		Vec3d ojo = camara.getPos();
		Vector3f mira = camara.getHorizontalPlane();
		float parcial = e.tickCounter().getTickDelta(false);
		String dimension = mc.world.getRegistryKey().getValue().toString();
		List<AgujeroNet.Agujero> visibles = null;
		for (AgujeroNet.Agujero agujero : AGUJEROS) {
			if (!agujero.dimension().equals(dimension)) {
				continue;
			}
			Vec3d a = agujero.pos().subtract(ojo);
			double dist = a.length();
			double medio = agujero.radio() / SOMBRA * MEDIO_CUADRADO;
			if (dist > medio) {
				double coseno = (a.x * mira.x() + a.y * mira.y() + a.z * mira.z()) / dist;
				double rho = Math.atan(medio / dist);
				if (coseno < Math.cos(Math.min(Math.PI, rho + 1.4))) {
					continue;
				}
			}
			if (visibles == null) {
				visibles = new ArrayList<>();
			}
			visibles.add(agujero);
		}
		if (visibles == null) {
			return;
		}
		Matrix4f vista = new Matrix4f()
			.rotateX(camara.getPitch() * (float) (Math.PI / 180.0))
			.rotateY((camara.getYaw() + 180.0F) * (float) (Math.PI / 180.0));
		Matrix4f vistaMundo = new Matrix4f(vista).transpose();
		float lejos = mc.options.getClampedViewDistance() * 16.0F * 4.0F;
		float maxD = lejos * 0.4F;
		boolean cielo = CieloBake.listo();
		ShaderProgram sh = shaderObjeto;
		sh.getUniformOrDefault("Tiempo").set((float) (System.nanoTime() / 1.0E9 % 3600.0));
		sh.getUniformOrDefault("MezclaCielo").set(cielo ? nivel : 0.0F);
		sh.getUniformOrDefault("Gris").set(0.0F);
		sh.getUniformOrDefault("Calidad").set((float) Opciones.calidad);
		sh.getUniformOrDefault("VistaMundo").set(vistaMundo);
		sh.addSampler("Escena", copiarEscena(mc));
		sh.addSampler("EscenaProf", copia.getDepthAttachment());
		if (cielo) {
			sh.addSampler("Nebulosa", CieloBake.nebulosa());
			sh.addSampler("Constelaciones", CieloBake.constelaciones());
		}
		Vector3f arriba = camara.getVerticalPlane();
		Vector3f izq = camara.getDiagonalPlane();
		Matrix4f proyeccionAntes = new Matrix4f(RenderSystem.getProjectionMatrix());
		VertexSorter ordenAntes = RenderSystem.getVertexSorting();
		Matrix4fStack mv = RenderSystem.getModelViewStack();
		mc.getFramebuffer().beginWrite(true);
		RenderSystem.setProjectionMatrix(new Matrix4f(e.projectionMatrix()), VertexSorter.BY_DISTANCE);
		mv.pushMatrix();
		mv.identity();
		RenderSystem.applyModelViewMatrix();
		RenderSystem.setShader(() -> sh);
		RenderSystem.enableBlend();
		RenderSystem.blendFuncSeparate(GlStateManager.SrcFactor.ONE, GlStateManager.DstFactor.ONE_MINUS_SRC_ALPHA,
			GlStateManager.SrcFactor.ONE, GlStateManager.DstFactor.ONE_MINUS_SRC_ALPHA);
		RenderSystem.enableDepthTest();
		RenderSystem.depthFunc(515);
		RenderSystem.depthMask(false);
		RenderSystem.disableCull();
		try {
			for (AgujeroNet.Agujero agujero : visibles) {
				Vec3d a = agujero.pos().subtract(ojo);
				double rs = agujero.radio() / SOMBRA;
				double medio = rs * MEDIO_CUADRADO;
				double dist = a.length();
				if (dist < 0.001) {
					a = new Vec3d(0.0, 0.0, 0.001);
					dist = 0.001;
				}
				double nx = a.x / dist;
				double ny = a.y / dist;
				double nz = a.z / dist;
				double dx = arriba.y() * nz - arriba.z() * ny;
				double dy = arriba.z() * nx - arriba.x() * nz;
				double dz = arriba.x() * ny - arriba.y() * nx;
				double ld = Math.sqrt(dx * dx + dy * dy + dz * dz);
				if (ld < 1.0E-4) {
					dx = -izq.x();
					dy = -izq.y();
					dz = -izq.z();
					ld = Math.sqrt(dx * dx + dy * dy + dz * dz);
				}
				dx /= ld;
				dy /= ld;
				dz /= ld;
				double ux = ny * dz - nz * dy;
				double uy = nz * dx - nx * dz;
				double uz = nx * dy - ny * dx;
				sh.getUniformOrDefault("CamRel").set((float) (-a.x / rs), (float) (-a.y / rs), (float) (-a.z / rs));
				sh.getUniformOrDefault("QDer").set((float) dx, (float) dy, (float) dz);
				sh.getUniformOrDefault("QArr").set((float) ux, (float) uy, (float) uz);
				sh.getUniformOrDefault("Escala").set((float) rs);
				BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
				if (dist > medio * 1.05) {
					float k = dist > maxD ? (float) (maxD / dist) : 1.0F;
					double[][] esquinas = {{-1.0, -1.0}, {1.0, -1.0}, {1.0, 1.0}, {-1.0, 1.0}};
					for (double[] q : esquinas) {
						double x = a.x + (dx * q[0] + ux * q[1]) * medio;
						double y = a.y + (dy * q[0] + uy * q[1]) * medio;
						double z = a.z + (dz * q[0] + uz * q[1]) * medio;
						Vector3f v = vista.transformPosition(new Vector3f((float) x * k, (float) y * k, (float) z * k));
						b.vertex(v.x(), v.y(), v.z()).texture((float) (q[0] * 0.5 + 0.5), (float) (q[1] * 0.5 + 0.5));
					}
				} else {
					esferaAgujero(b, vista, (float) Math.max(0.2, dist * 0.95));
				}
				BufferRenderer.drawWithGlobalProgram(b.end());
			}
		} finally {
			RenderSystem.enableCull();
			RenderSystem.depthMask(true);
			RenderSystem.defaultBlendFunc();
			RenderSystem.disableBlend();
			mv.popMatrix();
			RenderSystem.applyModelViewMatrix();
			RenderSystem.setProjectionMatrix(proyeccionAntes, ordenAntes);
		}
	}

	private static void asegurarCopia(MinecraftClient mc) {
		Framebuffer principal = mc.getFramebuffer();
		if (copia == null) {
			copia = new SimpleFramebuffer(principal.textureWidth, principal.textureHeight, true, MinecraftClient.IS_SYSTEM_MAC);
			copia.setTexFilter(GL11.GL_LINEAR);
		} else if (copia.textureWidth != principal.textureWidth || copia.textureHeight != principal.textureHeight) {
			copia.resize(principal.textureWidth, principal.textureHeight, MinecraftClient.IS_SYSTEM_MAC);
			copia.setTexFilter(GL11.GL_LINEAR);
		}
	}

	/** Copia la pantalla de este fotograma (para que la lente doble lo que hay detrás de verdad) y devuelve su textura. */
	private static int copiarEscena(MinecraftClient mc) {
		Framebuffer principal = mc.getFramebuffer();
		asegurarCopia(mc);
		GlStateManager._glBindFramebuffer(36008, principal.fbo);
		GlStateManager._glBindFramebuffer(36009, copia.fbo);
		GlStateManager._glBlitFrameBuffer(0, 0, principal.textureWidth, principal.textureHeight, 0, 0, copia.textureWidth, copia.textureHeight, 16384, 9728);
		if (!profundidadGuardada) {
			copia.copyDepthFrom(principal);
		}
		principal.beginWrite(true);
		return copia.getColorAttachment();
	}

	/** Si la cámara está dentro del cuadrado, el agujero se dibuja como una esfera a su alrededor. */
	private static void esferaAgujero(BufferBuilder b, Matrix4f vista, float r) {
		int lat = 24;
		int lon = 48;
		for (int i = 0; i < lat; i++) {
			float a0 = (float) Math.PI * i / lat;
			float a1 = (float) Math.PI * (i + 1) / lat;
			for (int j = 0; j < lon; j++) {
				float b0 = (float) (Math.PI * 2) * j / lon;
				float b1 = (float) (Math.PI * 2) * (j + 1) / lon;
				puntoEsfera(b, vista, r, a0, b0);
				puntoEsfera(b, vista, r, a1, b0);
				puntoEsfera(b, vista, r, a1, b1);
				puntoEsfera(b, vista, r, a0, b1);
			}
		}
	}

	private static void puntoEsfera(BufferBuilder b, Matrix4f vista, float r, float a, float c) {
		float x = r * MathHelper.sin(a) * MathHelper.cos(c);
		float y = r * MathHelper.cos(a);
		float z = r * MathHelper.sin(a) * MathHelper.sin(c);
		Vector3f v = vista.transformPosition(new Vector3f(x, y, z));
		b.vertex(v.x(), v.y(), v.z()).texture(0.0F, 0.0F);
	}

	private static void cielo(WorldRenderContext e, MinecraftClient mc) {
		Camera camara = e.camera();
		ShaderProgram sh = shader;
		sh.getUniformOrDefault("Tiempo").set((float) (System.nanoTime() / 1.0E9 % 3600.0));
		sh.getUniformOrDefault("Alfa").set(nivel);
		sh.addSampler("Nebulosa", CieloBake.nebulosa());
		sh.addSampler("Constelaciones", CieloBake.constelaciones());
		Matrix4f vista = new Matrix4f()
			.rotateX(camara.getPitch() * (float) (Math.PI / 180.0))
			.rotateY((camara.getYaw() + 180.0F) * (float) (Math.PI / 180.0));
		float lejos = mc.options.getClampedViewDistance() * 16.0F * 4.0F;
		Matrix4f proyeccionAntes = new Matrix4f(RenderSystem.getProjectionMatrix());
		VertexSorter ordenAntes = RenderSystem.getVertexSorting();
		Matrix4fStack mv = RenderSystem.getModelViewStack();
		mc.getFramebuffer().beginWrite(true);
		RenderSystem.setProjectionMatrix(new Matrix4f(e.projectionMatrix()), VertexSorter.BY_DISTANCE);
		mv.pushMatrix();
		mv.identity();
		mv.mul(vista);
		RenderSystem.applyModelViewMatrix();
		RenderSystem.setShader(() -> sh);
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.depthMask(false);
		RenderSystem.enableDepthTest();
		RenderSystem.depthFunc(515);
		RenderSystem.disableCull();
		try {
			cubo(lejos * 0.4F);
		} finally {
			RenderSystem.enableCull();
			RenderSystem.depthMask(true);
			RenderSystem.disableBlend();
			RenderSystem.defaultBlendFunc();
			mv.popMatrix();
			RenderSystem.applyModelViewMatrix();
			RenderSystem.setProjectionMatrix(proyeccionAntes, ordenAntes);
		}
	}

	private static float[] colorNeblina() {
		return new float[] {0.2F, 0.21F, 0.25F};
	}

	/** La niebla del terreno se vuelve gris oscura (como el cielo del evento). */
	public static float[] niebla(float r, float g, float b) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (nivel <= 0.0F || !overworld(mc)) {
			return null;
		}
		float[] c = colorNeblina();
		return new float[] {MathHelper.lerp(nivel, r, c[0] * 0.55F), MathHelper.lerp(nivel, g, c[1] * 0.55F), MathHelper.lerp(nivel, b, c[2] * 0.55F)};
	}

	public static void alSalir() {
		activo = false;
		AGUJEROS.clear();
		nivel = 0.0F;
		ultimo = -1L;
		FILTRO.reiniciar();
		CieloBake.liberar();
		if (copia != null) {
			copia.delete();
			copia = null;
		}
	}

	private static void cubo(float s) {
		float[][] caras = {
			{-s, s, -s, s, s, -s, s, s, s, -s, s, s},
			{-s, -s, -s, -s, -s, s, s, -s, s, s, -s, -s},
			{-s, -s, -s, s, -s, -s, s, s, -s, -s, s, -s},
			{s, -s, s, -s, -s, s, -s, s, s, s, s, s},
			{-s, -s, s, -s, -s, -s, -s, s, -s, -s, s, s},
			{s, -s, -s, s, -s, s, s, s, s, s, s, -s}};
		BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION);
		for (float[] c : caras) {
			for (int k = 0; k < 12; k += 3) {
				b.vertex(c[k], c[k + 1], c[k + 2]);
			}
		}
		BufferRenderer.drawWithGlobalProgram(b.end());
	}
}
