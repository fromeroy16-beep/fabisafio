package fabisafio.cambios;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.entity.mob.BoggedEntity;
import net.minecraft.entity.mob.CaveSpiderEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.entity.mob.EndermiteEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.mob.StrayEntity;
import net.minecraft.entity.mob.WitherSkeletonEntity;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;

/** Lo que hace cada cambio de dificultad (pestañas Mobs y Lugares; Daño está en Danos). Valores iguales al prototipo y al panel anterior. */
public final class Efectos {
	static final String TAG_VISTO = "fabisafio_visto";
	static final String TAG_TREPADOR = "fabisafio_zombie_trepador";
	static final String TAG_NORMAL = "fabisafio_zombie_normal";
	static final String TAG_INTELIGENTE = "fabisafio_zombie_inteligente";
	static final String TAG_FUERTE = "fabisafio_endermite_fuerte";
	static final String TAG_ELECTRICO = "fabisafio_creeper_electrico";
	static final String TAG_ESPADA = "fabisafio_zombie_espada";
	static final String TAG_PICO = "fabisafio_zombie_pico";
	private static final Identifier VELOCIDAD_INTELIGENTE = Identifier.of("fabisafio", "zombie_inteligente");
	private static final Identifier ATAQUE_FUERTE = Identifier.of("fabisafio", "endermite_fuerte");
	/** Cada cuánto se intenta hacer aparecer algo cerca de cada jugador (5 s). */
	private static final int INTERVALO = 100;
	private static final float PROB_PERLA = 0.8F;
	private static final int TICKS_PERLA = 30;
	private static final float PROB_BLOQUE_CREEPER = 0.02F;
	/** Endermite: 2 de daño en vanilla, 8 con el cambio (se suma a lo que diga el panel). */
	private static final double ATAQUE_ENDERMITE_EXTRA = 6.0;
	private static final float DANO_ENDERMAN = 100.0F;
	private static final int CAPA_INTELIGENTES = 40;
	private static final float DUREZA_ZOMBIE = 5.0F;
	private static final int PICAR = 3;
	private static final float PROB_ARANA_TELARANA = 0.3F;
	private static final int MAX_BLAZES = 5;

	private Efectos() {
	}

	public static void registrar() {
		Danos.registrar();
		Recursos.registrar();
		ServerEntityEvents.ENTITY_LOAD.register(Efectos::alCargar);
		ServerLivingEntityEvents.AFTER_DEATH.register(Efectos::alMorir);
		PlayerBlockBreakEvents.AFTER.register((world, jugador, pos, estado, be) -> {
			alRomper(world, jugador, pos);
			if (estado.isOf(Blocks.COBWEB)) {
				telaranaRota(world, jugador, pos);
			}
		});
	}

	static void alActivar(MinecraftServer server, String id) {
		for (ServerWorld w : server.getWorlds()) {
			List<Entity> todas = new ArrayList<>();
			w.iterateEntities().forEach(todas::add);
			for (Entity e : todas) {
				switch (id) {
					case "creepers-electricos" -> {
						if (e instanceof CreeperEntity c) {
							electrificar(c);
						}
					}
					case "zombies-mejorados" -> {
						if (e instanceof ZombieEntity z && comun(z)) {
							mejorar(z, false);
						}
					}
					case "aranas-fuerza", "aranas-fuerza-iv", "aranas-cueva-overworld" -> {
						if (e instanceof SpiderEntity a) {
							potenciarArana(a);
						}
					}
					case "endermites-fuertes" -> {
						if (e instanceof EndermiteEntity m) {
							endermite(m);
						}
					}
					default -> {
					}
				}
			}
		}
	}

	/** Al quitar un cambio, a los mobs que ya existen se les quita lo que les había dado. */
	static void alQuitar(MinecraftServer server) {
		for (ServerWorld w : server.getWorlds()) {
			List<Entity> todas = new ArrayList<>();
			w.iterateEntities().forEach(todas::add);
			todas.forEach(Efectos::revertir);
		}
	}

