package fabisafio.supernova;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import fabisafio.bunker.Bunkers;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.command.argument.PosArgument;
import net.minecraft.command.argument.Vec3ArgumentType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;

/**
 * La Supernova del Momento Peñis: una estrella enorme aparece lejos del búnker, a los 30 s de la hora de cierre empieza su cuenta atrás
 * y al cerrarse la puerta explota: la esfera de fuego y la onda expansiva matan a todo el que esté fuera del búnker. Los tiempos,
 * radios y daños son los del prototipo. Con {@code /destruccion no} no rompe bloques.
 */
public final class Supernova {
	public static final Identifier ID = Identifier.of("fabisafio", "supernova");
	public static EntityType<SupernovaEntity> SUPERNOVA;

	public static final float TAMANO_MIN = 1.0F;
	public static final float TAMANO_MAX = 2000.0F;
	public static final float RADIO_DEFECTO = 150.0F;
	public static final int FUEGO_S = 15;
	public static final int FUEGO_ONDA_S = 5;
	public static final float ARMADURA_PORCENTAJE = 2.5F;
	/** A qué distancia del centro del búnker sale la estrella. */
	private static final double DISTANCIA_BUNKER = 220.0;

	public static float tamano = RADIO_DEFECTO;
	public static int tiempoTicks = 0;

	private static long tick;
	private static UUID estrella;
	private static long detonarEn = -1L;

	private Supernova() {
	}

	public static float limitarTamano(float t) {
		return MathHelper.clamp(t, TAMANO_MIN, TAMANO_MAX);
	}

	public static int limitarTicks(int ticks) {
		return MathHelper.clamp(ticks, 0, 1728000);
	}

	public static void registrar() {
		SUPERNOVA = Registry.register(Registries.ENTITY_TYPE, ID, EntityType.Builder.<SupernovaEntity>create(SupernovaEntity::new, SpawnGroup.MISC)
			.dimensions(0.5F, 0.5F).maxTrackingRange(32).trackingTickInterval(20).makeFireImmune().disableSaving().build(ID.toString()));
		SupernovaNet.init();
	}

