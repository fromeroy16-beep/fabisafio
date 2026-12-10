package fabisafio.limusina.cliente;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;

/** Cuadriláteros de la limusina, generados por tools/generar.py (assets/fabisafio_limusina/mesh/limusina.txt). */
final class Malla {
	private static final int EMIS = 1, UNA_CARA = 2;
	/** grupo -> centro (solo las ruedas, grupos 1 a 4). */
	static final Map<Integer, float[]> CENTROS = new HashMap<>();
	private static final Map<Integer, List<float[]>> POR_GRUPO = new HashMap<>();

	static {
		try (InputStream in = Malla.class.getResourceAsStream("/assets/fabisafio_limusina/mesh/limusina.txt");
			 BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
			String linea;
			while ((linea = r.readLine()) != null) {
				String[] t = linea.trim().split(" ");
				if (t[0].equals("G")) {
					CENTROS.put(Integer.parseInt(t[1]), new float[] {Float.parseFloat(t[2]), Float.parseFloat(t[3]), Float.parseFloat(t[4])});
				} else if (t[0].equals("Q")) {
					// 0 = grupo, 1 = flags, 2..4 = normal, 5..24 = 4 vértices (x y z u v)
					float[] q = new float[t.length - 1];
					for (int i = 1; i < t.length; i++) {
						q[i - 1] = Float.parseFloat(t[i]);
					}
					POR_GRUPO.computeIfAbsent((int) q[0], k -> new ArrayList<>()).add(q);
				}
			}
		} catch (Exception e) {
			throw new RuntimeException("No se pudo leer la malla de la limusina", e);
		}
	}

	private Malla() {
	}

	/** Dibuja los cuadriláteros de un grupo, los de una cara (cristales) o los de dos. */
	static void dibujar(MatrixStack.Entry m, VertexConsumer vc, int grupo, int luz, boolean unaCara) {
		List<float[]> lista = POR_GRUPO.get(grupo);
		if (lista == null) {
			return;
		}
		for (float[] q : lista) {
			int flags = (int) q[1];
			if (((flags & UNA_CARA) != 0) != unaCara) {
				continue;
			}
			int l = (flags & EMIS) != 0 ? LightmapTextureManager.MAX_LIGHT_COORDINATE : luz;
			for (int i = 0; i < 4; i++) {
				int o = 5 + i * 5;
				vc.vertex(m, q[o], q[o + 1], q[o + 2]).color(255, 255, 255, 255).texture(q[o + 3], q[o + 4])
					.overlay(OverlayTexture.DEFAULT_UV).light(l).normal(m, q[2], q[3], q[4]);
			}
		}
	}
}
