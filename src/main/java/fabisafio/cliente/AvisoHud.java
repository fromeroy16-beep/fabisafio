package fabisafio.cliente;

import fabisafio.Mensajes;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.MutableText;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

/** Aviso del anuncio arriba a la izquierda (10 s), con el título con brillo metálico. */
public final class AvisoHud {
	public static final KeyBinding OCULTAR = new KeyBinding("key.fabisafio.ocultar_aviso", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_O, "key.categories.fabisafio");
	private static final float[] ESCALAS = {1.0F, 0.8F, 0.7F, 0.6F, 0.5F};
	private static final int[] LINEAS = {3, 4, 4, 4, 4};
	private static Text titulo;
	private static int base = -1;
	private static List<OrderedText> lineas = List.of();
	private static float escala = 1.0F;
	private static boolean saliendo;
	private static boolean oculto;
	private static long puesto;
	private static final Fundido fundido = new Fundido(0.2F, 1.5F);

	private AvisoHud() {
	}

	public static void poner(Text tituloNuevo, Text aviso, int colorBase) {
		titulo = tituloNuevo;
		base = colorBase;
		TextRenderer tr = MinecraftClient.getInstance().textRenderer;
		for (int i = 0; i < ESCALAS.length; i++) {
			escala = ESCALAS[i];
			lineas = tr.wrapLines(aviso, (int) (224.0F / escala));
			if (lineas.size() <= LINEAS[i]) {
				break;
			}
		}
		saliendo = false;
		oculto = false;
		puesto = System.nanoTime();
	}

	public static void quitar() {
		if (titulo != null) {
			saliendo = true;
		}
	}

	public static void alternar() {
		if (titulo != null && !saliendo) {
			oculto = !oculto;
		}
	}

	private static void limpiar() {
		titulo = null;
		saliendo = false;
		fundido.cero();
	}

	public static void render(DrawContext ctx) {
		if (titulo == null) {
			return;
		}
		TextRenderer tr = MinecraftClient.getInstance().textRenderer;
		if (!saliendo && System.nanoTime() - puesto > 10_000_000_000L) {
			saliendo = true;
		}
		float k = fundido.avanzar(!saliendo && !oculto, oculto ? 0.25F : 1.5F);
		if (saliendo && fundido.apagado()) {
			limpiar();
			return;
		}
		int alfa = Math.round(k * 255.0F);
		if (alfa < 4) {
			return;
		}
		int alto = Math.max(80, 21 + Math.round(lineas.size() * 11.5F * escala) + 6);
		int x = 18;
		int color = alfa << 24 | 0xFFFFFF;
		MatrixStack m = ctx.getMatrices();
		m.push();
		m.translate(0.0F, 21.0F, 2951.0F);
		ctx.fill(10, 0, 250, alto, Math.round(94.0F * k) << 24);
		m.translate(0.0F, 0.0F, 1.0F);
		tituloMetalico(ctx, tr, titulo, x, 6, alfa);
		m.push();
		m.translate(x, 21.0F, 0.0F);
		m.scale(escala, escala, 1.0F);
		for (OrderedText linea : lineas) {
			ctx.drawTextWithShadow(tr, linea, 0, 0, color);
			m.translate(0.0F, 11.5F, 0.0F);
		}
		m.pop();
		if (!OCULTAR.isUnbound()) {
			Text pista = Text.literal("[").append(OCULTAR.getBoundKeyLocalizedText()).append("] ocultar").formatted(Formatting.GRAY);
			ctx.drawTextWithShadow(tr, pista, x, alto + 4, color);
		}
		m.pop();
	}

	private static void tituloMetalico(DrawContext ctx, TextRenderer tr, Text t, int x, int y, int alfa) {
		List<Object[]> trozos = new ArrayList<>();
		t.visit((estilo, texto) -> {
			trozos.add(new Object[]{estilo, texto});
			return Optional.empty();
		}, Style.EMPTY);
		if (base < 0) {
			ctx.drawTextWithShadow(tr, t, x, y, alfa << 24 | 0xFFFFFF);
			return;
		}
		int claro = Mensajes.claro(base);
		int oscuro = Mensajes.mezcla(claro, 0, 0.3F);
		float ancho = Math.max(1, tr.getWidth(t));
		double s = System.nanoTime() / 1.0E9 % 4.4;
		float pasada = (float) (s < 2.2 ? s / 2.2 : 2.0 - s / 2.2);
		float centro = -0.2F + 1.4F * (pasada * pasada * (3.0F - 2.0F * pasada));
		int cx = x;
		for (Object[] tr0 : trozos) {
			Style estilo = (Style) tr0[0];
			String texto = (String) tr0[1];
			int k = 0;
			while (k < texto.length()) {
				int cp = texto.codePointAt(k);
				k += Character.charCount(cp);
				MutableText letra = Text.literal(new String(Character.toChars(cp)));
				int col;
				if (cp >= 0xE000 && cp <= 0xF8FF) {
					col = 0xFFFFFF;
				} else {
					float u = (cx - x) / ancho;
					float onda = 0.5F + 0.5F * (float) Math.cos((u - centro) * Math.PI * 2.2);
					int colx = Mensajes.mezcla(oscuro, claro, onda);
					float brillo = (float) Math.exp(-Math.pow((u - centro) / 0.12F, 2.0));
					col = Mensajes.mezcla(colx, 0xFFF4F2, brillo * 0.8F);
				}
				letra.setStyle(estilo.withColor(col));
				ctx.drawTextWithShadow(tr, letra, cx, y, alfa << 24 | col);
				cx += tr.getWidth(letra);
			}
		}
	}
}
