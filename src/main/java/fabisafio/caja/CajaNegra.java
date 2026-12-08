package fabisafio.caja;

import fabisafio.Fabisafio;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.inventory.EnderChestInventory;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.screen.AbstractFurnaceScreenHandler;
import net.minecraft.screen.Generic3x3ContainerScreenHandler;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.HopperScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ShulkerBoxScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

/**
 * Caja negra: lleva en memoria, en anillos de tamaño fijo, los últimos 3 minutos de cada jugador (4 muestras por segundo) y de los
 * hechos que importan (daños, explosiones, peligros colocados, cofres, bloques rotos). Cuando pasa algo grave (una muerte, una
 * explosión cerca de alguien, un daño fuerte, lava/fuego/TNT junto a otro jugador) guarda un clip con 2 minutos antes y 30
 * segundos después. No decide nada ni castiga a nadie: solo anota. Todo se registra desde el hilo del servidor; la copia que se
 * escribe a disco es independiente y la escribe otro hilo.
 */
public final class CajaNegra {
	/** Ticks entre muestras. */
	static final int CADA = 5;
	static final int ANTES = 2400;
	static final int DESPUES = 600;
	/** Muestras por jugador: 3 minutos. */
	static final int N = 720;
	static final int EV_N = 3072;
	static final int HZ_N = 128;
	static final int HZ_RETENCION = 12000;
	/** Entre dos clips que no son de muerte. */
	static final int ENFRIAR = 1200;

	static final byte MUERTE = 1;
	static final byte DANIO = 2;
	static final byte EXPLOSION = 3;
	static final byte PELIGRO = 4;
	static final byte ROMPIO = 5;
	static final byte CONTENEDOR = 6;
	static final byte ENTRO = 7;
	static final byte SALIO = 8;
	static final byte MANUAL = 9;

	private static final Set<Item> PELIGROSOS = Set.of(Items.LAVA_BUCKET, Items.FLINT_AND_STEEL, Items.FIRE_CHARGE, Items.TNT,
		Items.TNT_MINECART, Items.END_CRYSTAL, Items.RESPAWN_ANCHOR);

	/** Un hecho anotado. Los objetos se crean una sola vez y se reescriben: anotar no reserva memoria. */
	static final class Ev {
		int t;
		byte tipo;
		String dim = "";
		int x;
		int y;
		int z;
		String actor = "";
		String objetivo = "";
		String detalle = "";
		float valor;

		void poner(int t, byte tipo, String dim, double x, double y, double z, String actor, String objetivo, String detalle, float valor) {
			this.t = t;
			this.tipo = tipo;
			this.dim = dim;
			this.x = (int) Math.floor(x);
			this.y = (int) Math.floor(y);
			this.z = (int) Math.floor(z);
			this.actor = actor;
			this.objetivo = objetivo;
			this.detalle = detalle;
			this.valor = valor;
		}

		Ev copia() {
			Ev e = new Ev();
			e.t = t;
			e.tipo = tipo;
			e.dim = dim;
			e.x = x;
			e.y = y;
			e.z = z;
			e.actor = actor;
			e.objetivo = objetivo;
			e.detalle = detalle;
			e.valor = valor;
			return e;
		}
	}

	/** Lo que se sabe de un jugador en los últimos 3 minutos. Posiciones en dieciseisavos de bloque. */
	static final class Anillo {
		final String nombre;
		final int[] t = new int[N];
		final int[] x = new int[N];
		final int[] y = new int[N];
		final int[] z = new int[N];
		final short[] yaw = new short[N];
		final short[] pitch = new short[N];
		final short[] hp = new short[N];
		final int[] item = new int[N];
		final byte[] flags = new byte[N];
		final byte[] dim = new byte[N];
		final byte[] gm = new byte[N];
		int cab;
		int n;
		int ultimo;
		// bloques rotos juntos en una sola línea
		int rotos;
		int rotosDesde;
		int rx;
		int ry;
		int rz;
		String rdim = "";
		// daño acumulado en 5 segundos
		float danio;
		int danioDesde;
		// último daño anotado, para juntar los seguidos
		int ldIdx = -1;
		int ldT;
		// último contenedor tocado y qué había dentro al abrirlo
		int cx;
		int cy;
		int cz;
		int ct = -100000;
		ScreenHandler pantalla;
		String tipoPantalla = "";
		Map<String, Integer> antes;

