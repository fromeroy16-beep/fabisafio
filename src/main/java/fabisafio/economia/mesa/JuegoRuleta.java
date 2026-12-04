package fabisafio.economia.mesa;

import com.google.gson.JsonObject;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.server.network.ServerPlayerEntity;

/** Ruleta de casino fácil: se apuesta a rojo, negro o verde y la bola cae en una de las 20 casillas. */
final class JuegoRuleta extends Partida {
	private String eleccion = "";
	private String resultado = "";
	private int casilla = -1;
	private long apuesta;
	private long recibido;
	/** Cuántas veces se ha girado (la pantalla lo usa para animar solo los giros nuevos). */
	private int n;
	/** Los últimos resultados, el más nuevo al final (R, N o V). */
	private final StringBuilder historial = new StringBuilder();

	JuegoRuleta(Sesion ses) {
		super(ses);
	}

	private static String nombre(char c) {
		return c == 'R' ? "rojo" : (c == 'N' ? "negro" : "verde");
	}

	@Override
	void accion(ServerPlayerEntity p, String accion) {
		String[] t = accion.split(":");
		if (t.length != 3 || !t[0].equals("girar") || !(t[1].equals("rojo") || t[1].equals("negro") || t[1].equals("verde"))) {
			return;
		}
		long monto = Apuestas.monto(t[2]);
		if (!Apuestas.apostar(ses, p, monto)) {
			return;
		}
		ConfigApuestas cfg = ArchivoApuestas.get();
		String rueda = ConfigApuestas.casillas(cfg.ruletaVerdes);
		int idx = ThreadLocalRandom.current().nextInt(rueda.length());
		String res = nombre(rueda.charAt(idx));
		boolean gana = res.equals(t[1]);
		long paga = gana ? ConfigApuestas.pago(monto, res.equals("verde") ? cfg.ruletaVerde : cfg.ruletaRojoNegro) : 0L;
		eleccion = t[1];
		resultado = res;
		casilla = idx;
		apuesta = monto;
		recibido = paga;
		n++;
		historial.append(rueda.charAt(idx));
		if (historial.length() > 14) {
			historial.deleteCharAt(0);
		}
		Apuestas.liquidar(ses, p, monto, paga);
	}

	@Override
	void estado(JsonObject o, ServerPlayerEntity p) {
		ConfigApuestas cfg = ArchivoApuestas.get();
		o.addProperty("eleccion", eleccion);
		o.addProperty("n", n);
		o.addProperty("resultado", resultado);
		o.addProperty("casilla", casilla);
		o.addProperty("apuesta", apuesta);
		o.addProperty("recibido", recibido);
		o.addProperty("rueda", ConfigApuestas.casillas(cfg.ruletaVerdes));
		o.addProperty("pagoRN", cfg.ruletaRojoNegro);
		o.addProperty("pagoV", cfg.ruletaVerde);
		o.addProperty("historial", historial.toString());
	}
}
