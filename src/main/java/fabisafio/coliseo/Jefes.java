package fabisafio.coliseo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MagmaCubeEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PiglinBruteEntity;
import net.minecraft.entity.mob.WitherSkeletonEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ItemStackParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

/**
 * Los tres jefes del coliseo (Brute gladiador, Gólem de magma y Rey Wither). Son mobs de Minecraft con su modelo original,
 * más grandes, y toda la lógica vive aquí: ataques con aviso, saltos, lava del suelo, guardia real, barras de vida...
 * Ningún jefe ni esbirro suelta nada: el botín está solo en los cofres.
 */
public final class Jefes {
	public interface AlMorir {
		void jefe(ServerWorld mundo, TipoJefe tipo, Vec3d pos);
	}

	/** Quien quiera enterarse de que un jefe cayó (los cofres del coliseo, las rejas...). */
	public static final List<AlMorir> AL_MORIR = new ArrayList<>();

	private static final Map<UUID, Jefe> JEFES = new HashMap<>();
	private static final Map<UUID, MobEntity> ESBIRROS = new HashMap<>();
	private static final DustParticleEffect ROJO = new DustParticleEffect(new Vector3f(1.0F, 0.1F, 0.05F), 1.6F);
	private static final DustParticleEffect AZUL = new DustParticleEffect(new Vector3f(0.25F, 0.55F, 1.0F), 1.8F);
	private static final DustParticleEffect NARANJA = new DustParticleEffect(new Vector3f(1.0F, 0.45F, 0.0F), 1.5F);

	private Jefes() {
	}

	public static String etiquetaGen(MinecraftServer s) {
		return "fab_g" + ColiseoDatos.get(s).gen;
	}

