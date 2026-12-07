package fabisafio.economia.mesa;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import fabisafio.Fabisafio;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** El archivo config/fabisafio_apuestas.json: solo lo lee y lo guarda el servidor. */
public final class ArchivoApuestas {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static ConfigApuestas actual;

	private ArchivoApuestas() {
	}

	private static Path ruta() {
		return FabricLoader.getInstance().getConfigDir().resolve("fabisafio_apuestas.json");
	}

	public static synchronized ConfigApuestas get() {
		if (actual == null) {
			actual = cargar();
		}
		return actual;
	}

	public static synchronized void guardar(ConfigApuestas c) {
		actual = c;
		try (Writer w = Files.newBufferedWriter(ruta())) {
			GSON.toJson(c, w);
		} catch (IOException e) {
			Fabisafio.LOG.error("No se pudo guardar {}", ruta(), e);
		}
	}

	private static ConfigApuestas cargar() {
		ConfigApuestas c = null;
		if (Files.exists(ruta())) {
			try (Reader r = Files.newBufferedReader(ruta())) {
				c = GSON.fromJson(r, ConfigApuestas.class);
			} catch (Exception e) {
				Fabisafio.LOG.error("No se pudo leer {}; se usan los valores por defecto", ruta(), e);
			}
		}
		if (c == null) {
			c = ConfigApuestas.porDefecto();
			guardar(c);
			return c;
		}
		if (c.version < ConfigApuestas.VERSION) {
			Fabisafio.LOG.info("[apuestas] pagos de una versión anterior: pasan a los nuevos (más difíciles); los límites se conservan");
			c = ConfigApuestas.sanear(ConfigApuestas.migrar(c));
			guardar(c);
			return c;
		}
		return ConfigApuestas.sanear(c);
	}
}
