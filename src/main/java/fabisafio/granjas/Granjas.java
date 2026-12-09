package fabisafio.granjas;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import fabisafio.Fabisafio;
import fabisafio.cambios.Cambios;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * Contra las granjas y el farmeo: saqueo y fortuna anulados, mobs que hay que matar de verdad, mobs de spawner sin botín
 * y zonas donde se mata demasiado que van dando cada vez menos. Todo son cambios de la ruleta naranja, apagados por defecto.
 */
public final class Granjas {
	/** Los mobs que salieron de un spawner llevan esta etiqueta de por vida. */
	public static final String TAG_SPAWNER = "fabisafio_spawner";
	private static final Identifier SAQUEO = Identifier.of("minecraft", "looting");
	private static final Identifier FORTUNA = Identifier.of("minecraft", "fortune");
	/** Las zonas son cuadrados de 64 bloques; una muerte a menos de 16 de un borde también cuenta en la zona de al lado. */
	private static final int CELDA = 64, BORDE = 16;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	/** Lo ajustable, en config/fabisafio_granjas.json. */
	private static final class Datos {
		/** % de la vida del mob que tienen que haberle quitado jugadores para que suelte botín. */
		int dano = 50;
		/** Muertes recientes en una zona desde las que el botín empieza a bajar, y desde las que ya no hay nada. */
		int umbral = 30;
		int tope = 60;
		/** Minutos en que las muertes de una zona pierden la mitad de su peso. */
		int vida = 10;
	}

	private static volatile Datos d = new Datos();

	private record Clave(String dim, int x, int z) {
	}

	/** Zona -> {puntaje, tick de la última vez que se actualizó}. Solo se toca desde el hilo del servidor. */
	private static final Map<Clave, double[]> ZONAS = new HashMap<>();

	public record Caliente(String dim, int x, int z, int puntaje) {
	}

	private Granjas() {
	}

