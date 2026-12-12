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
			if (j.agotado) {
				f *= j.tipo == TipoJefe.REY ? 1.4F : 1.6F;
			}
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
				// La corona, las hombreras, la capa y el espadón los dibuja el cliente (ReyKit).
				r.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
				r.equipStack(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
				r.equipStack(EquipmentSlot.HEAD, ItemStack.EMPTY);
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

	/** Una línea por jefe vivo: sirve para ver por qué uno no se mueve (/coliseo jefes). */
	public static List<String> diagnostico() {
		List<String> r = new ArrayList<>();
		for (Jefe j : JEFES.values()) {
			Vec3d p = j.e.getPos();
			Vec3d v = j.e.getVelocity();
			r.add(String.format("%s: pos %.1f %.1f %.1f, vel %.2f %.2f %.2f, suelo %s, accion %d (t %d), cd %d, cdHab %d, aire %d, fase %s, agotado %s, objetivo %s, vida %.0f%%, tick %d, IA apagada %s, errores %d %s",
				j.tipo.id, p.x, p.y, p.z, v.x, v.y, v.z, j.e.isOnGround(), j.accion, j.accionT, j.cd, j.cdHab, j.aire, j.fase, j.agotado,
				j.objetivo == null ? "NINGUNO" : j.objetivo.getName().getString(), j.frac() * 100.0F, j.t, j.e.isAiDisabled(), j.errores, j.ultimoError));
		}
		return r;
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
				j.errores++;
				StackTraceElement[] st = ex.getStackTrace();
				j.ultimoError = ex.getClass().getSimpleName() + ": " + ex.getMessage() + (st.length > 0 ? " @ " + st[0].getMethodName() + ":" + st[0].getLineNumber() : "");
				if (j.errores == 1 || j.errores % 400 == 0) {
					for (ServerPlayerEntity op : server.getPlayerManager().getPlayerList()) {
						if (op.hasPermissionLevel(2)) {
							op.sendMessage(Text.literal("[Fabisafío] Fallo del jefe " + j.tipo.id + " (x" + j.errores + "): " + j.ultimoError).formatted(Formatting.RED), false);
						}
					}
				}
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
		/** Gólem: agotado (recibe más daño), pausa entre habilidades, proyectiles y charcos, meteoro y erupciones. */
		boolean agotado;
		int cdHab = 90;
		final List<Proy> proys = new ArrayList<>();
		final List<Poza> pozas = new ArrayList<>();
		final Map<UUID, Integer> contacto = new HashMap<>();
		int mEtapa;
		int mT;
		Vec3d mObj = Vec3d.ZERO;
		final List<Vec3d> erupObj = new ArrayList<>();
		String nombreGolem = "";
		int errores;
		String ultimoError = "";
		Vec3d posAnt = Vec3d.ZERO;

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
			if (tipo == TipoJefe.REY) {
				// Sin las metas de vida normales (perseguir y pegar): todo lo hace este código, que lo mueve y lo ataca.
				((fabisafio.mixin.MobEntityMetasAccess) (Object) e).fabisafio$metas().clear(g -> true);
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
			if (objetivo == null) {
				// Para probar: si solo hay jugadores en creativo, el jefe los persigue igual (aunque no les pueda hacer daño).
				double dm = Double.MAX_VALUE;
				for (ServerPlayerEntity p : w.getPlayers(q -> q.isAlive() && q.isCreative() && !q.isSpectator() && q.squaredDistanceTo(e) <= 64.0 * 64.0)) {
					double d = p.squaredDistanceTo(e);
					if (d < dm) {
						dm = d;
						objetivo = p;
					}
				}
			}
			if (t % 30 == 0 && objetivo != null && e instanceof MobEntity m && tipo == TipoJefe.BRUTE) {
				Esbirros.forzarObjetivo(m, objetivo);
			}
			switch (tipo) {
				case BRUTE -> brute();
				case GOLEM -> golem();
				default -> rey();
			}
			if (tipo == TipoJefe.GOLEM) {
				tickSuelos();
				fisicaGolem();
			}
		}

		/** El gólem lleva la IA apagada y así el juego no le aplica gravedad ni colisiones: se las damos aquí (también decide si está en el suelo). */
		void fisicaGolem() {
			Vec3d v = e.getVelocity();
			double vy = (v.y - 0.08) * 0.98;
			e.move(net.minecraft.entity.MovementType.SELF, new Vec3d(v.x, vy, v.z));
			Vec3d n = e.getVelocity();
			boolean pisa = e.isOnGround();
			double f = pisa ? 0.5 : 0.91;
			e.setVelocity(n.x * f, pisa || e.verticalCollision ? 0.0 : vy, n.z * f);
			e.fallDistance = 0.0F;
		}

		String nombreBarra = "";

		void actualizarBarra() {
			barra.setPercent(MathHelper.clamp(frac(), 0.0F, 1.0F));
			if (tipo == TipoJefe.REY) {
				// El cliente dibuja el equipo del Rey según la fase (1 rey, 2 heredero, 3 furia), la guardia real («G») y si tiene el espadón clavado («X»).
				String nm = tipo.nombre + "\u2063F" + faseRey() + (tag("fab_guardia") ? "G" : "") + (agotado ? "X" : "");
				if (!nm.equals(nombreGolem)) {
					nombreGolem = nm;
					e.setCustomName(Text.literal(nm));
					e.setCustomNameVisible(false);
				}
			}
			if (tipo == TipoJefe.GOLEM) {
				// El cliente dibuja la coraza según la fase y si está agotado: lo lee del nombre (invisible) de la entidad.
				String nm = tipo.nombre + "\u2063F" + (tag("fab_inv2") ? 3 : tag("fab_inv1") ? 2 : 1) + (agotado ? "X" : "");
				if (!nm.equals(nombreGolem)) {
					nombreGolem = nm;
					e.setCustomName(Text.literal(nm));
					e.setCustomNameVisible(false);
				}
			}
			if (tipo == TipoJefe.BRUTE || tipo == TipoJefe.GOLEM) {
				// El cliente lee el escudo y los gladiadores que faltan del nombre de la barra (separador invisible U+2063).
				String nuevo = escudoActivo() ? tipo.nombre + "\u2063E" + (fase && tipo == TipoJefe.BRUTE ? colaGlad + colaBall + numEsbirros() : 0) : tipo.nombre;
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
			return (tipo == TipoJefe.BRUTE && (guardia || fase)) || (tipo == TipoJefe.GOLEM && fase);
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
							Util.golpear(w, e, p, 28.0F, 1.3, 0.5);
						}
					}
					if (recorrido >= 14.0 || accionT > 40) {
						e.setVelocity(0.0, e.getVelocity().y, 0.0);
						e.velocityModified = true;
						Vec3d c = e.getPos();
						onda(c, 5.0, 20.0F, 1.6, 0.55);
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
					Util.golpear(w, e, p, 18.0F, 1.1, 0.35);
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
			onda(c, 7.0, 28.0F, 1.8, 0.6);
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
					p.damage(w.getDamageSources().mobAttack(e), 28.0F);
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
				Util.golpear(w, e, p, 8.0F, 1.6, 0.6);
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
		// acciones: 0 saltos (ataque básico: el golpe del cubo de magma al tocarte), 1 aviso del martillazo, 2 en el aire del martillazo,
		// 3 aviso de la escoria, 4 grito de fase, 5 meteoro, 6 aviso de las erupciones, 7 agotado (recibe más daño).

		/** Bola de escoria en vuelo. */
		private static final class Proy {
			final Vec3d orig;
			final Vec3d dest;
			int t;

			Proy(Vec3d orig, Vec3d dest) {
				this.orig = orig;
				this.dest = dest;
			}
		}

		/** Charco de fuego que deja una bola de escoria. */
		private static final class Poza {
			final Vec3d c;
			int t;

			Poza(Vec3d c) {
				this.c = c;
			}
		}

		void golem() {
			tickEfectosGolem();
			float f = frac();
			if (!fase) {
				if (!tag("fab_inv1") && f <= 0.66F) {
					activarFase("fab_inv1");
				} else if (!tag("fab_inv2") && f <= 0.33F) {
					activarFase("fab_inv2");
				}
			} else if (accion != 4) {
				faseT++;
				// 5 s de invulnerabilidad tras el grito; los cubos ya no hay que matarlos
				if (faseT > 100) {
					fase = false;
					Util.sonido(w, e.getPos(), SoundEvents.ITEM_SHIELD_BREAK, 1.8F, 0.6F);
					w.spawnParticles(ParticleTypes.LAVA, e.getX(), e.getY() + e.getHeight() * 0.5, e.getZ(), 40, e.getWidth() * 0.4, e.getHeight() * 0.3, e.getWidth() * 0.4, 0.2);
					cd = Math.min(cd, 20);
				}
			}
			colasGolem();
			if (objetivo == null && accion != 4) {
				return;
			}
			boolean suelo = e.isOnGround();
			switch (accion) {
				case 4 -> {
					e.setVelocity(0.0, e.getVelocity().y, 0.0);
					e.getNavigation().stop();
					mirar(15.0F);
					if (accionT % 3 == 0) {
						Util.anillo(w, e.getPos(), e.getWidth() / 2.0 + 6.0 * (1.0 - accionT / 44.0), NARANJA, 36);
						w.spawnParticles(ParticleTypes.LAVA, e.getX(), e.getY() + e.getHeight() * 0.6, e.getZ(), 4, e.getWidth() * 0.4, e.getHeight() * 0.3, e.getWidth() * 0.4, 0.1);
					}
					if (accionT == 40) {
						Util.sonido(w, e.getPos(), SoundEvents.ENTITY_MAGMA_CUBE_SQUISH, 2.0F, 0.4F);
						Util.sonido(w, e.getPos(), SoundEvents.ENTITY_RAVAGER_ROAR, 1.8F, 0.5F);
						Util.sacudida(w, e.getPos(), 2.4F, 36.0);
					}
					if (--accionT <= 0) {
						Vec3d c = e.getPos();
						onda(c, e.getWidth() / 2.0 + 6.0, 8.0F, 1.6, 0.6);
						Util.anillo(w, c, e.getWidth() / 2.0 + 6.0, ParticleTypes.FLAME, 48);
						w.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 0.5, c.z, 2, 2.0, 0.2, 2.0, 0.0);
						int n = Math.max(1, Util.luchadores(w, c, 64.0).size());
						colaGlad += 2 * n;
						accion = 0;
						cd = 40;
						cdHab = 100;
					}
					return;
				}
				case 7 -> {
					// agotado: quieto, con el núcleo al descubierto
					e.setVelocity(0.0, e.getVelocity().y, 0.0);
					e.getNavigation().stop();
					if (accionT % 6 == 0) {
						w.spawnParticles(ParticleTypes.SMOKE, e.getX(), e.getY() + e.getHeight() * 0.9, e.getZ(), 6, e.getWidth() * 0.3, 0.3, e.getWidth() * 0.3, 0.02);
					}
					if (--accionT <= 0) {
						agotado = false;
						accion = 0;
						cd = jitter(16, 30);
					}
					return;
				}
				case 2 -> {
					aire++;
					mirar(8.0F);
					contactosGolem();
					if (aire > 6 && suelo) {
						golpeGolem();
						iniciarAgotado();
					} else if (aire > 140) {
						accion = 0;
						aire = 0;
					}
					return;
				}
				case 1 -> {
					if (!suelo) {
						return;
					}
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
				case 3 -> {
					e.setVelocity(0.0, e.getVelocity().y, 0.0);
					mirar(20.0F);
					if (accionT == 14) {
						Util.sonido(w, e.getPos(), SoundEvents.ENTITY_MAGMA_CUBE_SQUISH, 2.0F, 0.6F);
					}
					if (--accionT <= 0) {
						lanzarEscoria();
						accion = 0;
						cd = jitter(14, 24);
						cdHab = habilidadCd();
					}
					return;
				}
				case 5 -> {
					meteoro(suelo);
					return;
				}
				case 6 -> {
					erupciones();
					return;
				}
				default -> {
				}
			}
			// acción 0: saltos y el ataque básico
			contactosGolem();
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
			if (cdHab > 0) {
				cdHab--;
			}
			mirar(10.0F);
			if (cd > 0) {
				cd--;
				e.setVelocity(0.0, e.getVelocity().y, 0.0);
				return;
			}
			if (cdHab <= 0 && elegirHabilidad()) {
				return;
			}
			saltito();
		}

		int habilidadCd() {
			return fase3() ? jitter(55, 95) : tag("fab_inv1") ? jitter(70, 120) : jitter(80, 140);
		}

		boolean fase3() {
			return tag("fab_inv2");
		}

		/** Pasa a agotado: quieto 3 s y recibe más daño. */
		void iniciarAgotado() {
			accion = 7;
			accionT = 60;
			aire = 0;
			agotado = true;
			cdHab = habilidadCd();
			Util.sonido(w, e.getPos(), SoundEvents.ENTITY_MAGMA_CUBE_SQUISH, 2.0F, 0.3F);
		}

		/** Elige una habilidad según la fase; devuelve si empezó alguna. */
		boolean elegirHabilidad() {
			double d = distancia();
			// Con el escudo puesto solo usa escoria (y erupciones en la etapa 3): martillazo y meteoro lo dejan agotado, y eso es para cuando se le puede dañar.
			int c = elegir(new int[] {!fase && d < 20.0 ? 3 : 0, fase ? 4 : 3, !fase && tag("fab_inv1") ? 2 : 0, fase3() ? 3 : 0});
			switch (c) {
				case 0 -> iniciar(1, jitter(14, 20));
				case 1 -> iniciar(3, 22);
				case 2 -> {
					accion = 5;
					mEtapa = 0;
					mT = 0;
					mObj = masLejano(64.0).getPos();
				}
				case 3 -> {
					accion = 6;
					accionT = 24;
					erupObj.clear();
					List<ServerPlayerEntity> ps = new ArrayList<>(Util.luchadores(w, e.getPos(), 64.0));
					java.util.Collections.shuffle(ps, new java.util.Random(w.random.nextLong()));
					for (int i = 0; i < Math.min(6, Math.max(3, ps.size())); i++) {
						if (i < ps.size()) {
							erupObj.add(ps.get(i).getPos());
						} else {
							double a = w.random.nextDouble() * Math.PI * 2.0;
							double r = 5.0 + w.random.nextDouble() * 9.0;
							erupObj.add(e.getPos().add(Math.cos(a) * r, 0.0, Math.sin(a) * r));
						}
					}
					ps.size();
				}
				default -> {
					return false;
				}
			}
			return true;
		}

		/** El salto de siempre hacia el jugador. */
		void saltito() {
			double dx = objetivo.getX() - e.getX();
			double dz = objetivo.getZ() - e.getZ();
			double d = Math.max(0.5, Math.hypot(dx, dz));
			double desvio = (w.random.nextDouble() - 0.5) * 0.7;
			double cos = Math.cos(desvio);
			double sin = Math.sin(desvio);
			double ux = (dx * cos - dz * sin) / d;
			double uz = (dx * sin + dz * cos) / d;
			double v = (d < 6.0 ? 0.28 : 0.5 + w.random.nextDouble() * 0.16) * (fase3() ? 1.15 : 1.0);
			e.setVelocity(ux * v, 0.42 + w.random.nextDouble() * 0.1, uz * v);
			e.velocityModified = true;
			aire = 1;
		}

		/** El ataque básico del cubo de magma: lo que se le pone debajo o pegado, se lleva el golpe. */
		void contactosGolem() {
			double mitad = e.getWidth() / 2.0 + 0.6;
			for (ServerPlayerEntity p : Util.luchadores(w, e.getPos(), mitad + 3.0)) {
				double d = Math.hypot(p.getX() - e.getX(), p.getZ() - e.getZ());
				if (d <= mitad && p.getY() < e.getY() + e.getHeight() && p.getY() + 1.8 > e.getY()) {
					Integer ult = contacto.get(p.getUuid());
					if (ult == null || t - ult >= 24) {
						contacto.put(p.getUuid(), t);
						Util.golpear(w, e, p, 10.0F, 1.3, 0.45);
						Util.sonido(w, p.getPos(), SoundEvents.ENTITY_MAGMA_CUBE_SQUISH, 1.2F, 0.7F);
					}
				}
			}
		}

		/** Cada vez que el gólem aterriza de un salto normal. */
		void pisoton() {
			Vec3d c = e.getPos();
			onda(c, 3.0, 4.0F, 0.9, 0.35);
			w.spawnParticles(ParticleTypes.FLAME, c.x, c.y + 0.2, c.z, 18, e.getWidth() * 0.4, 0.1, e.getWidth() * 0.4, 0.05);
			Util.sacudida(w, c, 0.9F, 24.0);
			if (fase3()) {
				Util.anillo(w, c, e.getWidth() / 2.0 + 2.0, ParticleTypes.FLAME, 30);
			}
		}

		void golpeGolem() {
			Vec3d c = e.getPos();
			double cuerpo = e.getWidth() / 2.0;
			double radio = 7.0;
			for (ServerPlayerEntity p : Util.luchadores(w, c, radio + cuerpo + 2.0)) {
				double d = Math.hypot(p.getX() - c.x, p.getZ() - c.z) - cuerpo;
				if (d <= radio && Math.abs(p.getY() - c.y) < 4.5) {
					p.damage(w.getDamageSources().explosion(e, e), 12.0F);
					p.setOnFireFor(4);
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

		// -- lluvia de escoria

		void lanzarEscoria() {
			List<ServerPlayerEntity> ps = new ArrayList<>(Util.luchadores(w, e.getPos(), 64.0));
			java.util.Collections.shuffle(ps, new java.util.Random(w.random.nextLong()));
			int n = Math.min(5, Math.max(3, ps.size()));
			Vec3d o = e.getPos().add(0.0, e.getHeight() * 0.9, 0.0);
			for (int i = 0; i < n; i++) {
				Vec3d d;
				if (i < ps.size()) {
					d = ps.get(i).getPos();
				} else {
					double a = w.random.nextDouble() * Math.PI * 2.0;
					double r = 5.0 + w.random.nextDouble() * 8.0;
					d = e.getPos().add(Math.cos(a) * r, 0.0, Math.sin(a) * r);
				}
				proys.add(new Proy(o, d));
			}
			Util.sonido(w, e.getPos(), SoundEvents.ENTITY_BLAZE_SHOOT, 2.0F, 0.5F);
			w.spawnParticles(ParticleTypes.LAVA, o.x, o.y, o.z, 24, 1.5, 0.5, 1.5, 0.3);
		}

		/** Las bolas en vuelo, los charcos de fuego, los géiseres y la cola de cubos: siguen aunque el jefe haga otra cosa. */
		void tickEfectosGolem() {
			for (java.util.Iterator<Proy> it = proys.iterator(); it.hasNext();) {
				Proy p = it.next();
				p.t++;
				double q = Math.min(1.0, p.t / 30.0);
				Vec3d pos = p.orig.lerp(p.dest, q).add(0.0, Math.sin(q * Math.PI) * 8.0, 0.0);
				w.spawnParticles(ParticleTypes.FLAME, pos.x, pos.y, pos.z, 3, 0.15, 0.15, 0.15, 0.01);
				w.spawnParticles(ParticleTypes.LAVA, pos.x, pos.y, pos.z, 1, 0.1, 0.1, 0.1, 0.0);
				if (p.t % 3 == 0) {
					Util.anillo(w, p.dest, 1.9 * (1.0 - 0.5 * q), ROJO, 16);
				}
				if (p.t >= 30) {
					Vec3d c = p.dest;
					for (ServerPlayerEntity pl : Util.luchadores(w, c, 4.0)) {
						if (Math.hypot(pl.getX() - c.x, pl.getZ() - c.z) <= 2.2 && Math.abs(pl.getY() - c.y) < 3.0) {
							Util.golpear(w, e, pl, 8.0F, 0.9, 0.4);
							pl.setOnFireFor(3);
						}
					}
					Util.anillo(w, c, 2.5, ParticleTypes.FLAME, 20);
					w.spawnParticles(ParticleTypes.LAVA, c.x, c.y + 0.3, c.z, 14, 0.8, 0.2, 0.8, 0.3);
					Util.sonido(w, c, SoundEvents.BLOCK_LAVA_POP, 1.4F, 0.7F);
					Util.sonido(w, c, SoundEvents.ENTITY_GENERIC_BURN, 1.0F, 0.8F);
					pozas.add(new Poza(c));
					it.remove();
				}
			}
			for (java.util.Iterator<Poza> it = pozas.iterator(); it.hasNext();) {
				Poza z = it.next();
				z.t++;
				if (z.t % 4 == 0) {
					w.spawnParticles(ParticleTypes.FLAME, z.c.x, z.c.y + 0.1, z.c.z, 4, 1.0, 0.05, 1.0, 0.01);
					w.spawnParticles(ParticleTypes.SMOKE, z.c.x, z.c.y + 0.4, z.c.z, 1, 0.8, 0.1, 0.8, 0.01);
				}
				if (z.t % 10 == 0) {
					for (ServerPlayerEntity pl : Util.luchadores(w, z.c, 3.5)) {
						if (Math.hypot(pl.getX() - z.c.x, pl.getZ() - z.c.z) <= 2.1 && Math.abs(pl.getY() - z.c.y) < 2.0) {
							pl.damage(w.getDamageSources().mobAttack(e), 2.0F);
							pl.setOnFireFor(2);
						}
					}
				}
				if (z.t >= 80) {
					it.remove();
				}
			}
		}

		/** Cubos de magma de la fase: salen de a 4 por segundo con un máximo de 16 vivos. */
		void colasGolem() {
			if (colaGlad <= 0 || t % 20 != 0) {
				return;
			}
			int vivos = 0;
			for (MobEntity m : ESBIRROS.values()) {
				if (m instanceof MagmaCubeEntity && m.getWorld() == w) {
					vivos++;
				}
			}
			Vec3d c = e.getPos();
			for (int i = 0; i < 4 && colaGlad > 0 && vivos < 16; i++, vivos++) {
				double a = w.random.nextDouble() * Math.PI * 2.0;
				double r = e.getWidth() / 2.0 + 3.0 + w.random.nextDouble() * 5.0;
				Vec3d s = Util.suelo(w, c.x + Math.cos(a) * r, c.y, c.z + Math.sin(a) * r);
				if (s == null) {
					s = Util.suelo(w, c.x + Math.cos(a) * 6.0, c.y, c.z + Math.sin(a) * 6.0);
				}
				if (s == null) {
					s = c;
				}
				MagmaCubeEntity m = Esbirros.cuboMagma(w, s);
				colaGlad--;
				if (m != null) {
					m.setSize(3, true);
					Esbirros.attr(m, EntityAttributes.GENERIC_ATTACK_DAMAGE, 6.0);
					Esbirros.attr(m, EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.34);
					w.spawnParticles(ParticleTypes.LAVA, s.x, s.y + 0.6, s.z, 14, 0.4, 0.5, 0.4, 0.2);
					if (objetivo != null) {
						Esbirros.forzarObjetivo(m, objetivo);
					}
				}
			}
		}

		// -- meteoro: salta, desaparece y cae sobre el jugador más lejano

		void meteoro(boolean suelo) {
			mT++;
			switch (mEtapa) {
				case 0 -> {
					// se agacha mientras marca el sitio
					e.setVelocity(0.0, e.getVelocity().y, 0.0);
					mirar(20.0F);
					if (mT < 14 && objetivo != null) {
						LivingEntity l = masLejano(64.0);
						mObj = l.getPos();
					}
					if (mT % 3 == 0) {
						Util.anillo(w, mObj, 8.0 * (1.0 - 0.35 * mT / 20.0), ROJO, 40);
					}
					if (mT >= 20) {
						e.setVelocity(0.0, 1.7, 0.0);
						e.velocityModified = true;
						mEtapa = 1;
						mT = 0;
						Util.sonido(w, e.getPos(), SoundEvents.ENTITY_MAGMA_CUBE_JUMP, 2.0F, 0.4F);
					}
				}
				case 1 -> {
					if (mT % 3 == 0) {
						Util.anillo(w, mObj, 8.0 * 0.65, ROJO, 40);
					}
					if (mT >= 13) {
						e.refreshPositionAfterTeleport(mObj.x, mObj.y + 14.0, mObj.z);
						e.setVelocity(0.0, -1.3, 0.0);
						e.velocityModified = true;
						mEtapa = 2;
						mT = 0;
						Util.sonido(w, mObj, SoundEvents.ENTITY_BLAZE_SHOOT, 2.5F, 0.4F);
					}
				}
				default -> {
					if (mT % 3 == 0) {
						Util.anillo(w, mObj, 8.0 * 0.65, ROJO, 40);
					}
					w.spawnParticles(ParticleTypes.FLAME, e.getX(), e.getY(), e.getZ(), 6, e.getWidth() * 0.4, 0.3, e.getWidth() * 0.4, 0.02);
					if ((suelo && mT > 3) || mT > 120) {
						Vec3d c = e.getPos();
						onda(c, 8.0, 16.0F, 1.8, 0.6);
						for (ServerPlayerEntity p : Util.luchadores(w, c, 10.0 + e.getWidth() / 2.0)) {
							if (Math.hypot(p.getX() - c.x, p.getZ() - c.z) - e.getWidth() / 2.0 <= 8.0) {
								p.setOnFireFor(3);
							}
						}
						w.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 0.5, c.z, 3, 3.0, 0.2, 3.0, 0.0);
						Util.anillo(w, c, e.getWidth() / 2.0 + 3.0, ParticleTypes.FLAME, 40);
						Util.anillo(w, c, e.getWidth() / 2.0 + 8.0, ParticleTypes.LAVA, 40);
						Util.sonido(w, c, SoundEvents.ENTITY_GENERIC_EXPLODE, 2.0F, 0.6F);
						Util.sacudida(w, c, 4.5F, 50.0);
						iniciarAgotado();
						mEtapa = 0;
					}
				}
			}
		}

		// -- erupciones: grietas que van hacia los jugadores y explotan en géiseres

		void erupciones() {
			e.setVelocity(0.0, e.getVelocity().y, 0.0);
			e.getNavigation().stop();
			mirar(15.0F);
			Vec3d c = e.getPos();
			for (int i = 0; i < erupObj.size(); i++) {
				Vec3d d = erupObj.get(i);
				if (accionT > 10) {
					// hasta poco antes de explotar la grieta sigue al jugador
					List<ServerPlayerEntity> ps = Util.luchadores(w, d, 3.0);
					if (!ps.isEmpty()) {
						erupObj.set(i, ps.get(0).getPos());
						d = erupObj.get(i);
					}
				}
				if (accionT % 2 == 0) {
					double largo = Math.hypot(d.x - c.x, d.z - c.z);
					double q = Math.min(1.0, (24 - accionT) / 10.0);
					for (double s = e.getWidth() / 2.0; s < largo * q; s += 1.2) {
						double k = s / Math.max(0.1, largo);
						w.spawnParticles(ParticleTypes.FLAME, c.x + (d.x - c.x) * k, c.y + 0.15, c.z + (d.z - c.z) * k, 1, 0.1, 0.0, 0.1, 0.0);
					}
					Util.anillo(w, d, 1.8, ROJO, 14);
				}
			}
			if (--accionT <= 0) {
				for (Vec3d d : erupObj) {
					for (ServerPlayerEntity p : Util.luchadores(w, d, 4.0)) {
						if (Math.hypot(p.getX() - d.x, p.getZ() - d.z) <= 2.0 && Math.abs(p.getY() - d.y) < 3.0) {
							Util.golpear(w, e, p, 12.0F, 0.3, 1.1);
							p.setOnFireFor(3);
						}
					}
					for (double y = 0.0; y < 9.0; y += 1.0) {
						w.spawnParticles(ParticleTypes.LAVA, d.x, d.y + y, d.z, 4, 0.5, 0.2, 0.5, 0.2);
						w.spawnParticles(ParticleTypes.FLAME, d.x, d.y + y, d.z, 6, 0.4, 0.2, 0.4, 0.05);
					}
					Util.anillo(w, d, 2.2, ParticleTypes.FLAME, 24);
					Util.sonido(w, d, SoundEvents.BLOCK_LAVA_EXTINGUISH, 1.4F, 0.6F);
					Util.sonido(w, d, SoundEvents.ENTITY_GENERIC_EXPLODE, 0.9F, 1.3F);
				}
				Util.sacudida(w, c, 1.6F, 40.0);
				erupObj.clear();
				accion = 0;
				cd = jitter(14, 24);
				cdHab = habilidadCd();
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

		// ------------------------------------------------------------ REY WITHER
		// acciones: 0 libre, 1 barrido, 2 aviso de la embestida, 3 embestida, 4 grito de almas, 5 revés del combo, 6 calaveras,
		// 7 aviso del tajo, 8 espadón clavado (recibe más daño), 9 lluvia de almas, 11 ataque básico.
		// Fases: 1 rey, 2 heredero (tras la guardia real), 3 furia (menos de 25 %).

		/** Calavera wither en vuelo (se dibuja con partículas; sigue despacio a su jugador). */
		private static final class Calav {
			Vec3d pos;
			Vec3d vel;
			final LivingEntity obj;
			final boolean azul;
			int t;

			Calav(Vec3d pos, Vec3d vel, LivingEntity obj, boolean azul) {
				this.pos = pos;
				this.vel = vel;
				this.obj = obj;
				this.azul = azul;
			}
		}

		/** Anillo de almas del grito: crece desde el Rey y daña a quien lo toque sin estar saltando. */
		private static final class Anillo {
			final Vec3d c;
			int t;
			final Set<UUID> tocados = new HashSet<>();

			Anillo(Vec3d c, int t) {
				this.c = c;
				this.t = t;
			}
		}

		/** Línea de fuego de almas que deja el tajo. */
		private static final class Linea {
			final Vec3d o;
			final double dx;
			final double dz;
			int t;

			Linea(Vec3d o, double dx, double dz) {
				this.o = o;
				this.dx = dx;
				this.dz = dz;
			}
		}

		final List<Calav> calavs = new ArrayList<>();
		final List<Anillo> anillos = new ArrayList<>();
		final List<Linea> lineas = new ArrayList<>();
		final List<LivingEntity> lluviaPl = new ArrayList<>();
		int cdBasico = 20;
		int movT;
		int movModo;
		boolean combo;

		int faseRey() {
			return tag("fab_furia") ? 3 : tag("fab_guardia_hecha") ? 2 : 1;
		}

		/** Multiplica las esperas entre ataques: en furia ataca más seguido. */
		int espera(int min, int max) {
			return (int) Math.round(jitter(min, max) * (faseRey() == 3 ? 0.65 : 1.0));
		}

		void rey() {
			tickEfectosRey();
			if (tag("fab_furia") && t % 3 == 0) {
				w.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, e.getX(), e.getY() + e.getHeight() * 0.5, e.getZ(), 3, e.getWidth() * 0.5, e.getHeight() * 0.4, e.getWidth() * 0.5, 0.02);
			}
			if (tag("fab_guardia")) {
				tickGuardia();
				return;
			}
			if (!tag("fab_guardia_hecha") && frac() <= 0.5F) {
				e.addCommandTag("fab_guardia_hecha");
				e.addCommandTag("fab_guardia");
				guardiaT = 0;
				accion = 0;
				combo = false;
				e.setAttacking(false);
				barra.setColor(BossBar.Color.BLUE);
				barra.setName(Text.literal("Rey Wither · Guardia real").formatted(Formatting.BOLD, Formatting.AQUA));
				Util.sonido(w, e.getPos(), SoundEvents.ENTITY_WITHER_SPAWN, 2.0F, 0.9F);
				Util.sacudida(w, e.getPos(), 3.0F, 50.0);
				Util.mensaje(w, e.getPos(), 80.0, Text.literal("El Rey Wither convoca a su guardia real...").formatted(Formatting.AQUA));
				return;
			}
			if (tag("fab_guardia_hecha") && !tag("fab_furia") && frac() <= 0.25F) {
				e.addCommandTag("fab_furia");
				Esbirros.attr(e, EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.34 * 1.25);
				Util.sonido(w, e.getPos(), SoundEvents.ENTITY_WITHER_AMBIENT, 2.2F, 0.5F);
				Util.sacudida(w, e.getPos(), 3.0F, 50.0);
				Util.anillo(w, e.getPos(), 7.0, ParticleTypes.SOUL_FIRE_FLAME, 48);
				Util.mensaje(w, e.getPos(), 80.0, Text.literal("¡El Rey Wither entra en furia!").formatted(Formatting.AQUA));
			}
			if (objetivo == null) {
				accion = 0;
				e.setAttacking(false);
				return;
			}
			if (cdBasico > 0) {
				cdBasico--;
			}
			int f = faseRey();
			switch (accion) {
				case 0 -> {
					mirar(12.0F);
					e.getLookControl().lookAt(objetivo, 30.0F, 30.0F);
					double d = distancia();
					if (cd > 0) {
						cd--;
						moverRey(d);
						if (cdBasico <= 0 && d <= 6.0) {
							iniciar(11, 10);
						}
						return;
					}
					int c = elegir(new int[] {
						d <= 11.0 ? 6 : 0,
						d >= 6.0 && d <= 26.0 ? 4 : 0,
						d <= 12.0 ? 3 : 0,
						d >= 5.0 ? (f >= 2 ? 4 : 3) : 0,
						f >= 2 && d <= 24.0 ? 4 : 0,
						f >= 2 ? 3 : 0});
					switch (c) {
						case 0 -> iniciar(1, jitter(18, 24));
						case 1 -> iniciar(2, jitter(20, 28));
						case 2 -> iniciar(4, jitter(26, 34));
						case 3 -> iniciar(6, 22);
						case 4 -> iniciar(7, 24);
						case 5 -> {
							iniciar(9, 30);
							lluviaPl.clear();
							erupObj.clear();
							List<ServerPlayerEntity> ps = new ArrayList<>(Util.luchadores(w, e.getPos(), 64.0));
							java.util.Collections.shuffle(ps, new java.util.Random(w.random.nextLong()));
							int n = f == 3 ? 6 : 4;
							for (int i = 0; i < n; i++) {
								if (i < ps.size()) {
									lluviaPl.add(ps.get(i));
									erupObj.add(ps.get(i).getPos());
								} else {
									double a = w.random.nextDouble() * Math.PI * 2.0;
									double r = 4.0 + w.random.nextDouble() * 10.0;
									lluviaPl.add(null);
									erupObj.add(e.getPos().add(Math.cos(a) * r, 0.0, Math.sin(a) * r));
								}
							}
						}
						default -> {
							if (cdBasico <= 0 && d <= 7.0) {
								iniciar(11, 10);
							} else {
								cd = 10;
							}
						}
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
						if (f >= 2 && !combo) {
							// el revés: segundo tajo en sentido contrario
							combo = true;
							accion = 5;
							accionT = 14;
						} else {
							combo = false;
							e.setAttacking(false);
							accion = 0;
							cd = espera(30, 75);
						}
					}
				}
				case 5 -> {
					congelar();
					mirar(24.0F);
					e.setAttacking(true);
					if (accionT % 3 == 0) {
						arco(ROJO, 11.0, 80.0, 14);
					}
					if (--accionT <= 0) {
						barrido();
						combo = false;
						e.setAttacking(false);
						accion = 0;
						cd = espera(30, 75);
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
						// remate: golpe del espadón contra el suelo
						Vec3d c = e.getPos();
						onda(c, 6.0, 6.0F, 1.1, 0.5);
						Util.anillo(w, c, 3.0, ParticleTypes.SOUL_FIRE_FLAME, 28);
						Util.anillo(w, c, 6.0, ParticleTypes.SOUL, 36);
						Util.sonido(w, c, SoundEvents.ENTITY_GENERIC_EXPLODE, 1.0F, 1.1F);
						Util.sacudida(w, c, 2.0F, 30.0);
						e.swingHand(Hand.MAIN_HAND);
						e.setAttacking(false);
						accion = 0;
						cd = espera(40, 90);
					}
				}
				case 4 -> {
					congelar();
					mirar(10.0F);
					e.setAttacking(true);
					double r = 9.0 * (1.0 - accionT / 32.0);
					Util.anillo(w, e.getPos(), Math.max(1.0, 10.0 - r), ParticleTypes.SOUL, 20);
					if (--accionT <= 0) {
						grito();
						e.setAttacking(false);
						accion = 0;
						cd = espera(45, 90);
					}
				}
				case 6 -> {
					// calaveras: alza el espadón y las lanza en abanico
					congelar();
					mirar(14.0F);
					e.setAttacking(true);
					w.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, e.getX(), e.getY() + e.getHeight() * 0.95, e.getZ(), 3, 1.0, 0.4, 1.0, 0.03);
					if (accionT == 14) {
						Util.sonido(w, e.getPos(), SoundEvents.ENTITY_WITHER_AMBIENT, 1.6F, 0.8F);
					}
					if (--accionT <= 0) {
						lanzarCalaveras(f);
						e.swingHand(Hand.MAIN_HAND);
						e.setAttacking(false);
						accion = 0;
						cd = espera(40, 80);
					}
				}
				case 7 -> {
					// tajo del Rey: marca una franja de 4 x 24 hacia el jugador y deja caer el espadón
					congelar();
					e.setAttacking(true);
					if (accionT > 8) {
						mirar(26.0F);
					}
					double a = Math.toRadians(e.getYaw());
					double ux = -Math.sin(a);
					double uz = Math.cos(a);
					if (accionT % 2 == 0) {
						for (double s = 2.0; s <= 24.0; s += 1.5) {
							for (int lado = -1; lado <= 1; lado += 2) {
								w.spawnParticles(ROJO, e.getX() + ux * s - uz * 2.0 * lado, e.getY() + 0.15, e.getZ() + uz * s + ux * 2.0 * lado, 1, 0.0, 0.0, 0.0, 0.0);
							}
						}
					}
					if (accionT == 12) {
						Util.sonido(w, e.getPos(), SoundEvents.ENTITY_WITHER_AMBIENT, 1.8F, 0.6F);
					}
					if (--accionT <= 0) {
						tajo(ux, uz);
						accion = 8;
						accionT = f == 3 ? 20 : 40;
						agotado = true;
					}
				}
				case 8 -> {
					// espadón clavado: quieto y recibe más daño
					congelar();
					e.setAttacking(false);
					if (accionT % 5 == 0) {
						w.spawnParticles(ParticleTypes.SOUL, e.getX(), e.getY() + e.getHeight() * 0.8, e.getZ(), 4, e.getWidth() * 0.3, 0.4, e.getWidth() * 0.3, 0.02);
					}
					if (--accionT <= 0) {
						agotado = false;
						if (f == 3) {
							// en furia remata enseguida con un barrido
							iniciar(1, 12);
						} else {
							accion = 0;
							cd = espera(40, 80);
						}
					}
				}
				case 9 -> {
					congelar();
					mirar(14.0F);
					e.setAttacking(true);
					for (int i = 0; i < erupObj.size(); i++) {
						LivingEntity l = lluviaPl.get(i);
						if (accionT > 10 && l != null && l.isAlive()) {
							erupObj.set(i, l.getPos());
						}
						if (accionT % 2 == 0) {
							Util.anillo(w, erupObj.get(i), 2.2, ROJO, 18);
						}
					}
					if (--accionT <= 0) {
						lluviaAlmas();
						e.setAttacking(false);
						accion = 0;
						cd = espera(40, 80);
					}
				}
				default -> {
					// ataque básico: tajo corto contra quien se pegue a él
					congelar();
					mirar(30.0F);
					e.setAttacking(true);
					if (accionT % 2 == 0) {
						arco(ROJO, 6.5, 55.0, 8);
					}
					if (--accionT <= 0) {
						e.swingHand(Hand.MAIN_HAND);
						float yaw = e.getYaw();
						for (ServerPlayerEntity p : Util.luchadores(w, e.getPos(), 9.0)) {
							if (Util.enCono(e, yaw, p, 6.5 + e.getWidth() / 2.0, 60.0)) {
								Util.golpear(w, e, p, 7.0F, 0.8, 0.3);
							}
						}
						Util.sonido(w, e.getPos(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.4F, 0.7F);
						e.setAttacking(false);
						accion = 0;
						cdBasico = jitter(22, 34);
					}
				}
			}
		}

		/** Se mueve sin quedarse parado: rodea al jugador, se acerca si está lejos y da un paso atrás si lo pisan. */
		void moverRey(double d) {
			if (--movT <= 0) {
				movT = jitter(16, 34);
				movModo = d > 15.0 ? 2 : d < 5.0 ? 3 : w.random.nextInt(5) == 0 ? 2 : w.random.nextBoolean() ? 0 : 1;
			}
			double vx = e.getX() - objetivo.getX();
			double vz = e.getZ() - objetivo.getZ();
			double r = Math.max(0.5, Math.hypot(vx, vz));
			double ux = vx / r;
			double uz = vz / r;
			double rad = movModo == 2 ? 4.5 : movModo == 3 ? 12.0 : MathHelper.clamp(r, 7.0, 11.0);
			double giro = movModo == 0 ? 0.55 : movModo == 1 ? -0.55 : 0.0;
			double c = Math.cos(giro);
			double sn = Math.sin(giro);
			double px = objetivo.getX() + (ux * c - uz * sn) * rad;
			double pz = objetivo.getZ() + (ux * sn + uz * c) * rad;
			e.getNavigation().startMovingTo(px, objetivo.getY(), pz, 1.0);
		}

		void lanzarCalaveras(int f) {
			List<ServerPlayerEntity> ps = new ArrayList<>(Util.luchadores(w, e.getPos(), 64.0));
			java.util.Collections.shuffle(ps, new java.util.Random(w.random.nextLong()));
			int n = f >= 2 ? 5 : 3;
			Vec3d o = e.getPos().add(0.0, e.getHeight() * 0.95, 0.0);
			double a0 = Math.toRadians(e.getYaw());
			for (int i = 0; i < n; i++) {
				LivingEntity l = ps.isEmpty() ? objetivo : ps.get(i % ps.size());
				double a = a0 + (i - (n - 1) / 2.0) * 0.4;
				Vec3d v = new Vec3d(-Math.sin(a) * 0.6, 0.35, Math.cos(a) * 0.6);
				calavs.add(new Calav(o, v, l, f == 3 && i == n / 2));
			}
			Util.sonido(w, e.getPos(), SoundEvents.ENTITY_WITHER_SHOOT, 2.0F, 0.7F);
		}

		void tajo(double ux, double uz) {
			Vec3d o = e.getPos();
			e.swingHand(Hand.MAIN_HAND);
			for (ServerPlayerEntity p : Util.luchadores(w, o, 30.0)) {
				double dx = p.getX() - o.x;
				double dz = p.getZ() - o.z;
				double s = dx * ux + dz * uz;
				double perp = Math.abs(-dx * uz + dz * ux);
				if (s >= -1.0 && s <= 24.0 && perp <= 2.2) {
					Util.golpear(w, e, p, 14.0F, 1.0, 0.7);
				}
			}
			for (double s = 2.0; s <= 24.0; s += 2.0) {
				w.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, o.x + ux * s, o.y + 0.3, o.z + uz * s, 10, 0.9, 0.2, 0.9, 0.06);
			}
			Util.anillo(w, o.add(ux * 3.0, 0.0, uz * 3.0), 3.0, ParticleTypes.SOUL, 24);
			Util.sonido(w, o, SoundEvents.ENTITY_GENERIC_EXPLODE, 1.6F, 0.8F);
			Util.sonido(w, o, SoundEvents.ENTITY_WITHER_BREAK_BLOCK, 1.4F, 0.7F);
			Util.sacudida(w, o, 3.0F, 40.0);
			lineas.add(new Linea(o, ux, uz));
		}

		void lluviaAlmas() {
			for (Vec3d d : erupObj) {
				for (ServerPlayerEntity p : Util.luchadores(w, d, 4.0)) {
					if (Math.hypot(p.getX() - d.x, p.getZ() - d.z) <= 2.3 && Math.abs(p.getY() - d.y) < 3.0) {
						Util.golpear(w, e, p, 10.0F, 0.3, 0.9);
						p.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 60, 0));
					}
				}
				for (double y = 0.0; y < 11.0; y += 1.0) {
					w.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, d.x, d.y + y, d.z, 6, 0.5, 0.2, 0.5, 0.04);
					w.spawnParticles(ParticleTypes.SOUL, d.x, d.y + y, d.z, 2, 0.4, 0.2, 0.4, 0.05);
				}
				Util.anillo(w, d, 2.4, ParticleTypes.SOUL_FIRE_FLAME, 24);
				Util.sonido(w, d, SoundEvents.BLOCK_SOUL_SAND_BREAK, 1.6F, 0.6F);
				Util.sonido(w, d, SoundEvents.ENTITY_WITHER_BREAK_BLOCK, 0.9F, 1.4F);
			}
			Util.sacudida(w, e.getPos(), 1.5F, 40.0);
			erupObj.clear();
			lluviaPl.clear();
		}

		/** Calaveras en vuelo, anillos del grito y fuego del tajo: siguen aunque el Rey haga otra cosa. */
		void tickEfectosRey() {
			for (java.util.Iterator<Calav> it = calavs.iterator(); it.hasNext();) {
				Calav c = it.next();
				c.t++;
				double vel = c.azul ? 0.7 : 0.85;
				if (c.obj != null && c.obj.isAlive() && c.t > 4) {
					Vec3d dir = c.obj.getEyePos().subtract(c.pos).normalize();
					c.vel = c.vel.multiply(0.86).add(dir.multiply(0.16 * vel)).normalize().multiply(vel);
				} else if (c.vel.length() < 0.01) {
					c.vel = new Vec3d(0.0, -vel, 0.0);
				}
				c.pos = c.pos.add(c.vel);
				if (c.azul) {
					w.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, c.pos.x, c.pos.y, c.pos.z, 4, 0.15, 0.15, 0.15, 0.01);
					w.spawnParticles(ParticleTypes.ELECTRIC_SPARK, c.pos.x, c.pos.y, c.pos.z, 1, 0.1, 0.1, 0.1, 0.1);
				} else {
					w.spawnParticles(ParticleTypes.SMOKE, c.pos.x, c.pos.y, c.pos.z, 3, 0.12, 0.12, 0.12, 0.0);
					w.spawnParticles(ParticleTypes.SOUL, c.pos.x, c.pos.y, c.pos.z, 1, 0.1, 0.1, 0.1, 0.0);
				}
				BlockPos bp = BlockPos.ofFloored(c.pos);
				boolean choca = !w.getBlockState(bp).getCollisionShape(w, bp).isEmpty();
				boolean toca = false;
				for (ServerPlayerEntity p : Util.luchadores(w, c.pos, 3.0)) {
					if (p.getBoundingBox().expand(0.5).contains(c.pos)) {
						toca = true;
					}
				}
				if (choca || toca || c.t > 110) {
					double r = c.azul ? 4.0 : 2.6;
					for (ServerPlayerEntity p : Util.luchadores(w, c.pos, r + 1.5)) {
						if (p.squaredDistanceTo(c.pos) <= r * r) {
							Util.golpear(w, e, p, c.azul ? 16.0F : 8.0F, 0.7, 0.4);
							p.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, c.azul ? 140 : 100, 0));
						}
					}
					w.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, c.pos.x, c.pos.y, c.pos.z, c.azul ? 40 : 18, r * 0.4, r * 0.3, r * 0.4, 0.08);
					w.spawnParticles(ParticleTypes.LARGE_SMOKE, c.pos.x, c.pos.y, c.pos.z, 8, r * 0.3, r * 0.2, r * 0.3, 0.02);
					Util.anillo(w, c.pos, r, c.azul ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.SOUL, c.azul ? 32 : 20);
					Util.sonido(w, c.pos, SoundEvents.ENTITY_GENERIC_EXPLODE, c.azul ? 1.2F : 0.8F, c.azul ? 1.0F : 1.4F);
					it.remove();
				}
			}
			for (java.util.Iterator<Anillo> it = anillos.iterator(); it.hasNext();) {
				Anillo o = it.next();
				o.t++;
				if (o.t <= 0) {
					continue;
				}
				double r = 3.0 + o.t * 0.95;
				if (r > 19.0) {
					it.remove();
					continue;
				}
				Util.anillo(w, new Vec3d(o.c.x, o.c.y + 0.1, o.c.z), r, ParticleTypes.SOUL_FIRE_FLAME, Math.max(24, (int) (r * 4)));
				if (o.t == 1) {
					Util.sonido(w, o.c, SoundEvents.ENTITY_WITHER_SHOOT, 1.4F, 0.6F);
				}
				for (ServerPlayerEntity p : Util.luchadores(w, o.c, r + 3.0)) {
					double d = Math.hypot(p.getX() - o.c.x, p.getZ() - o.c.z);
					if (Math.abs(d - r) <= 1.3 && p.getY() <= o.c.y + 0.5 && !o.tocados.contains(p.getUuid())) {
						o.tocados.add(p.getUuid());
						Util.golpear(w, e, p, 5.0F, 0.9, 0.5);
					}
				}
			}
			for (java.util.Iterator<Linea> it = lineas.iterator(); it.hasNext();) {
				Linea l = it.next();
				l.t++;
				if (l.t % 3 == 0) {
					for (double s = 2.0; s <= 24.0; s += 1.5) {
						w.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, l.o.x + l.dx * s, l.o.y + 0.15, l.o.z + l.dz * s, 1, 0.5, 0.05, 0.5, 0.01);
					}
				}
				if (l.t % 10 == 0) {
					for (ServerPlayerEntity p : Util.luchadores(w, l.o, 30.0)) {
						double dx = p.getX() - l.o.x;
						double dz = p.getZ() - l.o.z;
						double s = dx * l.dx + dz * l.dz;
						double perp = Math.abs(-dx * l.dz + dz * l.dx);
						if (s >= 0.0 && s <= 24.0 && perp <= 2.0 && p.getY() < l.o.y + 1.5) {
							p.damage(w.getDamageSources().mobAttack(e), 3.0F);
						}
					}
				}
				if (l.t >= 60) {
					it.remove();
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

		/** El grito de almas: tres anillos que salen uno tras otro y hay que saltar. Los que están pegados a él reciben un empujón. */
		void grito() {
			Vec3d c = e.getPos();
			onda(c, 3.5, 3.0F, 1.4, 0.5);
			for (int i = 0; i < 3; i++) {
				anillos.add(new Anillo(c, -12 * i));
			}
			Util.anillo(w, c, 3.0, ParticleTypes.SOUL, 24);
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
