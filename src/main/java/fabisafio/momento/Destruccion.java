package fabisafio.momento;

import com.mojang.brigadier.CommandDispatcher;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

/**
 * Si los efectos grandes (meteoritos, agujeros negros, supernova) rompen bloques o solo dañan a quien está cerca.
 * Se cambia con /destruccion si|no y se guarda en config/fabisafio-destruccion.properties.
 */
public final class Destruccion {
	private static boolean romper = true;

	private Destruccion() {
	}

	/** true = los impactos y explosiones abren cráteres y prenden fuego (lo normal). */
	public static boolean romper() {
		return romper;
	}

	private static Path archivo() {
		return FabricLoader.getInstance().getConfigDir().resolve("fabisafio-destruccion.properties");
	}

	public static void iniciar() {
		Properties p = new Properties();
		try (Reader r = Files.newBufferedReader(archivo())) {
			p.load(r);
			romper = !"no".equals(p.getProperty("romper_bloques", "si"));
		} catch (IOException ignorado) {
		}
		CommandRegistrationCallback.EVENT.register((d, reg, env) -> comando(d));
	}

	private static void guardar() {
		Properties p = new Properties();
		p.setProperty("romper_bloques", romper ? "si" : "no");
		try (Writer w = Files.newBufferedWriter(archivo())) {
			p.store(w, "Fabisafio: si los meteoritos, agujeros negros y la supernova rompen bloques");
		} catch (IOException ignorado) {
		}
	}

	private static void comando(CommandDispatcher<ServerCommandSource> d) {
		d.register(CommandManager.literal("destruccion").requires(s -> s.hasPermissionLevel(2))
			.executes(ctx -> {
				ctx.getSource().sendFeedback(() -> Text.literal("Los efectos grandes " + (romper ? "SÍ" : "NO") + " rompen bloques (/destruccion si|no)."), false);
				return 1;
			})
			.then(CommandManager.literal("si").executes(ctx -> poner(ctx.getSource(), true)))
			.then(CommandManager.literal("no").executes(ctx -> poner(ctx.getSource(), false))));
	}

	private static int poner(ServerCommandSource s, boolean valor) {
		romper = valor;
		guardar();
		s.sendFeedback(() -> Text.literal(valor ? "Meteoritos, agujeros negros y supernova rompen bloques." : "Meteoritos, agujeros negros y supernova ya no rompen bloques (solo dañan)."), true);
		return 1;
	}
}
