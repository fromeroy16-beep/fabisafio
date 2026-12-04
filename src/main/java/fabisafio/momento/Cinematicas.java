package fabisafio.momento;

import java.util.concurrent.ThreadLocalRandom;

/** Las 10 cinemáticas del Momento Peñis (grabadas del visor; vienen dentro del mod en assets/fabisafio/cine). */
public final class Cinematicas {
	public static final String[] IDS = {"espejo", "cambio", "detras", "sombra", "tele", "reloj", "marioneta", "tablero", "foto", "reflejo"};
	public static final String[] NOMBRES = {"El espejo", "El cambio", "Detrás de ti", "La sombra", "La tele", "El reloj", "La marioneta",
		"El tablero", "La foto", "El reflejo"};
	public static final String[] CORTOS = {"Espejo", "Cambio", "Detrás", "Sombra", "Tele", "Reloj", "Marioneta", "Tablero", "Foto",
		"Reflejo"};
	/** Lo que dura la animación de entrada antes de seguir (prototipo: TICKS_ANIMACION). */
	public static final int TICKS_ANIMACION = 316;
	/** Lo que dura cada una, en segundos. */
	private static final float[] DURA = {19.7F, 20.7F, 19.7F, 19.7F, 24.1F, 21.9F, 21.3F, 21.3F, 21.3F, 21.3F};
	private static int ultima = -1;

	private Cinematicas() {
	}

	public static int indice(String id) {
		for (int i = 0; i < IDS.length; i++) {
			if (IDS[i].equals(id)) {
				return i;
			}
		}
		return -1;
	}

	/** La pedida si existe; si no, una al azar que no repite la anterior. */
	public static String elegir(String pedida) {
		int i = indice(pedida);
		if (i < 0) {
			i = ThreadLocalRandom.current().nextInt(IDS.length - 1);
			if (ultima >= 0 && i >= ultima) {
				i++;
			}
		}
		ultima = i;
		return IDS[i];
	}

	public static int ticks(String id) {
		int i = indice(id);
		return i < 0 ? TICKS_ANIMACION : (int) Math.ceil(DURA[i] * 20.0F);
	}
}
