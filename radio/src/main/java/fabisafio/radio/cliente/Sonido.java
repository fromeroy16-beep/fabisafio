package fabisafio.radio.cliente;

import fabisafio.radio.RadioBE;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Decide qué radios suenan: las más cercanas dentro del rango, con volumen que baja con la distancia. */
public final class Sonido {
	private Sonido() {
	}

	/** Hasta dónde se oye, en bloques. */
	static final double RANGO = 24;
	/** Una radio que ya suena sigue un poco más allá del rango antes de cortarse. */
	static final double SALIDA = 30;
	/** Cuántas pueden sonar a la vez (cada una baja su propia transmisión). */
	static final int MAX = 3;

	private static final Map<BlockPos, Emisora> activas = new HashMap<>();
	private static final Map<BlockPos, RadioBE> vistas = new HashMap<>();
	private static final Map<BlockPos, String> avisadas = new HashMap<>();

	/** Lo llama cada radio, cada tick, mientras su chunk está cargado. */
	public static void visto(RadioBE be) {
		vistas.put(be.getPos().toImmutable(), be);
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
			for (Map.Entry<BlockPos, Emisora> e : activas.entrySet()) {
				Vec3d c = Vec3d.ofCenter(e.getKey());
				e.getValue().tick(0f, c.x, c.y, c.z, true);
			}
			vistas.clear();
			return;
		}

		// 1) cerrar las que ya no valen
		for (Iterator<Map.Entry<BlockPos, Emisora>> it = activas.entrySet().iterator(); it.hasNext(); ) {
			Map.Entry<BlockPos, Emisora> e = it.next();
			Emisora em = e.getValue();
			RadioBE be = vistas.get(e.getKey());
			em.ausente = be == null ? em.ausente + 1 : 0;
			boolean sigue = be != null && be.getUrl().equals(em.url)
				&& Vec3d.ofCenter(e.getKey()).squaredDistanceTo(cam) <= SALIDA * SALIDA
				&& volumen > 0f;
			if (!sigue && (be != null || em.ausente >= 3)) {
				em.cerrar();
				it.remove();
			}
		}
		avisadas.keySet().removeIf(p -> !vistas.containsKey(p));

		// 2) arrancar las más cercanas que estén dentro del rango
		if (volumen > 0f) {
			List<RadioBE> candidatas = new ArrayList<>();
			for (RadioBE be : vistas.values()) {
				if (!be.getUrl().isEmpty() && Vec3d.ofCenter(be.getPos()).squaredDistanceTo(cam) <= RANGO * RANGO) {
					candidatas.add(be);
				}
			}
			candidatas.sort((a, b) -> Double.compare(
				Vec3d.ofCenter(a.getPos()).squaredDistanceTo(cam), Vec3d.ofCenter(b.getPos()).squaredDistanceTo(cam)));
			int vivas = 0;
			for (Emisora em : activas.values()) {
				if (!em.fallo()) {
					vivas++;
				}
			}
			for (RadioBE be : candidatas) {
				if (vivas >= MAX) {
					break;
				}
				BlockPos p = be.getPos().toImmutable();
				if (activas.containsKey(p) || be.getUrl().equals(avisadas.get(p))) {
					continue;
				}
				activas.put(p, new Emisora(p, be.getUrl()));
				vivas++;
			}
		}

		// 3) mover el audio de las que suenan
		for (Map.Entry<BlockPos, Emisora> e : activas.entrySet()) {
			Emisora em = e.getValue();
			if (em.fallo()) {
				if (!em.url.equals(avisadas.get(e.getKey()))) {
					avisadas.put(e.getKey(), em.url);
					mc.inGameHud.setOverlayMessage(Text.literal("Radio: no se pudo reproducir"), false);
				}
				continue;
			}
			Vec3d c = Vec3d.ofCenter(e.getKey());
			double d = Math.sqrt(c.squaredDistanceTo(cam));
			em.tick(ganancia(d) * volumen, c.x, c.y, c.z, false);
		}
		vistas.clear();
	}

	/** Volumen según la distancia: pleno de cerca, cae suave hasta cero en el rango. */
	static float ganancia(double d) {
		if (d <= 2) {
			return 1f;
		}
		if (d >= RANGO) {
			return 0f;
		}
		double f = 1 - (d - 2) / (RANGO - 2);
		return (float) (f * f);
	}

	public static void cerrarTodo() {
		for (Emisora e : activas.values()) {
			e.cerrar();
		}
		activas.clear();
		avisadas.clear();
	}
}
