package fabisafio.economia.mesa;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * Blackjack contra la casa. Cada jugador tiene su propia mano (sin turnos). Mazo de 6 barajas barajado en cada mano;
 * la casa pide con 17 blando y se planta en 17 duro; gana 1 a 1, el blackjack natural paga 6 a 5 y el empate devuelve lo apostado.
 * Se puede pedir, plantarse, doblar (con las dos primeras cartas) y dividir una vez.
 */
final class JuegoBlackjack extends Partida {
	private enum Fase {
		APUESTA, JUGANDO, FIN
	}

	private static final class Mano {
		final List<Integer> cartas = new ArrayList<>();
		long apuesta;
		boolean terminada;
		boolean doblada;
		boolean blackjack;
		boolean deSplit;
		String resultado = "";
		long pago;
	}

	private static final String[] RANGOS = {"A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K"};
	private static final String[] PALOS = {"S", "H", "D", "C"};

	private Fase fase = Fase.APUESTA;
	private final List<Mano> manos = new ArrayList<>();
	private final List<Integer> crupier = new ArrayList<>();
	private List<Integer> zapato = new ArrayList<>();
	private int activa;
	private long ultimaApuesta;
	/** Todo lo que lleva puesto en esta mano (apuesta, dobles y divisiones). */
	private long apostadoTotal;

	JuegoBlackjack(Sesion ses) {
		super(ses);
	}

	// ---- cartas ----

	private static String texto(int c) {
		return RANGOS[c % 13] + PALOS[c / 13 % 4];
	}

	private static int puntos(int c) {
		return Math.min(10, c % 13 + 1);
	}

	private static int valor(List<Integer> cartas) {
		int total = 0;
		int ases = 0;
		for (int c : cartas) {
			if (c % 13 == 0) {
				ases++;
				total += 11;
			} else {
				total += puntos(c);
			}
		}
		while (total > 21 && ases > 0) {
			total -= 10;
			ases--;
		}
		return total;
	}

	private static boolean blando(List<Integer> cartas) {
		int total = 0;
		int ases = 0;
		for (int c : cartas) {
			if (c % 13 == 0) {
				ases++;
				total += 11;
			} else {
				total += puntos(c);
			}
		}
		while (total > 21 && ases > 0) {
			total -= 10;
			ases--;
		}
		return ases > 0;
	}

	private int sacar() {
		if (zapato.isEmpty()) {
			zapato = nuevoZapato();
		}
		return zapato.remove(zapato.size() - 1);
	}

	private static List<Integer> nuevoZapato() {
		List<Integer> z = new ArrayList<>(312);
		for (int i = 0; i < 312; i++) {
			z.add(i % 52);
		}
		Collections.shuffle(z, ThreadLocalRandom.current());
		return z;
	}

	// ---- jugadas ----

	@Override
	boolean enCurso() {
		return fase == Fase.JUGANDO;
	}

	@Override
	void accion(ServerPlayerEntity p, String accion) {
		String[] t = accion.split(":");
		switch (t[0]) {
			case "apostar" -> {
				if (t.length != 2 || fase == Fase.JUGANDO) {
					return;
				}
				long m = Apuestas.monto(t[1]);
				if (Apuestas.apostar(ses, p, m)) {
					repartir(p, m);
				}
			}
			case "pedir" -> {
				Mano m = actual();
				if (m == null) {
					return;
				}
				m.cartas.add(sacar());
				int v = valor(m.cartas);
				if (v > 21) {
					m.terminada = true;
					m.resultado = "pasada";
					avanzar(p);
				} else if (v == 21) {
					m.terminada = true;
					avanzar(p);
				}
			}
			case "plantarse" -> {
				Mano m = actual();
				if (m != null) {
					m.terminada = true;
					avanzar(p);
				}
			}
			case "doblar" -> {
				Mano m = actual();
				if (m == null || m.cartas.size() != 2 || m.doblada || !Apuestas.cobrar(ses, p, m.apuesta)) {
					return;
				}
				apostadoTotal += m.apuesta;
				m.apuesta *= 2L;
				m.doblada = true;
				m.cartas.add(sacar());
				m.terminada = true;
				if (valor(m.cartas) > 21) {
					m.resultado = "pasada";
				}
				avanzar(p);
			}
			case "dividir" -> dividir(p);
			default -> {
			}
		}
	}

	private Mano actual() {
		return fase == Fase.JUGANDO && activa < manos.size() && !manos.get(activa).terminada ? manos.get(activa) : null;
	}

	private void repartir(ServerPlayerEntity p, long monto) {
		manos.clear();
		crupier.clear();
		zapato = nuevoZapato();
		activa = 0;
		ultimaApuesta = monto;
		apostadoTotal = monto;
		Mano m = new Mano();
		m.apuesta = monto;
		m.cartas.add(sacar());
		crupier.add(sacar());
		m.cartas.add(sacar());
		crupier.add(sacar());
		manos.add(m);
		fase = Fase.JUGANDO;
		boolean jugadorBj = valor(m.cartas) == 21;
		boolean casaBj = valor(crupier) == 21;
		m.blackjack = jugadorBj;
		if (jugadorBj || casaBj) {
			m.terminada = true;
			resolver(p);
		} else if (valor(m.cartas) == 21) {
			avanzar(p);
		}
	}

