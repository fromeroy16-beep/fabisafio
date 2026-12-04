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
	/** false = no ver el baile del Momento Chamis (el mensaje y la misión salen igual). */
	public static boolean verChamis = true;
	/** false = no mostrar el saldo de fabitas arriba a la derecha. */
	public static boolean verSaldo = true;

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
			verChamis = !"no".equals(p.getProperty("momento_chamis", "si"));
			verSaldo = !"no".equals(p.getProperty("saldo", "si"));
		} catch (IOException ignorado) {
		}
	}

	public static void guardar() {
		Properties p = new Properties();
		p.setProperty("ruleta", ruletaHd ? "hd" : "simple");
		p.setProperty("momento_chamis", verChamis ? "si" : "no");
		p.setProperty("saldo", verSaldo ? "si" : "no");
		try (Writer w = Files.newBufferedWriter(archivo())) {
			p.store(w, "Fabisafio");
		} catch (IOException ignorado) {
		}
	}
}
