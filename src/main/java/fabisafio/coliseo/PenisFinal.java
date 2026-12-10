package fabisafio.coliseo;

import fabisafio.mobs.MobsNuevos;
import fabisafio.red.PenisFinalS2C;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtFloat;
import net.minecraft.nbt.NbtList;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

/**
 * El evento final: el Peñis gigante (la montaña). Cuerpo de bloques sobre un Gigante invisible y quieto.
 * Fase 1 (3200 de vida): barra blanca de acumulación y aplauso en rebanada. A la mitad gira su ruleta, se cura a 3200 y entra en fase 2:
 * no se puede matar (renace), gira la ruleta sin avisar y lanza eventos al azar. Final abierto: los jugadores caen por desgaste.
 */
public final class PenisFinal {
	private static final SoundEvent RULETA = SoundEvent.of(Identifier.of("fabisafio", "ruleta"));
	private static final SoundEvent RISA = SoundEvent.of(Identifier.of("fabisafio", "muerte.risa"));
	private static final DustParticleEffect ROJO = new DustParticleEffect(new Vector3f(1.0F, 0.1F, 0.1F), 1.5F);
	private static final DustParticleEffect AMARILLO = new DustParticleEffect(new Vector3f(1.0F, 0.9F, 0.1F), 1.6F);

	// El aplauso (la W de Sett): rebanada de 80 grados y 22 bloques; el centro (el 83 % del ancho) hace todo el daño y los bordes el 40 %.
	/** La vida del Peñis en las dos fases. */
	public static final double VIDA = PenisEntity.VIDA;
	private static final double ALCANCE = 22.0;
	private static final double MITAD_ANGULO = 40.0;
	private static final double CENTRO = 0.83;
	private static final float BORDE = 0.4F;

	private static final String[] CREEPERS = {"nuclear_creeper", "root_creeper", "pastel_creeper", "matrioska_creeper", "resorte_creeper",
		"dron_creeper", "telarana_creeper", "racimo_creeper", "metal_creeper"};
	private static final String[] CRIATURAS = {"saltarina", "escorpion", "escarabajo", "ciempies", "medusa", "fantasma", "lanzahuesos", "flashbang", "encadenado"};
	private static final Set<String> AVISADOS = new HashSet<>();
	private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("fabisafio");
	private static final String[] VANILLA = {"zombie", "skeleton", "spider", "husk", "stray", "vindicator", "piglin_brute", "wither_skeleton", "blaze", "witch", "pillager"};

	private static final Map<UUID, Penis> BOSS = new HashMap<>();
	private static final Set<UUID> PARTES_NUEVAS = new HashSet<>();

	private PenisFinal() {
	}

	public static void registrar() {
		ServerTickEvents.END_SERVER_TICK.register(PenisFinal::alTick);
		ServerEntityEvents.ENTITY_LOAD.register((e, w) -> {
			if (!(w instanceof ServerWorld sw)) {
				return;
			}
			if (e.getCommandTags().contains("fab_penis_parte")) {
				if (!PARTES_NUEVAS.remove(e.getUuid())) {
					e.discard();
				}
				return;
			}
			if (e instanceof net.minecraft.entity.mob.GiantEntity && e.getCommandTags().contains("fab_penis")) {
				e.discard();
				return;
			}
			if (e instanceof PenisEntity m && m.getCommandTags().contains("fab_penis")) {
				if (!m.getCommandTags().contains(Jefes.etiquetaGen(sw.getServer()))) {
					m.discard();
					return;
				}
				Penis p = new Penis(m, sw);
				BOSS.put(m.getUuid(), p);
			}
		});
		ServerEntityEvents.ENTITY_UNLOAD.register((e, w) -> {
			Penis p = BOSS.remove(e.getUuid());
			if (p != null) {
				p.quitarTodo();
			}
		});
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((v, f, d) -> {
			Penis p = BOSS.get(v.getUuid());
			return p == null || !p.inmune();
		});
		ServerLivingEntityEvents.ALLOW_DEATH.register((v, f, d) -> {
			Penis p = BOSS.get(v.getUuid());
			if (p == null) {
				return true;
			}
			if (p.fase == 1) {
				v.setHealth(1.0F);
				return false;
			}
			v.setHealth(1.0F);
			return false;
		});
	}

