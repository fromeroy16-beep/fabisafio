package fabisafio.roleplay;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.context.CommandContext;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.command.argument.GameProfileArgumentType;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * Solo los roleplayers pueden cambiar su tamaño. Los operadores manejan la lista con /roleplay; cada roleplayer usa /tamano.
 * Usa el atributo de escala del juego (sube de tamaño el cuerpo, la caja de colisión y la cámara), así que los jugadores no
 * necesitan instalar nada: es un mod solo de servidor. La escala es pareja (alto y ancho a la vez), como en el juego normal.
 */
public final class Roleplay implements ModInitializer {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final double MIN_JUEGO = 0.0625;
	private static final double MAX_JUEGO = 16.0;

	/** Lo que se guarda en config/fabisafio_roleplay.json. */
	static final class Datos {
		double minimo = 0.3;
		double maximo = 3.0;
		/** Si es verdadero, la altura de escalón y la caída segura crecen y bajan con el tamaño. */
		boolean proporcional = true;
		/** uuid -> nombre (para mostrar la lista). */
		Map<String, String> roleplayers = new LinkedHashMap<>();
		/** uuid -> tamaño elegido. */
		Map<String, Double> tamanos = new LinkedHashMap<>();
		/** uuid -> skins que puede elegir ese roleplayer. */
		Map<String, java.util.List<String>> skinsPorJugador = new LinkedHashMap<>();
		/** Skins que pueden elegir todos los roleplayers. */
		java.util.List<String> skinsGlobales = new java.util.ArrayList<>();
		/** uuid -> skin que lleva puesta ahora. */
		Map<String, String> skinElegida = new LinkedHashMap<>();
	}

	static Datos datos = new Datos();
	/** Id del mod (para los nombres de la red). */
	public static final String ID_MOD = "fabisafio_roleplay";
	/** Cuánto más chico que una persona es el panda rojo (su dibujo mide unos 1,3 bloques). */
	static final double FACTOR_PANDA = 0.72;
	/** Cuánto más chica que una persona es la nutria de traje: queda de medio bloque de alto (su dibujo mide 1,7 bloques sin achicar). */
	static final double FACTOR_NUTRIA = 0.294;
	private static Path archivo;