	private void dividir(ServerPlayerEntity p) {
		Mano m = actual();
		if (m == null || manos.size() != 1 || m.cartas.size() != 2 || puntos(m.cartas.get(0)) != puntos(m.cartas.get(1)) || !Apuestas.cobrar(ses, p, m.apuesta)) {
			return;
		}
		apostadoTotal += m.apuesta;
		boolean ases = m.cartas.get(0) % 13 == 0;
		Mano b = new Mano();
		b.apuesta = m.apuesta;
		b.deSplit = true;
		m.deSplit = true;
		b.cartas.add(m.cartas.remove(1));
		m.cartas.add(sacar());
		manos.add(b);
		if (ases) {
			// con ases se da una sola carta a cada mano y se plantan
			b.cartas.add(sacar());
			m.terminada = true;
			b.terminada = true;
		} else if (valor(m.cartas) == 21) {
			m.terminada = true;
		}
		avanzar(p);
	}

	/** Pasa a la siguiente mano que siga abierta; si ya no queda ninguna, juega la casa y se paga. */
	private void avanzar(ServerPlayerEntity p) {
		while (activa < manos.size() && manos.get(activa).terminada) {
			activa++;
		}
		if (activa < manos.size()) {
			Mano m = manos.get(activa);
			if (m.cartas.size() == 1) {
				m.cartas.add(sacar());
				if (valor(m.cartas) == 21) {
					m.terminada = true;
					avanzar(p);
				}
			}
			return;
		}
		boolean algunaViva = false;
		for (Mano m : manos) {
			if (!"pasada".equals(m.resultado)) {
				algunaViva = true;
			}
		}
		if (algunaViva) {
			while (valor(crupier) < 17 || (valor(crupier) == 17 && blando(crupier))) {
				crupier.add(sacar());
			}
		}
		resolver(p);
	}

	private void resolver(ServerPlayerEntity p) {
		int casa = valor(crupier);
		boolean casaBj = crupier.size() == 2 && casa == 21;
		long retorno = 0L;
		for (Mano m : manos) {
			int v = valor(m.cartas);
			long pago;
			String res;
			if ("pasada".equals(m.resultado) || v > 21) {
				res = "pasada";
				pago = 0L;
			} else if (casaBj) {
				res = m.blackjack ? "empata" : "pierde";
				pago = m.blackjack ? m.apuesta : 0L;
			} else if (m.blackjack) {
				res = "blackjack";
				pago = m.apuesta + m.apuesta * 6L / 5L;
			} else if (casa > 21 || v > casa) {
				res = "gana";
				pago = m.apuesta * 2L;
			} else if (v == casa) {
				res = "empata";
				pago = m.apuesta;
			} else {
				res = "pierde";
				pago = 0L;
			}
			m.resultado = res;
			m.pago = pago;
			retorno += pago;
		}
		fase = Fase.FIN;
		long apostado = apostadoTotal;
		apostadoTotal = 0L;
		Apuestas.liquidar(ses, p, apostado, retorno);
	}

	@Override
	void abandonar() {
		if (fase != Fase.JUGANDO) {
			return;
		}
		for (Mano m : manos) {
			if (m.cartas.size() == 1) {
				m.cartas.add(sacar());
			}
			m.terminada = true;
			if (valor(m.cartas) > 21) {
				m.resultado = "pasada";
			}
		}
		activa = manos.size();
		avanzar(ses.server.getPlayerManager().getPlayer(ses.jugador));
	}

	// ---- estado hacia la pantalla ----

	@Override
	void estado(JsonObject o, ServerPlayerEntity p) {
		o.addProperty("fase", fase.name().toLowerCase());
		JsonArray cr = new JsonArray();
		for (int i = 0; i < crupier.size(); i++) {
			// mientras se juega, la segunda carta de la casa no sale del servidor
			cr.add(fase == Fase.JUGANDO && i == 1 ? "??" : texto(crupier.get(i)));
		}
		o.add("crupier", cr);
		o.addProperty("crupierValor", fase == Fase.JUGANDO ? puntosVista() : valor(crupier));
		JsonArray ms = new JsonArray();
		for (Mano m : manos) {
			JsonObject e = new JsonObject();
			JsonArray cs = new JsonArray();
			for (int c : m.cartas) {
				cs.add(texto(c));
			}
			e.add("cartas", cs);
			e.addProperty("valor", valor(m.cartas));
			e.addProperty("blando", blando(m.cartas));
			e.addProperty("apuesta", m.apuesta);
			e.addProperty("doblada", m.doblada);
			e.addProperty("resultado", m.resultado);
			e.addProperty("pago", m.pago);
			ms.add(e);
		}
		o.add("manos", ms);
		o.addProperty("activa", activa);
		Mano m = actual();
		long dispo = p == null ? 0L : Apuestas.disponible(p, ses);
		o.addProperty("puedeDoblar", m != null && m.cartas.size() == 2 && !m.doblada && dispo >= m.apuesta);
		o.addProperty("puedeDividir", m != null && manos.size() == 1 && m.cartas.size() == 2 && puntos(m.cartas.get(0)) == puntos(m.cartas.get(1)) && dispo >= m.apuesta);
		o.addProperty("ultima", ultimaApuesta);
	}

	/** Lo que vale la carta de la casa que está a la vista. */
	private int puntosVista() {
		return crupier.isEmpty() ? 0 : valor(List.of(crupier.get(0)));
	}
}
