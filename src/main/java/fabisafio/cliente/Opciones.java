package fabisafio.cliente;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

/** Opciones de cada jugador (en su PC). */
public final class Opciones {
	/** true = ruleta HD del prototipo; false = ruleta simple (para PCs con menos recursos). */
	public static boolean ruletaHd = true;
	/** false = no mostrar el saldo de fabitas arriba a la derecha. */
	public static boolean verSaldo = true;
	/** Calidad de los efectos grandes (meteoritos, agujeros negros, supernova): 0 = baja, 1 = media, 2 = alta, 3 = mínima. */
	public static int calidad = 1;
	/** La versión más ligera: bloques, esferas y anillos simples, sin shaders pesados ni texturas grandes. */
	public static final int MINIMA = 3;
	/** true = de noche se ve el cielo rosado-morado con estrellas (sin nubes); false = el cielo normal de Minecraft. */
	public static boolean cieloMorado = true;
	/** Aspecto del panel de las mesas: textura (Madera), letra (Rajdhani) y diseño (Cajas). */
	public static int mesaTextura = 5;
	public static int mesaLetra = 1;
	public static int mesaDiseno = 0;
	/** Volumen (25 a 100 %, nunca en silencio) de la ruleta, la campana de los anuncios y los sonidos de los Momentos Peñis. */
	public static int volumenRuleta = 100;
	public static final int VOLUMEN_MIN = 25;

	private Opciones() {
	}

	/** Los sonidos que baja el volumen de la ruleta. */
	public static boolean deRuleta(net.minecraft.util.Identifier id) {
		if (id == null || !id.getNamespace().equals("fabisafio")) {
			return false;
		}
		String p = id.getPath();
		return p.equals("ruleta") || p.equals("notificacion_mensaje") || p.startsWith("momento_penis.");
	}

	public static boolean minima() {
		return calidad == MINIMA;
	}

	/** Para los dibujos que solo conocen baja, media y alta: la mínima cuenta como baja. */
	public static int base() {
		return calidad == MINIMA ? 0 : calidad;
	}

	private static Path archivo() {
		return FabricLoader.getInstance().getConfigDir().resolve("fabisafio-cliente.properties");
	}

	private static int entero(Properties p, String clave, int defecto, int max) {
		try {
			return Math.max(0, Math.min(max, Integer.parseInt(p.getProperty(clave, String.valueOf(defecto)).trim())));
		} catch (NumberFormatException ex) {
			return defecto;
		}
	}

	public static void cargar() {
		Properties p = new Properties();
		try (Reader r = Files.newBufferedReader(archivo())) {
			p.load(r);
			ruletaHd = !"simple".equals(p.getProperty("ruleta", "hd"));
			verSaldo = !"no".equals(p.getProperty("saldo", "si"));
			calidad = entero(p, "calidad_efectos", 1, 3);
			cieloMorado = !"normal".equals(p.getProperty("cielo", "morado"));
			mesaTextura = entero(p, "mesa_textura", 5, 6);
			mesaLetra = entero(p, "mesa_letra", 1, 3);
			mesaDiseno = entero(p, "mesa_diseno", 0, 5);
			volumenRuleta = Math.max(VOLUMEN_MIN, entero(p, "volumen_ruleta", 100, 100));
		} catch (IOException ignorado) {
		}
	}

	public static void guardar() {
		Properties p = new Properties();
		p.setProperty("ruleta", ruletaHd ? "hd" : "simple");
		p.setProperty("saldo", verSaldo ? "si" : "no");
		p.setProperty("calidad_efectos", String.valueOf(calidad));
		p.setProperty("cielo", cieloMorado ? "morado" : "normal");
		p.setProperty("mesa_textura", String.valueOf(mesaTextura));
		p.setProperty("mesa_letra", String.valueOf(mesaLetra));
		p.setProperty("mesa_diseno", String.valueOf(mesaDiseno));
		p.setProperty("volumen_ruleta", String.valueOf(volumenRuleta));
		try (Writer w = Files.newBufferedWriter(archivo())) {
			p.store(w, "Fabisafio");
		} catch (IOException ignorado) {
		}
	}
}
