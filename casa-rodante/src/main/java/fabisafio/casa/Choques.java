package fabisafio.casa;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.World;

/**
 * La casa rodante es más larga que su caja de entidad: aquí se arma su cuerpo sólido (para caminar en el techo y
 * chocar con los costados), se lleva a quien está parado en el techo y se sube por la escalera de atrás.
 */
public final class Choques {
	private static final Set<CasaRodanteEntity> SERVIDOR = Collections.newSetFromMap(new WeakHashMap<>());
	private static final Set<CasaRodanteEntity> CLIENTE = Collections.newSetFromMap(new WeakHashMap<>());
	/** Mitad del ancho de cada trozo del cuerpo y centros de los trozos a lo largo (z de la casa). */
	private static final double MITAD = 1.15;
	private static final double[] CENTROS = new double[11];

	static {
		for (int i = 0; i < CENTROS.length; i++) {
			CENTROS[i] = -3.65 + i * 0.75;
		}
	}

	private Choques() {
	}

	private static Set<CasaRodanteEntity> de(boolean cliente) {
		return cliente ? CLIENTE : SERVIDOR;
	}

	static void anotar(CasaRodanteEntity c) {
		de(c.getWorld().isClient).add(c);
	}

	private static List<CasaRodanteEntity> vivas(World w) {
		Set<CasaRodanteEntity> s = de(w.isClient);
		List<CasaRodanteEntity> l = new ArrayList<>(s.size());
		s.removeIf(Entity::isRemoved);
		for (CasaRodanteEntity c : s) {
			if (c.getWorld() == w) {
				l.add(c);
			}
		}
		return l;
	}

	/** La casa con este interior que está cargada en el servidor, o null. */
	static CasaRodanteEntity buscar(MinecraftServer server, UUID casa) {
		SERVIDOR.removeIf(Entity::isRemoved);
		for (CasaRodanteEntity c : SERVIDOR) {
			if (casa.equals(c.casa()) && c.getServer() == server) {
				return c;
			}
		}
		return null;
	}

	/** Trozos sólidos de la casa en el mundo (cuadrados a lo largo del eje, hasta el techo). */
	private static void trozos(CasaRodanteEntity c, List<Box> salida) {
		for (int i = 0; i < CENTROS.length; i++) {
			double alto = i == CENTROS.length - 1 ? 2.3 : CasaRodanteEntity.TECHO;
			Vec3d m = c.aMundo(0, 0, CENTROS[i]);
			salida.add(new Box(m.x - MITAD, m.y, m.z - MITAD, m.x + MITAD, m.y + alto, m.z + MITAD));
		}
	}

	/** Lo llama el mixin de choques: añade los trozos de las casas cercanas a la lista de colisiones. */
	public static List<VoxelShape> sumar(Entity quien, Box zona, World w, List<VoxelShape> lista) {
		if (w == null || quien instanceof CasaRodanteEntity) {
			return lista;
		}
		Set<CasaRodanteEntity> s = de(w.isClient);
		if (s.isEmpty()) {
			return lista;
		}
		List<VoxelShape> r = null;
		List<Box> tmp = new ArrayList<>(CENTROS.length);
		for (CasaRodanteEntity c : s) {
			if (c.isRemoved() || c.getWorld() != w || (quien != null && quien.getRootVehicle() == c)) {
				continue;
			}
			if (Math.abs(c.getX() - zona.getCenter().x) > 9 || Math.abs(c.getZ() - zona.getCenter().z) > 9
				|| zona.maxY < c.getY() - 0.5 || zona.minY > c.getY() + 4) {
				continue;
			}
			tmp.clear();
			trozos(c, tmp);
			for (Box b : tmp) {
				if (b.intersects(zona)) {
					if (r == null) {
						r = new ArrayList<>(lista);
					}
					r.add(VoxelShapes.cuboid(b));
				}
			}
		}
		return r != null ? r : lista;
	}

	/** ¿Está cerca de una casa (para que el servidor no lo tome por volando)? */
	public static boolean cerca(Entity e) {
		for (CasaRodanteEntity c : vivas(e.getWorld())) {
			if (Math.abs(c.getX() - e.getX()) < 8 && Math.abs(c.getZ() - e.getZ()) < 8
				&& e.getY() > c.getY() - 1.0 && e.getY() < c.getY() + CasaRodanteEntity.TECHO + 2.0) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Cada tick (en el cliente, para el jugador propio): si está parado en el techo, la casa lo lleva consigo;
	 * si está en la escalera de atrás y avanza o salta, sube.
	 */
	public static void tickJugador(PlayerEntity p, boolean adelante, boolean salto) {
		if (p.hasVehicle() || p.isSpectator()) {
			return;
		}
		for (CasaRodanteEntity c : vivas(p.getWorld())) {
			Vec3d l = c.aLocal(p.getX(), p.getY(), p.getZ());
			if (Math.abs(l.x) > 3 || Math.abs(l.z) > 7) {
				continue;
			}
			if (Math.abs(l.y - CasaRodanteEntity.TECHO) < 0.3 && Math.abs(l.x) < 1.35 && l.z > -4.9 && l.z < 3.4) {
				float dYaw = MathHelper.wrapDegrees(c.getYaw() - c.prevYaw);
				Vec3d rel = new Vec3d(p.getX() - c.prevX, 0, p.getZ() - c.prevZ).rotateY(-dYaw * (float) (Math.PI / 180.0));
				p.setPosition(c.getX() + rel.x, p.getY() + (c.getY() - c.prevY), c.getZ() + rel.z);
				p.setYaw(p.getYaw() + dYaw);
				return;
			}
			if ((adelante || salto) && l.z < -4.7 && l.z > -5.5 && l.x > 0.25 && l.x < 1.25
				&& l.y > -0.3 && l.y < CasaRodanteEntity.TECHO + 0.2) {
				Vec3d v = p.getVelocity();
				p.setVelocity(v.x, 0.22, v.z);
				p.fallDistance = 0;
				return;
			}
		}
	}
}