	public static void invocar(ServerWorld w, Vec3d pos) {
		PenisEntity g = PenisEntity.TIPO.create(w);
		if (g == null) {
			return;
		}
		g.refreshPositionAndAngles(pos.x, pos.y, pos.z, 0.0F, 0.0F);
		Esbirros.attr(g, EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0);
		g.setHealth(g.getMaxHealth());
		g.setAiDisabled(true);
		g.setPersistent();
		g.setCustomName(Text.literal("Peñis gigante"));
		g.setCustomNameVisible(false);
		Esbirros.sinBotin(g);
		g.addCommandTag("fab_penis");
		g.addCommandTag(Jefes.etiquetaGen(w.getServer()));
		w.spawnEntity(g);
		Util.sonido(w, pos, RISA, 6.0F, 0.8F);
		Util.sacudida(w, pos, 4.0F, 80.0);
	}

	public static int purgar() {
		int n = 0;
		for (Penis p : new ArrayList<>(BOSS.values())) {
			p.quitarTodo();
			p.e.discard();
			n++;
		}
		BOSS.clear();
		return n;
	}

	private static void alTick(MinecraftServer server) {
		if (BOSS.isEmpty()) {
			return;
		}
		for (Penis p : new ArrayList<>(BOSS.values())) {
			if (p.e.isRemoved()) {
				p.quitarTodo();
				BOSS.remove(p.e.getUuid());
				continue;
			}
			try {
				p.tick();
			} catch (RuntimeException ex) {
				org.slf4j.LoggerFactory.getLogger("fabisafio").warn("Peñis final: fallo", ex);
			}
		}
	}

	private static NbtList nums(float... v) {
		NbtList l = new NbtList();
		for (float f : v) {
			l.add(NbtFloat.of(f));
		}
		return l;
	}

	private static final class Evento {
		final int id;
		int resta;

		Evento(int id, int resta) {
			this.id = id;
			this.resta = resta;
		}
	}

	private static final class Penis {
		final MobEntity e;
		final ServerWorld w;
		final ServerBossBar barra = new ServerBossBar(Text.literal("Peñis gigante").formatted(Formatting.BOLD), BossBar.Color.PINK, BossBar.Style.NOTCHED_20);
		final List<Entity> cuerpo = new ArrayList<>();
		final List<Entity> rueda = new ArrayList<>();
		final List<Evento> eventos = new ArrayList<>();
		int t;
		int fase;
		float vidaAntes;
		float acu;
		float meta;
		/** Aplauso: 0 libre, 1 avisando. */
		int aplauso;
		int aplausoT;
		float yawFijo;
		float dano;
		int cd = 80;
		/** 0 nada, 1 girando la ruleta de la transición, 2 renaciendo. */
		int estado;
		int estadoT;
		int proximaRisa = 300;
		/** Cuánto va de la risa (en ticks de sonido, ya con el tono); -1 si no se ríe. Sale en el estado que ve el cliente. */
		float risaF = 0.0F;
		float risaTono = 1.0F;
		int golpeVisto;
		int giro = -1;
		int proximoGiro = 400;
		int t2;

		Penis(MobEntity e, ServerWorld w) {
			this.e = e;
			this.w = w;
			this.fase = e.getCommandTags().contains("fab_penis_f2") ? 2 : 1;
			if (this.fase == 2) {
				barra.setColor(BossBar.Color.YELLOW);
			}
			this.vidaAntes = e.getHealth();
			this.meta = nuevaMeta();
			barra.setDarkenSky(false);
		}

