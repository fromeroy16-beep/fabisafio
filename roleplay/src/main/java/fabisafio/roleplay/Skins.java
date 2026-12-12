package fabisafio.roleplay;

import fabisafio.roleplay.red.ElegidaS2C;
import fabisafio.roleplay.red.ElegirC2S;
import fabisafio.roleplay.red.Entrada;
import fabisafio.roleplay.red.ListaS2C;
import fabisafio.roleplay.red.PanelC2S;
import fabisafio.roleplay.red.PedirTexturaC2S;
import fabisafio.roleplay.red.TexturaS2C;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.zip.CRC32;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * Las skins que pueden usar los roleplayers. Las imágenes (PNG de 64 x 64) están en config/fabisafio_roleplay/skins/: "nombre.png"
 * es de brazo ancho y "nombre.fina.png" de brazo fino. Los operadores dicen qué skins puede elegir cada roleplayer; ellos las
 * cambian desde su panel, sin salir del juego, y todos las ven al instante.
 */
public final class Skins {
	/** Una skin cargada desde su archivo. */
	public record Skin(String id, String nombre, boolean fina, int huella, byte[] png) {
	}

	/** La forma de panda rojo viene incluida en el mod: no es un archivo, todos los roleplayers la pueden elegir y su dibujo está en el mod. */
	public static final String PANDA = "panda_rojo";
	/** La forma de nutria de traje también viene incluida en el mod, igual que el panda. */
	public static final String NUTRIA = "nutria_traje";
	private static final int MAX_BYTES = 65536;
	private static final Map<String, Skin> BIBLIOTECA = new LinkedHashMap<>();
	private static final Map<UUID, Long> ULTIMO_CAMBIO = new HashMap<>();
	private static Path carpeta;

	private Skins() {
	}

	// ------------------------------------------------------------------ carga

