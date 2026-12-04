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

/** El archivo config/fabisafio_tragamonedas.json: lo lee y lo guarda solo el servidor. */
public final class ArchivoCasino {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static ConfigTragamonedas actual;

	private ArchivoCasino() {
	}

	private static Path ruta() {
		return FabricLoader.getInstance().getConfigDir().resolve("fabisafio_tragamonedas.json");
	}

	public static synchronized void guardar(ConfigTragamonedas c) {
		actual = c;
		escribir(c);
	}

	private static void escribir(ConfigTragamonedas c) {
		try (Writer w = Files.newBufferedWriter(ruta())) {
			GSON.toJson(c, w);
		} catch (IOException e) {
			Fabisafio.LOG.error("No se pudo guardar {}", ruta(), e);
		}
	}

	public static synchronized ConfigTragamonedas get() {
		if (actual == null) {
			actual = cargar();
		}
		return actual;
	}

	private static ConfigTragamonedas cargar() {
		ConfigTragamonedas c = null;
		if (Files.exists(ruta())) {
			try (Reader r = Files.newBufferedReader(ruta())) {
				c = GSON.fromJson(r, ConfigTragamonedas.class);
			} catch (Exception e) {
				Fabisafio.LOG.error("No se pudo leer {}; se usa la tabla por defecto", ruta(), e);
			}
		}
		boolean porGuardar = false;
		if (c == null) {
			c = ConfigTragamonedas.porDefecto();
			porGuardar = true;
		} else if (c.version < ConfigTragamonedas.VERSION) {
			// formato anterior (con lista de premios): se deja una copia y se pasa al nuevo
			try {
				Files.copy(ruta(), ruta().resolveSibling("fabisafio_tragamonedas.viejo.json"), StandardCopyOption.REPLACE_EXISTING);
			} catch (IOException e) {
				Fabisafio.LOG.error("No se pudo copiar el archivo viejo del tragamonedas", e);
			}
			Fabisafio.LOG.info("[tragamonedas] archivo del formato anterior: queda una copia en fabisafio_tragamonedas.viejo.json y se usa la tabla nueva (el premio es el objeto que se repite)");
			porGuardar = true;
		}
		if (c.simbolos == null) {
			c.simbolos = new ArrayList<>();
		}
		c = ConfigTragamonedas.sanear(c);
		if (porGuardar) {
			escribir(c);
		}
		return c;
	}
}
