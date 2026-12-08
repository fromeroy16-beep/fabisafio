package fabisafio.economia.mesa;

import com.google.gson.Gson;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Límites y pagos de las mesas. Los pagos se guardan en décimas (23 = ×2,3). Vive en el servidor
 * (config/fabisafio_apuestas.json) y los operadores lo editan desde el panel.
 */
public final class ConfigApuestas {
	public static final long LIMITE_MAXIMO = 1_000_000L;
	private static final Gson GSON = new Gson();

	public static class Limites {
		public long min = 1L;
		public long max = 500L;
	}

	/** Versión de los pagos por defecto: si el archivo guardado es de una anterior, los pagos pasan a los de esta (los límites no se tocan). */
	public static final int VERSION = 2;
	public int version;
	public Map<String, Limites> limites = new LinkedHashMap<>();
	/** Lo que paga cada color de la ruleta, en décimas (65 = ×6,5). Mismo orden que los colores de la rueda. */
	public int[] color = {65, 65, 65, 65, 65, 65, 65, 65};
	public int dadosBajo = 21;
	public int dadosAlto = 21;
	public int dadosSiete = 50;
	public int dadosDobles = 50;
	public int monedaPago = 19;
	/** Probabilidad (en %) de que la moneda caiga de canto: pierde quien apostó. */
	public int monedaCanto = 6;
	/** Ruleta de casino: lo que paga rojo o negro y lo que paga verde, en décimas (20 = ×2). */
	public int ruletaRojoNegro = 19;
	public int ruletaVerde = 200;
	/** Probabilidad (en %) de que salga verde; el resto se reparte mitad rojo, mitad negro. */
	public int ruletaVerdePct = 4;
	/** Cuántas de las 20 casillas de la rueda son verdes (par; el resto se reparte mitad rojas, mitad negras). */
	public int ruletaVerdes = 2;
	public static final int CASILLAS = 20;
	/** Cuántas partidas seguidas puede jugar cada jugador en cada juego antes de tener que esperar. */
	public int partidasMax = 4;
	/** Minutos de espera al llegar al máximo; después el contador empieza de cero. */
	public int esperaMin = 8;

	public static ConfigApuestas porDefecto() {
		return sanear(new ConfigApuestas());
	}

	public Limites de(JuegoMesa j) {
		Limites l = limites.get(j.id);
		return l == null ? new Limites() : l;
	}

	/** Un archivo guardado con pagos de una versión anterior: pasa a los pagos de ahora y conserva los límites. */
	public static ConfigApuestas migrar(ConfigApuestas c) {
		if (c.version >= VERSION) {
			return c;
		}
		ConfigApuestas n = new ConfigApuestas();
		n.limites = c.limites;
		n.partidasMax = c.partidasMax;
		n.esperaMin = c.esperaMin;
		return n;
	}

	public static ConfigApuestas sanear(ConfigApuestas c) {
		c.version = VERSION;
		if (c.limites == null) {
			c.limites = new LinkedHashMap<>();
		}
		Map<String, Limites> nuevos = new LinkedHashMap<>();
		for (JuegoMesa j : JuegoMesa.VALORES) {
			Limites l = c.limites.get(j.id);
			if (l == null) {
				l = new Limites();
			}
			l.min = Math.max(1L, Math.min(LIMITE_MAXIMO, l.min));
			l.max = Math.max(l.min, Math.min(LIMITE_MAXIMO, l.max));
			nuevos.put(j.id, l);
		}
		c.limites = nuevos;
		int[] col = new int[8];
		for (int i = 0; i < 8; i++) {
			int v = c.color != null && i < c.color.length ? c.color[i] : 70;
			col[i] = Math.max(11, Math.min(1000, v));
		}
		c.color = col;
		c.dadosBajo = Math.max(11, Math.min(1000, c.dadosBajo));
		c.dadosAlto = Math.max(11, Math.min(1000, c.dadosAlto));
		c.dadosSiete = Math.max(11, Math.min(1000, c.dadosSiete));
		c.dadosDobles = Math.max(11, Math.min(1000, c.dadosDobles));
		c.monedaPago = Math.max(11, Math.min(1000, c.monedaPago));
		c.monedaCanto = Math.max(0, Math.min(50, c.monedaCanto));
		c.ruletaRojoNegro = Math.max(11, Math.min(1000, c.ruletaRojoNegro));
		c.ruletaVerde = Math.max(11, Math.min(1000, c.ruletaVerde));
		c.ruletaVerdePct = Math.max(1, Math.min(20, c.ruletaVerdePct));
		c.ruletaVerdes = Math.max(2, Math.min(6, c.ruletaVerdes)) & ~1;
		c.partidasMax = Math.max(1, Math.min(1000, c.partidasMax));
		c.esperaMin = Math.max(1, Math.min(1440, c.esperaMin));
		return c;
	}

	public String aJson() {
		return GSON.toJson(this);
	}

	public static ConfigApuestas desdeJson(String json) {
		try {
			ConfigApuestas c = GSON.fromJson(json, ConfigApuestas.class);
			return c == null ? null : sanear(c);
		} catch (Exception e) {
			return null;
		}
	}

	/** Lo que se devuelve (apuesta incluida) por una apuesta que paga {@code decimas}/10. */
	public static long pago(long apuesta, int decimas) {
		return apuesta * decimas / 10L;
	}

	/** Cuánto devuelve en promedio por cada fabita una apuesta de dados que gana en {@code casos} de 36 y paga {@code decimas}/10. */
	public static double retorno(int casos, int decimas) {
		return casos / 36.0 * decimas / 10.0;
	}

	/** Las 20 casillas de la ruleta de casino, en orden: R rojo, N negro, V verde (los verdes repartidos parejo). */
	public static String casillas(int verdes) {
		char[] r = new char[CASILLAS];
		int paso = CASILLAS / Math.max(1, verdes);
		boolean rojo = true;
		for (int i = 0; i < CASILLAS; i++) {
			if (i % paso == 0 && i / paso < verdes) {
				r[i] = 'V';
			} else {
				r[i] = rojo ? 'R' : 'N';
				rojo = !rojo;
			}
		}
		return new String(r);
	}
}
