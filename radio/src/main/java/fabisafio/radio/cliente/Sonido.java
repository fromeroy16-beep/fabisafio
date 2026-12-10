package fabisafio.radio.cliente;

import fabisafio.radio.Radio;
import fabisafio.radio.RadioBE;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * Decide qué radios suenan: las del suelo y las que llevan los jugadores en la mano (la tuya incluida),
 * las más cercanas dentro del rango, con volumen que baja con la distancia.
 */
public final class Sonido {
	private Sonido() {
	}

	/** Hasta dónde se oye, en bloques. */
	static final double RANGO = 100;
	/** Una radio que ya suena sigue un poco más allá del rango antes de cortarse. */
	static final double SALIDA = 106;
	/** Cuántas pueden sonar a la vez (cada una baja su propia transmisión). */
	static final int MAX = 3;
	/** A qué altura del jugador suena la radio que lleva al hombro. */
	private static final double ALTURA_HOMBRO = 1.4;

	/** Una radio sonando o por sonar: de dónde, qué dirección y en qué punto del mundo. */
	private record Origen(Object clave, String url, Vec3d pos, int volumen) {
		/** Hasta dónde se oye: con 100% el alcance normal, con más llega más lejos y con menos, menos. */
		double alcance() {
			return RANGO * volumen / 100.0;
		}

		/** Cuánto sube o baja el sonido de cerca (pasa de 100% hasta 150%). */
		float amplitud() {
			return Math.min(volumen / 100f, 1.5f);
		}
	}

	private static final Map<Object, Emisora> activas = new HashMap<>();
	private static final Map<BlockPos, RadioBE> vistas = new HashMap<>();
	private static final Map<Object, String> avisadas = new HashMap<>();
	private static final Map<Object, Integer> etapa = new HashMap<>();

	/** Mientras el jugador acaba de escribir una dirección, la radio le cuenta qué pasa (conectando, sonando, por qué no). */
	private static long avisarDesde;
	private static long avisarHasta;
	private static boolean avisoVacio;

	/** Lo llama la pantalla al mandar una dirección. */
	public static void avisarEstado() {
		avisarDesde = System.currentTimeMillis();
		avisarHasta = avisarDesde + 30000;
		avisoVacio = false;
		etapa.clear();
	}

	/** Lo llama cada radio del suelo, cada tick, mientras su chunk está cargado. */
	public static void visto(RadioBE be) {
		vistas.put(be.getPos().toImmutable(), be);
	}

	/** La dirección de la radio que lleva este jugador en la mano, o null. */
	private static String urlEnMano(PlayerEntity p) {
		for (ItemStack s : new ItemStack[] {p.getMainHandStack(), p.getOffHandStack()}) {
			if (s.isOf(Radio.ITEM)) {
				String u = s.getOrDefault(Radio.URL_ITEM, "");
				if (!u.isEmpty()) {
					return u;
				}
			}
		}
		return null;
	}

	private static int volumenEnMano(PlayerEntity p) {
		for (ItemStack s : new ItemStack[] {p.getMainHandStack(), p.getOffHandStack()}) {
			if (s.isOf(Radio.ITEM) && !s.getOrDefault(Radio.URL_ITEM, "").isEmpty()) {
				return s.getOrDefault(Radio.VOLUMEN_ITEM, 100);
			}
		}
		return 100;
	}

