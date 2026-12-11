package fabisafio.coliseo;

import java.util.List;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.AbstractPiglinEntity;
import net.minecraft.entity.mob.MagmaCubeEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PiglinEntity;
import net.minecraft.entity.mob.WitherSkeletonEntity;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Los mobs que invocan los jefes: todos agresivos, sin botín y con la etiqueta "fab_esbirro". */
final class Esbirros {
	private Esbirros() {
	}

	static void attr(LivingEntity e, net.minecraft.registry.entry.RegistryEntry<EntityAttribute> a, double v) {
		EntityAttributeInstance i = e.getAttributeInstance(a);
		if (i != null) {
			i.setBaseValue(v);
		}
	}

	static void vida(LivingEntity e, double hp) {
		attr(e, EntityAttributes.GENERIC_MAX_HEALTH, hp);
		e.setHealth((float) hp);
	}

	static void encantar(ServerWorld w, ItemStack s, RegistryKey<Enchantment> k, int nivel) {
		s.addEnchantment(w.getRegistryManager().getWrapperOrThrow(RegistryKeys.ENCHANTMENT).getOrThrow(k), nivel);
	}

	static void sinBotin(MobEntity m) {
		for (EquipmentSlot s : EquipmentSlot.values()) {
			m.setEquipmentDropChance(s, 0.0F);
		}
	}

	static void marcar(ServerWorld w, MobEntity m, String... extra) {
		m.addCommandTag("fab_esbirro");
		m.addCommandTag(Jefes.etiquetaGen(w.getServer()));
		for (String e : extra) {
			m.addCommandTag(e);
		}
		m.setPersistent();
		sinBotin(m);
	}

	/** Que el mob persiga a este jugador aunque lleve oro o no lo haya visto. */
	static void forzarObjetivo(MobEntity m, LivingEntity p) {
		m.setTarget(p);
		if (m instanceof AbstractPiglinEntity) {
			m.getBrain().remember(MemoryModuleType.ATTACK_TARGET, p);
			m.getBrain().remember(MemoryModuleType.ANGRY_AT, p.getUuid());
		}
	}

	private static <T extends MobEntity> T nuevo(ServerWorld w, EntityType<T> tipo, Vec3d p) {
		T m = tipo.create(w);
		if (m == null) {
			return null;
		}
		m.refreshPositionAndAngles(p.x, p.y, p.z, w.random.nextFloat() * 360.0F, 0.0F);
		m.initialize(w, w.getLocalDifficulty(BlockPos.ofFloored(p)), SpawnReason.COMMAND, null);
		return m;
	}

	static PiglinEntity gladiador(ServerWorld w, Vec3d p, String... extra) {
		PiglinEntity m = nuevo(w, EntityType.PIGLIN, p);
		if (m == null) {
			return null;
		}
		m.setBaby(false);
		m.setImmuneToZombification(true);
		vida(m, 40.0);
		attr(m, EntityAttributes.GENERIC_ATTACK_DAMAGE, 20.0);
		attr(m, EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.42);
		m.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Jabalinas.JABALINA));
		m.equipStack(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
		m.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
		m.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.GOLDEN_CHESTPLATE));
		marcar(w, m, extra);
		w.spawnEntity(m);
		return m;
	}

	static PiglinEntity ballestero(ServerWorld w, Vec3d p, String... extra) {
		PiglinEntity m = nuevo(w, EntityType.PIGLIN, p);
		if (m == null) {
			return null;
		}
		m.setBaby(false);
		m.setImmuneToZombification(true);
		vida(m, 40.0);
		attr(m, EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.38);
		m.addCommandTag("fab_ballestero");
		ItemStack ballesta = new ItemStack(Items.CROSSBOW);
		encantar(w, ballesta, Enchantments.QUICK_CHARGE, 2);
		m.equipStack(EquipmentSlot.MAINHAND, ballesta);
		m.equipStack(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
		m.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
		marcar(w, m, extra);
		w.spawnEntity(m);
		return m;
	}

	static MagmaCubeEntity cuboMagma(ServerWorld w, Vec3d p) {
		MagmaCubeEntity m = nuevo(w, EntityType.MAGMA_CUBE, p);
		if (m == null) {
			return null;
		}
		m.setSize(2, true);
		attr(m, EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.32);
		attr(m, EntityAttributes.GENERIC_ATTACK_DAMAGE, 5.0);
		marcar(w, m);
		w.spawnEntity(m);
		return m;
	}

	private static final List<net.minecraft.item.Item> CASCOS = List.of(Items.LEATHER_HELMET, Items.CHAINMAIL_HELMET, Items.IRON_HELMET);
	private static final List<net.minecraft.item.Item> PECHOS = List.of(Items.LEATHER_CHESTPLATE, Items.CHAINMAIL_CHESTPLATE, Items.IRON_CHESTPLATE);
	private static final List<net.minecraft.item.Item> PANTS = List.of(Items.LEATHER_LEGGINGS, Items.CHAINMAIL_LEGGINGS, Items.IRON_LEGGINGS);
	private static final List<net.minecraft.item.Item> BOTAS = List.of(Items.LEATHER_BOOTS, Items.CHAINMAIL_BOOTS, Items.IRON_BOOTS);
	private static final List<RegistryKey<Enchantment>> DE_ARMADURA = List.of(Enchantments.PROTECTION, Enchantments.FIRE_PROTECTION,
		Enchantments.BLAST_PROTECTION, Enchantments.PROJECTILE_PROTECTION, Enchantments.THORNS, Enchantments.UNBREAKING);

	private static void armadura(ServerWorld w, MobEntity m, EquipmentSlot slot, List<net.minecraft.item.Item> piezas) {
		if (w.random.nextInt(5) == 0) {
			return;
		}
		ItemStack s = new ItemStack(piezas.get(w.random.nextInt(piezas.size())));
		int cuantos = 1 + w.random.nextInt(2);
		for (int i = 0; i < cuantos; i++) {
			encantar(w, s, DE_ARMADURA.get(w.random.nextInt(DE_ARMADURA.size())), 1 + w.random.nextInt(2));
		}
		m.equipStack(slot, s);
	}

	static WitherSkeletonEntity esqueletoGuardia(ServerWorld w, Vec3d p, boolean arquero) {
		WitherSkeletonEntity m = nuevo(w, EntityType.WITHER_SKELETON, p);
		if (m == null) {
			return null;
		}
		vida(m, 50.0);
		attr(m, EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.34);
		m.equipStack(EquipmentSlot.MAINHAND, new ItemStack(arquero ? Items.BOW : Items.STONE_SWORD));
		armadura(w, m, EquipmentSlot.HEAD, CASCOS);
		armadura(w, m, EquipmentSlot.CHEST, PECHOS);
		armadura(w, m, EquipmentSlot.LEGS, PANTS);
		armadura(w, m, EquipmentSlot.FEET, BOTAS);
		marcar(w, m, "fab_guardia");
		w.spawnEntity(m);
		return m;
	}
}