		float nuevaMeta() {
			return 50.0F + w.random.nextInt(51);
		}

		boolean inmune() {
			return estado != 0;
		}

		Entity parte(String bloque, float sx, float sy, float sz, float tx, float ty, float tz) {
			Entity d = EntityType.BLOCK_DISPLAY.create(w);
			if (d == null) {
				return null;
			}
			NbtCompound n = new NbtCompound();
			NbtCompound bs = new NbtCompound();
			bs.putString("Name", "minecraft:" + bloque);
			n.put("block_state", bs);
			NbtCompound tr = new NbtCompound();
			tr.put("translation", nums(tx, ty, tz));
			tr.put("scale", nums(sx, sy, sz));
			tr.put("left_rotation", nums(0, 0, 0, 1));
			tr.put("right_rotation", nums(0, 0, 0, 1));
			n.put("transformation", tr);
			NbtCompound br = new NbtCompound();
			br.putInt("block", 15);
			br.putInt("sky", 15);
			n.put("brightness", br);
			n.putFloat("view_range", 6.0F);
			n.putFloat("shadow_radius", 0.0F);
			d.readNbt(n);
			d.refreshPositionAndAngles(e.getX(), e.getY(), e.getZ(), e.getYaw(), 0.0F);
			d.addCommandTag("fab_penis_parte");
			PARTES_NUEVAS.add(d.getUuid());
			w.spawnEntity(d);
			return d;
		}

		void add(List<Entity> l, Entity d) {
			if (d != null) {
				l.add(d);
			}
		}

		void construirRueda() {
			add(rueda, parte("yellow_concrete", 9, 0.6F, 9, -4.5F, 22, -4.5F));
			add(rueda, parte("black_concrete", 9.2F, 0.7F, 0.5F, -4.6F, 22, -0.25F));
			add(rueda, parte("black_concrete", 0.5F, 0.7F, 9.2F, -0.25F, 22, -4.6F));
			for (int i = 0; i < 8; i++) {
				double a = i * Math.PI / 4.0;
				add(rueda, parte(i % 2 == 0 ? "orange_concrete" : "gold_block", 1.4F, 0.8F, 1.4F, (float) (Math.cos(a) * 3.2 - 0.7), 22, (float) (Math.sin(a) * 3.2 - 0.7)));
			}
		}

		void quitarRueda() {
			for (Entity d : rueda) {
				d.discard();
			}
			rueda.clear();
		}

		void quitarTodo() {
			for (Entity d : cuerpo) {
				d.discard();
			}
			cuerpo.clear();
			quitarRueda();
			for (ServerPlayerEntity p : new ArrayList<>(barra.getPlayers())) {
				ServerPlayNetworking.send(p, new PenisFinalS2C(0, -1.0F));
			}
			barra.clearPlayers();
		}

		void reir(float tono) {
			Util.sonido(w, e.getPos(), RISA, 6.0F, tono);
			risaF = 0.0F;
			risaTono = tono;
		}

		/** Lo que el cliente necesita para animarlo: girando la ruleta, riendo, fase, aplauso y la varita en la mano. */
		void visual() {
			if (!(e instanceof PenisEntity pe)) {
				return;
			}
			int est = 0;
			boolean girando = estado != 0 || giro >= 0;
			if (girando) {
				est |= PenisEntity.GIRANDO;
			}
			if (fase == 2) {
				est |= PenisEntity.FASE2;
			}
			int ap = 0;
			if (aplauso == 1) {
				est |= PenisEntity.AVISANDO;
				ap = Math.max(1, aplausoT);
			} else if (golpeVisto > 0) {
				golpeVisto--;
				est |= PenisEntity.AVISANDO;
			}
			if (risaF >= 0.0F) {
				risaF += risaTono;
				if (risaF > 100.0F) {
					risaF = -1.0F;
				}
			}
			if (risaF >= 0.0F) {
				est |= PenisEntity.RIENDO;
			}
			pe.fijarEstado(est);
			pe.fijarRisa(risaF >= 0.0F ? (int) risaF : -1);
			pe.fijarAplauso(ap);
			ItemStack mano = girando ? new ItemStack(Coliseo.PALO_PENIS) : ItemStack.EMPTY;
			if (!ItemStack.areEqual(pe.getEquippedStack(EquipmentSlot.MAINHAND), mano)) {
				pe.equipStack(EquipmentSlot.MAINHAND, mano);
			}
		}

