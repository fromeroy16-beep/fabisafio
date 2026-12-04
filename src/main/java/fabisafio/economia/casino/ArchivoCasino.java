package fabisafio.economia.casino;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import fabisafio.Fabisafio;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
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
		if (c == null) {
			c = ConfigTragamonedas.porDefecto();
			try (Writer w = Files.newBufferedWriter(ruta())) {
				GSON.toJson(c, w);
			} catch (IOException e) {
				Fabisafio.LOG.error("No se pudo crear {}", ruta(), e);
			}
		}
		if (c.simbolos == null || c.simbolos.isEmpty()) {
			c.simbolos = ConfigTragamonedas.porDefecto().simbolos;
		}
		if (c.simbolos.size() > ConfigTragamonedas.MAX_SIMBOLOS) {
			c.simbolos = new ArrayList<>(c.simbolos.subList(0, ConfigTragamonedas.MAX_SIMBOLOS));
		}
		if (c.premios == null) {
			c.premios = new ArrayList<>();
		}
		return ConfigTragamonedas.sanear(c);
	}
}