	/** Lo que un mob tiene de cambios que ya no están activos (guardado en el mundo o recién desactivado). */
	private static void revertir(Entity e) {
		if (e instanceof SpiderEntity a) {
			potenciarArana(a);
		} else if (e instanceof CreeperEntity c && !Cambios.activo("creepers-electricos") && c.getCommandTags().contains(TAG_ELECTRICO)) {
			NbtCompound n = new NbtCompound();
			c.writeCustomDataToNbt(n);
			n.putBoolean("powered", false);
			c.readCustomDataFromNbt(n);
			c.removeCommandTag(TAG_ELECTRICO);
		} else if (e instanceof EndermiteEntity m && !Cambios.activo("endermites-fuertes") && m.getCommandTags().contains(TAG_FUERTE)) {
			EntityAttributeInstance a = m.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
			if (a != null) {
				a.removeModifier(ATAQUE_FUERTE);
			}
			m.removeCommandTag(TAG_FUERTE);
			fabisafio.mobs.MobsVida.reaplicar(m);
		} else if (e instanceof ZombieEntity z) {
			// los de antes no tienen marca: si el zombi no recogió nada (no es persistente), la espada o el pico son del cambio
			boolean deAntes = !z.isPersistent();
			if (!Cambios.activo("zombies-mejorados") && (z.getCommandTags().contains(TAG_ESPADA) || deAntes && espadaDelCambio(z))) {
				if (z.getEquippedStack(EquipmentSlot.MAINHAND).isOf(Items.IRON_SWORD)) {
					z.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
				}
				z.removeCommandTag(TAG_ESPADA);
			}
			if (!Cambios.activo("zombies-pico-diamante") && (z.getCommandTags().contains(TAG_PICO) || deAntes)) {
				for (EquipmentSlot mano : new EquipmentSlot[] {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) {
					if (z.getEquippedStack(mano).isOf(Items.DIAMOND_PICKAXE)) {
						z.equipStack(mano, ItemStack.EMPTY);
					}
				}
				z.removeCommandTag(TAG_PICO);
			}
			if (!Cambios.activo("zombies-inteligentes")) {
				EntityAttributeInstance vel = z.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
				if (vel != null && vel.getModifier(VELOCIDAD_INTELIGENTE) != null) {
					vel.removeModifier(VELOCIDAD_INTELIGENTE);
				}
			}
		}
	}

	private static boolean espadaDelCambio(ZombieEntity z) {
		ItemStack m = z.getEquippedStack(EquipmentSlot.MAINHAND);
		if (!m.isOf(Items.IRON_SWORD)) {
			return false;
		}
		RegistryEntry<Enchantment> filo = z.getWorld().getRegistryManager().getWrapperOrThrow(RegistryKeys.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS);
		return EnchantmentHelper.getLevel(filo, m) >= 5;
	}

	// ---------- al aparecer ----------

	private static void alCargar(Entity entidad, ServerWorld w) {
		Recursos.alCargar(entidad);
		boolean nuevo = !entidad.getCommandTags().contains(TAG_VISTO);
		if (entidad instanceof MobEntity && nuevo) {
			entidad.addCommandTag(TAG_VISTO);
		}
		revertir(entidad);
		if (entidad instanceof CreeperEntity c) {
			if (Cambios.activo("creepers-electricos")) {
				electrificar(c);
			}
		} else if (entidad instanceof SpiderEntity a) {
			potenciarArana(a);
		} else if (entidad instanceof EndermiteEntity m) {
			if (Cambios.activo("endermites-fuertes")) {
				endermite(m);
			}
		} else if (entidad instanceof ZombieEntity z && comun(z)) {
			if (Cambios.activo("zombies-mejorados")) {
				mejorar(z, nuevo);
			} else if (nuevo && !z.getCommandTags().contains(TAG_TREPADOR) && !z.getCommandTags().contains(TAG_NORMAL)
				&& Cambios.activo("zombies-trepadores")) {
				z.addCommandTag(z.getRandom().nextBoolean() ? TAG_TREPADOR : TAG_NORMAL);
			}
			if (nuevo && Cambios.activo("zombies-pico-diamante")) {
				EquipmentSlot mano = Cambios.activo("zombies-mejorados") ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND;
				if (!z.getEquippedStack(mano).isOf(Items.DIAMOND_PICKAXE)) {
					z.equipStack(mano, new ItemStack(Items.DIAMOND_PICKAXE));
					z.addCommandTag(TAG_PICO);
				}
			}
		}
	}

	private static boolean comun(ZombieEntity z) {
		return z.getType() == EntityType.ZOMBIE || z.getType() == EntityType.HUSK;
	}

	private static void electrificar(CreeperEntity c) {
		if (c.getType() == EntityType.CREEPER && !c.shouldRenderOverlay()) {
			NbtCompound n = new NbtCompound();
			c.writeCustomDataToNbt(n);
			n.putBoolean("powered", true);
			c.readCustomDataFromNbt(n);
			c.addCommandTag(TAG_ELECTRICO);
		}
	}

	private static void endermite(EndermiteEntity m) {
		EntityAttributeInstance a = m.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
		if (a != null && a.getModifier(ATAQUE_FUERTE) == null) {
			// antes se cambiaba el daño base (y pisaba lo del panel); ahora es un extra que se puede quitar
			if (m.getCommandTags().contains(TAG_FUERTE)) {
				fabisafio.mobs.MobsVida.reaplicar(m);
			}
			a.addPersistentModifier(new EntityAttributeModifier(ATAQUE_FUERTE, ATAQUE_ENDERMITE_EXTRA, EntityAttributeModifier.Operation.ADD_VALUE));
		}
		m.addCommandTag(TAG_FUERTE);
	}

	private static void potenciarArana(SpiderEntity a) {
		efectoInfinito(a, StatusEffects.SPEED, Cambios.activo("aranas-cueva-overworld") ? 0 : -1);
		efectoInfinito(a, StatusEffects.STRENGTH, Cambios.activo("aranas-fuerza-iv") ? 3 : Cambios.activo("aranas-fuerza") ? 2 : -1);
	}

	/** Deja el efecto infinito de los cambios en ese nivel (-1 = sin efecto). Los efectos de los cambios no muestran partículas. */
	private static void efectoInfinito(LivingEntity e, RegistryEntry<StatusEffect> ef, int nivel) {
		StatusEffectInstance actual = e.getStatusEffect(ef);
		boolean delCambio = actual != null && actual.isInfinite() && !actual.shouldShowParticles();
		if (delCambio && actual.getAmplifier() != nivel) {
			e.removeStatusEffect(ef);
			actual = null;
		}
		if (nivel >= 0 && (actual == null || actual.getAmplifier() < nivel || !actual.isInfinite())) {
			e.addStatusEffect(new StatusEffectInstance(ef, -1, nivel, false, false));
		}
	}

	private static void mejorar(ZombieEntity z, boolean conEspada) {
		z.removeCommandTag(TAG_NORMAL);
		z.addCommandTag(TAG_TREPADOR);
		RegistryEntry<Enchantment> filo = z.getWorld().getRegistryManager().getWrapperOrThrow(RegistryKeys.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS);
		if (conEspada && EnchantmentHelper.getLevel(filo, z.getMainHandStack()) < 5) {
			ItemStack espada = new ItemStack(Items.IRON_SWORD);
			espada.addEnchantment(filo, 5);
			z.equipStack(EquipmentSlot.MAINHAND, espada);
			z.addCommandTag(TAG_ESPADA);
		}
	}

	// ---------- daño (lo llama LivingEntityMixin) ----------

	public static float alRecibirDano(LivingEntity victima, DamageSource s, float dano) {
		if (victima.getWorld().isClient() || dano <= 0.0F || !(victima instanceof PlayerEntity)) {
			return dano;
		}
		if (victima instanceof ServerPlayerEntity j) {
			dano = Danos.alRecibirDano(j, s, dano);
			dano = fabisafio.momento.Desafios.alRecibirDano(j, s, dano);
		}
		Entity fuente = s.getSource();
		if (fuente instanceof EndermanEntity && Cambios.activo("enderman-100-dano")) {
			dano = DANO_ENDERMAN;
		}
		if (fuente instanceof SpiderEntity && Cambios.activo("aranas-telarana")) {
			telarana(victima.getWorld(), victima.getBlockPos());
		}
		return dano;
	}

	/** Mobs ven a los invisibles: se anula lo que la invisibilidad le resta a la distancia de detección. */
	public static double visibilidad(LivingEntity visto, double v) {
		if (visto.isInvisible() && !visto.getWorld().isClient() && Cambios.activo("criaturas-detectan-invisibles")) {
			int piezas = 0, total = 0;
			for (ItemStack p : visto.getArmorItems()) {
				total++;
				if (!p.isEmpty()) {
					piezas++;
				}
			}
			double cobertura = total > 0 ? (double) piezas / total : 0.0;
			return v / (0.7 * Math.max(0.1, cobertura));
		}
		return v;
	}

	private static void alMorir(LivingEntity e, DamageSource s) {
		World w = e.getWorld();
		if (w.isClient()) {
			return;
		}
		if (e instanceof SpiderEntity && Cambios.activo("aranas-telarana")) {
			telarana(w, e.getBlockPos());
		}
		if (e instanceof WardenEntity && Cambios.activo("warden-sculk-shrieker")) {
			ItemEntity it = new ItemEntity(w, e.getX(), e.getY() + 0.5, e.getZ(), new ItemStack(Items.SCULK_SHRIEKER));
			it.setToDefaultPickupDelay();
			w.spawnEntity(it);
		}
	}

	private static void telarana(World w, BlockPos pos) {
		if (w.getGameRules().getBoolean(GameRules.DO_MOB_GRIEFING) && !Proteccion.protegido(w, pos)) {
			BlockState actual = w.getBlockState(pos);
			if ((actual.isAir() || actual.isReplaceable()) && actual.getFluidState().isEmpty()) {
				w.setBlockState(pos, Blocks.COBWEB.getDefaultState());
			}
		}
	}

	// ---------- perla y bloques ----------

	/** La perla aterrizó: 80 % de que a los 1,5 s salga un endermite donde está el jugador (como el panel anterior). */
	public static void perla(ServerPlayerEntity j) {
		if (!Cambios.activo("perla-endermite") || j.getRandom().nextFloat() >= PROB_PERLA) {
			return;
		}
		Cambios.despues(TICKS_PERLA, () -> {
			if (!j.isAlive() || j.isRemoved()) {
				return;
			}
			ServerWorld w = j.getServerWorld();
			EndermiteEntity m = EntityType.ENDERMITE.create(w);
			if (m != null) {
				m.refreshPositionAndAngles(j.getX(), j.getY(), j.getZ(), j.getYaw(), 0.0F);
				w.spawnEntity(m);
			}
		});
	}

	private static void alRomper(World world, PlayerEntity jugador, BlockPos pos) {
		if (!(world instanceof ServerWorld w) || !Cambios.activo("bloques-creepers") || jugador.isCreative() || jugador.isSpectator()
			|| w.getDifficulty() == Difficulty.PEACEFUL || w.getRandom().nextFloat() >= PROB_BLOQUE_CREEPER) {
			return;
		}
		CreeperEntity c = EntityType.CREEPER.create(w);
		if (c != null) {
			c.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, w.getRandom().nextFloat() * 360.0F, 0.0F);
			c.initialize(w, w.getLocalDifficulty(pos), SpawnReason.EVENT, null);
			c.setTarget(jugador);
			w.spawnEntity(c);
		}
	}