		void sincronizar() {
			for (Entity d : cuerpo) {
				d.refreshPositionAndAngles(e.getX(), e.getY(), e.getZ(), e.getYaw(), 0.0F);
			}
			for (Entity d : rueda) {
				d.refreshPositionAndAngles(e.getX(), e.getY(), e.getZ(), (t * 18.0F) % 360.0F, 0.0F);
			}
		}

		ServerPlayerEntity objetivo() {
			return Util.masCercano(w, e.getPos(), 70.0);
		}

		void tick() {
			t++;
			float hp = e.getHealth();
			if (estado == 0 && hp < vidaAntes) {
				acu = Math.min(100.0F, acu + (vidaAntes - hp) * PenisEntity.VIDA / PenisEntity.VIDA_REAL);
			}
			vidaAntes = hp;
			sincronizar();
			visual();
			if (t % 4 == 0) {
				Vec3d c = e.getPos();
				for (ServerPlayerEntity p : w.getPlayers()) {
					boolean cerca = p.squaredDistanceTo(c) <= 90.0 * 90.0;
					if (cerca) {
						barra.addPlayer(p);
						ServerPlayNetworking.send(p, new PenisFinalS2C(0, acu / 100.0F));
					} else if (barra.getPlayers().contains(p)) {
						barra.removePlayer(p);
						ServerPlayNetworking.send(p, new PenisFinalS2C(0, -1.0F));
					}
				}
				barra.setPercent(MathHelper.clamp(e.getHealth() / e.getMaxHealth(), 0.0F, 1.0F));
			}
			if (--proximaRisa <= 0) {
				reir(0.85F + w.random.nextFloat() * 0.3F);
				proximaRisa = (fase == 1 ? 500 : 260) + w.random.nextInt(500);
			}
			if (estado == 1) {
				transicion();
				return;
			}
			if (estado == 2) {
				renacer();
				return;
			}
			ServerPlayerEntity obj = objetivo();
			if (fase == 1 && hp <= e.getMaxHealth() / 2.0F) {
				estado = 1;
				estadoT = 0;
				aplauso = 0;
				construirRueda();
				return;
			}
			if (fase == 2 && hp <= 3.0F) {
				estado = 2;
				estadoT = 0;
				construirRueda();
				return;
			}
			if (obj != null) {
				if (aplauso == 0) {
					Util.girar(e, obj.getX() - e.getX(), obj.getZ() - e.getZ(), 5.0F);
				}
				aplausoTick(obj);
			}
			if (fase == 2) {
				fase2();
			}
		}

		// ------------------------------------------------------------ aplauso

		void aplausoTick(ServerPlayerEntity obj) {
			if (aplauso == 0) {
				if (cd > 0) {
					cd--;
				}
				if (cd <= 0 && acu >= meta) {
					aplauso = 1;
					aplausoT = 32;
					dano = acu;
					Util.sonido(w, e.getPos(), SoundEvents.ENTITY_WITHER_AMBIENT, 3.0F, 0.5F);
				}
				return;
			}
			aplausoT--;
			if (aplausoT > 10) {
				Util.girar(e, obj.getX() - e.getX(), obj.getZ() - e.getZ(), 3.0F);
			}
			yawFijo = e.getYaw();
			if (aplausoT % 2 == 0) {
				dibujarRebanada();
			}
			if (aplausoT <= 0) {
				golpe();
				aplauso = 0;
				acu = 0.0F;
				meta = nuevaMeta();
				cd = 50 + w.random.nextInt(60);
			}
		}