	static void iniciar() {
		carpeta = FabricLoader.getInstance().getConfigDir().resolve("fabisafio_roleplay").resolve("skins");
		try {
			Files.createDirectories(carpeta);
		} catch (IOException ex) {
			System.err.println("[fabisafio_roleplay] no pude crear la carpeta de skins: " + ex);
		}
		recargar();
		PayloadTypeRegistry.playS2C().register(ListaS2C.ID, ListaS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(TexturaS2C.ID, TexturaS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(ElegidaS2C.ID, ElegidaS2C.CODEC);
		PayloadTypeRegistry.playC2S().register(ElegirC2S.ID, ElegirC2S.CODEC);
		PayloadTypeRegistry.playC2S().register(PedirTexturaC2S.ID, PedirTexturaC2S.CODEC);
		PayloadTypeRegistry.playC2S().register(PanelC2S.ID, PanelC2S.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(PanelC2S.ID, (m, ctx) -> abrirPanel(ctx.player()));
		ServerPlayNetworking.registerGlobalReceiver(ElegirC2S.ID, (m, ctx) -> elegirDesdePanel(ctx.player(), m.id()));
		ServerPlayNetworking.registerGlobalReceiver(PedirTexturaC2S.ID, (m, ctx) -> mandarTextura(ctx.player(), m.id()));
	}

	/** Vuelve a leer la carpeta. Devuelve cuántas skins quedaron cargadas. */
	public static synchronized int recargar() {
		BIBLIOTECA.clear();
		BIBLIOTECA.put(PANDA, new Skin(PANDA, "Panda rojo", false, 7001, new byte[0]));
		BIBLIOTECA.put(NUTRIA, new Skin(NUTRIA, "Nutria de traje", false, 7002, new byte[0]));
		try (DirectoryStream<Path> ds = Files.newDirectoryStream(carpeta, "*.png")) {
			List<Path> archivos = new ArrayList<>();
			ds.forEach(archivos::add);
			archivos.sort((a, b) -> a.getFileName().toString().compareToIgnoreCase(b.getFileName().toString()));
			for (Path p : archivos) {
				cargar(p);
			}
		} catch (IOException ex) {
			System.err.println("[fabisafio_roleplay] no pude leer las skins: " + ex);
		}
		System.out.println("[fabisafio_roleplay] skins cargadas: " + BIBLIOTECA.keySet());
		return BIBLIOTECA.size();
	}

	private static void cargar(Path p) {
		String archivo = p.getFileName().toString();
		String base = archivo.substring(0, archivo.length() - 4).toLowerCase(Locale.ROOT);
		boolean fina = base.endsWith(".fina");
		if (fina) {
			base = base.substring(0, base.length() - 5);
		}
		if (esForma(base)) {
			System.err.println("[fabisafio_roleplay] el nombre " + base + " está reservado para una forma incluida en el mod: " + archivo);
			return;
		}
		if (!base.matches("[a-z0-9_-]{1,32}")) {
			System.err.println("[fabisafio_roleplay] nombre de skin no válido (solo letras, números, - y _): " + archivo);
			return;
		}
		try {
			byte[] bytes = Files.readAllBytes(p);
			if (bytes.length > MAX_BYTES) {
				System.err.println("[fabisafio_roleplay] la skin pesa demasiado (máximo 64 KB): " + archivo);
				return;
			}
			if (!es64x64(bytes)) {
				System.err.println("[fabisafio_roleplay] la skin tiene que ser un PNG de 64 x 64: " + archivo);
				return;
			}
			CRC32 crc = new CRC32();
			crc.update(bytes);
			String nombre = base.replace('_', ' ').replace('-', ' ');
			nombre = nombre.substring(0, 1).toUpperCase(Locale.ROOT) + nombre.substring(1);
			BIBLIOTECA.put(base, new Skin(base, nombre, fina, (int) crc.getValue(), bytes));
		} catch (IOException | RuntimeException ex) {
			System.err.println("[fabisafio_roleplay] no pude leer la skin " + archivo + ": " + ex);
		}
	}

	/** Mira el tamaño del PNG (si el Java del servidor no trae lectura de imágenes, se deja pasar y el cliente la descarta si no sirve). */
	private static boolean es64x64(byte[] bytes) {
		try {
			BufferedImage img = ImageIO.read(new ByteArrayInputStream(bytes));
			return img != null && img.getWidth() == 64 && img.getHeight() == 64;
		} catch (IOException ex) {
			return false;
		} catch (LinkageError ex) {
			return true;
		}
	}

	public static synchronized List<String> ids() {
		return new ArrayList<>(BIBLIOTECA.keySet());
	}

	private static synchronized Skin skin(String id) {
		return BIBLIOTECA.get(id);
	}

	// ------------------------------------------------------------------ permisos

	/** Las skins que este jugador puede elegir: las suyas y las que valen para todos los roleplayers. */
	public static synchronized List<Skin> permitidas(UUID id) {
		List<Skin> r = new ArrayList<>();
		if (!Roleplay.esRoleplayer(id)) {
			return r;
		}
		List<String> propias = Roleplay.datos.skinsPorJugador.get(id.toString());
		for (Skin s : BIBLIOTECA.values()) {
			if (esForma(s.id()) || Roleplay.datos.skinsGlobales.contains(s.id()) || (propias != null && propias.contains(s.id()))) {
				r.add(s);
			}
		}
		return r;
	}

	private static boolean puede(UUID id, String skin) {
		for (Skin s : permitidas(id)) {
			if (s.id().equals(skin)) {
				return true;
			}
		}
		return false;
	}

	/** ¿Es una de las formas que trae el mod (panda o nutria)? */
	public static boolean esForma(String id) {
		return PANDA.equals(id) || NUTRIA.equals(id);
	}

	/** ¿Este jugador lleva puesto el panda? */
	public static boolean esPanda(UUID id) {
		return PANDA.equals(Roleplay.datos.skinElegida.get(id.toString()));
	}

	/** ¿Este jugador lleva puesta la nutria de traje? */
	public static boolean esNutria(UUID id) {
		return NUTRIA.equals(Roleplay.datos.skinElegida.get(id.toString()));
	}

	public static boolean existe(String id) {
		return skin(id) != null;
	}

	/** Un operador le da una skin a un jugador. */
	public static void dar(UUID id, String skin) {
		List<String> l = Roleplay.datos.skinsPorJugador.computeIfAbsent(id.toString(), k -> new ArrayList<>());
		if (!l.contains(skin)) {
			l.add(skin);
		}
		Roleplay.guardar();
	}

	/** Un operador le quita una skin a un jugador; si la llevaba puesta y ya no le toca, vuelve a la suya. */
	public static void quitar(MinecraftServer server, UUID id, String skin) {
		List<String> l = Roleplay.datos.skinsPorJugador.get(id.toString());
		if (l != null) {
			l.remove(skin);
		}
		Roleplay.guardar();
		revisar(server, id);
	}

	public static void darATodos(MinecraftServer server, String skin, boolean dar) {
		if (dar) {
			if (!Roleplay.datos.skinsGlobales.contains(skin)) {
				Roleplay.datos.skinsGlobales.add(skin);
			}
		} else {
			Roleplay.datos.skinsGlobales.remove(skin);
		}
		Roleplay.guardar();
		for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
			revisar(server, p.getUuid());
		}
	}

	/** Si lo que lleva puesto ya no le corresponde, lo deja con su skin de siempre. */
	private static void revisar(MinecraftServer server, UUID id) {
		String actual = Roleplay.datos.skinElegida.get(id.toString());
		if (actual != null && !puede(id, actual)) {
			poner(server, id, "");
		}
	}

	// ------------------------------------------------------------------ elegir y avisar

	/** Pone (o quita, con "") la skin de un jugador y se lo avisa a todos. */
	public static void poner(MinecraftServer server, UUID id, String skin) {
		Skin s = skin.isEmpty() ? null : skin(skin);
		if (s == null) {
			Roleplay.datos.skinElegida.remove(id.toString());
		} else {
			Roleplay.datos.skinElegida.put(id.toString(), skin);
		}
		Roleplay.guardar();
		ServerPlayerEntity sp = server.getPlayerManager().getPlayer(id);
		if (sp != null) {
			Roleplay.aplicar(sp);   // el panda y la nutria cambian el tamaño de su caja de golpes
		}
		ElegidaS2C aviso = new ElegidaS2C(id, s == null ? "" : s.id(), s == null ? 0 : s.huella());
		for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
			if (ServerPlayNetworking.canSend(p, ElegidaS2C.ID)) {
				ServerPlayNetworking.send(p, aviso);
			}
		}
	}

	/** Se quita al dejar de ser roleplayer: vuelve a su skin de siempre. */
	static void limpiar(MinecraftServer server, UUID id) {
		boolean tenia = Roleplay.datos.skinElegida.containsKey(id.toString());
		Roleplay.datos.skinsPorJugador.remove(id.toString());
		Roleplay.guardar();
		if (tenia) {
			poner(server, id, "");
		}
	}

	private static void elegirDesdePanel(ServerPlayerEntity p, String skin) {
		if (!Roleplay.esRoleplayer(p.getUuid())) {
			p.sendMessage(Text.literal("Solo los roleplayers pueden cambiar de skin.").formatted(Formatting.RED), false);
			return;
		}
		long ahora = System.currentTimeMillis();
		Long antes = ULTIMO_CAMBIO.get(p.getUuid());
		if (antes != null && ahora - antes < 700) {
			return;
		}
		ULTIMO_CAMBIO.put(p.getUuid(), ahora);
		if (!skin.isEmpty() && !puede(p.getUuid(), skin)) {
			p.sendMessage(Text.literal("Esa skin no está entre las tuyas.").formatted(Formatting.RED), false);
			return;
		}
		MinecraftServer server = p.getServer();
		poner(server, p.getUuid(), skin);
		if (!skin.isEmpty()) {
			enviarTexturaATodos(server, skin);
		}
	}

	/** Les manda a todos la imagen de una skin (por si alguien aún no la tiene o cambió). */
	static void enviarTexturaATodos(MinecraftServer server, String id) {
		for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
			mandarTextura(p, id);
		}
	}

