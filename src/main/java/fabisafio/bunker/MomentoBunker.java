package fabisafio.bunker;

import fabisafio.cambios.Danos;
import fabisafio.momento.MomentoPenis;
import java.util.ArrayList;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * Los momentos del búnker: se abre la puerta, corre el contador, se cierra y quien siga fuera recibe daño cada segundo.
 * Al terminar la puerta se queda abierta un rato y luego se cierra sacando a quien siga dentro. Tiempos y daños del prototipo.
 */
public final class MomentoBunker {
	/** Daño de cada golpe fuera del búnker (1 corazón = 2) y cada cuántos segundos. */
	private static final float DANO = 2.0F;
	private static final int INTERVALO_S = 1;
	/** Los rayos del Rayo mortal: probabilidad por golpe y dispersión. */
	private static final int RAYO_PROB = 35;
	private static final int RAYO_RADIO = 16;
	/** Cuánto sigue abierta la puerta al terminar el momento, antes de cerrarse sola. */
	private static final int FINAL_ABIERTO_S = 60;

	public static final String RAYO = "bunker_rayo";
	public static final String AGUJEROS = "bunker_agujeros";
	public static final String METEORITOS = "bunker_meteoritos";
	public static final String SUPERNOVA = "bunker_supernova";
	public static final String BOMBA = "bunker_bomba";
	/** La cinemática de la supernova empieza unos segundos antes de que explote. */
	private static boolean cineSupernova;

	@Nullable
	private static Bunkers.Bunker bunker;
	private static int puerta = -1;
	@Nullable
	private static String activo;
	private static long cierra = -1L;
	private static boolean cerrada;
	@Nullable
	private static Bunkers.Bunker bunkerFinal;
	private static int puertaFinal = -1;
	private static long cierreFinal = -1L;
	/** Lo que se le pidió a la puerta (true = abierta) mientras el chunk no esté listo. */
	@Nullable
	private static Boolean puertaPedida;
	private static long tick;

	private MomentoBunker() {
	}

