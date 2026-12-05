package fabisafio.agujero;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import fabisafio.bunker.Bunkers;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.command.argument.PosArgument;
import net.minecraft.command.argument.Vec3ArgumentType;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.s2c.play.WorldTimeUpdateS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.GameRules;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

/**
 * Los Agujeros Negros del Momento Peñis y el comando {@code /blackhole} (misma lógica que el prototipo): el cielo se vuelve de noche
 * cerrada, aparecen agujeros que jalan a los jugadores, y el momento los va reponiendo cerca de quien siga fuera del búnker.
 */
public final class Agujeros {
	// Valores del prototipo
	private static final int MIN = 3;
	private static final int MAX = 12;
	private static final int POR_JUGADOR = 2;
	private static final double SEPARACION = 150.0;
	private static final double LEJOS_BUNKER = 200.0;
	/** Cada cuántos segundos el momento revisa los agujeros. */
	public static final int REPONER_S = 10;
	private static final double OLVIDAR = 700.0;
	private static final float RADIO_MOMENTO = 15.0F;
	private static final float MEDIANO = 2.0F;
	private static final float GIGANTE = 3.5F;
	private static final int PROB_MEDIANO = 30;
	private static final int PROB_GIGANTE = 15;
	private static final double CAPA_MIN = 100.0;
	private static final long MEDIANOCHE = 18000L;
	private static final float ENTRADA = 60.0F;

	private static boolean activo;
	private static final List<AgujeroNet.Agujero> AGUJEROS = new ArrayList<>();
	private static final Set<UUID> VIVOS = new HashSet<>();
	private static final Map<UUID, AgujeroNet.Agujero> POR_ID = new HashMap<>();
	private static long horaInicio = -1L;
	private static long desdeHora;
	private static long cortadoEn = -1L;
	private static long horaCortada;
	private static long relojHora;

	private Agujeros() {
	}

	public static boolean vivo(UUID id) {
		return VIVOS.contains(id);
	}

	public static void registrar() {
		AgujeroNegro.registrar();
	}