		Anillo(String nombre) {
			this.nombre = nombre;
		}
	}

	private static final class Pendiente {
		final int disparo;
		final long hora;
		final String dim;
		final int x;
		final int y;
		final int z;
		final String clase;
		final List<String> motivos = new ArrayList<>();

		Pendiente(int disparo, String clase, String motivo, String dim, double x, double y, double z) {
			this.disparo = disparo;
			this.hora = System.currentTimeMillis();
			this.clase = clase;
			this.dim = dim;
			this.x = (int) Math.floor(x);
			this.y = (int) Math.floor(y);
			this.z = (int) Math.floor(z);
			this.motivos.add(motivo);
		}
	}

	private static final Map<UUID, Anillo> ANILLOS = new HashMap<>();
	private static final Ev[] EV = new Ev[EV_N];
	private static final Ev[] HZ = new Ev[HZ_N];
	private static int evCab;
	private static int evN;
	private static int hzCab;
	private static int hzN;
	private static Pendiente pend;
	private static int ultimoDisparo = -100000;

	static {
		for (int i = 0; i < EV_N; i++) {
			EV[i] = new Ev();
		}
		for (int i = 0; i < HZ_N; i++) {
			HZ[i] = new Ev();
		}
	}

	private CajaNegra() {
	}

	public static void registrar() {
		ServerTickEvents.END_SERVER_TICK.register(CajaNegra::tick);
		ServerPlayConnectionEvents.JOIN.register((h, s, server) -> {
			ServerPlayerEntity p = h.player;
			evento(server, ENTRO, nombreDim(p.getWorld()), p.getX(), p.getY(), p.getZ(), nombre(p), "", "", 0f);
		});
		ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> {
			ServerPlayerEntity p = h.player;
			evento(server, SALIO, nombreDim(p.getWorld()), p.getX(), p.getY(), p.getZ(), nombre(p), "", "", 0f);
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> {
			if (pend != null) {
				volcar(s, pend);
				pend = null;
			}
			Clips.cerrar();
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			ANILLOS.clear();
			evCab = 0;
			evN = 0;
			hzCab = 0;
			hzN = 0;
			pend = null;
			ultimoDisparo = -100000;
		});
		ServerLifecycleEvents.SERVER_STARTED.register(s -> Clips.limpiarAlArrancar());
		ServerLivingEntityEvents.AFTER_DAMAGE.register(CajaNegra::alDanio);
		ServerLivingEntityEvents.AFTER_DEATH.register(CajaNegra::alMorir);
		PlayerBlockBreakEvents.AFTER.register((mundo, jugador, pos, estado, be) -> {
			if (!mundo.isClient && jugador instanceof ServerPlayerEntity p) {
				Anillo a = ANILLOS.get(p.getUuid());
				MinecraftServer s = p.getServer();
				if (a != null && s != null) {
					if (a.rotos == 0) {
						a.rotosDesde = s.getTicks();
						a.rdim = nombreDim(mundo);
					}
					a.rotos++;
					a.rx = pos.getX();
					a.ry = pos.getY();
					a.rz = pos.getZ();
				}
			}
		});
		UseBlockCallback.EVENT.register((jugador, mundo, mano, golpe) -> {
			if (!mundo.isClient && jugador instanceof ServerPlayerEntity p && p.getServer() != null) {
				alUsarBloque(p, mundo, golpe.getBlockPos(), golpe.getSide(), p.getStackInHand(mano));
			}
			return ActionResult.PASS;
		});
		UseEntityCallback.EVENT.register((jugador, mundo, mano, entidad, golpe) -> {
			if (!mundo.isClient && entidad instanceof CreeperEntity && jugador instanceof ServerPlayerEntity p && p.getServer() != null) {
				ItemStack pila = p.getStackInHand(mano);
				if (pila.isOf(Items.FLINT_AND_STEEL) || pila.isOf(Items.FIRE_CHARGE)) {
					alEncender(p, entidad, pila);
				}
			}
			return ActionResult.PASS;
		});
		Clips.registrarRed();
	}

