package fabisafio.cliente.economia;

import fabisafio.economia.CajeroRed;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** Lo que el jugador sabe de su saldo y la entrada de los paquetes del cajero. */
public final class CajeroCliente {
	public static volatile long saldo = 0L;
	/** Monedas que aún no circulan (bit 1 = roja de 100, bit 2 = verde de 10). Al principio solo la azul de 1. */
	public static volatile int bloqueadas = 3;

	public static boolean circula(int i) {
		return i == 2 || (bloqueadas & (i == 0 ? 1 : 2)) == 0;
	}

	/** Cuántas de cada moneda (100, 10, 1) forman esta cantidad, solo con las que circulan. */
	public static long[] partes(long cantidad) {
		long r = circula(0) ? cantidad / 100L : 0L;
		cantidad -= r * 100L;
		long v = circula(1) ? cantidad / 10L : 0L;
		cantidad -= v * 10L;
		return new long[] {r, v, cantidad};
	}
	/** Monedas de 100, de 10 y de 1 (en ese orden). */
	private static final Identifier[] ICONOS = {tex("ficha_100"), tex("ficha_10"), tex("ficha_1")};
	public static final int FICHA = 12;

	private CajeroCliente() {
	}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(CajeroRed.AbrirS2C.ID, (m, ctx) -> abrir(m.pos(), m.saldo()));
		ClientPlayNetworking.registerGlobalReceiver(CajeroRed.SaldoS2C.ID, (m, ctx) -> saldo(m.saldo()));
		ClientPlayNetworking.registerGlobalReceiver(CajeroRed.RespuestaS2C.ID, (m, ctx) -> respuesta(m.ok(), m.clave()));
	}

	public static Identifier tex(String nombre) {
		return Identifier.of("fabisafio", "textures/gui/cajero/" + nombre + ".png");
	}

	public static Identifier icono(int i) {
		return ICONOS[i];
	}

	public static void saldo(long nuevo) {
		saldo = Math.max(0L, nuevo);
	}

	private static void abrir(BlockPos pos, long nuevoSaldo) {
		saldo = Math.max(0L, nuevoSaldo);
		MinecraftClient.getInstance().setScreen(new PantallaCajero(pos));
	}

	private static void respuesta(boolean ok, String clave) {
		if (MinecraftClient.getInstance().currentScreen instanceof PantallaCajero p) {
			p.recibirRespuesta(ok, clave);
		}
	}
}