	private static void mandarTextura(ServerPlayerEntity p, String id) {
		Skin s = skin(id);
		if (s != null && s.png().length > 0 && ServerPlayNetworking.canSend(p, TexturaS2C.ID)) {
			ServerPlayNetworking.send(p, new TexturaS2C(s.id(), s.fina(), s.huella(), s.png()));
		}
	}

	/** Le manda a un roleplayer su lista de skins (y abre el panel). */
	public static void abrirPanel(ServerPlayerEntity p) {
		if (!Roleplay.esRoleplayer(p.getUuid())) {
			p.sendMessage(Text.literal("Solo los roleplayers pueden cambiar de skin.").formatted(Formatting.RED), false);
			return;
		}
		List<Entrada> l = new ArrayList<>();
		for (Skin s : permitidas(p.getUuid())) {
			l.add(new Entrada(s.id(), s.nombre(), s.fina(), s.huella()));
			mandarTextura(p, s.id());
		}
		String actual = Roleplay.datos.skinElegida.getOrDefault(p.getUuidAsString(), "");
		ServerPlayNetworking.send(p, new ListaS2C(true, actual, l));
	}

	/** Al entrar: el que llega ve las skins de los que ya están, y los demás ven la suya. */
	static void alUnirse(ServerPlayerEntity nuevo) {
		MinecraftServer server = nuevo.getServer();
		revisar(server, nuevo.getUuid());
		for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
			String id = Roleplay.datos.skinElegida.get(p.getUuidAsString());
			Skin s = id == null ? null : skin(id);
			if (s == null) {
				continue;
			}
			if (ServerPlayNetworking.canSend(nuevo, ElegidaS2C.ID)) {
				ServerPlayNetworking.send(nuevo, new ElegidaS2C(p.getUuid(), s.id(), s.huella()));
				mandarTextura(nuevo, s.id());
			}
			if (p != nuevo && ServerPlayNetworking.canSend(p, ElegidaS2C.ID)) {
				ServerPlayNetworking.send(p, new ElegidaS2C(nuevo.getUuid(), "", 0));
			}
		}
		String propia = Roleplay.datos.skinElegida.get(nuevo.getUuidAsString());
		Skin s = propia == null ? null : skin(propia);
		if (s != null) {
			for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
				if (p != nuevo && ServerPlayNetworking.canSend(p, ElegidaS2C.ID)) {
					ServerPlayNetworking.send(p, new ElegidaS2C(nuevo.getUuid(), s.id(), s.huella()));
					mandarTextura(p, s.id());
				}
			}
		}
	}

	/** Tras volver a leer la carpeta: quien lleva una skin que cambió o desapareció la recibe de nuevo. */
	public static void alRecargar(MinecraftServer server) {
		for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
			String id = Roleplay.datos.skinElegida.get(p.getUuidAsString());
			if (id == null) {
				continue;
			}
			if (skin(id) == null) {
				poner(server, p.getUuid(), "");
			} else {
				poner(server, p.getUuid(), id);
				enviarTexturaATodos(server, id);
			}
		}
	}
}