	// ---- anotar ----

	static void evento(MinecraftServer s, byte tipo, String dim, double x, double y, double z, String actor, String objetivo, String detalle, float valor) {
		int ahora = s.getTicks();
		EV[evCab].poner(ahora, tipo, dim, x, y, z, actor, objetivo, detalle, valor);
		evCab = (evCab + 1) % EV_N;
		if (evN < EV_N) {
			evN++;
		}
		if (tipo == PELIGRO) {
			HZ[hzCab].poner(ahora, tipo, dim, x, y, z, actor, objetivo, detalle, valor);
			hzCab = (hzCab + 1) % HZ_N;
			if (hzN < HZ_N) {
				hzN++;
			}
		}
	}

	private static void alDanio(LivingEntity e, DamageSource fuente, float base, float tomado, boolean bloqueado) {
		if (!(e instanceof ServerPlayerEntity p) || tomado <= 0f || p.getServer() == null) {
			return;
		}
		MinecraftServer s = p.getServer();
		int ahora = s.getTicks();
		String atacante = nombreEntidad(fuente.getAttacker());
		String causa = fuente.getName();
		Anillo a = ANILLOS.get(p.getUuid());
		String yo = nombre(p);
		// los golpes seguidos de la misma causa se juntan en una línea
		if (a != null && a.ldIdx >= 0 && ahora - a.ldT <= 20) {
			Ev u = EV[a.ldIdx];
			if (u.tipo == DANIO && u.t <= a.ldT && yo.equals(u.actor) && atacante.equals(u.objetivo) && causa.equals(u.detalle)) {
				u.valor += tomado;
				a.ldT = ahora;
				fuerte(s, p, a, tomado, ahora, atacante, causa);
				return;
			}
		}
		int idx = evCab;
		evento(s, DANIO, nombreDim(p.getWorld()), p.getX(), p.getY(), p.getZ(), yo, atacante, causa, tomado);
		if (a != null) {
			a.ldIdx = idx;
			a.ldT = ahora;
			fuerte(s, p, a, tomado, ahora, atacante, causa);
		}
	}

	/** Seis corazones o más en cinco segundos: aunque sobreviva, es un clip. */
	private static void fuerte(MinecraftServer s, ServerPlayerEntity p, Anillo a, float tomado, int ahora, String atacante, String causa) {
		if (ahora - a.danioDesde > 100) {
			a.danio = 0f;
			a.danioDesde = ahora;
		}
		a.danio += tomado;
		if (a.danio >= 12f) {
			a.danio = -1000f;
			disparar(s, "dano", "daño fuerte a " + nombre(p) + (atacante.isEmpty() ? "" : " por " + atacante) + " (" + causa + ")",
				nombreDim(p.getWorld()), p.getX(), p.getY(), p.getZ(), false);
		}
	}

	private static void alMorir(LivingEntity e, DamageSource fuente) {
		if (!(e instanceof ServerPlayerEntity p) || p.getServer() == null) {
			return;
		}
		MinecraftServer s = p.getServer();
		String msg;
		try {
			msg = p.getDamageTracker().getDeathMessage().getString();
		} catch (RuntimeException ex) {
			msg = fuente.getName();
		}
		String yo = nombre(p);
		String dim = nombreDim(p.getWorld());
		evento(s, MUERTE, dim, p.getX(), p.getY(), p.getZ(), yo, nombreEntidad(fuente.getAttacker()), msg, 0f);
		disparar(s, "muerte", "murió " + yo, dim, p.getX(), p.getY(), p.getZ(), true);
	}

