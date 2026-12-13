package fabisafio.cliente;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * La marca de destino en la pantalla: un rombo sobre el punto del mundo con su nombre y la distancia ("Búnker · 200 m"). Si el
 * punto queda fuera de la vista, la marca se pega al borde de la pantalla por el lado donde está. Si está en otra dimensión,
 * solo se avisa arriba.
 */
public final class MarcaCliente {
	private static final String SEP = "\u001f";
	private static String nombre;
	private static String dim;
	private static double x, y, z;
	// lo último que dibujó el mundo: con esto se pasa el punto a la pantalla
	private static final Matrix4f VISTA = new Matrix4f();
	private static final Matrix4f PROY = new Matrix4f();
	private static Vec3d camara = Vec3d.ZERO;
	private static boolean hayMatrices;

	private MarcaCliente() {
	}

	/** PenisS2C("marca"): 1 = poner (nombre␟dim␟x␟y␟z), 0 = quitar. */
	public static void recibir(int valor, String texto) {
		if (valor == 0 || texto == null || texto.isBlank()) {
			nombre = null;
			return;
		}
		String[] p = texto.split(SEP, -1);
		if (p.length < 5) {
			return;
		}
		try {
			x = Double.parseDouble(p[2]);
			y = Double.parseDouble(p[3]);
			z = Double.parseDouble(p[4]);
			dim = p[1];
			nombre = p[0];
		} catch (NumberFormatException e) {
			nombre = null;
		}
	}

	public static void limpiar() {
		nombre = null;
		hayMatrices = false;
	}

	public static void alDibujarMundo(WorldRenderContext e) {
		if (nombre == null) {
			return;
		}
		VISTA.set(e.positionMatrix());
		PROY.set(e.projectionMatrix());
		camara = e.camera().getPos();
		hayMatrices = true;
	}

	public static void dibujar(DrawContext ctx) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (nombre == null || mc.player == null || mc.world == null || mc.options.hudHidden) {
			return;
		}
		TextRenderer tr = mc.textRenderer;
		int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
		if (!mc.world.getRegistryKey().getValue().toString().equals(dim)) {
			String t = "◆ " + nombre + " · otra dimensión";
			ctx.drawCenteredTextWithShadow(tr, t, w / 2, 18, 0xFFFFD75E);
			return;
		}
		double dx = x - mc.player.getX(), dy = y - mc.player.getY(), dz = z - mc.player.getZ();
		int metros = (int) Math.round(Math.sqrt(dx * dx + dy * dy + dz * dz));
		String t = nombre + " · " + metros + " m";

		// dónde cae en pantalla
		float sx = w / 2.0F, sy = h / 3.0F;
		boolean fuera = true;
		if (hayMatrices) {
			Vector4f v = new Vector4f((float) (x - camara.x), (float) (y + 1.0 - camara.y), (float) (z - camara.z), 1.0F);
			VISTA.transform(v);
			PROY.transform(v);
			if (v.w > 0.05F) {
				float nx = v.x / v.w, ny = v.y / v.w;
				sx = (nx * 0.5F + 0.5F) * w;
				sy = (1.0F - (ny * 0.5F + 0.5F)) * h;
				fuera = nx < -1.0F || nx > 1.0F || ny < -1.0F || ny > 1.0F;
			} else {
				// detrás: hacia el borde del lado por donde hay que girar
				float nx = v.w == 0 ? 0 : -v.x / Math.max(0.05F, Math.abs(v.w));
				sx = nx >= 0 ? w : 0;
				sy = h / 2.0F;
			}
		}
		int margen = 14;
		sx = MathHelper.clamp(sx, margen + tr.getWidth(t) / 2.0F, w - margen - tr.getWidth(t) / 2.0F);
		sy = MathHelper.clamp(sy, 30, h - 40);

		ctx.getMatrices().push();
		ctx.getMatrices().translate(0.0F, 0.0F, 200.0F);
		int cx = Math.round(sx), cy = Math.round(sy);
		int color = 0xFFFFD75E;
		// rombo
		for (int i = 0; i < 5; i++) {
			ctx.fill(cx - i, cy - 9 + i, cx + i + 1, cy - 8 + i, color);
			ctx.fill(cx - i, cy - 1 - i, cx + i + 1, cy - i, color);
		}
		int tw = tr.getWidth(t);
		ctx.fill(cx - tw / 2 - 3, cy + 1, cx + tw / 2 + 3, cy + 12, 0x90000000);
		ctx.drawText(tr, t, cx - tw / 2, cy + 3, fuera ? 0xFFFFE9A8 : 0xFFFFFFFF, false);
		ctx.getMatrices().pop();
	}
}
