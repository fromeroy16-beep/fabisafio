package fabisafio.bestias;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ItemStackParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;

/** Los creepers: espejo (controles al revés 10 s) y rojo (pantalla azul 20 s). Ninguno rompe bloques. */
public final class Creepers {
	private Creepers() {
	}

	/** Espejo: 2 corazones (la armadura protege), sin romper bloques; quedas 10 s con W↔S y A↔D al revés. */
	public static class Espejo extends CreeperEntity {
		public Espejo(EntityType<? extends CreeperEntity> t, World w) {
			super(t, w);
		}

		/** Lo llama el mixin en vez de la explosión normal. */
		public void explotar() {
			if (!(getWorld() instanceof ServerWorld sw)) {
				return;
			}
			sw.spawnParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.8, getZ(), 2, 0.3, 0.3, 0.3, 0);
			sw.spawnParticles(new ItemStackParticleEffect(ParticleTypes.ITEM, new ItemStack(Items.GLASS_PANE)), getX(), getY() + 0.9, getZ(), 40, 0.6, 0.6, 0.6, 0.25);
			sw.playSound(null, getBlockPos(), SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 1.0F, 1.2F);
			sw.playSound(null, getBlockPos(), SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.HOSTILE, 1.4F, 0.8F);
			for (PlayerEntity p : Util.jugadores(this, 6.0)) {
				if (p.squaredDistanceTo(this) < 4.5 * 4.5) {
					p.damage(getDamageSources().explosion(this, this), 4.0F);
				}
				p.addStatusEffect(new StatusEffectInstance(Bestias.REFLEJO, 200, 0));
			}
			discard();
		}

		@Override
		protected void dropLoot(DamageSource s, boolean jugador) {
			Util.soltar(this, Items.GUNPOWDER, 0, 2);
			Util.talVez(this, Items.GLASS, 0.25F);
		}
	}

	/** Rojo (el del prototipo): no hace daño ni rompe bloques; a todos a 12 bloques les da 20 s de pantalla azul de error. */
	public static class Rojo extends CreeperEntity {
		public Rojo(EntityType<? extends CreeperEntity> t, World w) {
			super(t, w);
		}

		public void explotar() {
			if (!(getWorld() instanceof ServerWorld sw)) {
				return;
			}
			sw.spawnParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.5, getZ(), 2, 0.3, 0.3, 0.3, 0);
			for (PlayerEntity p : Util.jugadores(this, 12.0)) {
				p.addStatusEffect(new StatusEffectInstance(Bestias.ERROR_FATAL, 400, 0, false, false, true));
			}
			discard();
		}

		@Override
		protected void dropLoot(DamageSource s, boolean jugador) {
			Util.soltar(this, Items.GUNPOWDER, 0, 2);
		}
	}
}
