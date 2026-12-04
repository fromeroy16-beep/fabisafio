package fabisafio.pool;

import com.google.gson.Gson;

/** Los límites de la mesa de pool (config/fabisafio_pool.json). Vive en el servidor. */
public final class ConfigPool {
	private static final Gson GSON = new Gson();
	public long apuestaMin = 10L;
	public long apuestaMax = 1000L;
	/** Lo que se queda la casa del pozo, en %. Esas fabitas desaparecen. */
	public int comision = 5;
	/** Segundos para tirar; si se pasan dos veces seguidas, pierde. */
	public int turnoSegundos = 60;
	/** Segundos que un reto espera rival antes de devolverse. */
	public int retoSegundos = 120;

	public static ConfigPool sanear(ConfigPool c) {
		c.apuestaMin = Math.max(1L, Math.min(1_000_000L, c.apuestaMin));
		c.apuestaMax = Math.max(c.apuestaMin, Math.min(1_000_000L, c.apuestaMax));
		c.comision = Math.max(0, Math.min(50, c.comision));
		c.turnoSegundos = Math.max(10, Math.min(600, c.turnoSegundos));
		c.retoSegundos = Math.max(15, Math.min(1800, c.retoSegundos));
		return c;
	}

	public String aJson() {
		return GSON.toJson(this);
	}
}
