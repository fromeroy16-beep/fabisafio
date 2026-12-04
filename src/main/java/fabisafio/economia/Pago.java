package fabisafio.economia;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;

/** Pagar con las monedas físicas (las de la mano y el inventario), con vuelto en monedas. */
public final class Pago {
	private Pago() {
	}

	/** Si lleva una moneda en la mano, quiere pagar con monedas y no con el saldo. */
	public static boolean monedaEnMano(ServerPlayerEntity jugador) {
		return jugador.getMainHandStack().getItem() instanceof FabitaItem || jugador.getOffHandStack().getItem() instanceof FabitaItem;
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
		long[] partes = Fabitas.partes(cantidad);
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
			long[] vuelto = Fabitas.partes(-falta);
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
