package fabisafio.economia.mesa;

import fabisafio.Fabisafio;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import net.fabricmc.loader.api.FabricLoader;

/** Anota cada apuesta cerrada (quién, dónde, cuánto puso y cuánto recibió) en config/fabisafio_apuestas.log. */
final class Registro {
	private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

	private Registro() {
	}

	static synchronized void anotar(String jugador, JuegoMesa juego, long apostado, long recibido) {
		Path ruta = FabricLoader.getInstance().getConfigDir().resolve("fabisafio_apuestas.log");
		String linea = LocalDateTime.now().format(HORA) + " | " + jugador + " | " + juego.id + " | puso " + apostado + " | recibió " + recibido + " | "
			+ (recibido - apostado >= 0 ? "+" : "") + (recibido - apostado) + System.lineSeparator();
		try {
			Files.writeString(ruta, linea, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
		} catch (IOException e) {
			Fabisafio.LOG.error("No se pudo escribir {}", ruta, e);
		}
	}
}
