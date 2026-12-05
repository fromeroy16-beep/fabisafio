package fabisafio.meteoritos;

import fabisafio.cambios.Danos;
import fabisafio.red.PenisS2C;
import java.util.Locale;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.AbstractFireBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

/**
 * Un meteorito: cae en línea recta desde unos 350 bloques de altura (sin tocar nada hasta chocar), y al chocar abre un
 * cráter, empuja y quema a lo que tenga cerca y daña la armadura. Los números son los del prototipo.
 */
public class MeteoritoEntity extends Entity {
	private static final double VELOCIDAD = 2.6;
	/** Segundos máximos cayendo antes de desaparecer. */
	private static final int VIDA_S = 30;
	/** Radio de daño (bloques, × raíz del tamaño), daño máximo en corazones, desgaste de armadura. */
	private static final int RADIO_DANO = 22;
	private static final float DANO = 12.0F;
	private static final float ARMADURA = 0.35F;
	/** Radio y profundidad del cráter de un meteorito normal. */
	private static final int HUECO = 28;
	private static final int HONDO = 7;
	private static final TrackedData<Float> TAMANO = DataTracker.registerData(MeteoritoEntity.class, TrackedDataHandlerRegistry.FLOAT);
	private int edad;

	public MeteoritoEntity(EntityType<? extends MeteoritoEntity> tipo, World nivel) {
		super(tipo, nivel);
		this.noClip = true;
	}

	/** El punto al que mira el jugador (hasta 160 bloques). */
	public static Vec3d dondeMira(PlayerEntity jugador) {
		Vec3d ojos = jugador.getEyePos();
		Vec3d fin = ojos.add(jugador.getRotationVec(1.0F).multiply(160.0));
		BlockHitResult hit = jugador.getWorld().raycast(new RaycastContext(ojos, fin, RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, jugador));
		return hit.getType() == HitResult.Type.MISS ? fin : hit.getPos();
	}

	private static float tamanoAlAzar(Random r) {
		float x = r.nextFloat();
		return x < 0.3F ? 0.8F + r.nextFloat() * 0.2F : (x < 0.85F ? 1.0F + r.nextFloat() * 0.3F : 1.5F + r.nextFloat() * 0.4F);
	}

	/** Lo lanza desde el cielo, a un lado del jugador (o al azar si no hay quien), hacia el objetivo. */
	public static MeteoritoEntity lanzar(ServerWorld nivel, Vec3d objetivo, Random r, Vec3d cerca) {
		MeteoritoEntity m = new MeteoritoEntity(Meteoritos.METEORITO, nivel);
		Vec3d base = cerca != null ? cerca : objetivo;
		double az;
		if (cerca != null) {
			double haciaObj = Math.atan2(objetivo.z - cerca.z, objetivo.x - cerca.x);
			az = haciaObj + Math.PI + (r.nextDouble() - 0.5) * Math.toRadians(70.0);
		} else {
			az = r.nextDouble() * Math.PI * 2.0;
		}
		int zona = Math.min(nivel.getServer().getPlayerManager().getViewDistance(), nivel.getServer().getPlayerManager().getSimulationDistance());
		double maxLado = Math.max(56.0, Math.min(420.0, zona * 16.0 - 28.0));
		double lado = maxLado * (0.8 + r.nextDouble() * 0.2);
		double alto = objetivo.y + 345.0 + r.nextDouble() * 10.0;
		lado = Math.min(lado, alto / Math.tan(Math.toRadians(37.0 + r.nextDouble() * 6.0)));
		Vec3d desde = new Vec3d(base.x + Math.cos(az) * lado, alto, base.z + Math.sin(az) * lado);
		m.refreshPositionAndAngles(desde.x, desde.y, desde.z, 0.0F, 0.0F);
		m.setVelocity(objetivo.subtract(desde).normalize().multiply(VELOCIDAD));
		m.dataTracker.set(TAMANO, tamanoAlAzar(r));
		nivel.spawnEntity(m);
		return m;
	}

	@Override
	protected void initDataTracker(DataTracker.Builder builder) {
		builder.add(TAMANO, 1.0F);
	}

	@Override
	protected void readCustomDataFromNbt(NbtCompound t) {
	}

	@Override
	protected void writeCustomDataToNbt(NbtCompound t) {
	}

	@Override
	public boolean shouldRender(double d) {
		return true;
	}

	@Override
	public boolean isOnFire() {
		return false;
	}

	@Override
	public boolean isPushedByFluids() {
		return false;
	}

	@Override
	public void addVelocity(double x, double y, double z) {
	}

	public float tamano() {
		return this.dataTracker.get(TAMANO);
	}

