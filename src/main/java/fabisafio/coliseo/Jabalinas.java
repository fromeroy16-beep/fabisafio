package fabisafio.coliseo;

import fabisafio.granjas.Granjas;
import fabisafio.guia.Guia;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.PiglinBruteEntity;
import net.minecraft.entity.mob.PiglinEntity;
import net.minecraft.entity.mob.WitherSkeletonEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.condition.RandomChanceLootCondition;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.function.SetCountLootFunction;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;
import net.minecraft.loot.provider.number.UniformLootNumberProvider;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * La cadena de la jabalina de gladiador: fragmento (cae en el Nether) → emblema (4 fragmentos + oro, o botín del Brute) → punta
 * (emblema + netherita + 2 diamantes) → jabalina (punta + 2 varas de blaze + hierro). Las recetas son ocultas: la guía las abre
 * al caer el primer fragmento o al morir el Brute. Aquí vive también el estallido de la jabalina lanzada.
 */
public final class Jabalinas {
	public static final Item FRAGMENTO = new Item(new Item.Settings().rarity(Rarity.UNCOMMON));
	public static final Item EMBLEMA = new Item(new Item.Settings().rarity(Rarity.RARE));
	public static final Item PUNTA = new Item(new Item.Settings().rarity(Rarity.RARE));
	public static final Item JABALINA = new JabalinaItem(JabalinaItem.ajustes());

	private static final String FAMILIA = "jabalina";
	/** Nombre invisible de la jabalina lanzada (lo lee el cliente; ver TridentEntityRendererMixin). */
	public static final String MARCA = "\u2063jabalina";
	private static final List<Seguida> SEGUIDAS = new ArrayList<>();

	private static final class Seguida {
		final TridentEntity e;
		int t;
		boolean hecha;
		Vec3d ult;

		Seguida(TridentEntity e) {
			this.e = e;
		}
	}

	private Jabalinas() {
	}

	private static void reg(String id, Item item) {
		Registry.register(Registries.ITEM, Identifier.of("fabisafio", id), item);
	}

