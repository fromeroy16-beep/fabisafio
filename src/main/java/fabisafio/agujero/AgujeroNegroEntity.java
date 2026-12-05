package fabisafio.agujero;

import fabisafio.cambios.Danos;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Un agujero negro (misma lógica que el prototipo): jala a todo jugador a menos de 100 bloques, más fuerte cuanto más cerca, y a
 * quien queda dentro de su radio lo golpea cada segundo. No rompe bloques ni daña mobs. El dibujo lo hace el cliente.
 */
public class AgujeroNegroEntity extends Entity {
	public static final float RADIO_DEFECTO = 15.0F;
	public static final float RADIO_MIN = 1.0F;
	public static final float RADIO_MAX = 64.0F;
	/** Hasta dónde se siente la atracción (bloques). */
	private static final double ALCANCE = 100.0;
	/** Lo rápido que puede llegar a tirar (bloques por tick). */
	private static final double VELOCIDAD_MAX = 1.4;
	/** Daño de cada golpe dentro del agujero (2,5 corazones) y cada cuántos segundos. */
	private static final float DANO = 5.0F;
	private static final int INTERVALO_S = 1;
	private static final TrackedData<Float> RADIO = DataTracker.registerData(AgujeroNegroEntity.class, TrackedDataHandlerRegistry.FLOAT);

	public AgujeroNegroEntity(EntityType<?> tipo, World nivel) {
		super(tipo, nivel);
		this.noClip = true;
		this.setNoGravity(true);
	}

	@Override
	protected void initDataTracker(DataTracker.Builder builder) {
		builder.add(RADIO, RADIO_DEFECTO);
	}

	public double radio() {
		return this.dataTracker.get(RADIO);
	}

	public void fijarRadio(float r) {
		this.dataTracker.set(RADIO, MathHelper.clamp(r, RADIO_MIN, RADIO_MAX));
	}

	private double dentro() {
		return this.radio() + 1.5;
	}

	@Override
	public void tick() {
		super.tick();
		this.setVelocity(Vec3d.ZERO);
		if (this.getWorld() instanceof ServerWorld mundo) {
			if (!Agujeros.vivo(this.getUuid())) {
				this.discard();
				return;
			}
			for (ServerPlayerEntity j : mundo.getPlayers()) {
				if (!j.isSpectator() && !j.isCreative() && j.isAlive()) {
					atraer(j);
				}
			}
		}
	}

	private void atraer(ServerPlayerEntity j) {
		Vec3d hacia = this.getPos().subtract(j.getPos().add(0.0, j.getHeight() * 0.5, 0.0));
		double d = hacia.length();
		if (d > ALCANCE || d < 0.001) {
			return;
		}
		Vec3d dir = hacia.multiply(1.0 / d);
		Vec3d v = j.getVelocity();
		if (d < dentro()) {
			v = v.multiply(0.6).add(dir.multiply(0.08));
			if (this.age % (20 * INTERVALO_S) == 0) {
				j.timeUntilRegen = 0;
				j.damage(Danos.letal(j, "agujero", " fue absorbido por un Agujero Negro de Peñis"), DANO);
			}
		} else {
			double k = 1.0 - d / ALCANCE;
			v = v.add(dir.multiply(0.03 + 0.17 * Math.pow(k, 1.3)));
		}
		if (v.length() > VELOCIDAD_MAX) {
			v = v.normalize().multiply(VELOCIDAD_MAX);
		}
		j.setVelocity(v);
		j.velocityModified = true;
		j.fallDistance = 0.0F;
	}

	@Override
	public boolean canHit() {
		return false;
	}

	@Override
	public boolean isCollidable() {
		return false;
	}

	@Override
	public boolean damage(DamageSource fuente, float cantidad) {
		return false;
	}

	@Override
	public boolean shouldRender(double distancia) {
		return true;
	}

	@Override
	protected void readCustomDataFromNbt(NbtCompound tag) {
		if (tag.contains("Radio")) {
			this.fijarRadio(tag.getFloat("Radio"));
		}
	}

	@Override
	protected void writeCustomDataToNbt(NbtCompound tag) {
		tag.putFloat("Radio", (float) this.radio());
	}
}
