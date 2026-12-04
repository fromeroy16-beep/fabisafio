package fabisafio.economia.mesa;

import com.google.gson.JsonObject;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.server.network.ServerPlayerEntity;

/** Cara o cruz: se elige un lado y se apuesta; paga lo que diga la config y a veces cae de canto (pierde). */
final class JuegoMoneda extends Partida {
	private String eleccion = "";
	private String resultado = "";
	private long apuesta;
	private long recibido;
	/** Cuántas veces seguidas lleva ganando (solo para mostrar). */
	private int racha;
	/** Cuántas veces se ha tirado (la pantalla lo usa para animar solo las tiradas nuevas). */
	private int n;

	JuegoMoneda(Sesion ses) {
		super(ses);
	}

	@Override
	void accion(ServerPlayerEntity p, String accion) {
		String[] t = accion.split(":");
		if (t.length != 3 || !t[0].equals("tirar") || !(t[1].equals("cara") || t[1].equals("cruz"))) {
			return;
		}
		long monto = Apuestas.monto(t[2]);
		if (!Apuestas.apostar(ses, p, monto)) {
			return;
		}
		ConfigApuestas cfg = ArchivoApuestas.get();
		ThreadLocalRandom r = ThreadLocalRandom.current();
		String res = r.nextInt(10000) < cfg.monedaCanto * 100 ? "canto" : (r.nextBoolean() ? "cara" : "cruz");
		boolean gana = res.equals(t[1]);
		long paga = gana ? ConfigApuestas.pago(monto, cfg.monedaPago) : 0L;
		eleccion = t[1];
		resultado = res;
		apuesta = monto;
		recibido = paga;
		racha = gana ? racha + 1 : 0;
		n++;
		Apuestas.liquidar(ses, p, monto, paga);
	}

	@Override
	void estado(JsonObject o, ServerPlayerEntity p) {
		o.addProperty("eleccion", eleccion);
		o.addProperty("n", n);
		o.addProperty("resultado", resultado);
		o.addProperty("apuesta", apuesta);
		o.addProperty("recibido", recibido);
		o.addProperty("racha", racha);
		o.addProperty("pago", ArchivoApuestas.get().monedaPago);
		o.addProperty("canto", ArchivoApuestas.get().monedaCanto);
	}
}
