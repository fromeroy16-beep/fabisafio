package fabisafio.bestias;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.command.CommandManager;
import net.minecraft.text.Text;

/** /bestias vuelo si|no: el nautilus puede salir del agua y perseguir por el aire. Se guarda en config/fabisafio-bestias.properties. */
public final class Config {
	public static volatile boolean vuelo = true;

	private Config() {
	}

	private static Path archivo() {
		return FabricLoader.getInstance().getConfigDir().resolve("fabisafio-bestias.properties");
	}

	static void cargar() {
		Properties p = new Properties();
		try (Reader r = Files.newBufferedReader(archivo())) {
			p.load(r);
		} catch (IOException e) {
			// no hay archivo: valores por defecto
		}
		vuelo = Boolean.parseBoolean(p.getProperty("nautilus.vuelo", "true"));
	}

	private static void guardar() {
		Properties p = new Properties();
		p.setProperty("nautilus.vuelo", String.valueOf(vuelo));
		try (Writer w = Files.newBufferedWriter(archivo())) {
			p.store(w, "Fabisafio bestias");
		} catch (IOException e) {
			// sin guardar
		}
	}

	static void registrar() {
		cargar();
		CommandRegistrationCallback.EVENT.register((d, acceso, entorno) -> d.register(CommandManager.literal("bestias")
			.requires(s -> s.hasPermissionLevel(2))
			.then(CommandManager.literal("vuelo")
				.then(CommandManager.literal("si").executes(c -> cambiar(c.getSource(), true)))
				.then(CommandManager.literal("no").executes(c -> cambiar(c.getSource(), false))))));
	}

	private static int cambiar(net.minecraft.server.command.ServerCommandSource s, boolean v) {
		vuelo = v;
		guardar();
		s.sendFeedback(() -> Text.literal("Nautilus volador: " + (v ? "sale del agua y vuela" : "solo en el agua")), false);
		return 1;
	}
}
