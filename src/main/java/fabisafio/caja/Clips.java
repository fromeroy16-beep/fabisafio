package fabisafio.caja;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.stream.JsonWriter;
import com.mojang.brigadier.CommandDispatcher;
import fabisafio.Fabisafio;
import fabisafio.red.ClipsDatosS2C;
import fabisafio.red.ClipsPedirC2S;
import fabisafio.reglas.Reglas;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.GZIPOutputStream;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

/**
 * Los clips de la caja negra en disco: cada uno son dos archivos en fabisafio_registro/clips/, un .json.gz con todo lo anotado
 * (posiciones, vida, hechos) y un .txt corto con la línea de tiempo que lee el panel. Se escriben en otro hilo y se borran solos
 * a los 7 días (o si pasan de 300).
 */
public final class Clips {
	private static final int DIAS = 7;
	private static final int MAX_CLIPS = 300;
	private static final int MAX_LINEAS = 600;
	private static final Pattern ID = Pattern.compile("clip_[0-9]{8}_[0-9]{6}_[a-z]{3,10}");
	private static final DateTimeFormatter NOMBRE = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
	private static final DateTimeFormatter LEGIBLE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
	private static final ExecutorService HILO = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "fabisafio-caja");
		t.setDaemon(true);
		return t;
	});

	/** Lo que cubre un clip, copiado del anillo: ya no cambia, así que el otro hilo lo lee sin riesgo. */
	static final class Foto {
		final long hora;
		final int disparo;
		final int ini;
		final int fin;
		final String clase;
		final String dim;
		final int x;
		final int y;
		final int z;
		final List<String> motivos;
		final List<CajaNegra.Ev> eventos = new ArrayList<>();
		final List<CajaNegra.Ev> antes = new ArrayList<>();
		final List<Jugador> jugadores = new ArrayList<>();

		Foto(long hora, int disparo, int ini, int fin, String clase, String dim, int x, int y, int z, List<String> motivos) {
			this.hora = hora;
			this.disparo = disparo;
			this.ini = ini;
			this.fin = fin;
			this.clase = clase;
			this.dim = dim;
			this.x = x;
			this.y = y;
			this.z = z;
			this.motivos = motivos;
		}
	}

	static final class Jugador {
		final String nombre;
		final int[] t;
		final int[] x;
		final int[] y;
		final int[] z;
		final short[] yaw;
		final short[] pitch;
		final short[] hp;
		final int[] item;
		final byte[] flags;
		final byte[] dim;
		final byte[] gm;

		Jugador(String nombre, int n) {
			this.nombre = nombre;
			t = new int[n];
			x = new int[n];
			y = new int[n];
			z = new int[n];
			yaw = new short[n];
			pitch = new short[n];
			hp = new short[n];
			item = new int[n];
			flags = new byte[n];
			dim = new byte[n];
			gm = new byte[n];
		}
	}

	private record Linea(int t, int orden, String texto) {
	}

	private Clips() {
	}

	private static Path carpeta() {
		return FabricLoader.getInstance().getGameDir().resolve("fabisafio_registro").resolve("clips");
	}

	static void cerrar() {
		HILO.shutdown();
		try {
			HILO.awaitTermination(8, TimeUnit.SECONDS);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	static void limpiarAlArrancar() {
		try {
			HILO.execute(Clips::limpiar);
		} catch (RejectedExecutionException e) {
			// el servidor se está cerrando
		}
	}

	// ---- escribir ----

	static void escribir(Foto f) {
		try {
			HILO.execute(() -> {
				try {
					grabar(f);
					limpiar();
				} catch (IOException | RuntimeException e) {
					Fabisafio.LOG.error("[caja negra] no se pudo guardar el clip", e);
				}
			});
		} catch (RejectedExecutionException e) {
			Fabisafio.LOG.warn("[caja negra] clip perdido: el servidor se está cerrando");
		}
	}

	private static void grabar(Foto f) throws IOException {
		Path dir = carpeta();
		Files.createDirectories(dir);
		String base = "clip_" + NOMBRE.format(LocalDateTime.ofInstant(Instant.ofEpochMilli(f.hora), ZoneId.systemDefault())) + "_" + f.clase;
		// los objetos de la mano se guardan una sola vez en una tabla
		Map<Integer, Integer> tabla = new LinkedHashMap<>();
		for (Jugador j : f.jugadores) {
			for (int k = 0; k < j.t.length; k++) {
				tabla.putIfAbsent(j.item[k], tabla.size());
			}
		}
		Path tmp = dir.resolve(base + ".json.gz.tmp");
		try (JsonWriter w = new JsonWriter(new OutputStreamWriter(new GZIPOutputStream(Files.newOutputStream(tmp)), StandardCharsets.UTF_8))) {
			w.beginObject();
			w.name("v").value(1);
			w.name("hora").value(f.hora);
			w.name("disparo").value(f.disparo);
			w.name("ini").value(f.ini);
			w.name("fin").value(f.fin);
			w.name("dim").value(f.dim);
			w.name("centro").beginArray().value(f.x).value(f.y).value(f.z).endArray();
			w.name("motivos").beginArray();
			for (String m : f.motivos) {
				w.value(m);
			}
			w.endArray();
			w.name("items").beginArray();
			for (int raw : tabla.keySet()) {
				Item it = Registries.ITEM.get(raw);
				w.value(it == null ? "?" : CajaNegra.corto(Registries.ITEM.getId(it)));
			}
			w.endArray();
			// muestras: [tick, x16, y16, z16, yaw100, pitch100, vida10, objeto, banderas, dimensión, modo]
			w.name("jugadores").beginArray();
			for (Jugador j : f.jugadores) {
				w.beginObject();
				w.name("n").value(j.nombre);
				w.name("s").beginArray();
				for (int k = 0; k < j.t.length; k++) {
					w.beginArray().value(j.t[k]).value(j.x[k]).value(j.y[k]).value(j.z[k]).value(j.yaw[k]).value(j.pitch[k])
						.value(j.hp[k]).value(tabla.get(j.item[k])).value(j.flags[k] & 0xFF).value(j.dim[k]).value(j.gm[k]).endArray();
				}
				w.endArray();
				w.endObject();
			}
			w.endArray();
			evento(w, "eventos", f.eventos);
			evento(w, "antes", f.antes);
			w.endObject();
		}
		Files.move(tmp, dir.resolve(base + ".json.gz"), StandardCopyOption.REPLACE_EXISTING);
		List<String> txt = new ArrayList<>();
		txt.add(LEGIBLE.format(LocalDateTime.ofInstant(Instant.ofEpochMilli(f.hora), ZoneId.systemDefault())) + " · " + String.join(" | ", f.motivos));
		txt.addAll(lineas(f));
		Files.write(dir.resolve(base + ".txt"), txt, StandardCharsets.UTF_8);
	}

	private static void evento(JsonWriter w, String nombre, List<CajaNegra.Ev> l) throws IOException {
		w.name(nombre).beginArray();
		for (CajaNegra.Ev e : l) {
			w.beginObject();
			w.name("t").value(e.t);
			w.name("k").value(e.tipo);
			w.name("d").value(e.dim);
			w.name("x").value(e.x);
			w.name("y").value(e.y);
			w.name("z").value(e.z);
			w.name("a").value(e.actor);
			w.name("o").value(e.objetivo);
			w.name("i").value(e.detalle);
			w.name("v").value(e.valor);
			w.endObject();
		}
		w.endArray();
	}

	// ---- la línea de tiempo en texto ----

	private static List<String> lineas(Foto f) {
		List<Linea> l = new ArrayList<>();
		for (CajaNegra.Ev e : f.antes) {
			l.add(new Linea(e.t, 0, "(antes) " + describir(f, e)));
		}
		for (CajaNegra.Ev e : f.eventos) {
			l.add(new Linea(e.t, orden(e.tipo), describir(f, e)));
		}
		for (Jugador j : f.jugadores) {
			int saltos = 0;
			for (int k = 1; k < j.t.length && saltos < 5; k++) {
				if (j.dim[k] != j.dim[k - 1]) {
					continue;
				}
				double dx = (j.x[k] - j.x[k - 1]) / 16.0;
				double dz = (j.z[k] - j.z[k - 1]) / 16.0;
				double d = Math.sqrt(dx * dx + dz * dz);
				if (d > 40.0) {
					saltos++;
					l.add(new Linea(j.t[k], 5, j.nombre + " se movió " + (int) d + " bloques de golpe"));
				}
			}
		}
		Collections.sort(l, (a, b) -> a.t() != b.t() ? Integer.compare(a.t(), b.t()) : Integer.compare(a.orden(), b.orden()));
		List<String> r = new ArrayList<>();
		for (Linea x : l) {
			if (r.size() >= MAX_LINEAS) {
				break;
			}
			r.add(rel(x.t() - f.disparo) + "  " + x.texto());
		}
		return r;
	}

	/** En un mismo tick, primero la causa (peligro, explosión) y después lo que provocó (daño, muerte). */
	private static int orden(byte tipo) {
		return switch (tipo) {
			case CajaNegra.PELIGRO -> 1;
			case CajaNegra.EXPLOSION -> 2;
			case CajaNegra.DANIO -> 6;
			case CajaNegra.MUERTE -> 7;
			default -> 4;
		};
	}

	private static String rel(int ticks) {
		int s = Math.floorDiv(ticks, 20);
		return String.format(Locale.ROOT, "%s%d:%02d", s < 0 ? "-" : "+", Math.abs(s) / 60, Math.abs(s) % 60);
	}

	private static String coord(CajaNegra.Ev e) {
		return e.x + " " + e.y + " " + e.z + ("overworld".equals(e.dim) ? "" : " (" + e.dim + ")");
	}

	private static String num(float v) {
		return String.format(Locale.ROOT, "%.1f", v);
	}

	private static String describir(Foto f, CajaNegra.Ev e) {
		return switch (e.tipo) {
			case CajaNegra.MUERTE -> (e.detalle.isEmpty() ? e.actor + " murió" : e.detalle) + " en " + coord(e) + cerca(f, e, e.actor);
			case CajaNegra.DANIO -> e.actor + " perdió " + num(e.valor / 2f) + " corazones" + (e.objetivo.isEmpty() ? "" : " por " + e.objetivo)
				+ " (" + e.detalle + ")";
			case CajaNegra.EXPLOSION -> "Explosión de " + e.actor + (e.objetivo.isEmpty() ? "" : " (causa: " + e.objetivo + ")") + ", fuerza "
				+ num(e.valor) + ", " + e.detalle + ", en " + coord(e) + cerca(f, e, "");
			case CajaNegra.PELIGRO -> e.actor + " usó " + e.objetivo + " en " + coord(e) + cerca(f, e, e.actor);
			case CajaNegra.ROMPIO -> e.actor + " rompió " + (int) e.valor + " bloques cerca de " + coord(e);
			case CajaNegra.CONTENEDOR -> e.actor + " abrió " + e.objetivo + " en " + coord(e) + ": " + e.detalle;
			case CajaNegra.ENTRO -> e.actor + " entró";
			case CajaNegra.SALIO -> e.actor + " salió";
			case CajaNegra.MANUAL -> "Clip manual de " + e.actor;
			default -> e.actor + " " + e.detalle;
		};
	}

	/** Quién estaba a menos de 16 bloques cuando pasó, según las muestras más cercanas en el tiempo. */
	private static String cerca(Foto f, CajaNegra.Ev e, String excluir) {
		byte dim = CajaNegra.codigoDim(e.dim);
		List<String> r = new ArrayList<>();
		List<Double> ds = new ArrayList<>();
		for (Jugador j : f.jugadores) {
			if (j.nombre.equals(excluir)) {
				continue;
			}
			int mejor = -1;
			int dt = Integer.MAX_VALUE;
			for (int k = 0; k < j.t.length; k++) {
				int d = Math.abs(j.t[k] - e.t);
				if (d < dt) {
					dt = d;
					mejor = k;
				}
			}
			if (mejor < 0 || dt > 40 || j.dim[mejor] != dim) {
				continue;
			}
			double dx = j.x[mejor] / 16.0 - (e.x + 0.5);
			double dy = j.y[mejor] / 16.0 - (e.y + 0.5);
			double dz = j.z[mejor] / 16.0 - (e.z + 0.5);
			double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
			if (d <= 16.0) {
				int pos = 0;
				while (pos < ds.size() && ds.get(pos) < d) {
					pos++;
				}
				ds.add(pos, d);
				r.add(pos, j.nombre + " (" + num((float) d) + " m)");
			}
		}
		if (r.isEmpty()) {
			return "";
		}
		return " · cerca: " + String.join(", ", r.subList(0, Math.min(5, r.size())));
	}

	// ---- borrar los viejos ----

	private static void limpiar() {
		Path dir = carpeta();
		if (!Files.isDirectory(dir)) {
			return;
		}
		try (Stream<Path> s = Files.list(dir)) {
			List<Path> txts = s.filter(p -> p.getFileName().toString().endsWith(".txt")).sorted().toList();
			long limite = System.currentTimeMillis() - DIAS * 86_400_000L;
			int quedan = txts.size();
			for (Path p : txts) {
				boolean viejo = Files.getLastModifiedTime(p).toMillis() < limite;
				if (viejo || quedan > MAX_CLIPS) {
					borrarClip(dir, p.getFileName().toString().replace(".txt", ""));
					quedan--;
				}
			}
		} catch (IOException e) {
			Fabisafio.LOG.warn("[caja negra] no se pudieron limpiar los clips viejos", e);
		}
	}

	private static void borrarClip(Path dir, String base) throws IOException {
		Files.deleteIfExists(dir.resolve(base + ".txt"));
		Files.deleteIfExists(dir.resolve(base + ".json.gz"));
	}

	// ---- panel del dueño ----

	static void registrarRed() {
		ServerPlayNetworking.registerGlobalReceiver(ClipsPedirC2S.ID, (m, ctx) -> responder(ctx.player(), m.accion(), m.id()));
	}

	public static void comandos(CommandDispatcher<ServerCommandSource> d) {
		d.register(CommandManager.literal("clips")
			.requires(s -> s.hasPermissionLevel(2))
			.executes(c -> {
				ServerPlayerEntity p = c.getSource().getPlayer();
				if (p == null || !Reglas.esDuenoJugador(p)) {
					return 0;
				}
				responder(p, "lista", "");
				return 1;
			})
			.then(CommandManager.literal("ahora").executes(c -> {
				ServerPlayerEntity p = c.getSource().getPlayer();
				if (p == null || !Reglas.esDuenoJugador(p)) {
					return 0;
				}
				CajaNegra.manual(p);
				c.getSource().sendFeedback(() -> Text.literal("Clip en 30 s"), false);
				return 1;
			})));
	}

	private static void responder(ServerPlayerEntity p, String accion, String id) {
		if (!Reglas.esDuenoJugador(p) || !ServerPlayNetworking.canSend(p, ClipsDatosS2C.ID)) {
			return;
		}
		Path dir = carpeta();
		String sel = "";
		List<String> texto = new ArrayList<>();
		if (id != null && ID.matcher(id).matches()) {
			try {
				if ("borrar".equals(accion)) {
					borrarClip(dir, id);
				} else if ("ver".equals(accion) && Files.exists(dir.resolve(id + ".txt"))) {
					sel = id;
					for (String s : Files.readAllLines(dir.resolve(id + ".txt"), StandardCharsets.UTF_8)) {
						texto.add(s.length() > 200 ? s.substring(0, 200) : s);
						if (texto.size() > MAX_LINEAS + 1) {
							break;
						}
					}
				}
			} catch (IOException | RuntimeException e) {
				Fabisafio.LOG.warn("[caja negra] no se pudo leer el clip {}", id, e);
			}
		}
		JsonObject o = new JsonObject();
		JsonArray lista = new JsonArray();
		if (Files.isDirectory(dir)) {
			try (Stream<Path> s = Files.list(dir)) {
				List<String> nombres = new ArrayList<>(s.map(x -> x.getFileName().toString())
					.filter(n -> n.endsWith(".txt")).map(n -> n.substring(0, n.length() - 4)).filter(n -> ID.matcher(n).matches()).toList());
				nombres.sort(Collections.reverseOrder());
				for (int i = 0; i < nombres.size() && i < 150; i++) {
					String n = nombres.get(i);
					JsonObject c = new JsonObject();
					c.addProperty("id", n);
					// clip_AAAAMMDD_HHMMSS_clase
					c.addProperty("t", n.substring(14, 16) + ":" + n.substring(16, 18) + ":" + n.substring(18, 20) + "  " + n.substring(11, 13) + "/"
						+ n.substring(9, 11));
					c.addProperty("k", n.substring(21));
					lista.add(c);
				}
			} catch (IOException e) {
				Fabisafio.LOG.warn("[caja negra] no se pudo listar los clips", e);
			}
		}
		o.add("clips", lista);
		o.addProperty("sel", sel);
		JsonArray ls = new JsonArray();
		for (String s : texto) {
			ls.add(s);
		}
		o.add("lineas", ls);
		ServerPlayNetworking.send(p, new ClipsDatosS2C(new Gson().toJson(o)));
	}
}