	private static void alUsarBloque(ServerPlayerEntity p, World mundo, BlockPos pos, net.minecraft.util.math.Direction lado, ItemStack pila) {
		MinecraftServer s = p.getServer();
		int ahora = s.getTicks();
		Anillo a = ANILLOS.get(p.getUuid());
		if (a != null) {
			a.cx = pos.getX();
			a.cy = pos.getY();
			a.cz = pos.getZ();
			a.ct = ahora;
		}
		if (pila.isEmpty() || !PELIGROSOS.contains(pila.getItem())) {
			return;
		}
		BlockPos donde = pos.offset(lado);
		String quien = nombre(p);
		String que = corto(Registries.ITEM.getId(pila.getItem()));
		String dim = nombreDim(mundo);
		evento(s, PELIGRO, dim, donde.getX(), donde.getY(), donde.getZ(), quien, que, "", 0f);
		// otro jugador a menos de 6 bloques: clip
		for (ServerPlayerEntity o : s.getPlayerManager().getPlayerList()) {
			if (o != p && o.getWorld() == mundo && o.squaredDistanceTo(donde.getX() + 0.5, donde.getY() + 0.5, donde.getZ() + 0.5) <= 36.0) {
				disparar(s, "peligro", quien + " usó " + que + " cerca de " + nombre(o), dim, donde.getX(), donde.getY(), donde.getZ(), false);
				break;
			}
		}
	}

	/** Alguien le prende la mecha a un creeper: se anota y, si hay otro jugador a menos de 10 bloques, es clip. */
	private static void alEncender(ServerPlayerEntity p, Entity creeper, ItemStack pila) {
		MinecraftServer s = p.getServer();
		String quien = nombre(p);
		String dim = nombreDim(p.getWorld());
		evento(s, PELIGRO, dim, creeper.getX(), creeper.getY(), creeper.getZ(), quien, corto(Registries.ITEM.getId(pila.getItem())) + " sobre creeper", "", 0f);
		for (ServerPlayerEntity o : s.getPlayerManager().getPlayerList()) {
			if (o != p && o.getWorld() == p.getWorld() && o.squaredDistanceTo(creeper) <= 100.0) {
				disparar(s, "peligro", quien + " encendió un creeper cerca de " + nombre(o), dim, creeper.getX(), creeper.getY(), creeper.getZ(), false);
				break;
			}
		}
	}

	/** Lo llama ExplosionCajaMixin antes de que la explosión toque el mundo: cubre creepers, TNT, cristales, camas, anclas, ghasts… */
	public static void explosion(ServerWorld w, double x, double y, double z, float poder, Entity fuente, LivingEntity causante, int bloques) {
		MinecraftServer s = w.getServer();
		if (s == null) {
			return;
		}
		String origen = fuente == null ? "bloque" : nombreEntidad(fuente);
		String causa = causante == null ? "" : nombreEntidad(causante);
		String dim = nombreDim(w);
		String detalle = bloques + " bloques";
		if (fuente instanceof MobEntity m && m.getTarget() != null) {
			detalle += "; perseguía a " + nombreEntidad(m.getTarget());
		}
		if (fuente instanceof CreeperEntity c && c.isIgnited()) {
			detalle += "; mecha encendida con yesquero";
		}
		evento(s, EXPLOSION, dim, x, y, z, origen, causa, detalle, poder);
		if (poder < 2f) {
			return;
		}
		boolean cerca = false;
		for (ServerPlayerEntity p : s.getPlayerManager().getPlayerList()) {
			if (p.getWorld() == w && p.squaredDistanceTo(x, y, z) <= 1024.0) {
				cerca = true;
				break;
			}
		}
		if (cerca || bloques >= 40) {
			disparar(s, "explosion", "explosión de " + origen + (causa.isEmpty() ? "" : " (" + causa + ")") + ", " + bloques + " bloques", dim, x, y, z, false);
		}
	}

