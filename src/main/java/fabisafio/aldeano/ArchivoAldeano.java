package fabisafio.aldeano;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import fabisafio.Fabisafio;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** El archivo config/fabisafio_aldeano.json: solo lo lee y lo guarda el servidor. */
public final class ArchivoAldeano {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static ConfigAldeano actual;

	private ArchivoAldeano() {
	}

	private static Path ruta() {
		return FabricLoader.getInstance().getConfigDir().resolve("fabisafio_aldeano.json");
	}

	public static synchronized ConfigAldeano get() {
		if (actual == null) {
			actual = cargar();
		}
		return actual;
	}

	public static synchronized void guardar(ConfigAldeano c) {
		actual = c;
		try (Writer w = Files.newBufferedWriter(ruta())) {
			GSON.toJson(c, w);
		} catch (IOException e) {
			Fabisafio.LOG.error("No se pudo guardar {}", ruta(), e);
		}
	}

	private static ConfigAldeano cargar() {
		ConfigAldeano c = null;
		if (Files.exists(ruta())) {
			try (Reader r = Files.newBufferedReader(ruta())) {
				c = GSON.fromJson(r, ConfigAldeano.class);
			} catch (Exception e) {
				Fabisafio.LOG.error("No se pudo leer {}; se usan los tratos por defecto", ruta(), e);
			}
		}
		if (c == null) {
			c = ConfigAldeano.porDefecto();
			guardar(c);
			return c;
		}
		return ConfigAldeano.sanear(c);
	}
}
