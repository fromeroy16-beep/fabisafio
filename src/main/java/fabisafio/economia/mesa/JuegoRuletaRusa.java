package fabisafio.economia.mesa;

import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

/**
 * Ruleta rusa contra la casa: un revólver de seis recámaras con una sola bala, que se carga y se gira una vez.
 * Cada disparo que se aguanta sube lo que se cobra; en cualquier momento se puede retirar lo ganado, y si sale la bala
 * se pierde lo apostado (sin daño). El disparo donde sale la bala solo lo sabe esta clase: a las pantallas y a la escena
 * de la mesa ({@link RusaBE}) nunca les llega. La casa carga el revólver de modo que la bala sale más seguido en los primeros
 * disparos (ver {@link #PESO}) y el pago se calcula para devolver cerca del 85 % de lo apostado en los primeros escalones.
 */
final class JuegoRuletaRusa extends Partida {
	/** Probabilidad (en %) de que la bala salga en el disparo 1, 2, 3, 4 o 5, y de que no salga en ninguno de los cinco (el último valor). */
	static final int[] PESO = {30, 26, 20, 14, 8, 2};
	/**
	 * Lo que se cobra (en centésimas) al aguantar 1, 2, 3, 4 y 5 disparos. Según {@link #PESO} se aguanta 70, 44, 24, 10 y 2 de cada 100:
	 * los cuatro primeros devuelven el 85 % de lo justo y el quinto, que casi nadie alcanza, se deja en ×25.
	 */
	static final int[] PAGO = {121, 193, 354, 850, 2500};
	/** En qué momento del disparo suena el tiro (el mensaje llega justo después). */
	private static final int TIRO = 56;
	/** Las mesas que tienen una ronda en juego (posición -> jugador). Solo en la memoria del servidor. */
	private static final Map<Long, UUID> MESAS = new HashMap<>();

	private String fase = "apuesta";
	private long apuesta;
	private int k;
	/** En qué disparo (0 a 4) sale la bala; 5 si no sale en ninguno de los cinco que se pueden hacer. */
	private int balaEn;
	private int n;
	private String resultado = "";
	private long recibido;
	private long listoEn;
	private ServerWorld mundo;

	JuegoRuletaRusa(Sesion ses) {
		super(ses);
	}

	static void reiniciar() {
		MESAS.clear();
	}

	private static String mult(int cent) {
		return cent % 100 == 0 ? "×" + cent / 100 : "×" + cent / 100 + "," + String.format("%02d", cent % 100);
	}

	private RusaBE escena(ServerWorld w) {
		return w.getBlockEntity(ses.pos) instanceof RusaBE be ? be : null;
	}

	private boolean cargando(long ahora) {
		return fase.equals("cargando") && ahora < listoEn;
	}

	private boolean listo(long ahora) {
		return fase.equals("listo") || (fase.equals("cargando") && ahora >= listoEn);
	}

	@Override
	boolean enCurso() {
		return fase.equals("cargando") || fase.equals("listo");
	}