	/** Dispara un clip por hand: /clips ahora. */
	static void manual(ServerPlayerEntity p) {
		MinecraftServer s = p.getServer();
		evento(s, MANUAL, nombreDim(p.getWorld()), p.getX(), p.getY(), p.getZ(), nombre(p), "", "", 0f);
		disparar(s, "manual", "clip manual de " + nombre(p), nombreDim(p.getWorld()), p.getX(), p.getY(), p.getZ(), true);
	}

	private static void disparar(MinecraftServer s, String clase, String motivo, String dim, double x, double y, double z, boolean siempre) {
		int ahora = s.getTicks();
		if (pend != null) {
			if (pend.motivos.size() < 8) {
				pend.motivos.add(motivo);
			}
			return;
		}
		if (!siempre && ahora - ultimoDisparo < ENFRIAR) {
			return;
		}
		pend = new Pendiente(ahora, clase, motivo, dim, x, y, z);
		ultimoDisparo = ahora;
	}

	// ---- cada tick ----

	private static void tick(MinecraftServer s) {
		int ahora = s.getTicks();
		if (ahora % CADA == 0) {
			muestrear(s, ahora);
		}
		if (pend != null && ahora >= pend.disparo + DESPUES) {
			Pendiente p = pend;
			pend = null;
			volcar(s, p);
		}
		if (ahora % 1200 == 0) {
			Iterator<Anillo> it = ANILLOS.values().iterator();
			while (it.hasNext()) {
				if (ahora - it.next().ultimo > N * CADA) {
					it.remove();
				}
			}
		}
	}

	private static void muestrear(MinecraftServer s, int ahora) {
		for (ServerPlayerEntity p : s.getPlayerManager().getPlayerList()) {
			Anillo a = ANILLOS.get(p.getUuid());
			if (a == null) {
				a = new Anillo(nombre(p));
				ANILLOS.put(p.getUuid(), a);
			}
			int i = a.cab;
			a.t[i] = ahora;
			a.x[i] = (int) (p.getX() * 16.0);
			a.y[i] = (int) (p.getY() * 16.0);
			a.z[i] = (int) (p.getZ() * 16.0);
			a.yaw[i] = (short) (MathHelper.wrapDegrees(p.getYaw()) * 100f);
			a.pitch[i] = (short) (p.getPitch() * 100f);
			a.hp[i] = (short) Math.min(32000, (int) (p.getHealth() * 10f));
			a.item[i] = Registries.ITEM.getRawId(p.getMainHandStack().getItem());
			int f = 0;
			if (p.isSneaking()) {
				f |= 1;
			}
			if (p.isSprinting()) {
				f |= 2;
			}
			if (p.isFallFlying()) {
				f |= 4;
			}
			if (p.isSwimming()) {
				f |= 8;
			}
			if (p.isOnGround()) {
				f |= 16;
			}
			if (p.isSleeping()) {
				f |= 32;
			}
			if (!p.isAlive()) {
				f |= 64;
			}
			a.flags[i] = (byte) f;
			a.dim[i] = codigoDim(p.getWorld());
			a.gm[i] = (byte) p.interactionManager.getGameMode().getId();
			a.cab = (i + 1) % N;
			if (a.n < N) {
				a.n++;
			}
			a.ultimo = ahora;
			if (a.rotos > 0 && ahora - a.rotosDesde >= 100) {
				cerrarRotos(s, a);
			}
			contenedor(s, p, a, ahora);
		}
	}

	private static void cerrarRotos(MinecraftServer s, Anillo a) {
		evento(s, ROMPIO, a.rdim, a.rx, a.ry, a.rz, a.nombre, "", "", a.rotos);
		a.rotos = 0;
	}

