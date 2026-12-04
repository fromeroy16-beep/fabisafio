package fabisafio.economia.mesa;

import com.google.gson.JsonObject;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * Ruleta de casino fácil: se apuesta a rojo, negro o verde y la bola cae en una de las 20 casillas.
 * La mesa gira una vez a la vez y todos los que están cerca ven la rueda y la bola (el giro vive en {@link RuletaBE}).
 */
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
		net.minecraft.server.world.ServerWorld mundo = p.getServerWorld();
		if (!(mundo.getBlockEntity(ses.pos) instanceof RuletaBE be)) {
			ses.aviso = "Esta ruleta no está lista";
			return;
		}
		if (be.ocupada(mundo.getTime())) {
			ses.aviso = "La ruleta está girando";
			return;
		}
		if (!Apuestas.apostar(ses, p, monto)) {
			return;
		}
		ConfigApuestas cfg = ArchivoApuestas.get();
		String rueda = ConfigApuestas.casillas(cfg.ruletaVerdes);
		// el color sale por probabilidad (verde poco seguido); la bola cae en una casilla de ese color
		ThreadLocalRandom azar = ThreadLocalRandom.current();
		int tirada = azar.nextInt(10000);
		char salio = tirada < cfg.ruletaVerdePct * 100 ? 'V' : (azar.nextBoolean() ? 'R' : 'N');
		int cuantas = 0;
		for (int i = 0; i < rueda.length(); i++) {
			if (rueda.charAt(i) == salio) {
				cuantas++;
			}
		}
		int elegida = azar.nextInt(Math.max(1, cuantas));
		int idx = 0;
		for (int i = 0; i < rueda.length(); i++) {
			if (rueda.charAt(i) == salio && elegida-- == 0) {
				idx = i;
				break;
			}
		}
		be.girar(mundo.getTime(), idx, rueda);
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
		// el resultado le llega al terminar el giro, por si cerró la pantalla para mirar la mesa
		Apuestas.avisarDespues(ses.jugador, RuletaBE.DURACION, "Salió " + res.toUpperCase() + " · "
			+ (paga > monto ? "ganaste +" + (paga - monto) : "perdiste " + monto), paga > monto);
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
		// cuánto falta para que la mesa deje girar otra (ms); la pantalla bloquea las apuestas hasta entonces
		long resto = 0L;
		if (p.getServerWorld().getBlockEntity(ses.pos) instanceof RuletaBE be) {
			resto = be.resto(p.getServerWorld().getTime()) * 50L;
			if (!be.ocupada(p.getServerWorld().getTime())) {
				be.poner(ConfigApuestas.casillas(cfg.ruletaVerdes));
			}
		}
		o.addProperty("resto", resto);
	}
}
