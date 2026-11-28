package fabisafio;

import fabisafio.red.SkinS2C;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * Skins fijas del servidor: config/fabisafio/skins/<nombre>.png
 * Se mandan a cada jugador al entrar; los brazos finos se detectan solos en el cliente.
 */
public final class Skins {
	private static final List<SkinS2C> CARGADAS = new ArrayList<>();

	private Skins() {
	}

	public static Path carpeta() {
		return FabricLoader.getInstance().getConfigDir().resolve("fabisafio").resolve("skins");
	}

	public static int recargar() {
		CARGADAS.clear();
		Path dir = carpeta();
		try {
			Files.createDirectories(dir);
			try (Stream<Path> s = Files.list(dir)) {
				for (Path f : s.toList()) {
					String n = f.getFileName().toString();
					if (!n.toLowerCase(Locale.ROOT).endsWith(".png")) {
						continue;
					}
					byte[] png = Files.readAllBytes(f);
					if (png.length > 0 && png.length < (1 << 20)) {
						CARGADAS.add(new SkinS2C(n.substring(0, n.length() - 4), false, png));
					}
				}
			}
		} catch (IOException e) {
			Fabisafio.LOG.warn("No se pudieron leer las skins de {}", dir, e);
		}
		Fabisafio.LOG.info("Skins cargadas: {}", CARGADAS.size());
		return CARGADAS.size();
	}

	public static void enviar(ServerPlayerEntity p) {
		if (!ServerPlayNetworking.canSend(p, SkinS2C.ID)) {
			return;
		}
		for (SkinS2C s : CARGADAS) {
			ServerPlayNetworking.send(p, s);
		}
	}

	public static void enviarATodos(MinecraftServer server) {
		for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
			enviar(p);
		}
	}

	public static List<String> nombres() {
		return CARGADAS.stream().map(SkinS2C::nombre).toList();
	}
}