	private static void telaranaRota(World world, PlayerEntity jugador, BlockPos pos) {
		if (!(world instanceof ServerWorld w) || !Cambios.activo("aranas-telaranas") || w.getDifficulty() == Difficulty.PEACEFUL
			|| w.getRandom().nextFloat() >= PROB_ARANA_TELARANA) {
			return;
		}
		CaveSpiderEntity a = EntityType.CAVE_SPIDER.create(w);
		if (a != null) {
			a.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, w.getRandom().nextFloat() * 360.0F, 0.0F);
			a.setTarget(jugador);
			w.spawnEntity(a);
		}
	}

	// ---------- cada tick ----------

	/** Por jugador, cada 5 s: mobs que aparecen donde normalmente no salen (valores del prototipo). */
	public static void tickJugador(ServerPlayerEntity j) {
		Danos.tick(j);
		Recursos.tick(j);
		if (j.age % INTERVALO != 0 || j.isSpectator()) {
			return;
		}
		ServerWorld w = j.getServerWorld();
		if (w.getDifficulty() == Difficulty.PEACEFUL || !w.getGameRules().getBoolean(GameRules.DO_MOB_SPAWNING)) {
			return;
		}
		Random azar = w.getRandom();
		Box zona = j.getBoundingBox().expand(48.0);
		if (w.getRegistryKey() == World.NETHER) {
			if (azar.nextFloat() < 0.35F && Cambios.activo("zombies-nether")
				&& w.getEntitiesByClass(ZombieEntity.class, zona, z -> z.getType() == EntityType.ZOMBIE).size() < 8) {
				aparecerCerca(w, j, azar, EntityType.ZOMBIE, false, false, Integer.MAX_VALUE);
			}
			if (azar.nextFloat() < 0.25F && Cambios.activo("wither-skeleton-nether") && w.getNonSpectatingEntities(WitherSkeletonEntity.class, zona).size() < 4) {
				aparecerCerca(w, j, azar, EntityType.WITHER_SKELETON, false, false, Integer.MAX_VALUE);
			}
			if (azar.nextFloat() < 0.3F && Cambios.activo("blazes-nether") && w.getNonSpectatingEntities(BlazeEntity.class, zona).size() < MAX_BLAZES) {
				blaze(w, j, azar);
			}
			return;
		}
		if (w.getRegistryKey() != World.OVERWORLD) {
			return;
		}
		if (w.isNight()) {
			if (azar.nextFloat() < 0.25F && Cambios.activo("stray-overworld") && w.getNonSpectatingEntities(StrayEntity.class, zona).size() < 4) {
				aparecerCerca(w, j, azar, EntityType.STRAY, true, false, Integer.MAX_VALUE);
			}
			if (azar.nextFloat() < 0.25F && Cambios.activo("aranas-cueva-overworld") && w.getNonSpectatingEntities(CaveSpiderEntity.class, zona).size() < 4) {
				aparecerCerca(w, j, azar, EntityType.CAVE_SPIDER, true, false, Integer.MAX_VALUE);
			}
			if (azar.nextFloat() < 0.25F && Cambios.activo("wither-skeleton-noche") && w.getNonSpectatingEntities(WitherSkeletonEntity.class, zona).size() < 4) {
				aparecerCerca(w, j, azar, EntityType.WITHER_SKELETON, true, false, Integer.MAX_VALUE);
			}
			if (azar.nextFloat() < 0.25F && Cambios.activo("bogged-noche") && w.getNonSpectatingEntities(BoggedEntity.class, zona).size() < 4) {
				aparecerCerca(w, j, azar, EntityType.BOGGED, true, false, Integer.MAX_VALUE);
			}
		}
		if (w.getBiome(j.getBlockPos()).matchesKey(BiomeKeys.DEEP_DARK) && azar.nextFloat() < 0.04F && Cambios.activo("warden-deep-dark")) {
			warden(w, j, azar);
		}
		if (azar.nextFloat() < 0.25F && Cambios.activo("aranas-fuerza-iv") && w.getNonSpectatingEntities(CaveSpiderEntity.class, zona).size() < 4) {
			aparecerCerca(w, j, azar, EntityType.CAVE_SPIDER, false, true, Integer.MAX_VALUE);
		}
		if (j.getY() <= CAPA_INTELIGENTES && azar.nextFloat() < 0.25F && Cambios.activo("zombies-inteligentes")
			&& w.getEntitiesByClass(ZombieEntity.class, zona, z -> z.getCommandTags().contains(TAG_INTELIGENTE)).size() < 5) {
			ZombieEntity z = aparecerCerca(w, j, azar, EntityType.ZOMBIE, true, false, CAPA_INTELIGENTES);
			if (z != null) {
				z.addCommandTag(TAG_INTELIGENTE);
			}
		}
	}

	private static void blaze(ServerWorld w, ServerPlayerEntity j, Random azar) {
		for (int intento = 0; intento < 12; intento++) {
			double ang = azar.nextDouble() * Math.PI * 2.0;
			double dist = 14.0 + azar.nextDouble() * 14.0;
			double x = j.getX() + Math.cos(ang) * dist, y = j.getY() + azar.nextInt(9) - 3.0, z = j.getZ() + Math.sin(ang) * dist;
			BlockPos pos = BlockPos.ofFloored(x, y, z);
			if (w.canSetBlock(pos) && w.getFluidState(pos).isEmpty() && w.isSpaceEmpty(EntityType.BLAZE.getSpawnBox(x, y, z))) {
				BlazeEntity b = EntityType.BLAZE.create(w);
				if (b == null) {
					return;
				}
				b.refreshPositionAndAngles(x, y, z, azar.nextFloat() * 360.0F, 0.0F);
				b.initialize(w, w.getLocalDifficulty(pos), SpawnReason.NATURAL, null);
				w.spawnEntityAndPassengers(b);
				return;
			}
		}
	}

	/** Un Warden en el Deep Dark, a 18-32 bloques, si no hay otro a 64. */
	private static void warden(ServerWorld w, ServerPlayerEntity j, Random azar) {
		if (!w.getNonSpectatingEntities(WardenEntity.class, j.getBoundingBox().expand(64.0)).isEmpty()) {
			return;
		}
		for (int intento = 0; intento < 12; intento++) {
			double ang = azar.nextDouble() * Math.PI * 2.0;
			double dist = 18.0 + azar.nextDouble() * 14.0;
			int x = MathHelper.floor(j.getX() + Math.cos(ang) * dist), z = MathHelper.floor(j.getZ() + Math.sin(ang) * dist);
			int y0 = MathHelper.floor(j.getY()) + 6;
			for (int y = y0; y > y0 - 16; y--) {
				BlockPos pos = new BlockPos(x, y, z);
				BlockPos abajo = pos.down();
				if (w.getBlockState(abajo).isSideSolidFullSquare(w, abajo, Direction.UP) && w.getFluidState(pos).isEmpty()
					&& w.isSpaceEmpty(EntityType.WARDEN.getSpawnBox(x + 0.5, y, z + 0.5))) {
					if (w.getBiome(pos).matchesKey(BiomeKeys.DEEP_DARK) && !w.isSkyVisible(pos)) {
						WardenEntity wd = EntityType.WARDEN.create(w);
						if (wd == null) {
							return;
						}
						wd.refreshPositionAndAngles(x + 0.5, y, z + 0.5, azar.nextFloat() * 360.0F, 0.0F);
						wd.initialize(w, w.getLocalDifficulty(pos), SpawnReason.TRIGGERED, null);
						w.spawnEntityAndPassengers(wd);
						return;
					}
					break;
				}
			}
		}
	}

	private static <T extends MobEntity> T aparecerCerca(ServerWorld w, ServerPlayerEntity j, Random azar, EntityType<T> tipo, boolean oscuridad,
		boolean soloHielo, int maxY) {
		for (int intento = 0; intento < 12; intento++) {
			double ang = azar.nextDouble() * Math.PI * 2.0;
			double dist = 16.0 + azar.nextDouble() * 16.0;
			int x = MathHelper.floor(j.getX() + Math.cos(ang) * dist);
			int z = MathHelper.floor(j.getZ() + Math.sin(ang) * dist);
			int y0 = MathHelper.floor(j.getY()) + 6;
			if (!w.canSetBlock(new BlockPos(x, y0, z))) {
				continue;
			}
			for (int y = y0; y > y0 - 16; y--) {
				BlockPos pos = new BlockPos(x, y, z);
				BlockPos abajo = pos.down();
				boolean suelo = soloHielo ? w.getBlockState(abajo).isIn(BlockTags.ICE)
					: w.getBlockState(abajo).isSideSolidFullSquare(w, abajo, Direction.UP);
				if (suelo && y <= maxY && w.getFluidState(pos).isEmpty() && w.isSpaceEmpty(tipo.getSpawnBox(x + 0.5, y, z + 0.5))) {
					if (!oscuridad || HostileEntity.isSpawnDark(w, pos, azar)) {
						T m = tipo.create(w);
						if (m == null) {
							return null;
						}
						m.refreshPositionAndAngles(x + 0.5, y, z + 0.5, azar.nextFloat() * 360.0F, 0.0F);
						m.initialize(w, w.getLocalDifficulty(pos), SpawnReason.NATURAL, null);
						w.spawnEntityAndPassengers(m);
						return m;
					}
					break;
				}
			}
		}
		return null;
	}

	/** Lo llama ZombieEntityMixin en cada tick del servidor. */
	public static void tickZombie(ZombieEntity z) {
		if (!z.isAlive() || z.getWorld().isClient()) {
			return;
		}
		if (z.getCommandTags().contains(TAG_TREPADOR) && (Cambios.activo("zombies-trepadores") || Cambios.activo("zombies-mejorados"))) {
			trepador(z);
		}
		if (z.getCommandTags().contains(TAG_INTELIGENTE) && Cambios.activo("zombies-inteligentes")) {
			inteligente(z);
		}
	}

	private static void trepador(ZombieEntity z) {
		World w = z.getWorld();
		if (z.getFireTicks() > 0 && w.isDay() && !z.isInLava() && w.isSkyVisible(z.getBlockPos())) {
			z.extinguish();
		}
		LivingEntity obj = z.getTarget();
		if (obj != null && obj.isAlive() && z.squaredDistanceTo(obj) <= 576.0) {
			if (z.getNavigation().isIdle()) {
				z.getMoveControl().moveTo(obj.getX(), obj.getY(), obj.getZ(), 1.0);
			}
			if (z.horizontalCollision) {
				Vec3d v = z.getVelocity();
				z.setVelocity(v.x, 0.2, v.z);
				z.onLanding();
			}
		}
	}

	private static void inteligente(ZombieEntity z) {
		EntityAttributeInstance vel = z.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
		if (vel != null && vel.getModifier(VELOCIDAD_INTELIGENTE) == null) {
			vel.addPersistentModifier(new EntityAttributeModifier(VELOCIDAD_INTELIGENTE, 0.5, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE));
		}
		ServerWorld w = (ServerWorld) z.getWorld();
		LivingEntity obj = z.getTarget();
		if ((obj == null || !obj.isAlive()) && z.age % 20 == 0) {
			obj = w.getClosestPlayer(z.getX(), z.getY(), z.getZ(), 24.0, true);
			z.setTarget(obj);
		}
		if (obj == null || !obj.isAlive() || z.squaredDistanceTo(obj) > 576.0) {
			return;
		}
		if (z.getNavigation().isIdle()) {
			z.getMoveControl().moveTo(obj.getX(), obj.getY(), obj.getZ(), 1.0);
		}
		if (!w.getGameRules().getBoolean(GameRules.DO_MOB_GRIEFING)) {
			return;
		}
		double dx = obj.getX() - z.getX(), dz = obj.getZ() - z.getZ(), dy = obj.getY() - z.getY();
		double horizontal = Math.sqrt(dx * dx + dz * dz);
		BlockState piedra = Blocks.COBBLESTONE.getDefaultState();
		boolean subiendo = dy > 1.5;
		if (subiendo && horizontal >= 1.5) {
			if (z.age % PICAR == 0) {
				Direction rumbo = Direction.getFacing(dx, 0.0, dz);
				BlockPos pies = z.getBlockPos();
				BlockPos escalon = pies.offset(rumbo);
				romper(w, z, pies.up(2));
				romper(w, z, escalon.up(1));
				romper(w, z, escalon.up(2));
				colocar(w, escalon, piedra);
				if (z.isOnGround()) {
					z.getMoveControl().moveTo(escalon.getX() + 0.5, escalon.getY() + 1.0, escalon.getZ() + 0.5, 1.0);
					z.getJumpControl().setActive();
				}
			}
		} else {
			if (z.age % PICAR == 0) {
				abrirCamino(w, z, obj);
			}
			if (subiendo) {
				if (z.isOnGround()) {
					if (w.getBlockState(z.getBlockPos().up(2)).getCollisionShape(w, z.getBlockPos().up(2)).isEmpty()) {
						z.getJumpControl().setActive();
					}
				} else {
					colocar(w, BlockPos.ofFloored(z.getX(), z.getY() - 1.0, z.getZ()), piedra);
				}
			} else if (z.isOnGround() && z.age % 2 == 0 && dy > -2.0 && horizontal > 1.5) {
				BlockPos delante = BlockPos.ofFloored(z.getX() + dx / horizontal, z.getY(), z.getZ() + dz / horizontal);
				if (w.getBlockState(delante).isAir() && w.getBlockState(delante.down()).isAir()) {
					colocar(w, delante.down(), piedra);
				}
			}
		}
	}

	private static void abrirCamino(ServerWorld w, MobEntity m, LivingEntity obj) {
		double dx = obj.getX() - m.getX(), dz = obj.getZ() - m.getZ(), dy = obj.getY() - m.getY();
		double largo = Math.sqrt(dx * dx + dz * dz);
		List<BlockPos> c = new ArrayList<>();
		if (largo > 0.5) {
			double ux = dx / largo, uz = dz / largo;
			c.add(BlockPos.ofFloored(m.getX() + ux, m.getY(), m.getZ() + uz));
			c.add(BlockPos.ofFloored(m.getX() + ux, m.getY() + 1.0, m.getZ() + uz));
			if (dy > 1.5) {
				c.add(BlockPos.ofFloored(m.getX() + ux, m.getY() + 2.0, m.getZ() + uz));
			}
		}
		if (dy > 1.5) {
			c.add(BlockPos.ofFloored(m.getX(), m.getY() + 2.0, m.getZ()));
		} else if (dy < -1.5) {
			c.add(BlockPos.ofFloored(m.getX(), m.getY() - 1.0, m.getZ()));
		}
		for (BlockPos p : c) {
			romper(w, m, p);
		}
	}

	private static void romper(ServerWorld w, MobEntity m, BlockPos pos) {
		if (Proteccion.protegido(w, pos)) {
			return;
		}
		BlockState s = w.getBlockState(pos);
		float dureza = s.getHardness(w, pos);
		if (!s.isAir() && s.getFluidState().isEmpty() && dureza >= 0.0F && dureza <= DUREZA_ZOMBIE) {
			w.breakBlock(pos, false, m);
		}
	}

	private static void colocar(ServerWorld w, BlockPos pos, BlockState s) {
		if (Proteccion.protegido(w, pos)) {
			return;
		}
		BlockState actual = w.getBlockState(pos);
		if ((actual.isAir() || actual.isReplaceable()) && actual.getFluidState().isEmpty()) {
			w.setBlockState(pos, s);
			w.playSound(null, pos, s.getSoundGroup().getPlaceSound(), SoundCategory.BLOCKS, 1.0F, 0.8F);
		}
	}
}