	public static void registrar() {
		ServerTickEvents.END_SERVER_TICK.register(MomentoBunker::tick);
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> alApagar());
	}

	/** Elige (o construye) el búnker del momento y devuelve sus coordenadas para el anuncio. */
	public static String preparar(ServerPlayerEntity admin) {
		if (bunker == null || activo == null) {
			bunker = Bunkers.elegirOConstruir(admin);
			puerta = admin.getRandom().nextInt(Bunkers.PUERTAS.length);
		}
		if (bunker == null) {
			admin.sendMessage(Text.literal("No se pudo preparar el búnker."));
			return "?";
		}
		return "X: " + (int) Math.floor(bunker.mx()) + " // Z: " + (int) Math.floor(bunker.mz());
	}

	/** El centro del búnker del momento, para señalarlo. */
	@Nullable
	public static double[] centro() {
		return bunker == null ? null : new double[] {bunker.mx(), bunker.mz()};
	}

	public static void empezar(MinecraftServer server, String id, int segundos) {
		if (bunker == null) {
			return;
		}
		// la marca de destino en el búnker: "Búnker · 200 m" en la pantalla de todos
		fabisafio.marca.Marca.ponerBunker(server, bunker.mx(), bunker.mz());
		activo = id;
		cierreFinal = -1L;
		cierra = tick + Math.max(1, segundos) * 20L;
		cerrada = false;
		ponerPuerta(server, true);
		if (METEORITOS.equals(id)) {
			fabisafio.meteoritos.Meteoritos.empezar(server);
		} else if (SUPERNOVA.equals(id)) {
			fabisafio.supernova.Supernova.empezarMomento(server, bunker, segundos);
		} else if (AGUJEROS.equals(id)) {
			fabisafio.agujero.Agujeros.empezarMomento(server, bunker);
			cineAgujeros(server);
		}
		cineSupernova = false;
	}

	/** Cinemática de los agujeros: el centro del búnker y los dos primeros agujeros. */
	private static void cineAgujeros(MinecraftServer server) {
		ServerWorld nivel = Bunkers.nivel(server, bunker);
		java.util.List<fabisafio.agujero.AgujeroNet.Agujero> l = fabisafio.agujero.Agujeros.existentes();
		if (nivel == null || l.isEmpty()) {
			return;
		}
		fabisafio.agujero.AgujeroNet.Agujero a = l.get(0), b = l.size() > 1 ? l.get(1) : l.get(0);
		MomentoPenis.inmunizar(10 * 20 + 10);
		BombaNuclear.enviarCine(server, nivel, 2, String.format(java.util.Locale.ROOT, "%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f",
			bunker.mx(), (double) (bunker.ey() + Bunkers.SY), bunker.mz(), a.pos().x, a.pos().y, a.pos().z, b.pos().x, b.pos().y, b.pos().z, (double) a.radio()));
	}

	/** El momento se acabó (o lo pararon): la puerta se abre y queda abierta un rato. */
	public static void terminar(MinecraftServer server, String id) {
		if (!id.equals(activo)) {
			return;
		}
		fabisafio.marca.Marca.quitarBunker(server);
		ponerPuerta(server, true);
		if (METEORITOS.equals(id)) {
			fabisafio.meteoritos.Meteoritos.terminar(server);
		} else if (SUPERNOVA.equals(id)) {
			fabisafio.supernova.Supernova.terminarMomento(server);
		} else if (AGUJEROS.equals(id)) {
			fabisafio.agujero.Agujeros.terminarMomento(server);
		} else if (BOMBA.equals(id)) {
			BombaNuclear.parar();
		}
		bunkerFinal = bunker;
		puertaFinal = puerta;
		cierreFinal = tick + FINAL_ABIERTO_S * 20L;
		activo = null;
		cerrada = false;
		cierra = -1L;
		bunker = null;
		puerta = -1;
	}

	private static void ponerPuerta(MinecraftServer server, boolean abierta) {
		puertaPedida = abierta;
		intentarPuerta(server, activo != null ? bunker : bunkerFinal, activo != null ? puerta : puertaFinal);
	}

	private static void intentarPuerta(MinecraftServer server, @Nullable Bunkers.Bunker b, int i) {
		if (puertaPedida == null || b == null || i < 0) {
			return;
		}
		ServerWorld nivel = Bunkers.nivel(server, b);
		if (nivel != null && PuertaBunkerBloque.ponerPuerta(nivel, Bunkers.puerta(b, i), puertaPedida)) {
			puertaPedida = null;
		}
	}

	private static void tick(MinecraftServer server) {
		tick++;
		if (puertaPedida != null) {
			intentarPuerta(server, activo != null ? bunker : bunkerFinal, activo != null ? puerta : puertaFinal);
		}
		if (activo == null) {
			despues(server);
			return;
		}
		if (SUPERNOVA.equals(activo) && !cineSupernova && tick >= cierra - 112L) {
			cineSupernova = true;
			ServerWorld nivel = Bunkers.nivel(server, bunker);
			net.minecraft.util.math.Vec3d e = fabisafio.supernova.Supernova.posEstrella(server);
			if (nivel != null && e != null) {
				MomentoPenis.inmunizar(10 * 20 + 10);
				BombaNuclear.enviarCine(server, nivel, 1, String.format(java.util.Locale.ROOT, "%.2f,%.2f,%.2f,%.2f,%.2f,%.2f",
					bunker.mx(), (double) (bunker.ey() + Bunkers.SY), bunker.mz(), e.x, e.y, e.z));
			}
		}
		if (!cerrada && tick >= cierra) {
			cerrada = true;
			ponerPuerta(server, false);
			if (BOMBA.equals(activo)) {
				BombaNuclear.lanzar(server, bunker);
			}
		}
		if (AGUJEROS.equals(activo) && tick % (fabisafio.agujero.Agujeros.REPONER_S * 20L) == 0L) {
			fabisafio.agujero.Agujeros.reponer(server, bunker);
		}
		if (cerrada && !BOMBA.equals(activo) && tick % (INTERVALO_S * 20L) == 0L) {
			for (ServerPlayerEntity p : new ArrayList<>(server.getPlayerManager().getPlayerList())) {
				if (p.isAlive() && !p.isCreative() && !p.isSpectator() && !dentro(p)) {
					golpear(p);
				}
			}
		}
	}

	private static void golpear(ServerPlayerEntity p) {
		p.timeUntilRegen = 0;
		switch (activo) {
			case RAYO -> {
				p.damage(Danos.letal(p, "rayo", " murió por el Rayo mortal de Peñis"), DANO);
				if (p.getRandom().nextInt(100) < RAYO_PROB) {
					rayo(p);
				}
			}
			case METEORITOS -> p.damage(Danos.letal(p, "meteoritos", " murió por la Lluvia de Meteoritos de Peñis"), DANO);
			case SUPERNOVA -> p.damage(Danos.letal(p, "supernova", " fue consumido por la Supernova de Peñis"), DANO);
			default -> p.damage(Danos.letal(p, "agujero", " fue absorbido por los Agujeros Negros de Peñis"), DANO);
		}
	}

	private static boolean dentro(ServerPlayerEntity p) {
		return dentro((net.minecraft.entity.LivingEntity) p);
	}

	/** Si está dentro del búnker (el aire de dentro): la supernova y compañía no le hacen nada. */
	public static boolean dentro(net.minecraft.entity.LivingEntity e) {
		return e.getWorld() instanceof ServerWorld nivel && (Bunkers.interiorDe(nivel, e.getBlockPos()) != null
			|| Bunkers.interiorDe(nivel, BlockPos.ofFloored(e.getEyePos())) != null);
	}

	/** Rayo solo de adorno (sin fuego ni daño de rayo) cerca de quien está fuera. */
	private static void rayo(ServerPlayerEntity p) {
		ServerWorld nivel = p.getServerWorld();
		LightningEntity r = EntityType.LIGHTNING_BOLT.create(nivel);
		if (r == null) {
			return;
		}
		double x = p.getX() + (p.getRandom().nextDouble() - 0.5) * 2.0 * RAYO_RADIO;
		double z = p.getZ() + (p.getRandom().nextDouble() - 0.5) * 2.0 * RAYO_RADIO;
		int y = nivel.getTopY(Heightmap.Type.WORLD_SURFACE, (int) Math.floor(x), (int) Math.floor(z));
		r.refreshPositionAfterTeleport(x, y, z);
		r.setCosmetic(true);
		nivel.spawnEntity(r);
	}

	/** Con el momento ya acabado: la puerta se cierra sola pasado un rato y se saca a quien siga dentro. */
	private static void despues(MinecraftServer server) {
		if (cierreFinal >= 0L) {
			if (tick < cierreFinal) {
				return;
			}
			cierreFinal = -1L;
			puertaPedida = false;
			intentarPuerta(server, bunkerFinal, puertaFinal);
		}
		if (tick % 40L == 0L) {
			for (ServerPlayerEntity p : new ArrayList<>(server.getPlayerManager().getPlayerList())) {
				if (p.isAlive() && !p.isCreative() && !p.isSpectator()) {
					Bunkers.Bunker b = Bunkers.interiorDe(p.getServerWorld(), p.getBlockPos());
					if (b != null) {
						Bunkers.sacar(p, b);
					}
				}
			}
		}
	}

	/** Si alguien usa ese búnker ahora (un momento o su cierre final): no se puede demoler. */
	public static boolean usa(@Nullable Bunkers.Bunker b) {
		if (b == null) {
			return false;
		}
		return bunker != null && bunker.clave().equals(b.clave())
			|| bunkerFinal != null && cierreFinal >= 0L && bunkerFinal.clave().equals(b.clave());
	}

	/** Si esa puerta la maneja el momento (el contador la quiere abierta, o la deja abierta al final): nadie la toca. */
	public static boolean gestionaPuerta(World nivel, BlockPos origen) {
		Bunkers.Bunker b = null;
		int i = -1;
		if (activo != null && !cerrada) {
			b = bunker;
			i = puerta;
		} else if (activo == null && cierreFinal >= 0L) {
			b = bunkerFinal;
			i = puertaFinal;
		}
		return b != null && i >= 0 && nivel.getRegistryKey().getValue().toString().equals(b.dimension()) && Bunkers.puerta(b, i).equals(origen);
	}

	private static void alApagar() {
		bunkerFinal = null;
		puertaFinal = -1;
		cierreFinal = -1L;
		puertaPedida = null;
		bunker = null;
		puerta = -1;
		activo = null;
		cerrada = false;
	}
}
