package fabisafio.supernova;

import fabisafio.bunker.MomentoBunker;
import fabisafio.momento.Destruccion;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * La estrella de la supernova (misma lógica que el prototipo): en reposo flota y crece despacio; al detonar hay una cuenta atrás,
 * luego la esfera de fuego se expande matando todo lo que toca y la onda expansiva llega 4 veces más lejos. Quien está dentro del
 * búnker no sufre nada. El cliente dibuja todo a partir del estado que le manda {@link SupernovaNet}.
 */
public class SupernovaEntity extends Entity {
	private static final float LETHAL_DAMAGE = 1000000.0F;
	private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final TrackedData<Float> MAX_RADIUS = DataTracker.registerData(SupernovaEntity.class, TrackedDataHandlerRegistry.FLOAT);
	private static final TrackedData<Integer> BORN = DataTracker.registerData(SupernovaEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Integer> DETONATED = DataTracker.registerData(SupernovaEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Integer> HOLD = DataTracker.registerData(SupernovaEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private final Set<UUID> hit = new HashSet<>();
	private final Set<UUID> shockHit = new HashSet<>();
	private boolean blastStarted;
	private SupernovaRomper.Trabajo romper;

	public SupernovaEntity(EntityType<? extends SupernovaEntity> tipo, World nivel) {
		super(tipo, nivel);
		this.noClip = true;
		this.setNoGravity(true);
		if (!nivel.isClient) {
			this.dataTracker.set(BORN, (int) nivel.getTime());
			this.dataTracker.set(MAX_RADIUS, Supernova.limitarTamano(Supernova.tamano));
			this.dataTracker.set(HOLD, Supernova.limitarTicks(Supernova.tiempoTicks));
		}
	}

	public float getMaxRadius() {
		return this.dataTracker.get(MAX_RADIUS);
	}

	public void setMaxRadius(float r) {
		this.dataTracker.set(MAX_RADIUS, Supernova.limitarTamano(r));
	}

	public int getHoldTicks() {
		return this.dataTracker.get(HOLD);
	}

	public void setHoldTicks(int ticks) {
		this.dataTracker.set(HOLD, Supernova.limitarTicks(ticks));
	}

	public boolean isDetonating() {
		return this.dataTracker.get(DETONATED) >= 0;
	}

	public int bornTick() {
		return this.dataTracker.get(BORN);
	}

	public int detonatedTick() {
		return this.dataTracker.get(DETONATED);
	}

	public SupernovaState state() {
		return new SupernovaState(this.getId(), this.getWorld().getRegistryKey().getValue().toString(), this.getX(), this.getY(), this.getZ(),
			this.getMaxRadius(), this.bornTick(), this.detonatedTick(), this.getHoldTicks());
	}

	public boolean detonate() {
		if (!this.getWorld().isClient && !this.isDetonating()) {
			ServerWorld sl = (ServerWorld) this.getWorld();
			this.dataTracker.set(DETONATED, (int) sl.getTime());
			SupernovaNet.broadcast(this, false);
			return true;
		}
		return false;
	}

	private void tell(ServerWorld sl, Text msg) {
		for (ServerPlayerEntity p : sl.getPlayers()) {
			if (p.squaredDistanceTo(this) < 9000000.0) {
				p.sendMessage(msg, true);
			}
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (this.getWorld().isClient || !(this.getWorld() instanceof ServerWorld sl) || !this.isDetonating()) {
			return;
		}
		int c = (int) (sl.getTime() - this.dataTracker.get(DETONATED));
		if (c < SupernovaState.countdown()) {
			int quedan = (SupernovaState.countdown() - c) / 20;
			if (c > 0 && c % 20 == 0 && quedan <= 10) {
				this.tell(sl, Text.literal("La estrella colapsará en " + quedan + " segundos. ¡Aléjate todo lo que puedas!").formatted(Formatting.WHITE));
			}
			return;
		}
		int b = c - SupernovaState.countdown();
		if (!this.blastStarted) {
			this.blastStarted = true;
			this.tell(sl, Text.literal("¡Supernova! La onda expansiva se acerca.").formatted(Formatting.WHITE));
			if (Destruccion.romper()) {
				Vec3d centro = this.state().center();
				this.romper = SupernovaRomper.empezar(sl, centro.x, centro.z, this.state().maxRadius);
			}
		}
		if (this.romper != null) {
			this.romper.limite = Math.max(this.romper.limite, this.state().radius((float) sl.getTime()));
		}
		this.barrer(sl);
		if (b >= SupernovaState.blast() + this.getHoldTicks()) {
			if (this.romper != null) {
				this.romper.limite = this.state().maxRadius;
			}
			this.discard();
		}
	}

	private static boolean afectable(LivingEntity e) {
		if (!e.isAlive() || e instanceof MerchantEntity || e instanceof fabisafio.aldeano.AldeanoEntity) {
			return false;
		}
		if (e instanceof TameableEntity t && t.isTamed() || e instanceof AbstractHorseEntity h && h.isTame()) {
			return false;
		}
		if (e instanceof PlayerEntity p && (p.isCreative() || p.isSpectator())) {
			return false;
		}
		// en el búnker no pasa nada: la supernova no entra
		return !MomentoBunker.dentro(e);
	}

	/** Daño de la supernova: no mira armadura ni Resistencia y con su propio mensaje de muerte. */
	private DamageSource fuente(ServerWorld sl, String nombre, String frase) {
		return new DamageSource(sl.getDamageSources().starve().getTypeRegistryEntry()) {
			@Override
			public String getName() {
				return nombre;
			}

			@Override
			public Text getDeathMessage(LivingEntity v) {
				return Text.empty().append(v.getDisplayName()).append(Text.literal(frase));
			}
		};
	}

	private void barrer(ServerWorld sl) {
		SupernovaState s = this.state();
		float ahora = (float) sl.getTime();
		float r = s.radius(ahora);
		if (r <= 0.0F) {
			return;
		}
		Vec3d c = s.center();
		for (LivingEntity e : sl.getNonSpectatingEntities(LivingEntity.class, new Box(c, c).expand(r))) {
			if (afectable(e) && e.getBoundingBox().getCenter().distanceTo(c) <= r) {
				this.fulminar(sl, e, c, this.hit.add(e.getUuid()));
			}
		}
		float sr = s.shockRadius(ahora);
		if (sr <= r) {
			return;
		}
		boolean cadaSegundo = sl.getTime() % 20L == 0L;
		for (LivingEntity e : sl.getNonSpectatingEntities(LivingEntity.class, new Box(c, c).expand(sr))) {
			if (!afectable(e)) {
				continue;
			}
			double d = e.getBoundingBox().getCenter().distanceTo(c);
			if (d > sr || d <= r) {
				continue;
			}
			UUID id = e.getUuid();
			if (!this.hit.contains(id) && this.shockHit.add(id)) {
				this.onda(sl, e, c, (float) d, s);
			} else if (cadaSegundo) {
				desgastar(e);
			}
		}
	}

	private void onda(ServerWorld sl, LivingEntity e, Vec3d centro, float d, SupernovaState s) {
		float t = SupernovaState.sat((d - s.maxRadius) / Math.max(1.0F, s.shockMax() - s.maxRadius));
		e.setOnFireFor(Supernova.FUEGO_ONDA_S);
		e.damage(this.fuente(sl, "fabisafio.supernova_onda", " fue alcanzado por la Onda Expansiva"), LETHAL_DAMAGE);
		if (e.isAlive()) {
			Vec3d dir = e.getPos().subtract(centro);
			dir = dir.lengthSquared() < 1.0E-4 ? new Vec3d(0.0, 1.0, 0.0) : dir.multiply(1.0, 0.0, 1.0).normalize();
			double k = 3.5 - 2.0 * t;
			e.addVelocity(dir.x * k, 0.9, dir.z * k);
			e.velocityModified = true;
		}
	}

	private void fulminar(ServerWorld sl, LivingEntity e, Vec3d centro, boolean primera) {
		e.setOnFireFor(Supernova.FUEGO_S);
		for (EquipmentSlot slot : ARMOR) {
			ItemStack st = e.getEquippedStack(slot);
			if (!st.isEmpty() && st.isDamageable()) {
				e.sendEquipmentBreakStatus(st.getItem(), slot);
				e.equipStack(slot, ItemStack.EMPTY);
			}
		}
		e.damage(this.fuente(sl, "fabisafio.supernova", " fue consumido por la Supernova de Peñis"), LETHAL_DAMAGE);
		if (primera && e.isAlive()) {
			Vec3d dir = e.getPos().subtract(centro);
			dir = dir.lengthSquared() < 1.0E-4 ? new Vec3d(0.0, 1.0, 0.0) : dir.normalize();
			e.addVelocity(dir.x * 3.0, 1.0, dir.z * 3.0);
			e.velocityModified = true;
		}
	}

	/** Dentro de la onda, cada segundo la armadura pierde un 2,5 % de su durabilidad. */
	private static void desgastar(LivingEntity e) {
		for (EquipmentSlot slot : ARMOR) {
			ItemStack st = e.getEquippedStack(slot);
			if (!st.isEmpty() && st.isDamageable()) {
				int max = st.getMaxDamage();
				int perdida = Math.max(1, Math.round(max * Supernova.ARMADURA_PORCENTAJE / 100.0F));
				int ahora = st.getDamage() + perdida;
				if (ahora >= max) {
					e.sendEquipmentBreakStatus(st.getItem(), slot);
					e.equipStack(slot, ItemStack.EMPTY);
				} else {
					st.setDamage(ahora);
				}
			}
		}
	}

	@Override
	protected void initDataTracker(DataTracker.Builder builder) {
		builder.add(MAX_RADIUS, 250.0F);
		builder.add(BORN, 0);
		builder.add(DETONATED, -1);
		builder.add(HOLD, 0);
	}

	@Override
	protected void readCustomDataFromNbt(NbtCompound tag) {
		if (tag.contains("MaxRadius")) {
			this.setMaxRadius(tag.getFloat("MaxRadius"));
		}
		if (tag.contains("HoldTicks")) {
			this.setHoldTicks(tag.getInt("HoldTicks"));
		}
	}

	@Override
	protected void writeCustomDataToNbt(NbtCompound tag) {
		tag.putFloat("MaxRadius", this.getMaxRadius());
		tag.putInt("HoldTicks", this.getHoldTicks());
	}

	@Override
	public boolean shouldRender(double d) {
		return false;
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
}
