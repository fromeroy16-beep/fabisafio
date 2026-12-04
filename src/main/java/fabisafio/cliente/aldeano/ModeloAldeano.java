package fabisafio.cliente.aldeano;

import fabisafio.Fabisafio;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;

/** Lee los modelos OBJ del Aldeano Fabisafío (un trozo por objeto del archivo) y los dibuja sin pasar por el sistema de modelos. */
final class ModeloAldeano {
	private static final Map<String, Map<String, float[]>> CACHE = new HashMap<>();
	private static ResourceManager gestor;

	private ModeloAldeano() {
	}

	static Identifier textura(String nombre) {
		return recurso("textures/entity/aldeano_fabisafio/" + nombre + ".png");
	}

	private static Identifier recurso(String ruta) {
		return Identifier.of("fabisafio", ruta);
	}

	/** Cada trozo es una lista de vértices de 8 números: posición, textura y normal; de a cuatro por cara. */
	static synchronized Map<String, float[]> obtener(String nombre) {
		ResourceManager g = MinecraftClient.getInstance().getResourceManager();
		if (g != gestor) {
			gestor = g;
			CACHE.clear();
		}
		return CACHE.computeIfAbsent(nombre, ModeloAldeano::leer);
	}

	private static Map<String, float[]> leer(String nombre) {
		Map<String, List<float[]>> partes = new LinkedHashMap<>();
		List<float[]> pos = new ArrayList<>();
		List<float[]> uv = new ArrayList<>();
		List<float[]> nor = new ArrayList<>();
		String parte = "cuerpo";
		Optional<Resource> r = gestor.getResource(recurso("models/obj/" + nombre + ".obj"));
		try (BufferedReader lector = new BufferedReader(new InputStreamReader(r.orElseThrow().getInputStream(), StandardCharsets.UTF_8))) {
			String l;
			while ((l = lector.readLine()) != null) {
				String[] p = l.trim().split("\\s+");
				switch (p[0]) {
					case "o" -> parte = p[1];
					case "v" -> pos.add(numeros(p, 3));
					case "vt" -> uv.add(numeros(p, 2));
					case "vn" -> nor.add(numeros(p, 3));
					case "f" -> {
						List<float[]> lista = partes.computeIfAbsent(parte, k -> new ArrayList<>());
						for (int i = 1; i <= 4; i++) {
							String[] t = p[i].split("/");
							float[] a = pos.get(Integer.parseInt(t[0]) - 1);
							float[] b = uv.get(Integer.parseInt(t[1]) - 1);
							float[] c = nor.get(Integer.parseInt(t[2]) - 1);
							lista.add(new float[] {a[0], a[1], a[2], b[0], 1.0F - b[1], c[0], c[1], c[2]});
						}
					}
					default -> {
					}
				}
			}
		} catch (Exception e) {
			Fabisafio.LOG.error("No se pudo leer el modelo {}", nombre, e);
			return Map.of();
		}
		Map<String, float[]> salida = new LinkedHashMap<>();
		partes.forEach((k, vs) -> {
			float[] d = new float[vs.size() * 8];
			for (int i = 0; i < vs.size(); i++) {
				System.arraycopy(vs.get(i), 0, d, i * 8, 8);
			}
			salida.put(k, d);
		});
		return salida;
	}

	private static float[] numeros(String[] p, int n) {
		float[] f = new float[n];
		for (int i = 0; i < n; i++) {
			f[i] = Float.parseFloat(p[i + 1]);
		}
		return f;
	}

	static void dibujar(MatrixStack ps, VertexConsumer vc, float[] d, int luz, int overlay) {
		MatrixStack.Entry p = ps.peek();
		for (int i = 0; i < d.length; i += 8) {
			vc.vertex(p, d[i], d[i + 1], d[i + 2])
				.color(255, 255, 255, 255)
				.texture(d[i + 3], d[i + 4])
				.overlay(overlay)
				.light(luz)
				.normal(p, d[i + 5], d[i + 6], d[i + 7]);
		}
	}
}
