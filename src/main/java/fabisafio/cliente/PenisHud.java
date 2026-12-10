package fabisafio.cliente;

import fabisafio.red.PenisFinalS2C;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Pantalla del Peñis gigante: la barrita blanca de acumulación bajo su barra de vida y los corazones ocultos. */
public final class PenisHud {
	private static float acu = -1.0F;
	private static long vidaOcultaHasta;
	private static long ultimo;

	private PenisHud() {
	}

	public static void recibir(PenisFinalS2C m) {
		if (m.tipo() == 0) {
			acu = m.valor();
			ultimo = System.currentTimeMillis();
		} else {
			vidaOcultaHasta = System.currentTimeMillis() + (long) (m.valor() * 50.0F);
		}
	}

	public static boolean vidaOculta() {
		return System.currentTimeMillis() < vidaOcultaHasta;
	}

	public static void dibujar(DrawContext ctx) {
		if (acu < 0.0F || System.currentTimeMillis() - ultimo > 3000L) {
			return;
		}
		int ancho = ctx.getScaledWindowWidth();
		int w = 91;
		int x = ancho / 2 - w / 2;
		int y = 21;
		ctx.fill(x - 1, y - 1, x + w + 1, y + 5, 0xFF000000);
		ctx.fill(x, y, x + w, y + 4, 0xFF3A3A3A);
		ctx.fill(x, y, x + Math.round(w * Math.min(1.0F, acu)), y + 4, 0xFFFFFFFF);
	}
}
