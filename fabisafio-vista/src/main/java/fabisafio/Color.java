package fabisafio;

import net.minecraft.util.Formatting;

/** Colores de la ruleta. El orden es el de las casillas de la rueda HD: no cambiarlo. */
public enum Color {
	ROJO("rojo", 0xF8283C, "Momento Peñis", "MOMENTO PEÑIS:", "Roja", Formatting.RED, 0xFF1414),
	ROSA("rosa", 0xF538E6, "Momento Chamis", "MOMENTO CHAMIS:", "Rosa", Formatting.LIGHT_PURPLE, 0xFF1EB0),
	MORADO("morado", 0xB015F0, "Sanción", "SANCIÓN:", "Morada", Formatting.DARK_PURPLE, 0xB013F0),
	AZUL("azul", 0x3366FF, "Evento especial", "EVENTO ESPECIAL:", "Azul", Formatting.BLUE, 0x2B2BFF),
	CIAN("cian", 0x2EC8E0, "Misión del día", "MISIÓN DEL DÍA:", "Cian", Formatting.AQUA, 0x00E0FF),
	VERDE("verde", 0x1EC84A, "Anuncio", "ANUNCIO:", "Verde", Formatting.GREEN, 0x10E020),
	AMARILLO("amarillo", 0xFFE600, "Nuevo mob", "NUEVO MOB:", "Amarilla", Formatting.YELLOW, 0xFFE600),
	NARANJA("naranja", 0xFF8A1E, "Cambio de dificultad", "CAMBIO DE DIFICULTAD:", "Naranja", Formatting.GOLD, 0xFDA826);

	public static final Color[] VALUES = values();
	public final String id;
	public final int rgb;
	public final String nombre;
	public final String encabezado;
	public final String ruleta;
	public final Formatting texto;
	public final int titulo;

	Color(String id, int rgb, String nombre, String encabezado, String ruleta, Formatting texto, int titulo) {
		this.id = id;
		this.rgb = rgb;
		this.nombre = nombre;
		this.encabezado = encabezado;
		this.ruleta = ruleta;
		this.texto = texto;
		this.titulo = titulo;
	}

	public static Color byIndex(int i) {
		return VALUES[Math.floorMod(i, VALUES.length)];
	}

	public String fuente() {
		return "rotulo_" + id;
	}
}
