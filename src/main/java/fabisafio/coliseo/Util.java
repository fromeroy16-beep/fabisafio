package fabisafio.coliseo;

import fabisafio.red.SacudidaS2C;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Cosas pequeñas que usan todos los jefes. */
final class Util {
	private Util() {
	}

	static List<ServerPlayerEntity> jugadores(ServerWorld w, Vec3d c, double r) {
		double r2 = r * r;
		return w.getPlayers(p -> p.isAlive() && !p.isSpectator() && p.squaredDistanceTo(c) <= r2);
	}

	/** Los que de verdad pelean (sin creativo ni espectador): cuentan para la vida del jefe y son sus objetivos. */
	static List<ServerPlayerEntity> luchadores(ServerWorld w, Vec3d c, double r) {
		double r2 = r * r;
		return w.getPlayers(p -> p.isAlive() && !p.isSpectator() && !p.isCreative() && p.squaredDistanceTo(c) <= r2);
	}

	static ServerPlayerEntity masCercano(ServerWorld w, Vec3d c, double r) {
		ServerPlayerEntity mejor = null;
		double dm = Double.MAX_VALUE;
		for (ServerPlayerEntity p : luchadores(w, c, r)) {
			double d = p.squaredDistanceTo(c);
			if (d < dm) {
				dm = d;
				mejor = p;
			}
		}
		return mejor;
	}

	static void sonido(ServerWorld w, Vec3d p, SoundEvent s, float vol, float tono) {
		w.playSound(null, p.x, p.y, p.z, s, SoundCategory.HOSTILE, vol, tono);
	}

	static void sonido(ServerWorld w, Vec3d p, RegistryEntry<SoundEvent> s, float vol, float tono) {
		w.playSound(null, p.x, p.y, p.z, s.value(), SoundCategory.HOSTILE, vol, tono);
	}

	static void anillo(ServerWorld w, Vec3d c, double r, ParticleEffect e, int n) {
		for (int i = 0; i < n; i++) {
			double a = i * Math.PI * 2.0 / n;
			w.spawnParticles(e, c.x + Math.cos(a) * r, c.y + 0.15, c.z + Math.sin(a) * r, 1, 0.0, 0.0, 0.0, 0.0);
		}
	}

	/** Gira el cuerpo y la cabeza poco a poco hacia donde mira (dx, dz), como mucho "paso" grados por tick. */
	static void girar(MobEntity m, double dx, double dz, float paso) {
		float objetivo = (float) Math.toDegrees(Math.atan2(-dx, dz));
		float y = m.getYaw();
		float n = y + MathHelper.clamp(MathHelper.wrapDegrees(objetivo - y), -paso, paso);
		m.setYaw(n);
		m.setBodyYaw(n);
		m.setHeadYaw(n);
	}

	/** Si "o" está delante de "origen" (mirando hacia yawGrados), a menos de "alcance" y dentro del ángulo. */
	static boolean enCono(Entity origen, float yawGrados, Entity o, double alcance, double mitadAngulo) {
		double dx = o.getX() - origen.getX();
		double dz = o.getZ() - origen.getZ();
		if (Math.hypot(dx, dz) > alcance || Math.abs(o.getY() - origen.getY()) > origen.getHeight() * 0.6 + 2.0) {
			return false;
		}
		double ang = Math.toDegrees(Math.atan2(-dx, dz));
		return Math.abs(MathHelper.wrapDegrees(ang - yawGrados)) <= mitadAngulo;
	}

	static void golpear(ServerWorld w, LivingEntity atacante, LivingEntity v, float dano, double empuje, double arriba) {
		v.damage(w.getDamageSources().mobAttack(atacante), dano);
		empujar(atacante, v, empuje, arriba);
	}

	static void empujar(Entity desde, LivingEntity v, double empuje, double arriba) {
		double dx = v.getX() - desde.getX();
		double dz = v.getZ() - desde.getZ();
		double d = Math.max(0.1, Math.hypot(dx, dz));
		v.addVelocity(dx / d * empuje, arriba, dz / d * empuje);
		v.velocityModified = true;
	}

	static void sacudida(ServerWorld w, Vec3d c, float grados, double radio) {
		for (ServerPlayerEntity p : jugadores(w, c, radio)) {
			double f = 1.0 - Math.sqrt(p.squaredDistanceTo(c)) / radio;
			ServerPlayNetworking.send(p, new SacudidaS2C((float) (grados * Math.max(0.15, f))));
		}
	}

	static void mensaje(ServerWorld w, Vec3d c, double r, Text t) {
		for (ServerPlayerEntity p : jugadores(w, c, r)) {
			p.sendMessage(t, false);
		}
	}

	/** El suelo donde cabe un mob de pie cerca de (x, z), buscando desde yRef; null si no hay. */
	static Vec3d suelo(ServerWorld w, double x, double yRef, double z) {
		int bx = MathHelper.floor(x);
		int bz = MathHelper.floor(z);
		BlockPos.Mutable p = new BlockPos.Mutable();
		for (int y = (int) yRef + 3; y >= (int) yRef - 4; y--) {
			p.set(bx, y, bz);
			BlockState aqui = w.getBlockState(p);
			BlockState arriba = w.getBlockState(p.up());
			BlockState abajo = w.getBlockState(p.down());
			if (aqui.getCollisionShape(w, p).isEmpty() && arriba.getCollisionShape(w, p.up()).isEmpty() && !abajo.getCollisionShape(w, p.down()).isEmpty()) {
				return new Vec3d(bx + 0.5, y, bz + 0.5);
			}
		}
		return null;
	}
}