	public static void registrar() {
		ServerTickEvents.END_SERVER_TICK.register(Jefes::alTick);
		ServerLifecycleEvents.SERVER_STARTED.register(Jefes::restaurarSuelos);
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> {
			for (Jefe j : new ArrayList<>(JEFES.values())) {
				j.limpiarSuelos();
				j.barra.clearPlayers();
			}
			JEFES.clear();
			ESBIRROS.clear();
		});
		ServerEntityEvents.ENTITY_LOAD.register((e, w) -> {
			if (!(e instanceof MobEntity m) || !(w instanceof ServerWorld sw)) {
				return;
			}
			boolean esbirro = m.getCommandTags().contains("fab_esbirro");
			TipoJefe t = TipoJefe.de(m);
			if (!esbirro && t == null) {
				return;
			}
			if (!m.getCommandTags().contains(etiquetaGen(sw.getServer()))) {
				m.discard();
				return;
			}
			if (esbirro) {
				ESBIRROS.put(m.getUuid(), m);
			} else {
				JEFES.put(m.getUuid(), new Jefe(t, m, sw));
			}
		});
		ServerEntityEvents.ENTITY_UNLOAD.register((e, w) -> {
			ESBIRROS.remove(e.getUuid());
			Jefe j = JEFES.remove(e.getUuid());
			if (j != null) {
				j.limpiarSuelos();
				j.barra.clearPlayers();
			}
		});
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((v, fuente, dano) -> {
			Jefe j = JEFES.get(v.getUuid());
			if (j != null && j.fase && !j.muriendo && fuente.getAttacker() instanceof ServerPlayerEntity && v.getWorld() instanceof ServerWorld sw) {
				sw.spawnParticles(ParticleTypes.ENCHANTED_HIT, v.getX(), v.getY() + v.getHeight() * 0.5, v.getZ(), 6, 0.5, 0.6, 0.5, 0.2);
				Util.sonido(sw, v.getPos(), SoundEvents.ITEM_SHIELD_BLOCK, 1.0F, 1.3F);
			}
			return j == null || !j.inmune();
		});
		// El escudo del Brute refleja el 45 % del daño que recibe contra quien se lo hizo.
		ServerLivingEntityEvents.AFTER_DAMAGE.register((v, fuente, base, tomado, bloqueado) -> {
			Jefe j = JEFES.get(v.getUuid());
			if (j != null && j.guardia && !j.muriendo && fuente.getAttacker() instanceof ServerPlayerEntity p && p.isAlive()
				&& v.getWorld() instanceof ServerWorld sw) {
				float r = base * 0.45F;
				if (r > 0.0F) {
					p.damage(sw.getDamageSources().thorns(v), r);
					sw.spawnParticles(ParticleTypes.CRIT, p.getX(), p.getY() + p.getHeight() * 0.6, p.getZ(), 8, 0.3, 0.3, 0.3, 0.3);
					Util.sonido(sw, v.getPos(), SoundEvents.ITEM_SHIELD_BLOCK, 1.4F, 0.8F);
				}
			}
		});
		ServerLivingEntityEvents.ALLOW_DEATH.register((v, fuente, dano) -> {
			Jefe j = JEFES.get(v.getUuid());
			if (j != null) {
				j.empezarMuerte();
				return false;
			}
			if (v.getCommandTags().contains("fab_esbirro") && v.getWorld() instanceof ServerWorld w) {
				w.spawnParticles(ParticleTypes.POOF, v.getX(), v.getY() + v.getHeight() / 2, v.getZ(), 14, 0.3, 0.4, 0.3, 0.04);
				w.spawnParticles(ParticleTypes.SOUL, v.getX(), v.getY() + v.getHeight() / 2, v.getZ(), 5, 0.2, 0.4, 0.2, 0.03);
				v.discard();
				return false;
			}
			return true;
		});
	}

	/** Cuánto se multiplica el daño que recibe "v": la escala de los jefes (vida real 1024 vs efectiva), su escudo y los virotes de los ballesteros. */
	public static float factorDano(LivingEntity v, net.minecraft.entity.damage.DamageSource fuente) {
		float f = 1.0F;
		Jefe j = JEFES.get(v.getUuid());
		if (j != null) {
			f = (float) (TipoJefe.REAL / j.ef);
		} else if (fuente.getSource() instanceof net.minecraft.entity.projectile.PersistentProjectileEntity
			&& fuente.getAttacker() instanceof MobEntity a && a.getCommandTags().contains("fab_ballestero")) {
			f = 2.0F;
		}
		return f;
	}

	private static void restaurarSuelos(MinecraftServer server) {
		ColiseoDatos d = ColiseoDatos.get(server);
		for (ColiseoDatos.Pendiente p : new ArrayList<>(d.pendientes)) {
			ServerWorld w = server.getWorld(RegistryKey.of(RegistryKeys.WORLD, Identifier.of(p.dimension())));
			if (w != null) {
				w.setBlockState(p.pos(), p.estado());
			}
		}
		d.pendientes.clear();
		d.markDirty();
	}

	// ---------------------------------------------------------------- invocar y borrar

	public static MobEntity invocar(ServerWorld w, Vec3d pos, TipoJefe tipo) {
		MobEntity m;
		switch (tipo) {
			case BRUTE -> {
				PiglinBruteEntity b = EntityType.PIGLIN_BRUTE.create(w);
				if (b == null) {
					return null;
				}
				b.refreshPositionAndAngles(pos.x, pos.y, pos.z, 0.0F, 0.0F);
				b.initialize(w, w.getLocalDifficulty(BlockPos.ofFloored(pos)), SpawnReason.COMMAND, null);
				Esbirros.attr(b, EntityAttributes.GENERIC_SCALE, 4.1);
				Esbirros.attr(b, EntityAttributes.GENERIC_ATTACK_DAMAGE, 6.0);
				Esbirros.attr(b, EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.36);
				// El equipo de gladiador (galea, coraza, capa, escudo) lo dibuja el cliente (GladiadorKit); aquí solo la jabalina.
				b.equipStack(EquipmentSlot.HEAD, ItemStack.EMPTY);
				b.equipStack(EquipmentSlot.CHEST, ItemStack.EMPTY);
				b.equipStack(EquipmentSlot.LEGS, ItemStack.EMPTY);
				b.equipStack(EquipmentSlot.FEET, ItemStack.EMPTY);
				b.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Jabalinas.JABALINA));
				b.equipStack(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
				m = b;
			}
			case GOLEM -> {
				MagmaCubeEntity g = EntityType.MAGMA_CUBE.create(w);
				if (g == null) {
					return null;
				}
				g.refreshPositionAndAngles(pos.x, pos.y + 0.3, pos.z, 0.0F, 0.0F);
				g.setSize(16, true);
				Esbirros.attr(g, EntityAttributes.GENERIC_ATTACK_DAMAGE, 8.0);
				g.setAiDisabled(true);
				m = g;
			}
			default -> {
				WitherSkeletonEntity r = EntityType.WITHER_SKELETON.create(w);
				if (r == null) {
					return null;
				}
				r.refreshPositionAndAngles(pos.x, pos.y, pos.z, 0.0F, 0.0F);
				r.initialize(w, w.getLocalDifficulty(BlockPos.ofFloored(pos)), SpawnReason.COMMAND, null);
				Esbirros.attr(r, EntityAttributes.GENERIC_SCALE, 3.33);
				Esbirros.attr(r, EntityAttributes.GENERIC_ATTACK_DAMAGE, 12.0);
				Esbirros.attr(r, EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.34);
				r.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_SWORD));
				r.equipStack(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
				r.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
				m = r;
			}
		}
		Esbirros.attr(m, EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0);
		Esbirros.vida(m, TipoJefe.REAL);
		m.setCustomName(Text.literal(tipo.nombre));
		m.setCustomNameVisible(false);
		m.setPersistent();
		Esbirros.sinBotin(m);
		m.addCommandTag(tipo.tag());
		m.addCommandTag(etiquetaGen(w.getServer()));
		w.spawnEntity(m);
		Util.sonido(w, pos, SoundEvents.ENTITY_WITHER_SPAWN, 1.4F, 0.6F);
		w.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, pos.x, pos.y + 1.0, pos.z, 1, 0.0, 0.0, 0.0, 0.0);
		return m;
	}

	/** El palo de borrado: quita todos los jefes y esbirros (también los que están en chunks sin cargar, al cargarse). */
	public static int purgar(MinecraftServer server) {
		int n = 0;
		for (Jefe j : new ArrayList<>(JEFES.values())) {
			j.limpiarSuelos();
			j.barra.clearPlayers();
			j.e.discard();
			n++;
		}
		for (MobEntity m : new ArrayList<>(ESBIRROS.values())) {
			m.discard();
			n++;
		}
		n += PenisFinal.purgar();
		JEFES.clear();
		ESBIRROS.clear();
		ColiseoDatos d = ColiseoDatos.get(server);
		d.gen++;
		d.markDirty();
		restaurarSuelos(server);
		return n;
	}

	static int numEsbirros() {
		return ESBIRROS.size();
	}

	public static boolean hayJefe(TipoJefe t) {
		for (Jefe j : JEFES.values()) {
			if (j.tipo == t && !j.muriendo) {
				return true;
			}
		}
		return false;
	}

	// ---------------------------------------------------------------- bucle

	private static void alTick(MinecraftServer server) {
		if (JEFES.isEmpty() && ESBIRROS.isEmpty()) {
			return;
		}
		for (Jefe j : new ArrayList<>(JEFES.values())) {
			if (j.e.isRemoved()) {
				j.limpiarSuelos();
				j.barra.clearPlayers();
				JEFES.remove(j.e.getUuid());
				continue;
			}
			try {
				j.tick();
			} catch (RuntimeException ex) {
				org.slf4j.LoggerFactory.getLogger("fabisafio").warn("Coliseo: fallo en el jefe {}", j.tipo.id, ex);
			}
		}
		if (server.getTicks() % 20 == 0) {
			Set<UUID> fuera = new HashSet<>();
			for (Map.Entry<UUID, MobEntity> en : ESBIRROS.entrySet()) {
				MobEntity m = en.getValue();
				if (m.isRemoved()) {
					fuera.add(en.getKey());
				} else if (m.getWorld() instanceof ServerWorld w && (m.getTarget() == null || !m.getTarget().isAlive())) {
					ServerPlayerEntity p = Util.masCercano(w, m.getPos(), 40.0);
					if (p != null) {
						Esbirros.forzarObjetivo(m, p);
					}
				}
			}
			fuera.forEach(ESBIRROS::remove);
		}
	}

	// ---------------------------------------------------------------- un jefe

	private static final class Tile {
		final BlockPos pos;
		final BlockState original;
		int t;

		Tile(BlockPos pos, BlockState original) {
			this.pos = pos;
			this.original = original;
		}
	}

	private static final class Jefe {
		final TipoJefe tipo;
		final MobEntity e;
		final ServerWorld w;
		final ServerBossBar barra;
		int t;
		/** 0 libre; el significado de los demás depende del jefe. */
		int accion;
		int accionT;
		int cd = 50;
		int ultimo = -1;
		int aire;
		boolean muriendo;
		int muerteT;
		int guardiaT;
		double dirX;
		double dirZ;
		LivingEntity objetivo;
		final List<Tile> tiles = new ArrayList<>();
		int lavaCd = 60;
		int golpeCd = 300;
		/** Vida efectiva (la real del jefe está fija en 1024 y el daño se escala). */
		double ef;
		int cdBarrido;
		final Set<UUID> tocados = new HashSet<>();
		double recorrido;
		Vec3d embInicio = Vec3d.ZERO;
		LivingEntity jabObj;
		Vec3d jabDestino = Vec3d.ZERO;
		Vec3d jabOrigen = Vec3d.ZERO;
		int vueloT;
		int colaGlad;
		int colaBall;
		int oleadaIdx;
		boolean guardia;
		int cdGuardia = 60;
		/** Fase de los gladiadores (a 66 % y 33 %): invulnerable mientras quedan escoltas, con un tope de tiempo por si alguno se atasca. */
		boolean fase;
		int faseT;

		Jefe(TipoJefe tipo, MobEntity e, ServerWorld w) {
			this.tipo = tipo;
			this.e = e;
			this.w = w;
			this.ef = tipo.vida(1);
			if (e.getMaxHealth() != (float) TipoJefe.REAL) {
				double fr = e.getMaxHealth() > 0 ? e.getHealth() / e.getMaxHealth() : 1.0;
				Esbirros.attr(e, EntityAttributes.GENERIC_MAX_HEALTH, TipoJefe.REAL);
				e.setHealth((float) (TipoJefe.REAL * fr));
			}
			this.barra = new ServerBossBar(Text.literal(tipo.nombre).formatted(Formatting.BOLD), tipo.color, BossBar.Style.NOTCHED_20);
			barra.setDarkenSky(false);
			barra.setThickenFog(false);
			if (tipo == TipoJefe.REY && e.getCommandTags().contains("fab_guardia")) {
				barra.setColor(BossBar.Color.BLUE);
			}
		}

		boolean tag(String s) {
			return e.getCommandTags().contains(s);
		}

		boolean inmune() {
			return muriendo || tag("fab_guardia") || fase;
		}

		float frac() {
			return e.getHealth() / e.getMaxHealth();
		}

		double distancia() {
			return objetivo == null ? 99.0 : Math.hypot(objetivo.getX() - e.getX(), objetivo.getZ() - e.getZ());
		}

		/** Quieto del todo mientras avisa o se prepara. */
		void congelar() {
			e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 4, 7, false, false, false));
			e.getNavigation().stop();
		}

		void mirar(float paso) {
			if (objetivo != null) {
				Util.girar(e, objetivo.getX() - e.getX(), objetivo.getZ() - e.getZ(), paso);
			}
		}

		int jitter(int min, int max) {
			return min + w.random.nextInt(Math.max(1, max - min + 1));
		}

		/** Elige entre las opciones por peso; nunca repite la última si hay otra posible. */
		int elegir(int[] pesos) {
			int otros = 0;
			for (int i = 0; i < pesos.length; i++) {
				if (i != ultimo) {
					otros += pesos[i];
				}
			}
			boolean evitar = otros > 0;
			int total = evitar ? otros : (ultimo >= 0 && ultimo < pesos.length ? pesos[ultimo] : 0);
			if (total <= 0) {
				return -1;
			}
			int r = w.random.nextInt(total);
			for (int i = 0; i < pesos.length; i++) {
				int p = evitar && i == ultimo ? 0 : pesos[i];
				r -= p;
				if (r < 0) {
					ultimo = i;
					return i;
				}
			}
			return -1;
		}

		void tick() {
			t++;
			if (t % 10 == 0) {
				actualizarBarra();
			}
			if (muriendo) {
				tickMuerte();
				return;
			}
			if (t % 20 == 0) {
				escalarVida();
			}
			objetivo = Util.masCercano(w, e.getPos(), 64.0);
			if (t % 30 == 0 && objetivo != null && e instanceof MobEntity m && tipo != TipoJefe.GOLEM) {
				Esbirros.forzarObjetivo(m, objetivo);
			}
			switch (tipo) {
				case BRUTE -> brute();
				case GOLEM -> golem();
				default -> rey();
			}
			if (tipo == TipoJefe.GOLEM) {
				tickSuelos();
			}
		}

		String nombreBarra = "";

		void actualizarBarra() {
			barra.setPercent(MathHelper.clamp(frac(), 0.0F, 1.0F));
			if (tipo == TipoJefe.BRUTE) {
				// El cliente lee el escudo y los gladiadores que faltan del nombre de la barra (separador invisible U+2063).
				String nuevo = escudoActivo() ? tipo.nombre + "\u2063E" + (fase ? colaGlad + colaBall + numEsbirros() : 0) : tipo.nombre;
				if (!nuevo.equals(nombreBarra)) {
					nombreBarra = nuevo;
					barra.setName(Text.literal(nuevo).formatted(Formatting.BOLD));
				}
			}
			Vec3d c = e.getPos();
			for (ServerPlayerEntity p : w.getPlayers()) {
				if (p.squaredDistanceTo(c) <= 90.0 * 90.0) {
					barra.addPlayer(p);
				} else {
					barra.removePlayer(p);
				}
			}
		}

		/** Más jugadores peleando, más vida efectiva (solo sube; lo ya quitado se conserva). */
		void escalarVida() {
			int n = Util.luchadores(w, e.getPos(), 64.0).size();
			double nuevo = tipo.vida(n);
			if (nuevo > ef + 0.5) {
				double hpEf = e.getHealth() / TipoJefe.REAL * ef + (nuevo - ef);
				ef = nuevo;
				e.setHealth((float) Math.min(TipoJefe.REAL, hpEf / ef * TipoJefe.REAL));
			}
		}

		/** El escudo morado del Brute mientras queden gladiadores suyos. */
		boolean escudoActivo() {
			return tipo == TipoJefe.BRUTE && (guardia || fase);
		}

		/** Empieza una fase: grita, invoca a los gladiadores y queda invulnerable hasta que caigan todos. */
		void activarFase(String marca) {
			e.addCommandTag(marca);
			guardia(false);
			fase = true;
			faseT = 0;
			accion = 4;
			accionT = 44;
			e.setVelocity(0.0, e.getVelocity().y, 0.0);
			e.velocityModified = true;
		}

		/** Alza o baja el escudo: el cliente lo sabe por un nombre invisible (U+2063 «G») y mueve el escudo del kit. */
		void guardia(boolean on) {
			if (guardia == on) {
				return;
			}
			guardia = on;
			e.setCustomName(on ? Text.literal("\u2063G") : null);
			e.setCustomNameVisible(false);
			if (on) {
				Util.sonido(w, e.getPos(), SoundEvents.ITEM_SHIELD_BLOCK, 1.6F, 0.6F);
			}
		}

		// ------------------------------------------------------------ muerte

		void empezarMuerte() {
			if (muriendo) {
				return;
			}
			muriendo = true;
			muerteT = 0;
			fase = false;
			guardia(false);
			e.setHealth(1.0F);
			barra.setPercent(0.0F);
			e.removeCommandTag("fab_guardia");
			e.setAttacking(false);
			Util.sonido(w, e.getPos(), SoundEvents.ENTITY_WITHER_DEATH, 2.0F, 0.7F);
		}

		void tickMuerte() {
			muerteT++;
			congelar();
			double h = e.getHeight();
			double an = e.getWidth();
			w.spawnParticles(ParticleTypes.LARGE_SMOKE, e.getX(), e.getY() + h * 0.5, e.getZ(), 4, an * 0.4, h * 0.35, an * 0.4, 0.02);
			w.spawnParticles(tipo == TipoJefe.GOLEM ? ParticleTypes.FLAME : ParticleTypes.SOUL, e.getX(), e.getY() + h * 0.5, e.getZ(), 5, an * 0.45, h * 0.4, an * 0.45, 0.04);
			if (muerteT % 12 == 0) {
				Util.sonido(w, e.getPos(), SoundEvents.ENTITY_GENERIC_EXPLODE, 1.2F, 0.6F + w.random.nextFloat() * 0.3F);
				w.spawnParticles(ParticleTypes.EXPLOSION, e.getX() + (w.random.nextDouble() - 0.5) * an, e.getY() + w.random.nextDouble() * h, e.getZ() + (w.random.nextDouble() - 0.5) * an, 1, 0, 0, 0, 0);
				Util.sacudida(w, e.getPos(), 1.6F, 40.0);
			}
			if (muerteT >= 56) {
				Vec3d p = e.getPos();
				w.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, p.x, p.y + h * 0.5, p.z, 3, an * 0.3, h * 0.3, an * 0.3, 0.0);
				w.spawnParticles(ParticleTypes.TOTEM_OF_UNDYING, p.x, p.y + h * 0.5, p.z, 80, an * 0.5, h * 0.5, an * 0.5, 0.4);
				Util.sonido(w, p, SoundEvents.ENTITY_GENERIC_EXPLODE, 2.0F, 0.5F);
				Util.sacudida(w, p, 4.0F, 60.0);
				Util.mensaje(w, p, 90.0, Text.literal("¡" + tipo.nombre + " derrotado!").formatted(Formatting.GOLD, Formatting.BOLD));
				for (MobEntity m : new ArrayList<>(ESBIRROS.values())) {
					if (m.getWorld() == w && m.squaredDistanceTo(p) < 90.0 * 90.0) {
						w.spawnParticles(ParticleTypes.POOF, m.getX(), m.getY() + 0.8, m.getZ(), 12, 0.3, 0.5, 0.3, 0.04);
						m.discard();
					}
				}
				limpiarSuelos();
				barra.clearPlayers();
				JEFES.remove(e.getUuid());
				e.discard();
				for (AlMorir a : AL_MORIR) {
					a.jefe(w, tipo, p);
				}
			}
		}

		// ------------------------------------------------------------ BRUTE
		// acciones: 0 libre, 3 aviso de la clavada, 4 grito, 5 aviso del barrido, 6 aviso de la embestida, 7 embistiendo,
		// 8 aviso de la jabalina, 9 jabalina en vuelo. Casi todo es de área: si uno aguanta el golpe, los demás también lo sufren.

		void brute() {
			oleadas();
			float f = frac();
			if (!fase) {
				if (!tag("fab_inv1") && f <= 0.66F) {
					activarFase("fab_inv1");
				} else if (!tag("fab_inv2") && f <= 0.33F) {
					activarFase("fab_inv2");
				}
			} else if (accion != 4) {
				faseT++;
				boolean sin = colaGlad + colaBall <= 0 && numEsbirros() <= 0;
				if ((sin && faseT > 40) || faseT > 2400) {
					fase = false;
					colaGlad = 0;
					colaBall = 0;
					Util.sonido(w, e.getPos(), SoundEvents.ITEM_SHIELD_BREAK, 1.6F, 0.7F);
					w.spawnParticles(ParticleTypes.END_ROD, e.getX(), e.getY() + e.getHeight() * 0.5, e.getZ(), 30, e.getWidth() * 0.5, e.getHeight() * 0.4, e.getWidth() * 0.5, 0.15);
					cd = Math.min(cd, 20);
				}
			}
			if (objetivo == null && accion != 4) {
				accion = 0;
				e.setAttacking(false);
				guardia(false);
				return;
			}
			if (t % 8 == 0 && escudoActivo()) {
				w.spawnParticles(ParticleTypes.WITCH, e.getX(), e.getY() + e.getHeight() * 0.5, e.getZ(), 10, e.getWidth() * 0.5, e.getHeight() * 0.4, e.getWidth() * 0.5, 0.02);
			}
			switch (accion) {
				case 0 -> {
					if (fase) {
						// con el escudo de fase puesto no hace otra cosa que perseguir y barrer
						if (cdBarrido > 0) {
							cdBarrido--;
						}
						if (cdBarrido <= 0 && objetivo != null && distancia() <= 8.0 + e.getWidth() / 2.0) {
							iniciar(5, jitter(10, 14));
						}
						return;
					}
					if (cdGuardia > 0) {
						cdGuardia--;
					} else if (cd > 0 || cdBarrido > 0) {
						// el escudo sale a menudo, en cuanto no está atacando
						iniciar(10, jitter(70, 100));
						guardia(true);
						return;
					}
					if (cdBarrido > 0) {
						cdBarrido--;
					}
					if (cd > 0) {
						// entre habilidades no se queda quieto: persigue y barre con la lanza
						cd--;
						if (cdBarrido <= 0 && distancia() <= 8.0 + e.getWidth() / 2.0) {
							iniciar(5, jitter(10, 14));
						}
						return;
					}
					double d = distancia();
					int c = elegir(new int[] {d <= 11.0 ? 7 : 0, d >= 7.0 && d <= 30.0 ? 5 : 0, d >= 10.0 ? 5 : 0});
					if (c == 0) {
						iniciar(3, jitter(18, 24));
					} else if (c == 1) {
						dirX = objetivo.getX() - e.getX();
						dirZ = objetivo.getZ() - e.getZ();
						iniciar(6, jitter(18, 24));
					} else if (c == 2) {
						jabObj = masLejano(40.0);
						jabDestino = jabObj.getPos();
						iniciar(8, 26);
					} else {
						cd = 10;
					}
				}
				case 3 -> {
					congelar();
					mirar(18.0F);
					e.setAttacking(true);
					if (accionT % 3 == 0) {
						Util.anillo(w, e.getPos(), 7.0 * (1.0 - accionT / 24.0), ROJO, 20);
					}
					if (--accionT <= 0) {
						e.swingHand(Hand.MAIN_HAND);
						e.setAttacking(false);
						golpeBrute();
						accion = 0;
						cd = jitter(45, 90);
						cdBarrido = 16;
					}
				}
				case 5 -> {
					e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 4, 3, false, false, false));
					mirar(35.0F);
					e.setAttacking(true);
					if (--accionT <= 0) {
						e.swingHand(Hand.MAIN_HAND);
						e.setAttacking(false);
						barridoBrute();
						accion = 0;
						cdBarrido = jitter(12, 22);
					}
				}
				case 6 -> {
					congelar();
					Util.girar(e, dirX, dirZ, 30.0F);
					e.setAttacking(true);
					double dn = Math.max(0.01, Math.hypot(dirX, dirZ));
					double ux = dirX / dn;
					double uz = dirZ / dn;
					if (accionT % 3 == 0) {
						for (int k = 2; k <= 16; k += 2) {
							for (int lado = -1; lado <= 1; lado += 2) {
								w.spawnParticles(ROJO, e.getX() + ux * k - uz * 2.5 * lado, e.getY() + 0.2, e.getZ() + uz * k + ux * 2.5 * lado, 1, 0.0, 0.0, 0.0, 0.0);
							}
						}
					}
					if (--accionT <= 0) {
						accion = 7;
						accionT = 0;
						tocados.clear();
						embInicio = e.getPos();
						Util.sonido(w, e.getPos(), SoundEvents.ENTITY_RAVAGER_ROAR, 1.6F, 0.7F);
					}
				}
				case 7 -> {
					accionT++;
					double dn = Math.max(0.01, Math.hypot(dirX, dirZ));
					e.setVelocity(dirX / dn * 0.85, e.getVelocity().y, dirZ / dn * 0.85);
					e.velocityModified = true;
					Util.girar(e, dirX, dirZ, 40.0F);
					recorrido = Math.hypot(e.getX() - embInicio.x, e.getZ() - embInicio.z);
					w.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, e.getX(), e.getY() + 0.2, e.getZ(), 2, 1.2, 0.0, 1.2, 0.01);
					double cuerpo = e.getWidth() / 2.0;
					for (ServerPlayerEntity p : Util.luchadores(w, e.getPos(), cuerpo + 5.0)) {
						if (tocados.contains(p.getUuid())) {
							continue;
						}
						double dist = Math.hypot(p.getX() - e.getX(), p.getZ() - e.getZ()) - cuerpo;
						if (dist <= 2.2 && Math.abs(p.getY() - e.getY()) < 4.5) {
							tocados.add(p.getUuid());
							Util.golpear(w, e, p, 50.0F, 1.3, 0.5);
						}
					}
					if (recorrido >= 14.0 || accionT > 40) {
						e.setVelocity(0.0, e.getVelocity().y, 0.0);
						e.velocityModified = true;
						Vec3d c = e.getPos();
						onda(c, 5.0, 35.0F, 1.6, 0.55);
						w.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, w.getBlockState(e.getBlockPos().down())), c.x, c.y + 0.2, c.z, 50, 2.5, 0.2, 2.5, 0.12);
						Util.sonido(w, c, SoundEvents.ENTITY_GENERIC_EXPLODE, 1.2F, 0.8F);
						Util.sacudida(w, c, 2.6F, 36.0);
						accion = 0;
						cd = jitter(50, 90);
						cdBarrido = 18;
					}
				}
				case 8 -> {
					congelar();
					e.setAttacking(true);
					if (jabObj == null || !jabObj.isAlive()) {
						jabObj = objetivo;
					}
					if (accionT > 8) {
						jabDestino = jabObj.getPos();
					}
					Util.girar(e, jabDestino.x - e.getX(), jabDestino.z - e.getZ(), 30.0F);
					if (accionT % 3 == 0) {
						Util.anillo(w, jabDestino, 5.0, ROJO, 28);
					}
					if (--accionT <= 0) {
						e.swingHand(Hand.MAIN_HAND);
						e.setAttacking(false);
						jabOrigen = e.getPos().add(0.0, e.getHeight() * 0.8, 0.0);
						vueloT = 0;
						accion = 9;
						Util.sonido(w, e.getPos(), SoundEvents.ITEM_TRIDENT_THROW.value(), 2.0F, 0.6F);
					}
				}
				case 9 -> {
					vueloT++;
					double p = Math.min(1.0, vueloT / 12.0);
					Vec3d pos = jabOrigen.lerp(jabDestino, p).add(0.0, Math.sin(p * Math.PI) * 2.5, 0.0);
					w.spawnParticles(new ItemStackParticleEffect(ParticleTypes.ITEM, new ItemStack(Jabalinas.JABALINA)), pos.x, pos.y, pos.z, 3, 0.1, 0.1, 0.1, 0.02);
					w.spawnParticles(ParticleTypes.CRIT, pos.x, pos.y, pos.z, 4, 0.2, 0.2, 0.2, 0.05);
					if (vueloT >= 12) {
						impactoJabalina();
						accion = 0;
						cd = jitter(50, 90);
						cdBarrido = 20;
					}
				}
				case 10 -> {
					// Escudo en alto: sigue avanzando despacio hacia ti y refleja parte del daño (ver AFTER_DAMAGE).
					e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 4, 1, false, false, false));
					mirar(25.0F);
					if (cd > 0) {
						cd--;
					}
					if (cdBarrido > 0) {
						cdBarrido--;
					}
					if (--accionT <= 0) {
						guardia(false);
						accion = 0;
						cdGuardia = jitter(60, 100);
					}
				}
				default -> {
					congelar();
					e.setAttacking(true);
					if (accionT % 4 == 0) {
						w.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, e.getX(), e.getY() + 1.0, e.getZ(), 6, 3.0, 2.0, 3.0, 0.05);
					}
					if (accionT == 40) {
						Util.sonido(w, e.getPos(), SoundEvents.ENTITY_PIGLIN_BRUTE_ANGRY, 2.0F, 0.5F);
						Util.sacudida(w, e.getPos(), 2.0F, 30.0);
					}
					if (--accionT <= 0) {
						e.setAttacking(false);
						invocarGladiadores();
						accion = 0;
						cd = 50;
						cdBarrido = 30;
					}
				}
			}
		}

		void iniciar(int a, int ticks) {
			accion = a;
			accionT = ticks;
		}

		/** El jugador más lejano (para la jabalina); si ninguno está a más de 10 bloques, el objetivo de siempre. */
		LivingEntity masLejano(double radio) {
			LivingEntity mejor = objetivo;
			double dm = -1.0;
			for (ServerPlayerEntity p : Util.luchadores(w, e.getPos(), radio)) {
				double d = Math.hypot(p.getX() - e.getX(), p.getZ() - e.getZ());
				if (d > dm) {
					dm = d;
					mejor = p;
				}
			}
			return mejor;
		}

		/** El ataque de siempre: un barrido ancho con la lanza delante; pega a todos los del abanico. */
		void barridoBrute() {
			double alcance = 7.5 + e.getWidth() / 2.0;
			float yaw = e.getYaw();
			for (ServerPlayerEntity p : Util.luchadores(w, e.getPos(), alcance + 3.0)) {
				if (Util.enCono(e, yaw, p, alcance, 60.0)) {
					Util.golpear(w, e, p, 30.0F, 1.1, 0.35);
				}
			}
			double rad = Math.toRadians(yaw);
			for (int k = 3; k <= 7; k += 2) {
				w.spawnParticles(ParticleTypes.SWEEP_ATTACK, e.getX() - Math.sin(rad) * k, e.getY() + 1.6, e.getZ() + Math.cos(rad) * k, 1, 0.0, 0.0, 0.0, 0.0);
			}
			Util.sonido(w, e.getPos(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.6F, 0.6F);
			Util.sacudida(w, e.getPos(), 0.8F, 20.0);
		}

		void golpeBrute() {
			Vec3d c = e.getPos();
			onda(c, 7.0, 50.0F, 1.8, 0.6);
			w.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, w.getBlockState(e.getBlockPos().down())), c.x, c.y + 0.2, c.z, 60, 3.0, 0.2, 3.0, 0.12);
			w.spawnParticles(ParticleTypes.SWEEP_ATTACK, c.x, c.y + 1.2, c.z, 5, 2.5, 0.4, 2.5, 0.0);
			Util.sonido(w, c, SoundEvents.ENTITY_GENERIC_EXPLODE, 1.2F, 0.9F);
			Util.sonido(w, c, SoundEvents.BLOCK_ANVIL_LAND, 1.0F, 0.6F);
			Util.sacudida(w, c, 3.4F, 36.0);
		}

		/** La jabalina del jefe al clavarse: explota en 5 bloques alrededor del punto. */
		void impactoJabalina() {
			Vec3d c = jabDestino;
			for (ServerPlayerEntity p : Util.luchadores(w, c, 7.0)) {
				double dx = p.getX() - c.x;
				double dz = p.getZ() - c.z;
				double d = Math.hypot(dx, dz);
				if (d <= 5.0 && Math.abs(p.getY() - c.y) < 4.0) {
					p.damage(w.getDamageSources().mobAttack(e), 50.0F);
					double n = Math.max(0.1, d);
					p.addVelocity(dx / n * 1.3, 0.55, dz / n * 1.3);
					p.velocityModified = true;
				}
			}
			Jabalinas.impacto(w, c, 5.0);
			Util.sacudida(w, c, 2.4F, 36.0);
		}

		/** Daño redondo alrededor (desde el borde del cuerpo, no desde el centro). */
		void onda(Vec3d c, double radio, float dano, double empuje, double arriba) {
			double cuerpo = e.getWidth() / 2.0;
			for (ServerPlayerEntity p : Util.luchadores(w, c, radio + cuerpo + 2.0)) {
				double d = Math.hypot(p.getX() - c.x, p.getZ() - c.z) - cuerpo;
				if (d <= radio && Math.abs(p.getY() - c.y) < 4.5) {
					Util.golpear(w, e, p, dano, empuje * (1.0 - 0.4 * d / radio), arriba);
				}
			}
		}

		/** El grito: pulso que empuja a todos y trae a los gladiadores en oleadas (2 gladiadores y 3 ballesteros por jugador). */
		void invocarGladiadores() {
			Vec3d c = e.getPos();
			Util.sonido(w, c, SoundEvents.ENTITY_EVOKER_PREPARE_SUMMON, 1.5F, 0.6F);
			Util.anillo(w, c, 9.0, AZUL, 48);
			for (ServerPlayerEntity p : Util.luchadores(w, c, 9.0 + e.getWidth() / 2.0)) {
				Util.golpear(w, e, p, 12.0F, 1.6, 0.6);
				p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 40, 1));
			}
			int n = Math.max(1, Util.luchadores(w, c, 64.0).size());
			colaGlad += 2 * n;
			colaBall += 3 * n;
		}

		/** Saca de la cola hasta 4 guerreros por segundo por las 4 esquinas, con un máximo de 40 vivos a la vez. */
		void oleadas() {
			if (colaGlad + colaBall <= 0 || t % 20 != 0) {
				return;
			}
			int libres = 40 - numEsbirros();
			if (libres <= 0) {
				return;
			}
			Vec3d c = e.getPos();
			for (int i = 0; i < Math.min(4, libres) && colaGlad + colaBall > 0; i++) {
				boolean glad = colaBall <= 0 || (colaGlad > 0 && colaGlad * 3 >= colaBall * 2);
				double a = (oleadaIdx++ % 4) * Math.PI / 2.0 + Math.PI / 4.0 + (w.random.nextDouble() - 0.5) * 0.5;
				double r = 14.0 + w.random.nextDouble() * 3.0;
				Vec3d s = Util.suelo(w, c.x + Math.cos(a) * r, c.y, c.z + Math.sin(a) * r);
				if (s == null) {
					s = Util.suelo(w, c.x + Math.cos(a) * 6.0, c.y, c.z + Math.sin(a) * 6.0);
				}
				if (s == null) {
					s = c;
				}
				MobEntity m = glad ? Esbirros.gladiador(w, s) : Esbirros.ballestero(w, s);
				if (glad) {
					colaGlad--;
				} else {
					colaBall--;
				}
				if (m != null) {
					w.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, s.x, s.y + 1.0, s.z, 24, 0.3, 0.8, 0.3, 0.05);
					if (objetivo != null) {
						Esbirros.forzarObjetivo(m, objetivo);
					}
				}
			}
		}

		// ------------------------------------------------------------ GÓLEM
		// acciones: 0 saltitos, 1 aviso del golpe, 2 en el aire del golpe

		void golem() {
			if (objetivo == null) {
				return;
			}
			boolean suelo = e.isOnGround();
			if (accion == 2) {
				aire++;
				mirar(8.0F);
				if (aire > 6 && suelo) {
					golpeGolem();
					accion = 0;
					aire = 0;
					golpeCd = frac() < 0.5F ? jitter(110, 190) : jitter(200, 320);
					cd = jitter(16, 30);
				} else if (aire > 140) {
					accion = 0;
					aire = 0;
				}
				return;
			}
			if (!suelo) {
				if (aire > 0) {
					aire++;
				}
				mirar(8.0F);
				return;
			}
			if (aire > 3) {
				aire = 0;
				pisoton();
				cd = jitter(8, 20);
			}
			golpeCd--;
			if (accion == 1) {
				e.setVelocity(0.0, 0.0, 0.0);
				mirar(20.0F);
				double ancho = e.getWidth() / 2.0;
				if (accionT % 2 == 0) {
					Util.anillo(w, e.getPos(), ancho * (1.1 - accionT / 40.0), NARANJA, 22);
				}
				if (--accionT <= 0) {
					double d = Math.max(1.0, distancia());
					double v = MathHelper.clamp(d / 18.0, 0.18, 0.5);
					e.setVelocity((objetivo.getX() - e.getX()) / d * v, 1.0, (objetivo.getZ() - e.getZ()) / d * v);
					e.velocityModified = true;
					accion = 2;
					aire = 1;
					Util.sonido(w, e.getPos(), SoundEvents.ENTITY_MAGMA_CUBE_JUMP, 2.0F, 0.5F);
				}
				return;
			}
			mirar(10.0F);
			if (cd > 0) {
				cd--;
				e.setVelocity(0.0, e.getVelocity().y, 0.0);
				return;
			}
			if (golpeCd <= 0 && distancia() < 20.0) {
				iniciar(1, jitter(14, 20));
				return;
			}
			double dx = objetivo.getX() - e.getX();
			double dz = objetivo.getZ() - e.getZ();
			double d = Math.max(0.5, Math.hypot(dx, dz));
			double desvio = (w.random.nextDouble() - 0.5) * 0.7;
			double cos = Math.cos(desvio);
			double sin = Math.sin(desvio);
			double ux = (dx * cos - dz * sin) / d;
			double uz = (dx * sin + dz * cos) / d;
			double v = d < 6.0 ? 0.28 : 0.5 + w.random.nextDouble() * 0.16;
			e.setVelocity(ux * v, 0.42 + w.random.nextDouble() * 0.1, uz * v);
			e.velocityModified = true;
			aire = 1;
		}

		/** Cada vez que el gólem aterriza de un salto normal. */
		void pisoton() {
			Vec3d c = e.getPos();
			onda(c, 3.0, 4.0F, 0.9, 0.35);
			w.spawnParticles(ParticleTypes.FLAME, c.x, c.y + 0.2, c.z, 18, e.getWidth() * 0.4, 0.1, e.getWidth() * 0.4, 0.05);
			Util.sacudida(w, c, 0.9F, 24.0);
		}

		void golpeGolem() {
			Vec3d c = e.getPos();
			double cuerpo = e.getWidth() / 2.0;
			double radio = 7.0;
			for (ServerPlayerEntity p : Util.luchadores(w, c, radio + cuerpo + 2.0)) {
				double d = Math.hypot(p.getX() - c.x, p.getZ() - c.z) - cuerpo;
				if (d <= radio && Math.abs(p.getY() - c.y) < 4.5) {
					p.damage(w.getDamageSources().explosion(e, e), 6.0F);
					p.setOnFireFor(5);
					Util.empujar(e, p, 1.3, 0.5);
				}
			}
			w.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 0.5, c.z, 2, 2.0, 0.2, 2.0, 0.0);
			Util.anillo(w, c, cuerpo + 1.0, ParticleTypes.FLAME, 30);
			Util.anillo(w, c, cuerpo + 4.0, ParticleTypes.FLAME, 40);
			Util.anillo(w, c, cuerpo + 6.5, ParticleTypes.LAVA, 30);
			w.spawnParticles(ParticleTypes.LAVA, c.x, c.y + 0.5, c.z, 40, cuerpo, 0.3, cuerpo, 0.4);
			Util.sonido(w, c, SoundEvents.ENTITY_GENERIC_EXPLODE, 2.0F, 0.7F);
			Util.sonido(w, c, SoundEvents.ENTITY_MAGMA_CUBE_SQUISH, 2.0F, 0.5F);
			Util.sacudida(w, c, 4.0F, 44.0);
			int cubos = 0;
			for (MobEntity m : ESBIRROS.values()) {
				if (m instanceof MagmaCubeEntity && m.getWorld() == w && m.squaredDistanceTo(c) < 60.0 * 60.0) {
					cubos++;
				}
			}
			for (int i = 0; i < 4 && cubos < 12; i++, cubos++) {
				double a = (i + w.random.nextDouble()) * Math.PI / 2.0;
				double r = cuerpo + 1.5 + w.random.nextDouble() * 2.5;
				Vec3d s = Util.suelo(w, c.x + Math.cos(a) * r, c.y, c.z + Math.sin(a) * r);
				if (s != null) {
					MagmaCubeEntity m = Esbirros.cuboMagma(w, s);
					if (m != null && objetivo != null) {
						Esbirros.forzarObjetivo(m, objetivo);
						m.setVelocity(Math.cos(a) * 0.3, 0.5, Math.sin(a) * 0.3);
					}
				}
			}
		}

		// -- suelo que se enciende: parpadea en rojo 2 s, es lava 3 s y vuelve a ser suelo

		void tickSuelos() {
			boolean fase2 = frac() < 0.5F;
			if (--lavaCd <= 0 && objetivo != null) {
				lavaCd = fase2 ? 18 : 28;
				nuevosSuelos(fase2 ? 9 : 5);
			}
			ColiseoDatos datos = null;
			for (java.util.Iterator<Tile> it = tiles.iterator(); it.hasNext();) {
				Tile s = it.next();
				if (!w.isChunkLoaded(s.pos)) {
					continue;
				}
				s.t++;
				if (s.t < 40) {
					if (s.t % 5 == 1) {
						boolean rojo = (s.t / 5) % 2 == 0;
						w.setBlockState(s.pos, rojo ? Blocks.RED_CONCRETE.getDefaultState() : s.original);
					}
					if (s.t % 4 == 0) {
						w.spawnParticles(ROJO, s.pos.getX() + 0.5, s.pos.getY() + 1.1, s.pos.getZ() + 0.5, 2, 0.3, 0.05, 0.3, 0.0);
					}
					if (s.t == 1) {
						Util.sonido(w, Vec3d.ofCenter(s.pos), SoundEvents.BLOCK_NOTE_BLOCK_BASEDRUM.value(), 0.5F, 1.6F);
					}
				} else if (s.t == 40) {
					w.setBlockState(s.pos, Blocks.LAVA.getDefaultState());
					w.spawnParticles(ParticleTypes.LAVA, s.pos.getX() + 0.5, s.pos.getY() + 1.2, s.pos.getZ() + 0.5, 6, 0.3, 0.1, 0.3, 0.0);
					Util.sonido(w, Vec3d.ofCenter(s.pos), SoundEvents.BLOCK_LAVA_POP, 0.9F, 0.8F);
				} else if (s.t >= 100) {
					w.setBlockState(s.pos, s.original);
					if (datos == null) {
						datos = ColiseoDatos.get(w.getServer());
					}
					datos.quitar(w.getRegistryKey().getValue().toString(), s.pos);
					it.remove();
				}
			}
		}

		void nuevosSuelos(int cuantos) {
			Vec3d c = e.getPos();
			ColiseoDatos datos = ColiseoDatos.get(w.getServer());
			String dim = w.getRegistryKey().getValue().toString();
			for (int i = 0; i < cuantos; i++) {
				for (int intento = 0; intento < 8; intento++) {
					double x;
					double z;
					if (w.random.nextInt(10) < 3 && objetivo != null) {
						x = objetivo.getX() + (w.random.nextDouble() - 0.5) * 7.0;
						z = objetivo.getZ() + (w.random.nextDouble() - 0.5) * 7.0;
					} else {
						double a = w.random.nextDouble() * Math.PI * 2.0;
						double r = 4.5 + w.random.nextDouble() * 6.5 + e.getWidth() / 2.0 - 2.0;
						x = c.x + Math.cos(a) * r;
						z = c.z + Math.sin(a) * r;
					}
					if (Math.hypot(x - c.x, z - c.z) < 4.5) {
						continue;
					}
					Vec3d s = Util.suelo(w, x, c.y, z);
					if (s == null) {
						continue;
					}
					BlockPos piso = BlockPos.ofFloored(s.x, s.y - 1, s.z);
					if (valido(piso)) {
						BlockState orig = w.getBlockState(piso);
						tiles.add(new Tile(piso, orig));
						datos.pend(dim, piso, orig);
						break;
					}
				}
			}
		}

		boolean valido(BlockPos p) {
			for (Tile s : tiles) {
				if (s.pos.equals(p)) {
					return false;
				}
			}
			BlockState b = w.getBlockState(p);
			if (b.isAir() || b.hasBlockEntity() || !b.isFullCube(w, p) || b.getHardness(w, p) < 0.0F) {
				return false;
			}
			for (Direction d : Direction.Type.HORIZONTAL) {
				if (w.getBlockState(p.offset(d)).isAir()) {
					return false;
				}
			}
			for (BlockPos q : BlockPos.iterate(p.add(-3, -1, -3), p.add(3, 3, 3))) {
				if (w.getBlockState(q).getBlock() instanceof ChestBlock) {
					return false;
				}
			}
			return true;
		}

		void limpiarSuelos() {
			if (tiles.isEmpty()) {
				return;
			}
			ColiseoDatos datos = ColiseoDatos.get(w.getServer());
			String dim = w.getRegistryKey().getValue().toString();
			for (Tile s : tiles) {
				w.setBlockState(s.pos, s.original);
				datos.quitar(dim, s.pos);
			}
			tiles.clear();
		}

		// ------------------------------------------------------------ REY WITHER
		// acciones: 1 aviso de barrido, 2 aviso de embestida, 3 embestida, 4 aviso de grito

		void rey() {
			if (tag("fab_guardia")) {
				tickGuardia();
				return;
			}
			if (!tag("fab_guardia_hecha") && frac() <= 0.5F) {
				e.addCommandTag("fab_guardia_hecha");
				e.addCommandTag("fab_guardia");
				guardiaT = 0;
				accion = 0;
				e.setAttacking(false);
				barra.setColor(BossBar.Color.BLUE);
				barra.setName(Text.literal("Rey Wither · Guardia real").formatted(Formatting.BOLD, Formatting.AQUA));
				Util.sonido(w, e.getPos(), SoundEvents.ENTITY_WITHER_SPAWN, 2.0F, 0.9F);
				Util.sacudida(w, e.getPos(), 3.0F, 50.0);
				Util.mensaje(w, e.getPos(), 80.0, Text.literal("El Rey Wither convoca a su guardia real...").formatted(Formatting.AQUA));
				return;
			}
			if (objetivo == null) {
				accion = 0;
				e.setAttacking(false);
				return;
			}
			switch (accion) {
				case 0 -> {
					if (cd > 0) {
						cd--;
						return;
					}
					double d = distancia();
					int c = elegir(new int[] {d <= 11.0 ? 6 : 0, d >= 6.0 && d <= 26.0 ? 4 : 0, d <= 12.0 ? 3 : 0});
					if (c == 0) {
						iniciar(1, jitter(18, 24));
					} else if (c == 1) {
						iniciar(2, jitter(20, 28));
					} else if (c == 2) {
						iniciar(4, jitter(26, 34));
					} else {
						cd = 10;
					}
				}
				case 1 -> {
					congelar();
					mirar(14.0F);
					e.setAttacking(true);
					if (accionT % 3 == 0) {
						arco(ROJO, 11.0, 80.0, 14);
					}
					if (accionT == 18) {
						Util.sonido(w, e.getPos(), SoundEvents.ENTITY_WITHER_AMBIENT, 1.6F, 0.7F);
					}
					if (--accionT <= 0) {
						barrido();
						e.setAttacking(false);
						accion = 0;
						cd = jitter(30, 75);
					}
				}
				case 2 -> {
					congelar();
					mirar(26.0F);
					e.setAttacking(true);
					w.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, e.getX(), e.getY() + 0.3, e.getZ(), 3, 1.2, 0.1, 1.2, 0.02);
					if (--accionT <= 0) {
						dirX = objetivo.getX() - e.getX();
						dirZ = objetivo.getZ() - e.getZ();
						double d = Math.max(1.0, Math.hypot(dirX, dirZ));
						dirX /= d;
						dirZ /= d;
						accion = 3;
						accionT = 13;
						Util.sonido(w, e.getPos(), SoundEvents.ENTITY_WITHER_SHOOT, 1.5F, 0.6F);
					}
				}
				case 3 -> {
					e.setVelocity(dirX * 0.85, e.getVelocity().y, dirZ * 0.85);
					e.velocityModified = true;
					Util.girar(e, dirX, dirZ, 40.0F);
					w.spawnParticles(ParticleTypes.SOUL, e.getX(), e.getY() + 1.0, e.getZ(), 4, 1.0, 1.0, 1.0, 0.02);
					for (ServerPlayerEntity p : Util.luchadores(w, e.getPos(), e.getWidth() / 2.0 + 3.5)) {
						if (!golpeados.contains(p.getUuid())) {
							golpeados.add(p.getUuid());
							Util.golpear(w, e, p, 9.0F, 1.3, 0.4);
						}
					}
					if (--accionT <= 0) {
						golpeados.clear();
						e.setAttacking(false);
						accion = 0;
						cd = jitter(40, 90);
					}
				}
				default -> {
					congelar();
					e.setAttacking(true);
					double r = 9.0 * (1.0 - accionT / 32.0);
					Util.anillo(w, e.getPos(), Math.max(1.0, 10.0 - r), ParticleTypes.SOUL, 20);
					if (--accionT <= 0) {
						grito();
						e.setAttacking(false);
						accion = 0;
						cd = jitter(45, 90);
					}
				}
			}
		}

		final Set<UUID> golpeados = new HashSet<>();

		/** Dibuja el borde del cono por el que va a pasar el espadón. */
		void arco(DustParticleEffect color, double alcance, double mitad, int puntos) {
			float yaw = e.getYaw();
			for (int i = 0; i <= puntos; i++) {
				double a = Math.toRadians(yaw + (-mitad + 2.0 * mitad * i / puntos));
				w.spawnParticles(color, e.getX() - Math.sin(a) * alcance, e.getY() + 0.2, e.getZ() + Math.cos(a) * alcance, 1, 0.0, 0.0, 0.0, 0.0);
			}
		}

		void barrido() {
			e.swingHand(Hand.MAIN_HAND);
			float yaw = e.getYaw();
			for (ServerPlayerEntity p : Util.luchadores(w, e.getPos(), 14.0)) {
				if (Util.enCono(e, yaw, p, 11.0 + e.getWidth() / 2.0, 85.0)) {
					Util.golpear(w, e, p, 10.0F, 1.6, 0.4);
					p.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 100, 0));
				}
			}
			for (int i = 0; i <= 14; i++) {
				double a = Math.toRadians(yaw - 80.0 + 160.0 * i / 14.0);
				double r = 3.0 + i % 3 * 3.0;
				w.spawnParticles(ParticleTypes.SWEEP_ATTACK, e.getX() - Math.sin(a) * r, e.getY() + 2.5, e.getZ() + Math.cos(a) * r, 1, 0.0, 0.0, 0.0, 0.0);
			}
			Util.sonido(w, e.getPos(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 2.0F, 0.5F);
			Util.sonido(w, e.getPos(), SoundEvents.ENTITY_WITHER_BREAK_BLOCK, 1.0F, 1.2F);
			Util.sacudida(w, e.getPos(), 2.2F, 30.0);
		}

		void grito() {
			Vec3d c = e.getPos();
			onda(c, 9.0, 5.0F, 2.0, 0.5);
			Util.anillo(w, c, 3.0, ParticleTypes.SOUL, 24);
			Util.anillo(w, c, 6.0, ParticleTypes.SOUL, 32);
			Util.anillo(w, c, 9.0, ParticleTypes.SOUL_FIRE_FLAME, 40);
			Util.sonido(w, c, SoundEvents.ENTITY_WITHER_AMBIENT, 2.0F, 0.5F);
			Util.sonido(w, c, SoundEvents.ENTITY_GENERIC_EXPLODE, 1.0F, 1.2F);
			Util.sacudida(w, c, 3.0F, 40.0);
		}

		/** La guardia real: invulnerable, aura azul, recupera hasta el 75 % y espera a que mueran sus esqueletos. */
		void tickGuardia() {
			guardiaT++;
			congelar();
			e.setAttacking(guardiaT < 70);
			double h = e.getHeight();
			double ancho = e.getWidth();
			double a = guardiaT * 0.35;
			w.spawnParticles(AZUL, e.getX() + Math.cos(a) * ancho * 0.7, e.getY() + (guardiaT * 0.07) % h, e.getZ() + Math.sin(a) * ancho * 0.7, 2, 0.1, 0.1, 0.1, 0.0);
			w.spawnParticles(AZUL, e.getX() - Math.cos(a) * ancho * 0.7, e.getY() + (h - (guardiaT * 0.07) % h), e.getZ() - Math.sin(a) * ancho * 0.7, 2, 0.1, 0.1, 0.1, 0.0);
			if (guardiaT % 3 == 0) {
				w.spawnParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY() + h * 0.5, e.getZ(), 4, ancho * 0.5, h * 0.45, ancho * 0.5, 0.15);
			}
			if (guardiaT <= 80) {
				float meta = e.getMaxHealth() * 0.75F;
				if (e.getHealth() < meta) {
					e.setHealth(Math.min(meta, e.getHealth() + (meta - e.getMaxHealth() * 0.5F) / 80.0F));
				}
			}
			if (guardiaT == 50) {
				Vec3d c = e.getPos();
				Util.sonido(w, c, SoundEvents.ENTITY_EVOKER_PREPARE_SUMMON, 2.0F, 0.5F);
				for (int i = 0; i < 6; i++) {
					double ang = i * Math.PI * 2.0 / 6.0 + w.random.nextDouble() * 0.4;
					double r = ancho / 2.0 + 3.0 + w.random.nextDouble() * 2.5;
					Vec3d s = Util.suelo(w, c.x + Math.cos(ang) * r, c.y, c.z + Math.sin(ang) * r);
					if (s == null) {
						s = c;
					}
					MobEntity m = Esbirros.esqueletoGuardia(w, s, i >= 4);
					if (m != null) {
						w.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, s.x, s.y + 1.0, s.z, 24, 0.3, 0.9, 0.3, 0.05);
						if (objetivo != null) {
							Esbirros.forzarObjetivo(m, objetivo);
						}
					}
				}
			}
			if (guardiaT > 110 && guardiaT % 10 == 0) {
				Box caja = e.getBoundingBox().expand(90.0);
				List<WitherSkeletonEntity> vivos = w.getEntitiesByClass(WitherSkeletonEntity.class, caja,
					x -> x != e && x.isAlive() && x.getCommandTags().contains("fab_guardia"));
				if (vivos.isEmpty()) {
					e.removeCommandTag("fab_guardia");
					e.setAttacking(false);
					barra.setColor(BossBar.Color.PURPLE);
					barra.setName(Text.literal(tipo.nombre).formatted(Formatting.BOLD));
					Util.sonido(w, e.getPos(), SoundEvents.ENTITY_WITHER_BREAK_BLOCK, 2.0F, 0.6F);
					Util.sacudida(w, e.getPos(), 2.5F, 40.0);
					Util.mensaje(w, e.getPos(), 80.0, Text.literal("¡La guardia real ha caído! El Rey Wither vuelve a la pelea.").formatted(Formatting.GOLD));
					cd = 30;
				}
			}
		}
	}
}