	public static void registrar() {
		cargar();
		ServerLifecycleEvents.SERVER_STARTING.register(s -> ZONAS.clear());
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> ZONAS.clear());
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			if (s.getTicks() % 6000 == 0) {
				limpiar(s.getTicks());
			}
		});
	}

	// ---- saqueo y fortuna ----

	/** Si este encantamiento no debe contar ahora (EnchantmentHelperMixin). */
	public static boolean anulado(RegistryEntry<Enchantment> e) {
		if (Cambios.activo("sin-saqueo") && e.matchesId(SAQUEO)) {
			return true;
		}
		return Cambios.activo("sin-fortuna") && e.matchesId(FORTUNA);
	}

	// ---- botín ----

	/** LivingEntity.drop: true = este mob no suelta nada (ni objetos ni experiencia). */
	public static boolean sinBotin(LivingEntity e) {
		if (!(e instanceof MobEntity) || e.getWorld().isClient() || e.getMaxHealth() >= 100.0F) {
			return false;
		}
		float quitado = e instanceof DanoJugador j ? j.fabisafio$danoJugador() : 0.0F;
		double puntaje = 0.0;
		if (quitado > 0.0F && e.getWorld() instanceof ServerWorld w) {
			puntaje = sumar(w, e.getX(), e.getZ());
		}
		if (Cambios.activo("sin-botin-spawners") && e.getCommandTags().contains(TAG_SPAWNER)) {
			return true;
		}
		if (Cambios.activo("sin-rematar") && quitado < e.getMaxHealth() * d.dano / 100.0F) {
			return true;
		}
		return quitado > 0.0F && Cambios.activo("granjas-saturadas") && e.getRandom().nextDouble() >= factor(puntaje);
	}

	private static double factor(double puntaje) {
		Datos c = d;
		if (puntaje <= c.umbral) {
			return 1.0;
		}
		if (puntaje >= c.tope) {
			return 0.0;
		}
		return (c.tope - puntaje) / (c.tope - c.umbral);
	}

	/** Anota una muerte en su zona (y en las de al lado si está cerca del borde) y devuelve el puntaje de su zona. */
	private static double sumar(ServerWorld w, double x, double z) {
		long ahora = w.getServer().getTicks();
		String dim = w.getRegistryKey().getValue().toString();
		int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
		int cx = Math.floorDiv(ix, CELDA), cz = Math.floorDiv(iz, CELDA);
		int lx = Math.floorMod(ix, CELDA), lz = Math.floorMod(iz, CELDA);
		int[] dxs = lx < BORDE ? new int[] {0, -1} : lx >= CELDA - BORDE ? new int[] {0, 1} : new int[] {0};
		int[] dzs = lz < BORDE ? new int[] {0, -1} : lz >= CELDA - BORDE ? new int[] {0, 1} : new int[] {0};
		double propio = 0.0;
		for (int dx : dxs) {
			for (int dz : dzs) {
				double p = tocar(new Clave(dim, cx + dx, cz + dz), ahora, 1.0);
				if (dx == 0 && dz == 0) {
					propio = p;
				}
			}
		}
		return propio;
	}

	private static double tocar(Clave k, long ahora, double suma) {
		double[] v = ZONAS.computeIfAbsent(k, q -> new double[] {0.0, ahora});
		v[0] = v[0] * Math.pow(0.5, (ahora - v[1]) / (d.vida * 1200.0)) + suma;
		v[1] = ahora;
		return v[0];
	}

	private static double leer(Clave k, long ahora) {
		double[] v = ZONAS.get(k);
		return v == null ? 0.0 : v[0] * Math.pow(0.5, (ahora - v[1]) / (d.vida * 1200.0));
	}

	private static void limpiar(long ahora) {
		for (Iterator<Map.Entry<Clave, double[]>> it = ZONAS.entrySet().iterator(); it.hasNext();) {
			double[] v = it.next().getValue();
			if (v[0] * Math.pow(0.5, (ahora - v[1]) / (d.vida * 1200.0)) < 0.5) {
				it.remove();
			}
		}
	}

	/** Puntaje de la zona donde está este jugador (0 si nadie ha matado nada ahí). */
	public static double puntaje(ServerPlayerEntity p) {
		ServerWorld w = p.getServerWorld();
		int cx = Math.floorDiv((int) Math.floor(p.getX()), CELDA), cz = Math.floorDiv((int) Math.floor(p.getZ()), CELDA);
		return leer(new Clave(w.getRegistryKey().getValue().toString(), cx, cz), w.getServer().getTicks());
	}

	/** Los Momentos Peñis buscan antes a quien está en una zona exprimida: los creepers le caen más seguido (1 = normal). */
	public static double factorCaza(ServerPlayerEntity p) {
		if (!Cambios.activo("granjas-saturadas")) {
			return 1.0;
		}
		double s = puntaje(p);
		return s >= d.tope ? 0.34 : s >= d.umbral ? 0.5 : 1.0;
	}

	/** Las zonas con más muertes recientes (para /r zonas). */
	public static List<Caliente> calientes(MinecraftServer server, int cuantas) {
		long ahora = server.getTicks();
		List<Caliente> l = new ArrayList<>();
		for (Map.Entry<Clave, double[]> e : ZONAS.entrySet()) {
			int p = (int) Math.round(leer(e.getKey(), ahora));
			if (p >= 5) {
				Clave k = e.getKey();
				l.add(new Caliente(k.dim(), k.x() * CELDA + CELDA / 2, k.z() * CELDA + CELDA / 2, p));
			}
		}
		l.sort((a, b) -> Integer.compare(b.puntaje(), a.puntaje()));
		return l.size() > cuantas ? new ArrayList<>(l.subList(0, cuantas)) : l;
	}

	// ---- ajustes ----

	private static Path archivo() {
		return FabricLoader.getInstance().getConfigDir().resolve("fabisafio_granjas.json");
	}

	private static void cargar() {
		try {
			Path f = archivo();
			if (Files.exists(f)) {
				Datos leido = GSON.fromJson(Files.readString(f), Datos.class);
				if (leido != null && leido.dano >= 1 && leido.dano <= 100 && leido.umbral >= 1 && leido.tope > leido.umbral && leido.vida >= 1) {
					d = leido;
				}
			}
		} catch (IOException | RuntimeException e) {
			Fabisafio.LOG.warn("No se pudo leer fabisafio_granjas.json; se usan los valores de siempre", e);
		}
	}

	private static void guardar() {
		try {
			Files.writeString(archivo(), GSON.toJson(d));
		} catch (IOException e) {
			Fabisafio.LOG.warn("No se pudo guardar fabisafio_granjas.json", e);
		}
	}

	private static int decir(ServerCommandSource f, String texto) {
		f.sendFeedback(() -> Text.literal(texto), false);
		return 1;
	}

	private static int estado(ServerCommandSource f) {
		Datos c = d;
		return decir(f, "Rematar: " + c.dano + " % de la vida · Zona: baja desde " + c.umbral + ", nada desde " + c.tope + " · Vida media: " + c.vida + " min");
	}

	/** /fabisafio granjas [dano <1-100> | umbral <n> | tope <n> | vida <minutos>] */
	public static LiteralArgumentBuilder<ServerCommandSource> comando() {
		return CommandManager.literal("granjas")
			.executes(c -> estado(c.getSource()))
			.then(CommandManager.literal("dano")
				.then(CommandManager.argument("pct", IntegerArgumentType.integer(1, 100)).executes(c -> {
					d.dano = IntegerArgumentType.getInteger(c, "pct");
					guardar();
					return estado(c.getSource());
				})))
			.then(CommandManager.literal("umbral")
				.then(CommandManager.argument("n", IntegerArgumentType.integer(1, 10000)).executes(c -> {
					int n = IntegerArgumentType.getInteger(c, "n");
					if (n >= d.tope) {
						return decir(c.getSource(), "El umbral tiene que ser menor que el tope");
					}
					d.umbral = n;
					guardar();
					return estado(c.getSource());
				})))
			.then(CommandManager.literal("tope")
				.then(CommandManager.argument("n", IntegerArgumentType.integer(2, 10000)).executes(c -> {
					int n = IntegerArgumentType.getInteger(c, "n");
					if (n <= d.umbral) {
						return decir(c.getSource(), "El tope tiene que ser mayor que el umbral");
					}
					d.tope = n;
					guardar();
					return estado(c.getSource());
				})))
			.then(CommandManager.literal("vida")
				.then(CommandManager.argument("min", IntegerArgumentType.integer(1, 600)).executes(c -> {
					d.vida = IntegerArgumentType.getInteger(c, "min");
					guardar();
					return estado(c.getSource());
				})));
	}
}
