package fabisafio.cliente;

import fabisafio.red.PenisFinalS2C;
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

	/** Fracción de acumulación de daño (0 a 1), o -1 si no hay datos recientes; la barra la dibuja BarrasJefe bajo su barra de vida. */
	public static float acumulacion() {
		if (acu < 0.0F || System.currentTimeMillis() - ultimo > 3000L) {
			return -1.0F;
		}
		return acu;
	}

	public static void dibujar(DrawContext ctx) {
	}
}