	/** Lo que solo hace falta en el servidor. */
	public static void iniciar() {
		ServerTickEvents.END_SERVER_TICK.register(Supernova::alTick);
		ServerTickEvents.END_SERVER_TICK.register(SupernovaRomper::alTick);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			tamano = RADIO_DEFECTO;
			tiempoTicks = 0;
			estrella = null;
			detonarEn = -1L;
			SupernovaRomper.alApagar(s);
		});
		ServerEntityEvents.ENTITY_LOAD.register((e, nivel) -> {
			if (e instanceof SupernovaEntity n) {
				try {
					ChunkPos cp = n.getChunkPos();
					nivel.setChunkForced(cp.x, cp.z, true);
				} catch (RuntimeException ignorada) {
				}
				SupernovaNet.broadcast(n, false);
			}
		});
		ServerEntityEvents.ENTITY_UNLOAD.register((e, nivel) -> {
			if (e instanceof SupernovaEntity n) {
				SupernovaNet.broadcast(n, true);
				if (!nivel.getServer().isStopping()) {
					try {
						ChunkPos cp = n.getChunkPos();
						nivel.setChunkForced(cp.x, cp.z, false);
					} catch (RuntimeException ignorada) {
					}
				}
			}
		});
		ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((p, de, a) -> alEntrar(p));
		CommandRegistrationCallback.EVENT.register((d, reg, env) -> comandos(d));
	}

	/** Al entrar (o cambiar de dimensión): las supernovas que ya hay. */
	public static void alEntrar(ServerPlayerEntity p) {
		for (SupernovaEntity n : p.getServerWorld().getEntitiesByType(SUPERNOVA, x -> true)) {
			SupernovaNet.sendTo(p, n);
		}
	}

	// ------------------------------------------------------------------ el momento

	/** Dónde está la estrella del momento (para la cinemática), o null. */
	@org.jetbrains.annotations.Nullable
	public static net.minecraft.util.math.Vec3d posEstrella(MinecraftServer server) {
		if (estrella == null) {
			return null;
		}
		for (ServerWorld w : server.getWorlds()) {
			net.minecraft.entity.Entity e = w.getEntity(estrella);
			if (e != null) {
				return e.getPos();
			}
		}
		return null;
	}

	/** La puerta del búnker se abre y la estrella aparece; empieza su cuenta atrás para explotar justo al cerrarse. */
	public static void empezarMomento(MinecraftServer server, Bunkers.Bunker b, int segundos) {
		ServerWorld nivel = Bunkers.nivel(server, b);
		if (nivel == null) {
			return;
		}
		terminarMomento(server);
		double ang = nivel.getRandom().nextDouble() * Math.PI * 2.0;
		double x = b.mx() + Math.cos(ang) * DISTANCIA_BUNKER;
		double z = b.mz() + Math.sin(ang) * DISTANCIA_BUNKER;
		nivel.getChunk(MathHelper.floor(x) >> 4, MathHelper.floor(z) >> 4);
		int suelo = nivel.getTopY(Heightmap.Type.WORLD_SURFACE, MathHelper.floor(x), MathHelper.floor(z));
		double y = Math.min(Math.max(suelo + 40.0, b.ey() + Bunkers.SY), nivel.getTopY() - 30.0);
		SupernovaEntity n = SUPERNOVA.create(nivel);
		if (n == null) {
			return;
		}
		n.refreshPositionAndAngles(x, y, z, 0.0F, 0.0F);
		n.setMaxRadius(RADIO_DEFECTO);
		n.setHoldTicks(0);
		nivel.spawnEntity(n);
		estrella = n.getUuid();
		detonarEn = tick + Math.max(1L, segundos - SupernovaState.CUENTA_S) * 20L;
	}

	public static void terminarMomento(MinecraftServer server) {
		estrella = null;
		detonarEn = -1L;
		quitarTodas(server);
	}

	private static int quitarTodas(MinecraftServer server) {
		int total = 0;
		for (ServerWorld n : server.getWorlds()) {
			for (SupernovaEntity e : new ArrayList<>(n.getEntitiesByType(SUPERNOVA, x -> true))) {
				e.discard();
				total++;
			}
		}
		SupernovaRomper.cancelarTodos();
		return total;
	}

	private static void alTick(MinecraftServer server) {
		tick++;
		if (estrella != null && detonarEn >= 0L && tick >= detonarEn) {
			UUID id = estrella;
			detonarEn = -1L;
			for (ServerWorld n : server.getWorlds()) {
				Entity e = n.getEntity(id);
				if (e instanceof SupernovaEntity s) {
					s.detonate();
					break;
				}
			}
		}
	}

	// ------------------------------------------------------------------ comandos (para los operadores)

	private interface Ejecutor {
		int run(CommandContext<ServerCommandSource> c, Float tam, String tiempo);
	}

	private static final class Valores {
		Float tam;
		Integer ticks;
		String error;
	}

	private static void comandos(CommandDispatcher<ServerCommandSource> d) {
		LiteralArgumentBuilder<ServerCommandSource> raiz = CommandManager.literal("supernova").requires(s -> s.hasPermissionLevel(2));
		raiz.then(CommandManager.literal("eliminar").executes(ctx -> {
			ServerCommandSource s = ctx.getSource();
			SupernovaEntity n = alQueMira(s);
			if (n == null) {
				s.sendError(Text.literal("No estás mirando a ninguna supernova. Mira la estrella, o usa /supernova eliminar todos."));
				return 0;
			}
			n.discard();
			boolean quedan = false;
			for (ServerWorld w : s.getServer().getWorlds()) {
				for (SupernovaEntity o : w.getEntitiesByType(SUPERNOVA, x -> x.isDetonating() && x.isAlive())) {
					quedan = true;
				}
			}
			if (!quedan) {
				SupernovaRomper.cancelarTodos();
			}
			s.sendFeedback(() -> Text.literal("Supernova eliminada."), true);
			return 1;
		}).then(CommandManager.literal("todos").executes(ctx -> {
			int total = quitarTodas(ctx.getSource().getServer());
			estrella = null;
			detonarEn = -1L;
			if (total == 0) {
				ctx.getSource().sendError(Text.literal("No hay ninguna supernova cargada que eliminar."));
				return 0;
			}
			ctx.getSource().sendFeedback(() -> Text.literal("Supernovas eliminadas (" + total + ")."), true);
			return total;
		})));
		raiz.then(CommandManager.literal("explotar").executes(ctx -> {
			ServerWorld nivel = ctx.getSource().getWorld();
			int cuenta = 0;
			for (SupernovaEntity n : nivel.getEntitiesByType(SUPERNOVA, x -> !x.isDetonating())) {
				if (n.detonate()) {
					cuenta++;
				}
			}
			if (cuenta == 0) {
				ctx.getSource().sendError(Text.literal("No hay ninguna supernova sin detonar en esta dimensión."));
				return 0;
			}
			int total = cuenta;
			ctx.getSource().sendFeedback(() -> Text.literal("Cuenta atrás iniciada (" + total + " supernova" + (total == 1 ? "" : "s") + ")."), true);
			return total;
		}));
		Ejecutor sinPos = (c, tam, tiempo) -> crear(c, c.getSource().getPosition(), tam, tiempo);
		Ejecutor conPos = (c, tam, tiempo) -> crear(c, Vec3ArgumentType.getVec3(c, "pos"), tam, tiempo);
		LiteralArgumentBuilder<ServerCommandSource> estrellaCmd = CommandManager.literal("estrella").executes(c -> sinPos.run(c, null, null));
		for (LiteralArgumentBuilder<ServerCommandSource> n : opciones(sinPos)) {
			estrellaCmd.then(n);
		}
		RequiredArgumentBuilder<ServerCommandSource, PosArgument> pos = CommandManager.argument("pos", Vec3ArgumentType.vec3())
			.executes(c -> conPos.run(c, null, null));
		for (LiteralArgumentBuilder<ServerCommandSource> n : opciones(conPos)) {
			pos.then(n);
		}
		estrellaCmd.then(pos);
		raiz.then(estrellaCmd);
		for (LiteralArgumentBuilder<ServerCommandSource> n : opciones(Supernova::ajustar)) {
			raiz.then(n);
		}
		d.register(raiz);
	}

	/** La supernova a la que apunta el operador (la que su línea de mirada atraviesa más de cerca). */
	private static SupernovaEntity alQueMira(ServerCommandSource s) {
		ServerPlayerEntity p = s.getPlayer();
		if (p == null) {
			return null;
		}
		Vec3d ojo = p.getEyePos();
		Vec3d dir = p.getRotationVec(1.0F);
		SupernovaEntity mejor = null;
		double mejorK = Double.MAX_VALUE;
		for (SupernovaEntity n : p.getServerWorld().getEntitiesByType(SUPERNOVA, x -> true)) {
			SupernovaState st = n.state();
			float ahora = (float) p.getServerWorld().getTime();
			double radio = Math.max(6.0, Math.max(st.starRadius(ahora), st.radius(ahora)));
			Vec3d v = st.center().subtract(ojo);
			double t = v.dotProduct(dir);
			if (t < 0.0 || t > 4000.0) {
				continue;
			}
			double perp = v.subtract(dir.multiply(t)).length();
			if (perp <= radio && perp / radio < mejorK) {
				mejorK = perp / radio;
				mejor = n;
			}
		}
		return mejor;
	}

	private static List<LiteralArgumentBuilder<ServerCommandSource>> opciones(Ejecutor ej) {
		List<LiteralArgumentBuilder<ServerCommandSource>> out = new ArrayList<>();
		for (String lit : new String[] {"tamaño", "tamano"}) {
			out.add(CommandManager.literal(lit).then(CommandManager.argument("tam", FloatArgumentType.floatArg())
				.executes(c -> ej.run(c, FloatArgumentType.getFloat(c, "tam"), null))
				.then(CommandManager.literal("tiempo").then(CommandManager.argument("t", StringArgumentType.greedyString())
					.executes(c -> ej.run(c, FloatArgumentType.getFloat(c, "tam"), StringArgumentType.getString(c, "t")))))));
		}
		out.add(CommandManager.literal("tiempo").then(CommandManager.argument("t", StringArgumentType.greedyString())
			.executes(c -> ej.run(c, null, StringArgumentType.getString(c, "t")))));
		return out;
	}

	/** Tiempo en segundos: "1" (minuto), "30s", "1:30" (mm:ss) o "1:00:00" (hh:mm:ss). -1 si no se entiende. */
	private static int leerTiempo(String t) {
		try {
			t = t.trim().toLowerCase(Locale.ROOT);
			if (t.endsWith("s")) {
				return Integer.parseInt(t.substring(0, t.length() - 1));
			}
			String[] p = t.split(":");
			if (p.length == 1) {
				return Integer.parseInt(p[0]) * 60;
			}
			if (p.length == 2) {
				return Integer.parseInt(p[0]) * 60 + Integer.parseInt(p[1]);
			}
			if (p.length == 3) {
				return Integer.parseInt(p[0]) * 3600 + Integer.parseInt(p[1]) * 60 + Integer.parseInt(p[2]);
			}
		} catch (NumberFormatException ignorada) {
		}
		return -1;
	}

	private static Valores leer(Float tamArg, String tiempoTxt) {
		Valores v = new Valores();
		v.tam = tamArg;
		if (tiempoTxt != null) {
			String[] p = tiempoTxt.trim().split("\\s+");
			int seg = leerTiempo(p[0]);
			if (seg < 0 || seg > 86400) {
				v.error = "Tiempo no válido: " + p[0] + ". Usa 1 (minuto), 30s, 1:30 (mm:ss) o 1:00:00 (hh:mm:ss), hasta 24 h.";
				return v;
			}
			v.ticks = seg * 20;
			if (p.length == 3 && (p[1].equalsIgnoreCase("tamaño") || p[1].equalsIgnoreCase("tamano"))) {
				if (tamArg != null) {
					v.error = "El tamaño está repetido.";
					return v;
				}
				try {
					v.tam = Float.parseFloat(p[2].replace(',', '.'));
				} catch (NumberFormatException ex) {
					v.error = "Tamaño no válido: " + p[2] + ".";
					return v;
				}
			} else if (p.length != 1) {
				v.error = "No entiendo \"" + tiempoTxt.trim() + "\". Ejemplo: tamaño 15 tiempo 1:30";
				return v;
			}
		}
		if (v.tam != null && (v.tam.isNaN() || v.tam < TAMANO_MIN || v.tam > TAMANO_MAX)) {
			v.error = "El tamaño tiene que estar entre " + fmtNum(TAMANO_MIN) + " y " + fmtNum(TAMANO_MAX) + ".";
		}
		return v;
	}

	private static String fmtNum(float f) {
		return f == Math.rint(f) ? Long.toString((long) f) : String.format(Locale.ROOT, "%.1f", f);
	}

	private static String fmtTiempo(int segundos) {
		if (segundos <= 0) {
			return "nada extra";
		}
		int h = segundos / 3600;
		int m = segundos % 3600 / 60;
		int s = segundos % 60;
		return h > 0 ? String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s) : String.format(Locale.ROOT, "%d:%02d", m, s);
	}

	private static int crear(CommandContext<ServerCommandSource> ctx, Vec3d pos, Float tam, String tiempoTxt) {
		Valores v = leer(tam, tiempoTxt);
		if (v.error != null) {
			ctx.getSource().sendError(Text.literal(v.error));
			return 0;
		}
		ServerWorld nivel = ctx.getSource().getWorld();
		SupernovaEntity n = SUPERNOVA.create(nivel);
		if (n == null) {
			ctx.getSource().sendError(Text.literal("No se pudo crear la estrella."));
			return 0;
		}
		n.refreshPositionAndAngles(pos.x, pos.y, pos.z, 0.0F, 0.0F);
		if (v.tam != null) {
			n.setMaxRadius(v.tam);
		}
		if (v.ticks != null) {
			n.setHoldTicks(v.ticks);
		}
		nivel.spawnEntity(n);
		float radio = n.getMaxRadius();
		int seg = n.getHoldTicks() / 20;
		ctx.getSource().sendFeedback(() -> Text.literal(String.format(Locale.ROOT,
			"Estrella creada en %.1f %.1f %.1f (tamaño %s, tiempo tras explotar: %s). /supernova explotar para detonarla.",
			pos.x, pos.y, pos.z, fmtNum(radio), fmtTiempo(seg))), true);
		return 1;
	}

	private static int ajustar(CommandContext<ServerCommandSource> ctx, Float tam, String tiempoTxt) {
		Valores v = leer(tam, tiempoTxt);
		if (v.error != null) {
			ctx.getSource().sendError(Text.literal(v.error));
			return 0;
		}
		if (v.tam != null) {
			tamano = v.tam;
		}
		if (v.ticks != null) {
			tiempoTicks = v.ticks;
		}
		List<SupernovaEntity> reposo = new ArrayList<>(ctx.getSource().getWorld().getEntitiesByType(SUPERNOVA, n -> !n.isDetonating()));
		for (SupernovaEntity n : reposo) {
			if (v.tam != null) {
				n.setMaxRadius(v.tam);
			}
			if (v.ticks != null) {
				n.setHoldTicks(v.ticks);
			}
			SupernovaNet.broadcast(n, false);
		}
		StringBuilder sb = new StringBuilder("Supernova:");
		if (v.tam != null) {
			sb.append(" tamaño ").append(fmtNum(v.tam));
		}
		if (v.ticks != null) {
			sb.append(" tiempo tras explotar ").append(fmtTiempo(v.ticks / 20));
		}
		sb.append(reposo.isEmpty() ? " (para las estrellas nuevas)." : " (estrellas nuevas y " + reposo.size() + " en reposo).");
		ctx.getSource().sendFeedback(() -> Text.literal(sb.toString()), true);
		return 1;
	}
}