	// ---- cofres: qué entró y qué salió ----

	private static void contenedor(MinecraftServer s, ServerPlayerEntity p, Anillo a, int ahora) {
		ScreenHandler h = p.currentScreenHandler;
		if (h == a.pantalla) {
			return;
		}
		if (a.pantalla != null) {
			String cambio = diferencia(a.antes, contar(a.pantalla));
			if (!cambio.isEmpty()) {
				boolean cerca = ahora - a.ct < 200;
				double x = cerca ? a.cx : p.getX();
				double y = cerca ? a.cy : p.getY();
				double z = cerca ? a.cz : p.getZ();
				evento(s, CONTENEDOR, nombreDim(p.getWorld()), x, y, z, a.nombre, a.tipoPantalla, cambio, 0f);
			}
		}
		a.pantalla = null;
		a.antes = null;
		if (h != p.playerScreenHandler && interesa(h)) {
			a.pantalla = h;
			a.antes = contar(h);
			a.tipoPantalla = h instanceof ShulkerBoxScreenHandler ? "shulker" : h instanceof HopperScreenHandler ? "tolva"
				: h instanceof Generic3x3ContainerScreenHandler ? "dispensador" : h instanceof AbstractFurnaceScreenHandler ? "horno" : "cofre";
		}
	}

	private static boolean interesa(ScreenHandler h) {
		if (!(h instanceof GenericContainerScreenHandler || h instanceof ShulkerBoxScreenHandler || h instanceof HopperScreenHandler
			|| h instanceof Generic3x3ContainerScreenHandler || h instanceof AbstractFurnaceScreenHandler)) {
			return false;
		}
		for (Slot sl : h.slots) {
			if (sl.inventory instanceof EnderChestInventory) {
				return false;
			}
		}
		return true;
	}

	private static Map<String, Integer> contar(ScreenHandler h) {
		Map<String, Integer> m = new HashMap<>();
		for (Slot sl : h.slots) {
			if (sl.inventory instanceof PlayerInventory) {
				continue;
			}
			ItemStack st = sl.getStack();
			if (!st.isEmpty()) {
				m.merge(Registries.ITEM.getId(st.getItem()).getPath(), st.getCount(), Integer::sum);
			}
		}
		return m;
	}

	private static String diferencia(Map<String, Integer> antes, Map<String, Integer> despues) {
		if (antes == null) {
			return "";
		}
		StringBuilder saco = new StringBuilder();
		StringBuilder puso = new StringBuilder();
		Set<String> claves = new HashSet<>(antes.keySet());
		claves.addAll(despues.keySet());
		int sacados = 0;
		int puestos = 0;
		for (String k : claves) {
			int d = despues.getOrDefault(k, 0) - antes.getOrDefault(k, 0);
			if (d < 0 && sacados++ < 6) {
				saco.append(saco.length() == 0 ? "" : ", ").append(-d).append(' ').append(k);
			} else if (d > 0 && puestos++ < 6) {
				puso.append(puso.length() == 0 ? "" : ", ").append(d).append(' ').append(k);
			}
		}
		String r = "";
		if (saco.length() > 0) {
			r = "sacó " + saco;
		}
		if (puso.length() > 0) {
			r = r + (r.isEmpty() ? "" : "; ") + "puso " + puso;
		}
		return r;
	}

	// ---- clips ----