	@Override
	public void tick() {
		super.tick();
		this.edad++;
		Vec3d v = this.getVelocity();
		Vec3d p = this.getPos();
		Vec3d sig = p.add(v);
		World nivel = this.getWorld();
		if (!nivel.isClient) {
			if (this.edad > Math.max(VIDA_S * 20, 1200) || p.y < nivel.getBottomY() - 16) {
				this.discard();
				return;
			}
			BlockHitResult hit = nivel.raycast(new RaycastContext(p, sig, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, this));
			Vec3d donde = hit.getType() == HitResult.Type.MISS ? null : hit.getPos();
			if (donde == null) {
				Box caja = this.getBoundingBox().stretch(v).expand(0.6);
				for (Entity e : nivel.getOtherEntities(this, caja, ex -> ex instanceof LivingEntity && ex.isAlive() && !ex.isSpectator())) {
					donde = e.getPos().add(0.0, e.getHeight() * 0.5, 0.0);
					break;
				}
			}
			if (donde != null) {
				this.reventar((ServerWorld) nivel, donde);
				return;
			}
		} else {
			for (int i = 0; i < 2; i++) {
				double k = this.random.nextDouble();
				nivel.addParticle(i == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.FLAME, true,
					p.x - v.x * k + (this.random.nextDouble() - 0.5), p.y - v.y * k + (this.random.nextDouble() - 0.5),
					p.z - v.z * k + (this.random.nextDouble() - 0.5), -v.x * 0.05, -v.y * 0.05 + 0.02, -v.z * 0.05);
			}
		}
		this.setPosition(sig.x, sig.y, sig.z);
	}

	private void reventar(ServerWorld nivel, Vec3d c) {
		this.discard();
		float t = this.tamano();
		double radioOnda = 40.0 * Math.sqrt(t);
		double radioDano = RADIO_DANO * Math.sqrt(t);
		float radioHueco = HUECO;
		float hondoHueco = HONDO;
		boolean romper = fabisafio.momento.Destruccion.romper();
		if (romper) {
			Crater.abrir(nivel, BlockPos.ofFloored(c), this.random, t * radioHueco / 25.0F, hondoHueco / (1.2F * radioHueco));
		}
		// la onda expansiva empuja y prende fuego
		for (Entity e : nivel.getOtherEntities(this, new Box(c, c).expand(radioOnda), x -> x.isAlive() && !x.isSpectator() && !(x instanceof MeteoritoEntity))) {
			Vec3d d = e.getPos().subtract(c);
			double dist = d.length();
			if (dist > radioOnda || dist < 0.001) {
				continue;
			}
			double k = 1.0 - dist / radioOnda;
			e.setVelocity(e.getVelocity().add(d.normalize().multiply(2.4 * k).add(0.0, 0.8 * k, 0.0)));
			e.velocityModified = true;
			if (!(e instanceof ServerPlayerEntity sp && sp.isCreative())) {
				e.setOnFireFor(3 + (int) Math.round(8.0 * k));
			}
		}
		BlockPos centro = BlockPos.ofFloored(c);
		for (int i = 0; romper && i < 60; i++) {
			BlockPos q = centro.add(this.random.nextInt(25) - 12, this.random.nextInt(9) - 4, this.random.nextInt(25) - 12);
			if (nivel.isAir(q) && AbstractFireBlock.canPlaceAt(nivel, q, Direction.UP)) {
				nivel.setBlockState(q, AbstractFireBlock.getState(nivel, q));
			}
		}
		// el daño: baja con la distancia y gasta la armadura
		for (LivingEntity e : nivel.getNonSpectatingEntities(LivingEntity.class, new Box(c, c).expand(radioDano))) {
			double d = e.getPos().add(0.0, e.getHeight() * 0.5, 0.0).distanceTo(c);
			if (d > radioDano || !e.isAlive()) {
				continue;
			}
			float k = (float) (1.0 - d / radioDano);
			for (EquipmentSlot s : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
				ItemStack pieza = e.getEquippedStack(s);
				if (!pieza.isEmpty() && pieza.isDamageable()) {
					int dano = Math.max(1, Math.round(pieza.getMaxDamage() * ARMADURA * k));
					pieza.damage(dano, e, s);
				}
			}
			e.setOnFireFor(Math.round(4.0F + 6.0F * k));
			e.timeUntilRegen = 0;
			if (e instanceof ServerPlayerEntity p) {
				if (!p.isCreative()) {
					p.damage(Danos.letal(p, "meteorito", " fue alcanzado por un meteorito"), DANO * 2.0F * k);
				}
			} else {
				e.damage(nivel.getDamageSources().explosion(this, null), DANO * 2.0F * k);
			}
		}
		PenisS2C aviso = new PenisS2C("meteorito_impacto", Math.round(t * 100.0F), String.format(Locale.ROOT, "%.2f %.2f %.2f", c.x, c.y, c.z));
		for (ServerPlayerEntity p : nivel.getPlayers()) {
			if (p.getPos().squaredDistanceTo(c) < 102400.0) {
				ServerPlayNetworking.send(p, aviso);
			}
		}
	}
}