	@Override
	void accion(ServerPlayerEntity p, String accion) {
		mundo = p.getServerWorld();
		RusaBE be = escena(mundo);
		if (be == null) {
			ses.aviso = "Esta mesa no está lista";
			return;
		}
		long ahora = mundo.getTime();
		String[] t = accion.split(":");
		if (t.length == 0) {
			return;
		}
		if (be.resto(ahora) > 0) {
			ses.aviso = "Espera un momento";
			return;
		}
		switch (t[0]) {
			case "apostar" -> {
				if (t.length != 2 || enCurso()) {
					return;
				}
				UUID otro = MESAS.get(ses.pos.asLong());
				if (otro != null && !otro.equals(ses.jugador)) {
					ses.aviso = "Hay otra persona jugando en esta mesa";
					return;
				}
				long monto = Apuestas.monto(t[1]);
				if (!Apuestas.apostar(ses, p, monto)) {
					return;
				}
				ThreadLocalRandom r = ThreadLocalRandom.current();
				apuesta = monto;
				k = 0;
				int dado = r.nextInt(100);
				balaEn = PESO.length - 1;
				for (int i = 0, acum = 0; i < PESO.length; i++) {
					acum += PESO[i];
					if (dado < acum) {
						balaEn = i;
						break;
					}
				}
				n++;
				resultado = "";
				recibido = 0L;
				fase = "cargando";
				listoEn = ahora + RusaBE.CARGA;
				MESAS.put(ses.pos.asLong(), ses.jugador);
				be.cargar(ahora, ses.jugador.toString(), r.nextInt(6), (float) p.getX(), (float) p.getZ());
			}
			case "disparar" -> {
				if (!listo(ahora)) {
					ses.aviso = cargando(ahora) ? "El revólver se está cargando" : "Primero apuesta";
					return;
				}
				fase = "listo";
				if (k >= PAGO.length) {
					ses.aviso = "No hay más disparos: retírate";
					return;
				}
				boolean bang = k == balaEn;
				be.disparar(ahora, k, bang);
				if (bang) {
					fase = "fin";
					resultado = "bang";
					recibido = 0L;
					fabisafio.Fabisafio.LOG.info("[ruleta rusa] {}: la bala salió en el disparo {} (apostó {})", p.getName().getString(), k + 1, apuesta);
					MESAS.remove(ses.pos.asLong());
					Apuestas.liquidar(ses, p, apuesta, 0L);
					Apuestas.avisarDespues(ses.jugador, TIRO, "¡BANG! Perdiste " + apuesta, false);
				} else {
					k++;
					Apuestas.avisarDespues(ses.jugador, TIRO, "Clic · ahora cobras " + mult(PAGO[k - 1]), true);
				}
			}
			case "retirar" -> {
				if (!listo(ahora) || k <= 0) {
					return;
				}
				long paga = apuesta * PAGO[k - 1] / 100L;
				fase = "fin";
				resultado = "retiro";
				recibido = paga;
				MESAS.remove(ses.pos.asLong());
				fabisafio.Fabisafio.LOG.info("[ruleta rusa] {}: se retiró tras {} disparos; la bala estaba en el {} (apostó {})", p.getName().getString(), k,
					balaEn >= PAGO.length ? "ninguno de los cinco" : "disparo " + (balaEn + 1), apuesta);
				be.guardar(ahora, k);
				Apuestas.liquidar(ses, p, apuesta, paga);
				Apuestas.avisarDespues(ses.jugador, RusaBE.GUARDAR, "Te retiraste: ganaste +" + (paga - apuesta), true);
			}
			default -> {
			}
		}
	}

	@Override
	void estado(JsonObject o, ServerPlayerEntity p) {
		mundo = p.getServerWorld();
		long ahora = mundo.getTime();
		RusaBE be = escena(mundo);
		if (be != null && !enCurso() && !MESAS.containsKey(ses.pos.asLong()) && be.modo == RusaBE.ESPERA) {
			be.reposo();
		}
		String f = fase;
		if (f.equals("cargando") && ahora >= listoEn) {
			f = "listo";
		}
		o.addProperty("fase", f);
		o.addProperty("n", n);
		o.addProperty("apuesta", apuesta);
		o.addProperty("k", k);
		o.addProperty("resultado", resultado);
		o.addProperty("recibido", recibido);
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < PAGO.length; i++) {
			sb.append(i == 0 ? "" : ",").append(PAGO[i]);
		}
		o.addProperty("pagos", sb.toString());
		// cuánto falta para que termine lo que se ve en la mesa (ms): la pantalla bloquea los botones hasta entonces
		o.addProperty("resto", be == null ? 0L : be.resto(ahora) * 50L);
	}

	/** Se fue con la ronda a medias: se le devuelve lo que lleva (lo apostado si no alcanzó a disparar) y el revólver vuelve a la mesa. */
	@Override
	void abandonar() {
		if (!enCurso()) {
			return;
		}
		long paga = k > 0 ? apuesta * PAGO[k - 1] / 100L : apuesta;
		ServerPlayerEntity p = ses.server.getPlayerManager().getPlayer(ses.jugador);
		fase = "fin";
		resultado = "retiro";
		recibido = paga;
		MESAS.remove(ses.pos.asLong());
		if (mundo != null) {
			RusaBE be = escena(mundo);
			if (be != null) {
				be.guardar(mundo.getTime(), k);
			}
		}
		Apuestas.liquidar(ses, p, apuesta, paga);
	}
}