	/** Copia lo que cubre el clip (rápido, en el hilo del servidor) y le pasa la escritura a otro hilo. */
	private static void volcar(MinecraftServer s, Pendiente p) {
		for (Anillo a : ANILLOS.values()) {
			if (a.rotos > 0) {
				cerrarRotos(s, a);
			}
		}
		int ini = p.disparo - ANTES;
		int fin = p.disparo + DESPUES;
		Clips.Foto f = new Clips.Foto(p.hora, p.disparo, ini, fin, p.clase, p.dim, p.x, p.y, p.z, new ArrayList<>(p.motivos));
		Set<String> implicados = new HashSet<>();
		int primero = (evCab - evN + EV_N) % EV_N;
		for (int k = 0; k < evN; k++) {
			Ev e = EV[(primero + k) % EV_N];
			if (e.t >= ini && e.t <= fin) {
				f.eventos.add(e.copia());
				implicados.add(e.actor);
				implicados.add(e.objetivo);
			}
		}
		int hprimero = (hzCab - hzN + HZ_N) % HZ_N;
		for (int k = 0; k < hzN; k++) {
			Ev e = HZ[(hprimero + k) % HZ_N];
			if (e.t < ini && e.t >= ini - HZ_RETENCION) {
				f.antes.add(e.copia());
			}
		}
		int cdim = codigoDim(p.dim);
		long lejos = 200L * 16L;
		for (Anillo a : ANILLOS.values()) {
			int inicio = (a.cab - a.n + N) % N;
			int cuenta = 0;
			long minimo = Long.MAX_VALUE;
			for (int k = 0; k < a.n; k++) {
				int j = (inicio + k) % N;
				if (a.t[j] < ini || a.t[j] > fin) {
					continue;
				}
				cuenta++;
				if (a.dim[j] == cdim) {
					long dx = a.x[j] - p.x * 16L;
					long dz = a.z[j] - p.z * 16L;
					minimo = Math.min(minimo, Math.max(Math.abs(dx), Math.abs(dz)));
				}
			}
			if (cuenta == 0 || (minimo > lejos && !implicados.contains(a.nombre))) {
				continue;
			}
			Clips.Jugador fj = new Clips.Jugador(a.nombre, cuenta);
			int c = 0;
			for (int k = 0; k < a.n; k++) {
				int j = (inicio + k) % N;
				if (a.t[j] < ini || a.t[j] > fin) {
					continue;
				}
				fj.t[c] = a.t[j];
				fj.x[c] = a.x[j];
				fj.y[c] = a.y[j];
				fj.z[c] = a.z[j];
				fj.yaw[c] = a.yaw[j];
				fj.pitch[c] = a.pitch[j];
				fj.hp[c] = a.hp[j];
				fj.item[c] = a.item[j];
				fj.flags[c] = a.flags[j];
				fj.dim[c] = a.dim[j];
				fj.gm[c] = a.gm[j];
				c++;
			}
			f.jugadores.add(fj);
		}
		Clips.escribir(f);
		Fabisafio.LOG.info("[caja negra] clip guardado ({} jugadores, {} hechos): {}", f.jugadores.size(), f.eventos.size(), f.motivos.get(0));
	}

	// ---- ayudas ----

	static String nombre(ServerPlayerEntity p) {
		return p.getGameProfile().getName();
	}

	static String nombreEntidad(Entity e) {
		if (e == null) {
			return "";
		}
		if (e instanceof ServerPlayerEntity p) {
			return nombre(p);
		}
		return corto(Registries.ENTITY_TYPE.getId(e.getType()));
	}

	static String corto(Identifier id) {
		return "minecraft".equals(id.getNamespace()) ? id.getPath() : id.toString();
	}

	static String nombreDim(World w) {
		Identifier id = w.getRegistryKey().getValue();
		return corto(id);
	}

	static byte codigoDim(World w) {
		if (w.getRegistryKey() == World.OVERWORLD) {
			return 0;
		}
		if (w.getRegistryKey() == World.NETHER) {
			return 1;
		}
		return w.getRegistryKey() == World.END ? (byte) 2 : (byte) 3;
	}

	static byte codigoDim(String dim) {
		return switch (dim) {
			case "overworld" -> 0;
			case "the_nether" -> 1;
			case "the_end" -> 2;
			default -> 3;
		};
	}
}