	/** Lo que solo hace falta en el servidor. */
	public static void iniciar() {
		ServerTickEvents.END_SERVER_TICK.register(Agujeros::alTick);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> alApagar());
		ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> alEntrar(h.player));
		CommandRegistrationCallback.EVENT.register((d, reg, env) -> comandos(d));
	}

	// ------------------------------------------------------------------ el momento

	/** El Momento Peñis de los agujeros: noche cerrada y los primeros agujeros. */
	public static void empezarMomento(MinecraftServer server, Bunkers.Bunker bunker) {
		cielo(server, true);
		reponer(server, bunker);
	}

	public static void terminarMomento(MinecraftServer server) {
		quitarTodos(server);
		cielo(server, false);
	}

	/** Quita los agujeros que quedaron lejos de todos y pone nuevos cerca de los jugadores hasta tener los que tocan. */
	public static void reponer(MinecraftServer server, Bunkers.Bunker bunker) {
		ServerWorld mundo = server.getOverworld();
		List<ServerPlayerEntity> jugadores = new ArrayList<>();
		for (ServerPlayerEntity p : mundo.getPlayers()) {
			if (!p.isSpectator()) {
				jugadores.add(p);
			}
		}
		List<Vec3d> posiciones = new ArrayList<>();
		for (ServerPlayerEntity p : jugadores) {
			posiciones.add(p.getPos());
		}
		if (!posiciones.isEmpty()) {
			quitarLejos(server, posiciones, OLVIDAR);
		}
		Vec3d centro = bunker == null ? null : new Vec3d(bunker.mx(), bunker.ey(), bunker.mz());
		int cuantos = Math.max(MIN, Math.min(Math.max(MIN, MAX), jugadores.size() * POR_JUGADOR));
		List<AgujeroNet.Agujero> puestos = existentes();
		Random rnd = mundo.getRandom();
		int faltan = cuantos - puestos.size();
		for (int intento = 0; intento < Math.max(1, faltan) * 40 && faltan > 0; intento++) {
			int dado = rnd.nextInt(100);
			float radio = dado < PROB_GIGANTE ? RADIO_MOMENTO * GIGANTE : (dado < PROB_GIGANTE + PROB_MEDIANO ? RADIO_MOMENTO * MEDIANO : RADIO_MOMENTO);
			Vec3d base = !jugadores.isEmpty() ? jugadores.get(rnd.nextInt(jugadores.size())).getPos() : Vec3d.ofCenter(mundo.getSpawnPos());
			double ang = rnd.nextDouble() * Math.PI * 2.0;
			double d = 80.0 + rnd.nextDouble() * 320.0;
			double x = base.x + Math.cos(ang) * d;
			double z = base.z + Math.sin(ang) * d;
			if (centro != null && Math.hypot(x - centro.x, z - centro.z) < LEJOS_BUNKER + radio) {
				continue;
			}
			boolean junto = false;
			for (AgujeroNet.Agujero otro : puestos) {
				junto |= Math.hypot(x - otro.pos().x, z - otro.pos().z) < SEPARACION + radio + otro.radio();
			}
			if (junto) {
				continue;
			}
			int suelo = superficie(mundo, (int) Math.floor(x), (int) Math.floor(z));
			Vec3d sitio = new Vec3d(x, Math.max(suelo + radio * 2.2 + 6.0, CAPA_MIN + radio * 2.2), z);
			crearAgujero(mundo, sitio, radio);
			puestos = existentes();
			faltan = cuantos - puestos.size();
		}
	}

	private static int superficie(ServerWorld mundo, int x, int z) {
		mundo.getChunk(x >> 4, z >> 4);
		return mundo.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
	}

	// ------------------------------------------------------------------ comandos

	private static void comandos(CommandDispatcher<ServerCommandSource> d) {
		d.register(CommandManager.literal("blackhole").requires(s -> s.hasPermissionLevel(2))
			.then(CommandManager.literal("run").executes(ctx -> empezar(ctx.getSource())))
			.then(CommandManager.literal("stop").executes(ctx -> parar(ctx.getSource())))
			.then(CommandManager.literal("eliminar").executes(ctx -> eliminarMirado(ctx.getSource()))
				.then(CommandManager.literal("todos").executes(ctx -> eliminarTodos(ctx.getSource()))))
			.then(CommandManager.literal("agujero").executes(ctx -> agujero(ctx.getSource(), null, RADIO_MOMENTO))
				.then(tamano("tamaño", null))
				.then(tamano("tamano", null))
				.then(CommandManager.argument("pos", Vec3ArgumentType.vec3())
					.executes(ctx -> agujero(ctx.getSource(), Vec3ArgumentType.getVec3(ctx, "pos"), RADIO_MOMENTO))
					.then(tamano("tamaño", "pos"))
					.then(tamano("tamano", "pos")))));
	}

	private static LiteralArgumentBuilder<ServerCommandSource> tamano(String palabra, String pos) {
		return CommandManager.literal(palabra).then(CommandManager.argument("tam", FloatArgumentType.floatArg(AgujeroNegroEntity.RADIO_MIN, AgujeroNegroEntity.RADIO_MAX))
			.executes(ctx -> agujero(ctx.getSource(), pos == null ? null : Vec3ArgumentType.getVec3(ctx, pos), FloatArgumentType.getFloat(ctx, "tam"))));
	}

	private static int eliminarMirado(ServerCommandSource fuente) {
		AgujeroNegroEntity a = alQueMira(fuente);
		if (a == null) {
			fuente.sendError(Text.literal("No estás mirando a ningún agujero negro. Míralo, o usa /blackhole eliminar todos."));
			return 0;
		}
		AgujeroNet.Agujero dato = POR_ID.remove(a.getUuid());
		if (dato != null) {
			AGUJEROS.remove(dato);
		}
		VIVOS.remove(a.getUuid());
		a.discard();
		enviarATodos(fuente.getServer());
		fuente.sendFeedback(() -> Text.literal("Agujero negro eliminado."), true);
		return 1;
	}

	private static AgujeroNegroEntity alQueMira(ServerCommandSource fuente) {
		ServerPlayerEntity p = fuente.getPlayer();
		if (p == null) {
			return null;
		}
		Vec3d ojos = p.getEyePos();
		Vec3d dir = p.getRotationVec(1.0F);
		AgujeroNegroEntity mejor = null;
		double mejorT = Double.MAX_VALUE;
		for (AgujeroNegroEntity e : p.getServerWorld().getEntitiesByType(AgujeroNegro.TIPO, x -> true)) {
			Vec3d oc = e.getPos().subtract(ojos);
			double t = oc.dotProduct(dir);
			double r = Math.max(3.0, e.radio() * 2.2);
			if (t < -r || t > 4000.0 + r || oc.lengthSquared() - t * t > r * r) {
				continue;
			}
			if (t < mejorT) {
				mejorT = t;
				mejor = e;
			}
		}
		return mejor;
	}

	private static int eliminarTodos(ServerCommandSource fuente) {
		if (AGUJEROS.isEmpty() && VIVOS.isEmpty()) {
			fuente.sendError(Text.literal("No hay ningún agujero negro que eliminar."));
			return 0;
		}
		int n = AGUJEROS.size();
		quitarTodos(fuente.getServer());
		fuente.sendFeedback(() -> Text.literal("Agujeros negros eliminados (" + n + ")."), true);
		return n;
	}

	private static int empezar(ServerCommandSource fuente) {
		if (activo) {
			fuente.sendError(Text.literal("El agujero negro ya está en marcha."));
			return 0;
		}
		cielo(fuente.getServer(), true);
		fuente.sendFeedback(() -> Text.literal("Agujero negro: el cielo ha cambiado. Usa /blackhole agujero para que aparezca uno."), true);
		return 1;
	}

	private static int parar(ServerCommandSource fuente) {
		if (!activo && AGUJEROS.isEmpty()) {
			fuente.sendError(Text.literal("No hay ningún agujero negro en marcha."));
			return 0;
		}
		AGUJEROS.clear();
		quitarAgujeros(fuente.getServer());
		cielo(fuente.getServer(), false);
		fuente.sendFeedback(() -> Text.literal("Agujero negro detenido."), true);
		return 1;
	}

	private static int agujero(ServerCommandSource fuente, Vec3d sitio, float radio) {
		if (sitio == null) {
			Vec3d ojos = fuente.getPosition();
			Vec3d mira = new Vec3d(0.0, 0.0, 1.0);
			if (fuente.getEntity() != null) {
				ojos = fuente.getEntity().getEyePos();
				mira = fuente.getEntity().getRotationVec(1.0F);
			}
			sitio = ojos.add(mira.multiply(radio * 8.0));
			double minimo = ojos.y + radio * 2.2;
			if (sitio.y < minimo) {
				sitio = new Vec3d(sitio.x, minimo, sitio.z);
			}
		}
		Vec3d donde = sitio;
		if (!crearAgujero(fuente.getWorld(), donde, radio)) {
			fuente.sendError(Text.literal("No se pudo crear el agujero negro."));
			return 0;
		}
		fuente.sendFeedback(() -> Text.literal(String.format("Ha aparecido un agujero negro (tamaño %.0f) en %.0f, %.0f, %.0f.", radio, donde.x, donde.y, donde.z)), true);
		return 1;
	}

	// ------------------------------------------------------------------ los agujeros

	public static boolean crearAgujero(ServerWorld mundo, Vec3d donde, float radio) {
		AgujeroNegroEntity agujero = AgujeroNegro.TIPO.create(mundo);
		if (agujero == null) {
			return false;
		}
		agujero.fijarRadio(radio);
		agujero.refreshPositionAndAngles(donde.x, donde.y, donde.z, 0.0F, 0.0F);
		mundo.spawnEntity(agujero);
		VIVOS.add(agujero.getUuid());
		AgujeroNet.Agujero dato = new AgujeroNet.Agujero(donde, agujero.radio() > 0.0 ? (float) agujero.radio() : radio, mundo.getRegistryKey().getValue().toString());
		AGUJEROS.add(dato);
		POR_ID.put(agujero.getUuid(), dato);
		enviarATodos(mundo.getServer());
		return true;
	}

	public static List<AgujeroNet.Agujero> existentes() {
		return new ArrayList<>(AGUJEROS);
	}

	/** Quita los agujeros que están a más de {@code distancia} de todos los puntos. */
	public static int quitarLejos(MinecraftServer server, List<Vec3d> puntos, double distancia) {
		int quitados = 0;
		Iterator<Map.Entry<UUID, AgujeroNet.Agujero>> it = POR_ID.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, AgujeroNet.Agujero> e = it.next();
			Vec3d a = e.getValue().pos();
			boolean cerca = false;
			for (Vec3d p : puntos) {
				cerca |= Math.hypot(p.x - a.x, p.z - a.z) <= distancia;
			}
			if (!cerca) {
				it.remove();
				VIVOS.remove(e.getKey());
				AGUJEROS.remove(e.getValue());
				for (ServerWorld mundo : server.getWorlds()) {
					Entity ent = mundo.getEntity(e.getKey());
					if (ent != null) {
						ent.discard();
					}
				}
				quitados++;
			}
		}
		if (quitados > 0) {
			enviarATodos(server);
		}
		return quitados;
	}

	public static void quitarTodos(MinecraftServer server) {
		AGUJEROS.clear();
		POR_ID.clear();
		quitarAgujeros(server);
		enviarATodos(server);
	}

	private static void quitarAgujeros(MinecraftServer server) {
		VIVOS.clear();
		POR_ID.clear();
		for (ServerWorld mundo : server.getWorlds()) {
			for (AgujeroNegroEntity e : new ArrayList<>(mundo.getEntitiesByType(AgujeroNegro.TIPO, x -> true))) {
				e.discard();
			}
		}
	}

	// ------------------------------------------------------------------ el cielo y la hora

	/** Pone (o quita) el cielo del evento en todos los clientes y lleva la hora del mundo a medianoche (o la devuelve). */
	public static void cielo(MinecraftServer server, boolean poner) {
		if (poner && !activo) {
			activo = true;
			horaInicio = server.getOverworld().getTimeOfDay();
			desdeHora = relojHora;
			cortadoEn = -1L;
		} else if (!poner && activo) {
			activo = false;
			if (horaInicio >= 0L) {
				cortadoEn = relojHora;
				horaCortada = server.getOverworld().getTimeOfDay();
			}
		}
		enviarATodos(server);
	}

	private static long corto(long de, long a) {
		long d = Math.floorMod(a - de, 24000L);
		return d > 12000L ? d - 24000L : d;
	}

	private static float suave(float x) {
		x = Math.max(0.0F, Math.min(1.0F, x));
		return x * x * (3.0F - 2.0F * x);
	}

	private static void hora(MinecraftServer server) {
		if (horaInicio < 0L) {
			return;
		}
		ServerWorld mundo = server.getOverworld();
		boolean ciclo = mundo.getGameRules().getBoolean(GameRules.DO_DAYLIGHT_CYCLE);
		boolean termina = false;
		long hora;
		if (cortadoEn >= 0L) {
			long destino = ciclo ? horaInicio + (relojHora - desdeHora) : horaInicio;
			float u = suave((relojHora - cortadoEn) / ENTRADA);
			termina = relojHora - cortadoEn >= (long) ENTRADA;
			hora = termina ? destino : horaCortada + Math.round(corto(horaCortada, destino) * u);
		} else {
			long hasta = horaInicio + corto(horaInicio, MEDIANOCHE);
			hora = horaInicio + Math.round((hasta - horaInicio) * suave((relojHora - desdeHora) / ENTRADA));
		}
		mundo.setTimeOfDay(hora);
		if (termina) {
			horaInicio = -1L;
			cortadoEn = -1L;
		}
		server.getPlayerManager().sendToDimension(new WorldTimeUpdateS2CPacket(mundo.getTime(), hora, ciclo && termina), World.OVERWORLD);
	}

	private static void alTick(MinecraftServer server) {
		relojHora++;
		hora(server);
	}

	private static AgujeroNet estado() {
		return new AgujeroNet(activo, new ArrayList<>(AGUJEROS));
	}

	private static void enviarATodos(MinecraftServer server) {
		AgujeroNet m = estado();
		for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
			ServerPlayNetworking.send(p, m);
		}
	}

	private static void alEntrar(ServerPlayerEntity p) {
		if (activo || !AGUJEROS.isEmpty()) {
			ServerPlayNetworking.send(p, estado());
		}
	}

	private static void alApagar() {
		activo = false;
		horaInicio = -1L;
		cortadoEn = -1L;
		AGUJEROS.clear();
		POR_ID.clear();
		VIVOS.clear();
	}
}
