package fabisafio.bunker;

import fabisafio.cambios.Danos;
import fabisafio.cambios.Proteccion;
import fabisafio.momento.Destruccion;
import fabisafio.momento.MomentoPenis;
import fabisafio.red.PenisS2C;
import java.util.ArrayList;
import java.util.Locale;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Blocks;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.Heightmap;
import org.jetbrains.annotations.Nullable;

/**
 * La Bomba nuclear del Momento Peñis: al cerrarse el búnker pasa el bombardero, suelta la bomba a unos 110 bloques y todos ven la
 * cinemática desde afuera (inmunes). Al terminar, quien siga fuera del búnker muere y empieza la radiación: 60 s de Hambre y
 * Veneno fuera del búnker. Con /destruccion si deja un cráter.
 */
public final class BombaNuclear {
	/** Lo que dura la cinemática (como la del cliente), cuándo cae la bomba y lo que dura la radiación. */
	public static final int CINE_S = 21, IMPACTO_S = 7, RADIACION_S = 60;
	/** Desde que se cierra la puerta hasta que se acaba el momento. */
	public static final long TICKS_TOTAL = (CINE_S + RADIACION_S + 3) * 20L;
	private static final double DISTANCIA = 110.0;
	private static final int CRATER = 14;

	private static long tick;
	private static long inicio = -1L;
	@Nullable
	private static String dimension;
	private static double ix, iy, iz;
	private static int craterPaso = -1;

	private BombaNuclear() {
	}

	public static void registrar() {
		ServerTickEvents.END_SERVER_TICK.register(BombaNuclear::tick);
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> parar());
	}

	/** Se cierra la puerta: pasa el bombardero y empieza la cinemática. */
	static void lanzar(MinecraftServer server, Bunkers.Bunker b) {
		ServerWorld nivel = Bunkers.nivel(server, b);
		if (nivel == null) {
			return;
		}
		double ang = nivel.getRandom().nextDouble() * Math.PI * 2.0;
		ix = b.mx() + Math.cos(ang) * DISTANCIA;
		iz = b.mz() + Math.sin(ang) * DISTANCIA;
		nivel.getChunk(MathHelper.floor(ix) >> 4, MathHelper.floor(iz) >> 4);
		iy = nivel.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, MathHelper.floor(ix), MathHelper.floor(iz));
		dimension = b.dimension();
		inicio = tick;
		craterPaso = -1;
		MomentoPenis.inmunizar(CINE_S * 20 + 10);
		String datos = String.format(Locale.ROOT, "%.2f,%.2f,%.2f,%.2f,%.2f,%.2f", b.mx(), (double) (b.ey() + Bunkers.SY), b.mz(), ix, iy, iz);
		enviarCine(server, nivel, 0, datos);
	}

	/** La cinemática desde afuera para todos los de ese mundo: 0 bomba, 1 supernova, 2 agujeros. */
	public static void enviarCine(MinecraftServer server, ServerWorld nivel, int tipo, String datos) {
		PenisS2C p = new PenisS2C("cine_exterior", tipo, datos);
		for (ServerPlayerEntity j : server.getPlayerManager().getPlayerList()) {
			if (j.getServerWorld() == nivel) {
				ServerPlayNetworking.send(j, p);
			}
		}
	}

	public static void parar() {
		inicio = -1L;
		dimension = null;
		craterPaso = -1;
	}

	private static void tick(MinecraftServer server) {
		tick++;
		if (inicio < 0L || dimension == null) {
			return;
		}
		long t = tick - inicio;
		ServerWorld nivel = null;
		for (ServerWorld w : server.getWorlds()) {
			if (w.getRegistryKey().getValue().toString().equals(dimension)) {
				nivel = w;
			}
		}
		if (nivel == null) {
			parar();
			return;
		}
		if (t == IMPACTO_S * 20L && Destruccion.romper()) {
			craterPaso = 0;
		}
		if (craterPaso >= 0 && craterPaso <= CRATER) {
			crater(nivel, craterPaso++);
		}
		long muerte = CINE_S * 20L + 12L;
		if (t == muerte) {
			for (ServerPlayerEntity p : jugadores(server, nivel)) {
				if (!MomentoBunker.dentro(p)) {
					p.timeUntilRegen = 0;
					p.damage(Danos.letal(p, "bomba", " fue alcanzado por la Bomba nuclear de Peñis"), Float.MAX_VALUE);
				}
			}
		}
		if (t > muerte && t <= muerte + RADIACION_S * 20L && (t - muerte) % 40L == 0L) {
			for (ServerPlayerEntity p : jugadores(server, nivel)) {
				if (!MomentoBunker.dentro(p)) {
					p.addStatusEffect(new StatusEffectInstance(StatusEffects.HUNGER, 60, 1, false, true, true));
					p.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 60, 0, false, true, true));
					ServerPlayNetworking.send(p, new PenisS2C("geiger", 40));
				}
			}
		}
		if (t > muerte + RADIACION_S * 20L) {
			parar();
		}
	}

	private static java.util.List<ServerPlayerEntity> jugadores(MinecraftServer server, ServerWorld nivel) {
		java.util.List<ServerPlayerEntity> l = new ArrayList<>();
		for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
			if (p.getServerWorld() == nivel && p.isAlive() && !p.isCreative() && !p.isSpectator()) {
				l.add(p);
			}
		}
		return l;
	}

	/** El cráter, un anillo por tick de dentro hacia fuera (sin tocar el búnker ni las zonas protegidas). */
	private static void crater(ServerWorld nivel, int r) {
		int cx = MathHelper.floor(ix), cy = MathHelper.floor(iy), cz = MathHelper.floor(iz);
		for (int dx = -r; dx <= r; dx++) {
			for (int dz = -r; dz <= r; dz++) {
				double d = Math.sqrt(dx * dx + dz * dz);
				if (d > r || d <= r - 1) {
					continue;
				}
				int hondo = (int) Math.round(Math.sqrt(Math.max(0.0, CRATER * CRATER - d * d)) * 0.55);
				for (int dy = 12; dy >= -hondo; dy--) {
					BlockPos p = new BlockPos(cx + dx, cy + dy, cz + dz);
					if (nivel.isAir(p) || Proteccion.protegido(nivel, p) || Bunkers.protegido(nivel, p, nivel.getBlockState(p))
						|| nivel.getBlockState(p).getHardness(nivel, p) < 0.0F) {
						continue;
					}
					nivel.setBlockState(p, Blocks.AIR.getDefaultState(), 2);
				}
			}
		}
	}
}