		Vec3d origen() {
			return e.getPos().add(0.0, 0.2, 0.0);
		}

		void dibujarRebanada() {
			Vec3d o = origen();
			double yaw = Math.toRadians(e.getYaw());
			for (int lado = -1; lado <= 1; lado += 2) {
				for (double r = 2.0; r <= ALCANCE; r += 1.6) {
					double a = yaw + Math.toRadians(lado * MITAD_ANGULO);
					w.spawnParticles(ROJO, o.x - Math.sin(a) * r, o.y, o.z + Math.cos(a) * r, 1, 0.0, 0.0, 0.0, 0.0);
				}
			}
			for (int i = 0; i <= 16; i++) {
				double a = yaw + Math.toRadians(-MITAD_ANGULO + 2.0 * MITAD_ANGULO * i / 16.0);
				w.spawnParticles(ROJO, o.x - Math.sin(a) * ALCANCE, o.y, o.z + Math.cos(a) * ALCANCE, 1, 0.0, 0.0, 0.0, 0.0);
			}
			for (int lado = -1; lado <= 1; lado += 2) {
				for (double r = 4.0; r <= ALCANCE; r += 3.0) {
					double a = yaw + Math.toRadians(lado * MITAD_ANGULO * CENTRO);
					w.spawnParticles(ParticleTypes.CRIT, o.x - Math.sin(a) * r, o.y + 0.1, o.z + Math.cos(a) * r, 1, 0.0, 0.0, 0.0, 0.0);
				}
			}
		}

