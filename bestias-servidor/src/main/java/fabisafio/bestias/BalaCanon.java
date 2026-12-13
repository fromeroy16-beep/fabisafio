package fabisafio.bestias;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.thrown.ThrownItemEntity;
import net.minecraft.item.Item;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** La bala de cañón del esqueleto pirata: 4 de daño y un empujón fuerte; no rompe bloques. */
public class BalaCanon extends ThrownItemEntity {
	public BalaCanon(EntityType<? extends BalaCanon> t, World w) {
		super(t, w);
	}

	public BalaCanon(World w, LivingEntity dueno) {
		super(Bestias.BALA, dueno, w);
	}

	@Override
	protected Item getDefaultItem() {
		return Bestias.BALA_ITEM;
	}

	@Override
	protected double getGravity() {
		return 0.02;
	}

	@Override
	protected void onEntityHit(EntityHitResult r) {
		super.onEntityHit(r);
		Entity e = r.getEntity();
		Entity dueno = getOwner();
		if (e.damage(getDamageSources().mobProjectile(this, dueno instanceof LivingEntity le ? le : null), 4.0F) && e instanceof LivingEntity le) {
			Vec3d v = getVelocity().normalize();
			le.takeKnockback(1.6, -v.x, -v.z);
		}
	}

	@Override
	protected void onCollision(HitResult r) {
		super.onCollision(r);
		if (getWorld() instanceof ServerWorld sw) {
			sw.spawnParticles(ParticleTypes.LARGE_SMOKE, getX(), getY(), getZ(), 8, 0.2, 0.2, 0.2, 0.02);
			sw.playSound(null, getBlockPos(), SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 0.4F, 1.9F);
			discard();
		}
	}
}
