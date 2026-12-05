package fabisafio.meteoritos;

import com.mojang.brigadier.CommandDispatcher;
import fabisafio.bunker.Bunkers;
import fabisafio.bunker.MomentoBunker;
import fabisafio.red.PenisS2C;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityDimensions;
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
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;

/**
 * La Lluvia de Meteoritos del Momento Peñis: el cielo se pone rojo y, cada 10–22 s, cae un meteorito cerca de alguien
 * (nunca cerca del búnker ni de otro impacto reciente). Mismos tiempos y distancias que el prototipo.
 */
public final class Meteoritos {
	public static final Identifier ID = Identifier.of("fabisafio", "meteorito");
	public static EntityType<MeteoritoEntity> METEORITO;
	/** Los meteoritos y el búnker: nunca a menos de esto del búnker (bloques), ni encima. */
	private static final int ZONA_BUNKER = 80;
	private static final double LEJOS_DEL_BUNKER = 200.0;
	private static final double DISTANCIA_ENTRE_IMPACTOS_2 = 110.0 * 110.0;

	private static boolean cielo;
	private static boolean lluvia;
	private static long tick;
	private static long desde;
	private static long siguiente;
	private static final List<double[]> RECIENTES = new ArrayList<>();

	private Meteoritos() {
	}

	public static void registrar() {
		METEORITO = Registry.register(Registries.ENTITY_TYPE, ID, FabricEntityTypeBuilder.<MeteoritoEntity>create(SpawnGroup.MISC, MeteoritoEntity::new)
			.dimensions(EntityDimensions.fixed(2.0F, 2.0F)).trackRangeChunks(28).trackedUpdateRate(1).forceTrackedVelocityUpdates(true)
			.fireImmune().disableSaving().build());
	}

	/** Lo que solo hace falta en el servidor: el tiempo, los cráteres y el comando. */
	public static void iniciar() {
		ServerTickEvents.END_SERVER_TICK.register(Meteoritos::alTick);
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> alApagar());
		CommandRegistrationCallback.EVENT.register((d, reg, env) -> comandos(d));
	}

	public static boolean enMarcha() {
		return cielo;
	}

	/** El cielo rojo para todos. */
	public static void empezar(MinecraftServer server) {
		if (!cielo) {
			cielo = true;
			desde = tick;
			todos(server, new PenisS2C("meteoritos", 0));
		}
	}

	public static void empezarLluvia(MinecraftServer server) {
		empezar(server);
		lluvia = true;
		siguiente = tick + 60L;
	}

	public static void terminar(MinecraftServer server) {
		for (ServerWorld n : server.getWorlds()) {
			List<Entity> lista = new ArrayList<>();
			for (Entity e : n.iterateEntities()) {
				if (e instanceof MeteoritoEntity) {
					lista.add(e);
				}
			}
			for (Entity e : lista) {
				e.discard();
			}
		}
		lluvia = false;
		if (cielo) {
			cielo = false;
			todos(server, new PenisS2C("meteoritos", -1));
		}
		Crater.limpiar();
	}

	public static void alEntrar(ServerPlayerEntity p) {
		if (cielo) {
			ServerPlayNetworking.send(p, new PenisS2C("meteoritos", (int) Math.max(0L, (tick - desde) / 20L)));
		}
	}

	private static void alApagar() {
		cielo = false;
		lluvia = false;
		RECIENTES.clear();
		Crater.limpiar();
	}

	private static void todos(MinecraftServer server, PenisS2C p) {
		for (ServerPlayerEntity j : server.getPlayerManager().getPlayerList()) {
			ServerPlayNetworking.send(j, p);
		}
	}

	private static void alTick(MinecraftServer server) {
		tick++;
		Crater.avanzar();
		if (!lluvia || !cielo || tick < siguiente) {
			return;
		}
		List<ServerPlayerEntity> jugadores = new ArrayList<>();
		for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
			if (!p.isSpectator() && p.getWorld().getDimension().hasSkyLight()) {
				jugadores.add(p);
			}
		}
		if (jugadores.isEmpty()) {
			return;
		}
		ServerPlayerEntity p = jugadores.get(server.getOverworld().random.nextInt(jugadores.size()));
		Random r = p.getRandom();
		siguiente = tick + 200L + r.nextInt(240);
		ServerWorld nivel = p.getServerWorld();
		int alcance = Math.max(64, server.getPlayerManager().getSimulationDistance() * 16 - 20);
		RECIENTES.removeIf(q -> tick - (long) q[3] > 2400L);
		double[] bun = MomentoBunker.centro();
		for (int intento = 0; intento < 24; intento++) {
			double ang = r.nextDouble() * Math.PI * 2.0;
			double dist = 45.0 + r.nextDouble() * (alcance - 45.0);
			int x = (int) Math.floor(p.getX() + Math.cos(ang) * dist);
			int z = (int) Math.floor(p.getZ() + Math.sin(ang) * dist);
			if (!nivel.shouldTickEntity(new BlockPos(x, p.getBlockY(), z))) {
				continue;
			}
			boolean malo = bun != null && Math.hypot(bun[0] - x, bun[1] - z) < LEJOS_DEL_BUNKER || Bunkers.cercaDeBunker(nivel, x, z, ZONA_BUNKER);
			for (double[] q : RECIENTES) {
				double dx = q[0] - x, dz = q[2] - z;
				if (dx * dx + dz * dz < DISTANCIA_ENTRE_IMPACTOS_2) {
					malo = true;
					break;
				}
			}
			if (!malo) {
				int y = nivel.getTopY(Heightmap.Type.WORLD_SURFACE, x, z);
				MeteoritoEntity.lanzar(nivel, new Vec3d(x + 0.5, y, z + 0.5), r, p.getPos());
				RECIENTES.add(new double[] {x, y, z, tick});
				return;
			}
		}
		siguiente = tick + 40L;
	}

	private static void comandos(CommandDispatcher<ServerCommandSource> d) {
		d.register(CommandManager.literal("meteoritos").requires(s -> s.hasPermissionLevel(2))
			.then(CommandManager.literal("lluvia").executes(ctx -> {
				empezarLluvia(ctx.getSource().getServer());
				ctx.getSource().sendFeedback(() -> Text.literal("Lluvia de meteoritos: cae uno cada 10-22 s (/meteoritos detener para pararla)."), true);
				return 1;
			}))
			.then(CommandManager.literal("meteorito").executes(ctx -> {
				ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
				MeteoritoEntity.lanzar(p.getServerWorld(), MeteoritoEntity.dondeMira(p), p.getRandom(), p.getPos());
				ctx.getSource().sendFeedback(() -> Text.literal("Cae un meteorito donde miras."), false);
				return 1;
			}))
			.then(CommandManager.literal("detener").executes(ctx -> {
				terminar(ctx.getSource().getServer());
				ctx.getSource().sendFeedback(() -> Text.literal("Meteoritos detenidos."), true);
				return 1;
			})));
	}
}