		void golpe() {
			golpeVisto = 8;
			Vec3d o = origen();
			float yaw = e.getYaw();
			for (ServerPlayerEntity p : Util.luchadores(w, o, ALCANCE + 4.0)) {
				double dx = p.getX() - o.x;
				double dz = p.getZ() - o.z;
				double d = Math.hypot(dx, dz);
				if (d > ALCANCE || Math.abs(p.getY() - o.y) > 12.0) {
					continue;
				}
				double ang = Math.abs(MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(-dx, dz)) - yaw));
				if (ang > MITAD_ANGULO) {
					continue;
				}
				float f = ang <= MITAD_ANGULO * CENTRO ? 1.0F : BORDE;
				p.damage(w.getDamageSources().mobAttack(e), dano * f);
				Util.empujar(e, p, 1.8, 0.5);
			}
			for (int i = 0; i < 14; i++) {
				double r = 3.0 + i * 1.4;
				double a = Math.toRadians(yaw + (w.random.nextDouble() - 0.5) * 2.0 * MITAD_ANGULO);
				w.spawnParticles(ParticleTypes.CLOUD, o.x - Math.sin(a) * r, o.y + 1.0, o.z + Math.cos(a) * r, 6, 0.6, 0.5, 0.6, 0.05);
			}
			Util.sonido(w, o, SoundEvents.ENTITY_GENERIC_EXPLODE, 3.0F, 0.6F);
			Util.sonido(w, o, SoundEvents.BLOCK_ANVIL_LAND, 3.0F, 0.5F);
			Util.sacudida(w, o, 4.5F, 70.0);
		}

		// ------------------------------------------------------------ ruleta y fase 2

		void girarRuleta(int ticks) {
			if (estadoT % 50 == 1) {
				Util.sonido(w, e.getPos(), RULETA, 5.0F, 1.0F);
			}
			if (estadoT % 2 == 0) {
				double a = estadoT * 0.5;
				w.spawnParticles(AMARILLO, e.getX() + Math.cos(a) * 4.5, e.getY() + 22.5, e.getZ() + Math.sin(a) * 4.5, 2, 0.1, 0.1, 0.1, 0.0);
				w.spawnParticles(AMARILLO, e.getX() - Math.cos(a) * 4.5, e.getY() + 22.5, e.getZ() - Math.sin(a) * 4.5, 2, 0.1, 0.1, 0.1, 0.0);
			}
		}

		/** A la mitad de la fase 1: gira la ruleta, se cura y vuelve con toda la vida. */
		void transicion() {
			estadoT++;
			girarRuleta(150);
			if (estadoT == 1) {
				Util.sacudida(w, e.getPos(), 3.0F, 80.0);
			}
			if (estadoT >= 150) {
				reir(0.7F);
				quitarRueda();
				e.setHealth(e.getMaxHealth());
				vidaAntes = e.getMaxHealth();
				e.addCommandTag("fab_penis_f2");
				fase = 2;
				barra.setColor(BossBar.Color.YELLOW);
				estado = 0;
				acu = 0.0F;
				meta = nuevaMeta();
				proximoGiro = 300;
				t2 = 0;
				Util.sacudida(w, e.getPos(), 5.0F, 90.0);
			}
		}

		/** Cuando lo bajan casi a cero en la fase 2: se ríe, gira y vuelve a estar lleno. No se le puede ganar. */
		void renacer() {
			estadoT++;
			girarRuleta(100);
			if (estadoT % 4 == 0) {
				e.setHealth(Math.min(e.getMaxHealth(), e.getHealth() + e.getMaxHealth() / 25.0F));
			}
			if (estadoT >= 100) {
				reir(0.6F);
				quitarRueda();
				e.setHealth(e.getMaxHealth());
				vidaAntes = e.getMaxHealth();
				estado = 0;
			}
		}

		void fase2() {
			t2++;
			if (giro >= 0) {
				giro++;
				if (giro == 1) {
					construirRueda();
					estadoT = 1;
					Util.sonido(w, e.getPos(), RULETA, 5.0F, 1.0F);
				}
				estadoT = giro;
				girarRuleta(100);
				if (giro >= 100) {
					quitarRueda();
					giro = -1;
					lanzarEvento();
					proximoGiro = Math.max(140, 380 - t2 / 8) + w.random.nextInt(120);
				}
			} else if (--proximoGiro <= 0) {
				giro = 0;
			}
			for (Evento ev : new ArrayList<>(eventos)) {
				evento(ev);
				if (--ev.resta <= 0) {
					eventos.remove(ev);
				}
			}
		}

		void lanzarEvento() {
			int id = w.random.nextInt(5);
			switch (id) {
				case 0, 1 -> eventos.add(new Evento(id, 500));
				case 2 -> eventos.add(new Evento(2, 24));
				case 3 -> {
					for (ServerPlayerEntity p : Util.jugadores(w, e.getPos(), 90.0)) {
						ServerPlayNetworking.send(p, new PenisFinalS2C(1, 700.0F));
					}
				}
				default -> horda();
			}
		}

		void evento(Evento ev) {
			int pasado = ev.id == 2 ? 24 - ev.resta : 500 - ev.resta;
			switch (ev.id) {
				case 0, 1 -> {
					if (pasado % (ev.id == 0 ? 50 : 35) == 0) {
						for (ServerPlayerEntity p : Util.luchadores(w, e.getPos(), 80.0)) {
							String id = ev.id == 0 ? "nuclear_creeper" : CREEPERS[w.random.nextInt(CREEPERS.length)];
							creeper(p, id);
						}
					}
				}
				case 2 -> {
					if (pasado % 8 == 0) {
						for (ServerPlayerEntity p : Util.luchadores(w, e.getPos(), 90.0)) {
							if (pasado / 8 < 2 || w.random.nextBoolean()) {
								rayo(p);
							}
						}
					}
				}
				default -> {
				}
			}
		}

		void rayo(ServerPlayerEntity p) {
			LightningEntity l = EntityType.LIGHTNING_BOLT.create(w);
			if (l != null) {
				l.refreshPositionAfterTeleport(p.getX(), p.getY(), p.getZ());
				l.setCosmetic(true);
				w.spawnEntity(l);
			}
			p.damage(w.getDamageSources().magic(), 7.0F);
			p.setOnFireFor(3);
		}

		void creeper(ServerPlayerEntity p, String id) {
			EntityType<?> tipo = id.equals("creeper") ? EntityType.CREEPER : tipoDe("fabisafio_creepers", id);
			if (tipo == null) {
				tipo = EntityType.CREEPER;
			}
			colocar(p, tipo, 3.0, 9.0);
		}

		MobEntity colocar(ServerPlayerEntity p, EntityType<?> tipo, double rmin, double rmax) {
			if (Jefes.numEsbirros() > 90) {
				return null;
			}
			Entity ent = tipo.create(w);
			if (!(ent instanceof MobEntity m)) {
				if (ent != null) {
					ent.discard();
				}
				LOG.warn("Peñis final: {} no se pudo crear como mob", Registries.ENTITY_TYPE.getId(tipo));
				return null;
			}
			double a = w.random.nextDouble() * Math.PI * 2.0;
			double r = rmin + w.random.nextDouble() * (rmax - rmin);
			Vec3d s = Util.suelo(w, p.getX() + Math.cos(a) * r, p.getY(), p.getZ() + Math.sin(a) * r);
			if (s == null) {
				m.discard();
				return null;
			}
			m.refreshPositionAndAngles(s.x, s.y, s.z, w.random.nextFloat() * 360.0F, 0.0F);
			m.initialize(w, w.getLocalDifficulty(m.getBlockPos()), SpawnReason.COMMAND, null);
			Esbirros.marcar(w, m);
			if (!w.spawnEntity(m)) {
				LOG.warn("Peñis final: {} no pudo aparecer (rechazado al entrar al mundo)", Registries.ENTITY_TYPE.getId(tipo));
				return null;
			}
			Esbirros.forzarObjetivo(m, p);
			w.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, s.x, s.y + 1.0, s.z, 10, 0.3, 0.6, 0.3, 0.03);
			return m;
		}

		void horda() {
			List<EntityType<?>> lista = new ArrayList<>();
			for (String v : VANILLA) {
				Registries.ENTITY_TYPE.getOrEmpty(Identifier.of("minecraft", v)).ifPresent(lista::add);
			}
			// Todos los mobs nuevos de los mods de creepers y criaturas, por su nombre (no dependen de la lista del panel)
			for (String c : CREEPERS) {
				EntityType<?> t = tipoDe("fabisafio_creepers", c);
				if (t != null) {
					lista.add(t);
				}
			}
			for (String c : CRIATURAS) {
				EntityType<?> t = tipoDe("fabisafio_criaturas", c);
				if (t != null) {
					lista.add(t);
				}
			}
			if (lista.isEmpty()) {
				return;
			}
			Util.sonido(w, e.getPos(), SoundEvents.EVENT_RAID_HORN.value(), 6.0F, 0.8F);
			for (ServerPlayerEntity p : Util.luchadores(w, e.getPos(), 90.0)) {
				for (int i = 0; i < 6; i++) {
					colocar(p, lista.get(w.random.nextInt(lista.size())), 5.0, 12.0);
				}
			}
		}

		/** El tipo de mob de un mod por su nombre; null (y un aviso, una sola vez) si ese mod no está en el servidor. */
		EntityType<?> tipoDe(String espacio, String id) {
			Identifier i = Identifier.of(espacio, id);
			var t = Registries.ENTITY_TYPE.getOrEmpty(i);
			if (t.isEmpty()) {
				if (AVISADOS.add(i.toString())) {
					LOG.warn("Peñis final: el mob {} no existe en este servidor (¿falta el mod?)", i);
				}
				return null;
			}
			return t.get();
		}
	}
}