	@Override
	public void onInitialize() {
		archivo = FabricLoader.getInstance().getConfigDir().resolve("fabisafio_roleplay.json");
		cargar();
		Skins.iniciar();
		CommandRegistrationCallback.EVENT.register((d, acceso, entorno) -> {
			comandos(d);
			ComandosSkins.registrar(d);
		});
		ServerPlayConnectionEvents.JOIN.register((h, s, server) -> {
			aplicar(h.player);
			Skins.alUnirse(h.player);
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((viejo, nuevo, vivo) -> aplicar(nuevo));
	}

	// ------------------------------------------------------------------ archivo

	private static void cargar() {
		try {
			if (Files.exists(archivo)) {
				try (Reader r = Files.newBufferedReader(archivo, StandardCharsets.UTF_8)) {
					Datos leido = GSON.fromJson(r, Datos.class);
					if (leido != null) {
						datos = leido;
						if (datos.roleplayers == null) {
							datos.roleplayers = new LinkedHashMap<>();
						}
						if (datos.tamanos == null) {
							datos.tamanos = new LinkedHashMap<>();
						}
						if (datos.skinsPorJugador == null) {
							datos.skinsPorJugador = new LinkedHashMap<>();
						}
						if (datos.skinsGlobales == null) {
							datos.skinsGlobales = new java.util.ArrayList<>();
						}
						if (datos.skinElegida == null) {
							datos.skinElegida = new LinkedHashMap<>();
						}
					}
				}
			} else {
				guardar();
			}
		} catch (IOException | RuntimeException ex) {
			System.err.println("[fabisafio_roleplay] no pude leer la configuración: " + ex);
		}
		datos.minimo = Math.max(MIN_JUEGO, Math.min(datos.minimo, 1.0));
		datos.maximo = Math.min(MAX_JUEGO, Math.max(datos.maximo, 1.0));
	}

	static void guardar() {
		try (Writer w = Files.newBufferedWriter(archivo, StandardCharsets.UTF_8)) {
			GSON.toJson(datos, w);
		} catch (IOException ex) {
			System.err.println("[fabisafio_roleplay] no pude guardar la configuración: " + ex);
		}
	}

	// ------------------------------------------------------------------ tamaño

	static boolean esRoleplayer(UUID id) {
		return datos.roleplayers.containsKey(id.toString());
	}

	private static void poner(ServerPlayerEntity p, RegistryEntry<EntityAttribute> atributo, double valor) {
		EntityAttributeInstance a = p.getAttributeInstance(atributo);
		if (a != null && a.getBaseValue() != valor) {
			a.setBaseValue(valor);
		}
	}

	/** Deja al jugador con el tamaño que le toca: el suyo si es roleplayer, el normal si no. */
	static void aplicar(ServerPlayerEntity p) {
		String id = p.getUuidAsString();
		double v = 1.0;
		if (esRoleplayer(p.getUuid())) {
			Double guardado = datos.tamanos.get(id);
			v = guardado == null ? 1.0 : Math.max(datos.minimo, Math.min(datos.maximo, guardado));
		} else if (!datos.tamanos.containsKey(id)) {
			// no es roleplayer y nunca tuvo tamaño nuestro: no se toca (por si otro mod lo maneja)
			return;
		} else {
			datos.tamanos.remove(id);
			guardar();
		}
		if (Skins.esPanda(p.getUuid())) {
			v *= FACTOR_PANDA;   // el panda es más chico que una persona
		} else if (Skins.esNutria(p.getUuid())) {
			v *= FACTOR_NUTRIA;   // la nutria también
		}
		poner(p, EntityAttributes.GENERIC_SCALE, v);
		if (datos.proporcional) {
			poner(p, EntityAttributes.GENERIC_STEP_HEIGHT, 0.6 * v);
			poner(p, EntityAttributes.GENERIC_SAFE_FALL_DISTANCE, 3.0 * v);
		} else {
			poner(p, EntityAttributes.GENERIC_STEP_HEIGHT, 0.6);
			poner(p, EntityAttributes.GENERIC_SAFE_FALL_DISTANCE, 3.0);
		}
	}

	private static String num(double v) {
		return String.format(Locale.ROOT, "%.2f", v);
	}

	private static Text ok(String s) {
		return Text.literal(s).formatted(Formatting.GREEN);
	}

	// ------------------------------------------------------------------ comandos

	private static void comandos(CommandDispatcher<ServerCommandSource> d) {
		// /tamano [valor | restablecer]  (roleplayers)
		d.register(CommandManager.literal("tamano")
			.executes(c -> estado(c.getSource()))
			.then(CommandManager.literal("restablecer").executes(c -> propio(c.getSource(), 1.0)))
			.then(CommandManager.argument("valor", DoubleArgumentType.doubleArg(MIN_JUEGO, MAX_JUEGO))
				.executes(c -> propio(c.getSource(), DoubleArgumentType.getDouble(c, "valor")))));

		// /roleplay ... (operadores)
		d.register(CommandManager.literal("roleplay")
			.requires(s -> s.hasPermissionLevel(2))
			.then(CommandManager.literal("agregar").then(CommandManager.argument("jugador", GameProfileArgumentType.gameProfile())
				.executes(c -> agregar(c, GameProfileArgumentType.getProfileArgument(c, "jugador")))))
			.then(CommandManager.literal("quitar").then(CommandManager.argument("jugador", GameProfileArgumentType.gameProfile())
				.executes(c -> quitar(c, GameProfileArgumentType.getProfileArgument(c, "jugador")))))
			.then(CommandManager.literal("lista").executes(Roleplay::lista))
			.then(CommandManager.literal("tamano").then(CommandManager.argument("jugador", GameProfileArgumentType.gameProfile())
				.then(CommandManager.argument("valor", DoubleArgumentType.doubleArg(MIN_JUEGO, MAX_JUEGO))
					.executes(c -> deOperador(c, GameProfileArgumentType.getProfileArgument(c, "jugador"), DoubleArgumentType.getDouble(c, "valor"))))))
			.then(CommandManager.literal("limites")
				.then(CommandManager.argument("minimo", DoubleArgumentType.doubleArg(MIN_JUEGO, 1.0))
					.then(CommandManager.argument("maximo", DoubleArgumentType.doubleArg(1.0, MAX_JUEGO))
						.executes(c -> limites(c, DoubleArgumentType.getDouble(c, "minimo"), DoubleArgumentType.getDouble(c, "maximo"))))))
			.then(CommandManager.literal("proporcional")
				.then(CommandManager.literal("si").executes(c -> proporcional(c, true)))
				.then(CommandManager.literal("no").executes(c -> proporcional(c, false)))));
	}

	private static int estado(ServerCommandSource fuente) {
		ServerPlayerEntity p = fuente.getPlayer();
		if (p == null) {
			fuente.sendError(Text.literal("Solo un jugador puede usar /tamano."));
			return 0;
		}
		if (!esRoleplayer(p.getUuid())) {
			fuente.sendError(Text.literal("Solo los roleplayers pueden cambiar su tamaño."));
			return 0;
		}
		Double elegido = datos.tamanos.get(p.getUuidAsString());
		double actual = elegido == null ? 1.0 : elegido;
		fuente.sendFeedback(() -> ok("Tu tamaño es " + num(actual) + ". Puedes elegir entre " + num(datos.minimo) + " y " + num(datos.maximo)
			+ " con /tamano <valor> (1 es lo normal; /tamano restablecer vuelve a eso)."), false);
		return 1;
	}

	private static int propio(ServerCommandSource fuente, double valor) {
		ServerPlayerEntity p = fuente.getPlayer();
		if (p == null) {
			fuente.sendError(Text.literal("Solo un jugador puede usar /tamano."));
			return 0;
		}
		if (!esRoleplayer(p.getUuid())) {
			fuente.sendError(Text.literal("Solo los roleplayers pueden cambiar su tamaño."));
			return 0;
		}
		if (valor < datos.minimo || valor > datos.maximo) {
			fuente.sendError(Text.literal("El tamaño tiene que estar entre " + num(datos.minimo) + " y " + num(datos.maximo) + "."));
			return 0;
		}
		datos.tamanos.put(p.getUuidAsString(), valor);
		guardar();
		aplicar(p);
		fuente.sendFeedback(() -> ok("Ahora mides " + num(valor) + " veces lo normal."), false);
		return 1;
	}

	private static int agregar(CommandContext<ServerCommandSource> c, Collection<GameProfile> perfiles) {
		int n = 0;
		for (GameProfile gp : perfiles) {
			if (datos.roleplayers.put(gp.getId().toString(), gp.getName()) == null) {
				n++;
				ServerPlayerEntity p = c.getSource().getServer().getPlayerManager().getPlayer(gp.getId());
				if (p != null) {
					p.sendMessage(ok("Ahora eres roleplayer: usa /tamano <valor> para cambiar tu tamaño."), false);
				}
			}
		}
		guardar();
		int total = n;
		c.getSource().sendFeedback(() -> ok(total + " roleplayer(s) agregado(s)."), true);
		return n;
	}

	private static int quitar(CommandContext<ServerCommandSource> c, Collection<GameProfile> perfiles) {
		int n = 0;
		MinecraftServer server = c.getSource().getServer();
		for (GameProfile gp : perfiles) {
			if (datos.roleplayers.remove(gp.getId().toString()) != null) {
				n++;
				ServerPlayerEntity p = server.getPlayerManager().getPlayer(gp.getId());
				Skins.limpiar(server, gp.getId());
				if (p != null) {
					aplicar(p);
					p.sendMessage(Text.literal("Ya no eres roleplayer: tu tamaño volvió a lo normal.").formatted(Formatting.YELLOW), false);
				}
			}
		}
		guardar();
		int total = n;
		c.getSource().sendFeedback(() -> ok(total + " roleplayer(s) quitado(s)."), true);
		return n;
	}

	private static int lista(CommandContext<ServerCommandSource> c) {
		if (datos.roleplayers.isEmpty()) {
			c.getSource().sendFeedback(() -> Text.literal("No hay roleplayers."), false);
			return 0;
		}
		StringBuilder sb = new StringBuilder("Roleplayers: ");
		boolean primero = true;
		for (Map.Entry<String, String> e : datos.roleplayers.entrySet()) {
			if (!primero) {
				sb.append(", ");
			}
			primero = false;
			Double t = datos.tamanos.get(e.getKey());
			sb.append(e.getValue()).append(" (").append(num(t == null ? 1.0 : t)).append(")");
		}
		String s = sb.toString();
		c.getSource().sendFeedback(() -> Text.literal(s), false);
		return datos.roleplayers.size();
	}

	/** Un operador le pone el tamaño a un roleplayer (sirve también para dejar a alguien en un tamaño fijo). */
	private static int deOperador(CommandContext<ServerCommandSource> c, Collection<GameProfile> perfiles, double valor) {
		int n = 0;
		for (GameProfile gp : perfiles) {
			if (!datos.roleplayers.containsKey(gp.getId().toString())) {
				c.getSource().sendError(Text.literal(gp.getName() + " no es roleplayer (agrégalo con /roleplay agregar)."));
				continue;
			}
			datos.tamanos.put(gp.getId().toString(), Math.max(datos.minimo, Math.min(datos.maximo, valor)));
			ServerPlayerEntity p = c.getSource().getServer().getPlayerManager().getPlayer(gp.getId());
			if (p != null) {
				aplicar(p);
			}
			n++;
		}
		guardar();
		int total = n;
		c.getSource().sendFeedback(() -> ok("Tamaño cambiado a " + total + " jugador(es)."), true);
		return n;
	}

	private static int limites(CommandContext<ServerCommandSource> c, double min, double max) {
		datos.minimo = min;
		datos.maximo = max;
		guardar();
		for (ServerPlayerEntity p : c.getSource().getServer().getPlayerManager().getPlayerList()) {
			if (esRoleplayer(p.getUuid())) {
				aplicar(p);
			}
		}
		c.getSource().sendFeedback(() -> ok("Límites: de " + num(min) + " a " + num(max) + "."), true);
		return 1;
	}

	private static int proporcional(CommandContext<ServerCommandSource> c, boolean si) {
		datos.proporcional = si;
		guardar();
		for (ServerPlayerEntity p : c.getSource().getServer().getPlayerManager().getPlayerList()) {
			if (esRoleplayer(p.getUuid())) {
				aplicar(p);
			}
		}
		c.getSource().sendFeedback(() -> ok("Escalón y caída segura " + (si ? "proporcionales al tamaño." : "normales para todos.")), true);
		return 1;
	}
}