	public static void tick(MinecraftClient mc) {
		if (mc.world == null || mc.player == null) {
			cerrarTodo();
			vistas.clear();
			return;
		}
		Vec3d cam = mc.gameRenderer.getCamera().getPos();
		float volumen = mc.options.getSoundVolume(SoundCategory.RECORDS);
		boolean pausa = mc.isPaused();
		if (pausa) {
			// el mundo no avanza: no hay avisos de las radios, solo se pausa lo que suena
			for (Emisora em : activas.values()) {
				em.tick(0f, em.ubicacion.x, em.ubicacion.y, em.ubicacion.z, true);
			}
			vistas.clear();
			return;
		}

		// qué radios hay ahora: las del suelo y las que llevan los jugadores
		Map<Object, Origen> origenes = new HashMap<>();
		for (Map.Entry<BlockPos, RadioBE> e : vistas.entrySet()) {
			String u = e.getValue().getUrl();
			if (!u.isEmpty()) {
				origenes.put(e.getKey(), new Origen(e.getKey(), u, Vec3d.ofCenter(e.getKey()), e.getValue().getVolumen()));
			}
		}
		for (PlayerEntity p : mc.world.getPlayers()) {
			String u = urlEnMano(p);
			if (u != null) {
				origenes.put(p.getUuid(), new Origen(p.getUuid(), u, p.getPos().add(0, ALTURA_HOMBRO, 0), volumenEnMano(p)));
			}
		}

		long ahora = System.currentTimeMillis();
		boolean avisando = ahora < avisarHasta;
		if (avisando && volumen <= 0f && !avisoVacio) {
			avisoVacio = true;
			mc.inGameHud.setOverlayMessage(Text.literal("Radio: sube el volumen de Jukebox/Bloques musicales"), false);
		}

		// 1) cerrar las que ya no valen
		for (Iterator<Map.Entry<Object, Emisora>> it = activas.entrySet().iterator(); it.hasNext(); ) {
			Map.Entry<Object, Emisora> e = it.next();
			Emisora em = e.getValue();
			Origen o = origenes.get(e.getKey());
			em.ausente = o == null ? em.ausente + 1 : 0;
			boolean sigue = o != null && o.url().equals(em.url)
				&& o.pos().squaredDistanceTo(cam) <= (o.alcance() + SALIDA - RANGO) * (o.alcance() + SALIDA - RANGO)
				&& volumen > 0f;
			if (!sigue && (o != null || em.ausente >= 3)) {
				em.cerrar();
				it.remove();
			}
		}
		avisadas.keySet().removeIf(k -> !origenes.containsKey(k));

		// 2) arrancar las más cercanas que estén dentro del rango
		if (volumen > 0f) {
			List<Origen> candidatas = new ArrayList<>();
			for (Origen o : origenes.values()) {
				if (o.volumen() > 0 && o.pos().squaredDistanceTo(cam) <= o.alcance() * o.alcance()) {
					candidatas.add(o);
				}
			}
			candidatas.sort((a, b) -> Double.compare(a.pos().squaredDistanceTo(cam), b.pos().squaredDistanceTo(cam)));
			int vivas = 0;
			for (Emisora em : activas.values()) {
				if (!em.fallo()) {
					vivas++;
				}
			}
			for (Origen o : candidatas) {
				if (vivas >= MAX) {
					break;
				}
				if (activas.containsKey(o.clave()) || o.url().equals(avisadas.get(o.clave()))) {
					continue;
				}
				activas.put(o.clave(), new Emisora(o.clave(), o.url()));
				vivas++;
			}
		}

		// 3) mover el audio de las que suenan
		for (Map.Entry<Object, Emisora> e : activas.entrySet()) {
			Emisora em = e.getValue();
			Origen o = origenes.get(e.getKey());
			if (o != null) {
				em.ubicacion = o.pos();
			}
			if (em.fallo()) {
				if (!em.url.equals(avisadas.get(e.getKey()))) {
					avisadas.put(e.getKey(), em.url);
					mc.inGameHud.setOverlayMessage(Text.literal(em.motivo()), false);
				}
				continue;
			}
			Vec3d c = em.ubicacion;
			double d = Math.sqrt(c.squaredDistanceTo(cam));
			double alcance = o != null ? o.alcance() : RANGO;
			float amplitud = o != null ? o.amplitud() : 1f;
			em.tick(ganancia(d, alcance) * amplitud * volumen, c.x, c.y, c.z, false);
			if (avisando) {
				int fase = em.sono ? 2 : 1;
				if (etapa.getOrDefault(e.getKey(), 0) < fase) {
					etapa.put(e.getKey(), fase);
					mc.inGameHud.setOverlayMessage(Text.literal(fase == 1 ? "Radio: conectando..." : "Radio: sonando"), false);
				}
			}
		}
		// pasaron unos segundos y no hay ninguna radio sonando: lo más probable es que el servidor no guardó la dirección
		if (avisando && !avisoVacio && volumen > 0f && activas.isEmpty() && ahora - avisarDesde > 4000) {
			avisoVacio = true;
			mc.inGameHud.setOverlayMessage(Text.literal("Radio: el servidor no guardo la direccion (¿tiene el mod de la radio?)"), false);
		}
		vistas.clear();
	}

	/** Volumen según la distancia: pleno de cerca, y de lejos todavía se oye hasta el borde del alcance. */
	static float ganancia(double d, double alcance) {
		if (d <= 4) {
			return 1f;
		}
		if (d >= alcance) {
			return 0f;
		}
		// de lejos ya se oye bastante (30%): al entrar en el alcance sube suave en 10 bloques, y de ahí en adelante crece hasta el máximo
		double borde = Math.max(5, alcance - 10);
		if (d >= borde) {
			return (float) (0.3 * (alcance - d) / (alcance - borde));
		}
		double t = (d - 4) / (borde - 4);
		return (float) (0.3 + 0.7 * (1 - t) * (1 - t));
	}

	public static void cerrarTodo() {
		for (Emisora e : activas.values()) {
			e.cerrar();
		}
		activas.clear();
		avisadas.clear();
		etapa.clear();
	}
}
