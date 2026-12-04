package fabisafio.pool;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import fabisafio.Fabisafio;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** El archivo config/fabisafio_pool.json: solo lo lee y lo guarda el servidor. */
public final class ArchivoPool {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static ConfigPool actual;

	private ArchivoPool() {
	}

	private static Path ruta() {
		return FabricLoader.getInstance().getConfigDir().resolve("fabisafio_pool.json");
	}

	public static synchronized ConfigPool get() {
		if (actual == null) {
			actual = cargar();
		}
		return actual;
	}

	public static synchronized void guardar(ConfigPool c) {
		actual = c;
		try (Writer w = Files.newBufferedWriter(ruta())) {
			GSON.toJson(c, w);
		} catch (IOException e) {
			Fabisafio.LOG.error("No se pudo guardar {}", ruta(), e);
		}
	}

	private static ConfigPool cargar() {
		ConfigPool c = null;
		if (Files.exists(ruta())) {
			try (Reader r = Files.newBufferedReader(ruta())) {
				c = GSON.fromJson(r, ConfigPool.class);
			} catch (Exception e) {
				Fabisafio.LOG.error("No se pudo leer {}; se usan los valores por defecto", ruta(), e);
			}
		}
		if (c == null) {
			c = ConfigPool.sanear(new ConfigPool());
			guardar(c);
			return c;
		}
		return ConfigPool.sanear(c);
	}
}