	public static void registrar() {
		reg("fragmento_emblema", FRAGMENTO);
		reg("emblema_gladiador", EMBLEMA);
		reg("punta_jabalina", PUNTA);
		reg("jabalina", JABALINA);
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(g -> g.add(JABALINA));
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.INGREDIENTS).register(g -> {
			g.add(FRAGMENTO);
			g.add(EMBLEMA);
			g.add(PUNTA);
		});
		JabalinaItem.AL_LANZAR = e -> {
			SEGUIDAS.add(new Seguida(e));
			// El cliente no sabe qué objeto es un tridente lanzado: el nombre (invisible) sí viaja y le dice que es una jabalina.
			e.setCustomName(Text.literal(MARCA));
			e.setCustomNameVisible(false);
			if (e.getWorld() instanceof ServerWorld w) {
				for (ServerPlayerEntity p : w.getPlayers()) {
					if (p.squaredDistanceTo(e) < 160.0 * 160.0) {
						ServerPlayNetworking.send(p, new fabisafio.red.JabalinaS2C(e.getId()));
					}
				}
			}
		};
		ServerTickEvents.END_SERVER_TICK.register(s -> tickSeguidas());
		ServerLivingEntityEvents.AFTER_DEATH.register(Jabalinas::alMorirMob);
		Jefes.AL_MORIR.add((w, tipo, pos) -> {
			if (tipo != TipoJefe.BRUTE) {
				return;
			}
			abrirRecetas(w.getServer());
			for (ServerPlayerEntity p : Util.luchadores(w, pos, 80.0)) {
				p.getInventory().offerOrDrop(new ItemStack(EMBLEMA));
				p.sendMessage(Text.literal("Recibes un Emblema de gladiador.").formatted(Formatting.GOLD), true);
			}
		});
		LootTableEvents.MODIFY.register((key, tabla, fuente, registros) -> {
			String id = key.getValue().toString();
			if (id.equals("minecraft:chests/bastion_treasure") || id.equals("minecraft:chests/bastion_other")
				|| id.equals("minecraft:chests/bastion_bridge") || id.equals("minecraft:chests/bastion_hoglin_stable")
				|| id.equals("minecraft:chests/nether_bridge")) {
				tabla.pool(LootPool.builder().rolls(ConstantLootNumberProvider.create(1))
					.conditionally(RandomChanceLootCondition.builder(id.endsWith("treasure") ? 0.8F : 0.4F))
					.with(ItemEntry.builder(FRAGMENTO).apply(SetCountLootFunction.builder(UniformLootNumberProvider.create(1.0F, 2.0F)))));
			}
		});
	}

	private static void abrirRecetas(net.minecraft.server.MinecraftServer server) {
		if (!Guia.desbloqueadas().contains(FAMILIA)) {
			Guia.desbloquear(server, List.of(FAMILIA));
		}
	}

	/** Fragmentos del Nether: solo de mobs naturales, sin spawner ni trampa, y de la mano de un jugador. */
	private static void alMorirMob(LivingEntity v, net.minecraft.entity.damage.DamageSource fuente) {
		if (!(v.getWorld() instanceof ServerWorld w) || w.getRegistryKey() != World.NETHER || !(fuente.getAttacker() instanceof PlayerEntity)) {
			return;
		}
		float prob;
		if (v instanceof PiglinBruteEntity) {
			prob = 0.08F;
		} else if (v instanceof PiglinEntity) {
			prob = 0.02F;
		} else if (v instanceof WitherSkeletonEntity) {
			prob = 0.03F;
		} else {
			return;
		}
		if (v.isBaby() || v.getCommandTags().contains("fab_esbirro") || TipoJefe.de(v) != null || Granjas.sinBotin(v)) {
			return;
		}
		if (w.random.nextFloat() >= prob) {
			return;
		}
		w.spawnEntity(new ItemEntity(w, v.getX(), v.getY() + 0.5, v.getZ(), new ItemStack(FRAGMENTO)));
		abrirRecetas(w.getServer());
	}

	private static void tickSeguidas() {
		if (SEGUIDAS.isEmpty()) {
			return;
		}
		for (int i = SEGUIDAS.size() - 1; i >= 0; i--) {
			Seguida s = SEGUIDAS.get(i);
			if (s.e.isRemoved() || !(s.e.getWorld() instanceof ServerWorld w)) {
				SEGUIDAS.remove(i);
				continue;
			}
			s.t++;
			// Clavada (en un bloque o en un bicho): apenas se mueve entre un tick y otro. La velocidad no sirve, al clavarse se queda alta.
			Vec3d ahora = s.e.getPos();
			boolean quieta = s.ult != null && ahora.squaredDistanceTo(s.ult) < 0.0025;
			s.ult = ahora;
			if (!s.hecha && s.t > 2 && quieta) {
				s.hecha = true;
				estallar(w, s.e);
			}
			if (s.hecha && s.t > 400) {
				SEGUIDAS.remove(i);
			}
		}
	}

	/** El efecto de la jabalina al clavarse: una versión pequeña de la del Brute (3 bloques, 6 de daño, sin fuego). */
	/**
	 * El estallido propio de la jabalina (no es la explosión de Minecraft: sin bola de humo ni sonido de explosión, no rompe nada):
	 * onda dorada que se abre por el suelo, chispas hacia arriba, escombros del bloque y un golpe seco de maza.
	 */
	public static void impacto(ServerWorld w, Vec3d c, double radio) {
		net.minecraft.block.BlockState suelo = w.getBlockState(net.minecraft.util.math.BlockPos.ofFloored(c).down());
		int n = (int) Math.round(10 + radio * 6);
		for (int i = 0; i < n; i++) {
			double a = Math.PI * 2.0 * i / n;
			double dx = Math.cos(a);
			double dz = Math.sin(a);
			w.spawnParticles(ParticleTypes.FIREWORK, c.x, c.y + 0.15, c.z, 0, dx, 0.02, dz, 0.18 * radio / 3.0 + 0.1);
			if (i % 2 == 0) {
				w.spawnParticles(ParticleTypes.SMALL_FLAME, c.x, c.y + 0.1, c.z, 0, dx, 0.05, dz, 0.12 * radio / 3.0 + 0.06);
			}
		}
		w.spawnParticles(new net.minecraft.particle.DustParticleEffect(new org.joml.Vector3f(0.95F, 0.78F, 0.3F), 1.6F), c.x, c.y + 0.3, c.z,
			(int) (24 * radio), radio * 0.45, 0.25, radio * 0.45, 0.0);
		w.spawnParticles(ParticleTypes.END_ROD, c.x, c.y + 0.4, c.z, 0, 0.0, 1.0, 0.0, 0.25);
		w.spawnParticles(ParticleTypes.END_ROD, c.x, c.y + 0.4, c.z, 10, 0.4, 0.2, 0.4, 0.12);
		w.spawnParticles(new net.minecraft.particle.BlockStateParticleEffect(ParticleTypes.DUST_PILLAR, suelo), c.x, c.y + 0.2, c.z,
			(int) (20 * radio), radio * 0.4, 0.15, radio * 0.4, 0.15);
		Util.sonido(w, c, SoundEvents.ITEM_MACE_SMASH_GROUND, 1.0F, 1.15F);
		Util.sonido(w, c, SoundEvents.ITEM_TRIDENT_HIT_GROUND, 1.0F, 0.9F);
	}

	private static void estallar(ServerWorld w, TridentEntity e) {
		Vec3d c = e.getPos();
		impacto(w, c, 3.0);
		net.minecraft.entity.Entity dueno = e.getOwner();
		for (LivingEntity v : w.getEntitiesByClass(LivingEntity.class, e.getBoundingBox().expand(3.0), x -> x.isAlive() && x != dueno && !(x instanceof PlayerEntity))) {
			if (v.squaredDistanceTo(c) > 9.0) {
				continue;
			}
			v.damage(dueno instanceof PlayerEntity p ? w.getDamageSources().playerAttack(p) : w.getDamageSources().generic(), 6.0F);
			Util.empujar(e, v, 0.7, 0.3);
		}
	}
}
