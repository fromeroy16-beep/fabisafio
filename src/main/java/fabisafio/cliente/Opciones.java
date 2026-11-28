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

	private Opciones() {
	}

	private static Path archivo() {
		return FabricLoader.getInstance().getConfigDir().resolve("fabisafio-cliente.properties");
	}

	public static void cargar() {
		Properties p = new Properties();
		try (Reader r = Files.newBufferedReader(archivo())) {
			p.load(r);
			ruletaHd = !"simple".equals(p.getProperty("ruleta", "hd"));
		} catch (IOException ignorado) {
		}
	}

	public static void guardar() {
		Properties p = new Properties();
		p.setProperty("ruleta", ruletaHd ? "hd" : "simple");
		try (Writer w = Files.newBufferedWriter(archivo())) {
			p.store(w, "Fabisafio");
		} catch (IOException ignorado) {
		}
	}
}
