package fabisafio.creepers.metal;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ItemStackParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.explosion.Explosion;

/**
 * Creeper metálico. Al explotar (sin romper bloques) apaga la armadura de quien esté cerca, lo frena un momento y le hace el daño
 * del mob (se ajusta en el panel). El sonido es el del escudo roto de Minecraft, grave.
 */
public class MetalCreeperEntity extends HostileEntity {
	public static final int MECHA_TICKS = 30;
	/** Segundos sin armadura y de lentitud. */
	public static final int ARMADURA_APAGADA_TICKS = 3 * 20;
	public static final int LENTITUD_TICKS = 2 * 20;
	public static final double RADIO = 3.5;
	private static final TrackedData<Integer> FUSE_DIR = DataTracker.registerData(MetalCreeperEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private int lastFuse;
	private int fuse;
	private boolean exploto;

	public MetalCreeperEntity(EntityType<? extends MetalCreeperEntity> type, World world) {
		super(type, world);
	}

	public static DefaultAttributeContainer.Builder atributos() {
		return HostileEntity.createHostileAttributes()
			.add(EntityAttributes.GENERIC_MAX_HEALTH, 20.0)
			.add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.25)
			.add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 4.0)
			.add(EntityAttributes.GENERIC_FOLLOW_RANGE, 24.0);
	}

	@Override
	protected void initGoals() {
		this.goalSelector.add(1, new SwimGoal(this));
		this.goalSelector.add(2, new MetalFuseGoal(this));
		this.goalSelector.add(4, new MeleeAttackGoal(this, 1.0, false));
		this.goalSelector.add(5, new WanderAroundFarGoal(this, 0.8));
		this.goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
		this.goalSelector.add(6, new LookAroundGoal(this));
		this.targetSelector.add(1, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
		this.targetSelector.add(2, new RevengeGoal(this));
	}

	@Override
	protected void initDataTracker(DataTracker.Builder builder) {
		super.initDataTracker(builder);
		builder.add(FUSE_DIR, -1);
	}

	public int getFuseDir() {
		return this.dataTracker.get(FUSE_DIR);
	}

	public void setFuseDir(int d) {
		this.dataTracker.set(FUSE_DIR, d);
	}

	public float getClientFuseTime(float delta) {
		return MathHelper.lerp(delta, this.lastFuse, this.fuse) / (MECHA_TICKS - 2.0F);
	}

	/** Solo explota: no muerde. */
	@Override
	public boolean tryAttack(Entity target) {
		return true;
	}

	@Override
	public void tick() {
		if (this.isAlive()) {
			boolean servidor = !this.getWorld().isClient;
			this.lastFuse = this.fuse;
			if (this.getFuseDir() > 0) {
				if (this.fuse == 0 && servidor) {
					this.playSound(SoundEvents.ENTITY_CREEPER_PRIMED, 1.0F, 0.5F);
				}
				this.fuse++;
			} else if (this.fuse > 0) {
				this.fuse = 0;
				this.lastFuse = 0;
			}
			if (servidor && this.fuse >= MECHA_TICKS) {
				this.explotar();
			}
		}
		super.tick();
	}

	private void explotar() {
		if (this.exploto || !(this.getWorld() instanceof ServerWorld sw)) {
			return;
		}
		this.exploto = true;
		Vec3d c = new Vec3d(this.getX(), this.getY() + 0.6, this.getZ());
		float dano = (float) this.getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE);
		DamageSource fuente = sw.getDamageSources().explosion(this, this);
		for (LivingEntity e : sw.getEntitiesByClass(LivingEntity.class, new Box(c, c).expand(RADIO),
			ex -> ex != this && ex.isAlive() && !ex.isSpectator() && !(ex instanceof HostileEntity))) {
			if (e.getBoundingBox().getCenter().distanceTo(c) > RADIO || Explosion.getExposure(c, e) <= 0.0F) {
				continue;
			}
			if (e instanceof ServerPlayerEntity p) {
				// primero se apaga la armadura y después llega el golpe: el daño ya no la cuenta
				ArmaduraApagada.apagar(p, ARMADURA_APAGADA_TICKS);
				p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, LENTITUD_TICKS, 0));
			}
			if (dano > 0.0F) {
				e.damage(fuente, dano);
			}
		}
		sw.playSound(null, c.x, c.y, c.z, SoundEvents.ITEM_SHIELD_BREAK, SoundCategory.HOSTILE, 1.5F, 0.55F);
		sw.spawnParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 20, 0.4, 0.3, 0.4, 0.4);
		sw.spawnParticles(ParticleTypes.SMOKE, c.x, c.y, c.z, 8, 0.3, 0.2, 0.3, 0.03);
		sw.spawnParticles(new ItemStackParticleEffect(ParticleTypes.ITEM, new ItemStack(Items.IRON_INGOT)), c.x, c.y, c.z, 14, 0.35, 0.3, 0.35, 0.22);
		sw.spawnParticles(new ItemStackParticleEffect(ParticleTypes.ITEM, new ItemStack(Items.IRON_NUGGET)), c.x, c.y + 0.3, c.z, 12, 0.3, 0.3, 0.3, 0.2);
		sw.spawnParticles(new ItemStackParticleEffect(ParticleTypes.ITEM, new ItemStack(Items.CHAIN)), c.x, c.y - 0.2, c.z, 6, 0.3, 0.2, 0.3, 0.15);
		this.discard();
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.ENTITY_IRON_GOLEM_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.ENTITY_IRON_GOLEM_DEATH;
	}
}
