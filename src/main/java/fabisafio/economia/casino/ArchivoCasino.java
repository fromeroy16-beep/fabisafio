package fabisafio.economia.casino;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import fabisafio.Fabisafio;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Los archivos config/fabisafio_tragamonedas.json (clásica), fabisafio_tragamonedas_aurorita.json y
 * fabisafio_tragamonedas_negra.json: los lee y los guarda solo el servidor.
 */
public final class ArchivoCasino {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final String[] ARCHIVOS = {"fabisafio_tragamonedas.json", "fabisafio_tragamonedas_aurorita.json", "fabisafio_tragamonedas_negra.json"};
	private static final ConfigTragamonedas[] actual = new ConfigTragamonedas[3];

	private ArchivoCasino() {
	}

	private static int limitar(int nivel) {
		return Math.max(0, Math.min(2, nivel));
	}

	private static Path ruta(int nivel) {
		return FabricLoader.getInstance().getConfigDir().resolve(ARCHIVOS[limitar(nivel)]);
	}

	public static synchronized void guardar(ConfigTragamonedas c) {
		int n = limitar(c.nivel);
		actual[n] = c;
		escribir(n, c);
	}

	private static void escribir(int nivel, ConfigTragamonedas c) {
		try (Writer w = Files.newBufferedWriter(ruta(nivel))) {
			GSON.toJson(c, w);
		} catch (IOException e) {
			Fabisafio.LOG.error("No se pudo guardar {}", ruta(nivel), e);
		}
	}

	/** La tabla de la tragamonedas clásica. */
	public static synchronized ConfigTragamonedas get() {
		return get(0);
	}

	public static synchronized ConfigTragamonedas get(int nivel) {
		int n = limitar(nivel);
		if (actual[n] == null) {
			actual[n] = cargar(n);
		}
		return actual[n];
	}

	private static ConfigTragamonedas cargar(int nivel) {
		Path ruta = ruta(nivel);
		ConfigTragamonedas c = null;
		if (Files.exists(ruta)) {
			try (Reader r = Files.newBufferedReader(ruta)) {
				c = GSON.fromJson(r, ConfigTragamonedas.class);
			} catch (Exception e) {
				Fabisafio.LOG.error("No se pudo leer {}; se usa la tabla por defecto", ruta, e);
			}
		}
		boolean porGuardar = false;
		if (c == null) {
			c = ConfigTragamonedas.porDefecto(nivel);
			porGuardar = true;
		} else if (c.version < ConfigTragamonedas.VERSION) {
			// formato anterior (con lista de premios): se deja una copia y se pasa al nuevo
			try {
				Files.copy(ruta, ruta.resolveSibling("fabisafio_tragamonedas.viejo.json"), StandardCopyOption.REPLACE_EXISTING);
			} catch (IOException e) {
				Fabisafio.LOG.error("No se pudo copiar el archivo viejo del tragamonedas", e);
			}
			Fabisafio.LOG.info("[tragamonedas] archivo del formato anterior: queda una copia en fabisafio_tragamonedas.viejo.json y se usa la tabla nueva (el premio es el objeto que se repite)");
			porGuardar = true;
		}
		if (c.simbolos == null) {
			c.simbolos = new ArrayList<>();
		}
		c.nivel = nivel;
		c = ConfigTragamonedas.sanear(c);
		if (porGuardar) {
			escribir(nivel, c);
		}
		return c;
	}
}
