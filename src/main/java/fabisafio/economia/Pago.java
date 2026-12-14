package fabisafio.economia;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * Todo se paga con monedas físicas del inventario (no hace falta tenerlas en la mano), con vuelto en monedas. El saldo del
 * banco solo guarda fabitas: se ingresan y se sacan en un cajero. Las fabitas verdes (10) y rojas (100) no salen de ningún
 * lado hasta que se activan sus cambios en el panel.
 */
public final class Pago {
	private Pago() {
	}

	public static final String VERDES = "fabitas-verdes";
	public static final String ROJAS = "fabitas-rojas";

	/** Si ya circula la moneda {@code i} (0 = roja de 100, 1 = verde de 10, 2 = azul de 1). */
	public static boolean circula(int i) {
		return i == 2 || fabisafio.cambios.Cambios.activo(i == 0 ? ROJAS : VERDES);
	}

	/** Cuántas de cada moneda (100, 10, 1) forman esta cantidad, usando solo las que ya circulan. */
	public static long[] partes(long cantidad) {
		long r = circula(0) ? cantidad / 100L : 0L;
		cantidad -= r * 100L;
		long v = circula(1) ? cantidad / 10L : 0L;
		cantidad -= v * 10L;
		return new long[] {r, v, cantidad};
	}

	/** Bits de las monedas que aún no circulan (1 = roja, 2 = verde), para el cliente. */
	public static int bloqueadas() {
		return (circula(0) ? 0 : 1) | (circula(1) ? 0 : 2);
	}

	/** Lo que valen todas las monedas que lleva. */
	public static long enInventario(ServerPlayerEntity jugador) {
		long total = 0L;
		Item[] fichas = Fabitas.fichas();
		for (int i = 0; i < 3; i++) {
			total += (long) CajeroServidor.contar(jugador, fichas[i]) * Fabitas.VALOR[i];
		}
		return total;
	}

	/** Le entrega {@code cantidad} fabitas en monedas (las que no caben en el inventario caen al suelo). */
	public static void dar(ServerPlayerEntity jugador, long cantidad) {
		if (cantidad <= 0L) {
			return;
		}
		Item[] fichas = Fabitas.fichas();
		long[] partes = partes(cantidad);
		for (int i = 0; i < 3; i++) {
			long n = partes[i];
			while (n > 0L) {
				int k = (int) Math.min(n, 64L * 36L);
				CajeroServidor.dar(jugador, fichas[i], k);
				n -= k;
			}
		}
		jugador.currentScreenHandler.sendContentUpdates();
	}

	/** Quita monedas por {@code cantidad} (de las chicas a las grandes) y devuelve el vuelto en monedas. false si no alcanzan. */
	public static boolean cobrar(ServerPlayerEntity jugador, long cantidad) {
		if (cantidad < 0L || enInventario(jugador) < cantidad) {
			return false;
		}
		Item[] fichas = Fabitas.fichas();
		long[] tengo = {CajeroServidor.contar(jugador, fichas[0]), CajeroServidor.contar(jugador, fichas[1]), CajeroServidor.contar(jugador, fichas[2])};
		long[] uso = new long[3];
		long falta = cantidad;
		for (int i = 2; i >= 0 && falta > 0L; i--) {
			long necesarias = (falta + Fabitas.VALOR[i] - 1L) / Fabitas.VALOR[i];
			uso[i] = Math.min(tengo[i], necesarias);
			falta -= uso[i] * Fabitas.VALOR[i];
		}
		for (int i = 0; i < 3; i++) {
			if (uso[i] > 0L) {
				CajeroServidor.quitar(jugador, fichas[i], (int) uso[i]);
			}
		}
		if (falta < 0L) {
			long[] vuelto = partes(-falta);
			for (int i = 0; i < 3; i++) {
				if (vuelto[i] > 0L) {
					CajeroServidor.dar(jugador, fichas[i], (int) vuelto[i]);
				}
			}
		}
		jugador.currentScreenHandler.sendContentUpdates();
		return true;
	}
}
