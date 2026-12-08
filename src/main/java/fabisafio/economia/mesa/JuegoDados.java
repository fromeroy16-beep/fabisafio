package fabisafio.economia.mesa;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * Dos dados. Se apuesta a una sola cosa por tirada: Bajo (2 a 6), Siete, Alto (8 a 12) y Dobles.
 * Apuestas: [bajo, siete, alto, dobles].
 */
final class JuegoDados extends Partida {
	private int d1;
	private int d2;
	private final long[] apuestas = new long[4];
	private long recibido;
	private boolean jugado;
	/** Cuántas veces se ha tirado (la pantalla lo usa para animar solo las tiradas nuevas). */
	private int n;

	JuegoDados(Sesion ses) {
		super(ses);
	}

	@Override
	void accion(ServerPlayerEntity p, String accion) {
		String[] t = accion.split(":");
		if (t.length != 2 || !t[0].equals("tirar")) {
			return;
		}
		String[] partes = t[1].split(",");
		if (partes.length != 4) {
			return;
		}
		long[] ap = new long[4];
		long total = 0L;
		for (int i = 0; i < 4; i++) {
			ap[i] = Apuestas.monto(partes[i]);
			if (ap[i] < 0L) {
				return;
			}
			if (ap[i] > 0L) {
				String error = Apuestas.revisar(ses, ap[i]);
				if (error != null) {
					ses.aviso = error;
					return;
				}
			}
			total += ap[i];
		}
		if (total <= 0L) {
			ses.aviso = "Elige a qué apostar";
			return;
		}
		int zonas = 0;
		for (long v : ap) {
			if (v > 0L) {
				zonas++;
			}
		}
		if (zonas > 1) {
			ses.aviso = "Solo una zona a la vez";
			return;
		}
		if (!Apuestas.cobrarPartida(ses, p, total)) {
			return;
		}
		ConfigApuestas cfg = ArchivoApuestas.get();
		ThreadLocalRandom r = ThreadLocalRandom.current();
		int a = 1 + r.nextInt(6);
		int b = 1 + r.nextInt(6);
		int suma = a + b;
		long paga = 0L;
		if (suma <= 6) {
			paga += ConfigApuestas.pago(ap[0], cfg.dadosBajo);
		}
		if (suma == 7) {
			paga += ConfigApuestas.pago(ap[1], cfg.dadosSiete);
		}
		if (suma >= 8) {
			paga += ConfigApuestas.pago(ap[2], cfg.dadosAlto);
		}
		if (a == b) {
			paga += ConfigApuestas.pago(ap[3], cfg.dadosDobles);
		}
		d1 = a;
		d2 = b;
		System.arraycopy(ap, 0, apuestas, 0, 4);
		recibido = paga;
		jugado = true;
		n++;
		Apuestas.liquidar(ses, p, total, paga);
	}

	@Override
	void estado(JsonObject o, ServerPlayerEntity p) {
		ConfigApuestas cfg = ArchivoApuestas.get();
		o.addProperty("jugado", jugado);
		o.addProperty("n", n);
		o.addProperty("d1", d1);
		o.addProperty("d2", d2);
		JsonArray ap = new JsonArray();
		for (long v : apuestas) {
			ap.add(v);
		}
		o.add("apuestas", ap);
		o.addProperty("recibido", recibido);
		JsonArray pagos = new JsonArray();
		pagos.add(cfg.dadosBajo);
		pagos.add(cfg.dadosSiete);
		pagos.add(cfg.dadosAlto);
		pagos.add(cfg.dadosDobles);
		o.add("pagos", pagos);
	}
}
