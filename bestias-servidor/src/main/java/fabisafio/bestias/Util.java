package fabisafio.bestias;

import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Ayudas comunes: soltar cosas, jugadores cerca y si un bloque está protegido por el Fabisafío principal. */
public final class Util {
	private static Method proteccion;
	private static boolean buscado;

	private Util() {
	}

	public static void soltar(LivingEntity e, Item it, int min, int max) {
		int n = min + (max > min ? e.getRandom().nextInt(max - min + 1) : 0);
		if (n > 0) {
			e.dropStack(new ItemStack(it, n));
		}
	}

	public static void talVez(LivingEntity e, Item it, float prob) {
		if (e.getRandom().nextFloat() < prob) {
			e.dropStack(new ItemStack(it));
		}
	}

	/** Jugadores en survival/aventura a menos de r bloques. */
	public static List<PlayerEntity> jugadores(Entity e, double r) {
		return e.getWorld().getEntitiesByClass(PlayerEntity.class, e.getBoundingBox().expand(r),
			p -> p.isAlive() && !p.isSpectator() && !p.isCreative() && p.squaredDistanceTo(e) <= r * r);
	}

	/** Zonas protegidas y montaña del Fabisafío principal (si no está, nada está protegido). */
	public static boolean protegido(World w, BlockPos p) {
		if (!buscado) {
			buscado = true;
			try {
				proteccion = Class.forName("fabisafio.cambios.Proteccion", true, Util.class.getClassLoader()).getMethod("protegido", World.class, BlockPos.class);
			} catch (Throwable t) {
				proteccion = null;
			}
		}
		try {
			return proteccion != null && Boolean.TRUE.equals(proteccion.invoke(null, w, p));
		} catch (Throwable t) {
			return false;
		}
	}

	public static boolean esJugador(Entity e) {
		return e instanceof ServerPlayerEntity;
	}

	/** Lo que suelta: no se suelta nada encima de lo que ya tenga el mob. */
	public static void sinNada(ItemEntity e) {
	}
}
