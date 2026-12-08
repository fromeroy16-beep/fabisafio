package fabisafio.mercado;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

/** Ajustes del mercado negro: todo viene apagado y se enciende con /mercado. Se guarda en config/fabisafio_mercado.json. */
public final class Config {
	/** Bebidas: latas, sodas, botellas y tragos. */
	public static boolean bebidas = false;
	/** Hierba (suelta y armada) y su cultivo. */
	public static boolean hierba = false;
	/** Nivel de alcohol a partir del cual vienen Náusea y Lentitud. */
	public static int limiteAlcohol = 5;
	/** Probabilidad (en %) de que la hierba o el armado den un mal viaje en vez de su efecto; 0 lo apaga. */
	public static int malViaje = 8;
	/** Precio en fabitas por objeto; 0 lo saca de la venta. Lo que no está aquí usa el precio del catálogo. */
	public static final Map<String, Integer> PRECIOS = new LinkedHashMap<>();

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private static final class Datos {
		boolean bebidas;
		boolean hierba;
		int limiteAlcohol = 5;
		int malViaje = 8;
		Map<String, Integer> precios = new LinkedHashMap<>();
	}

	private Config() {
	}

	private static Path archivo() {
		return FabricLoader.getInstance().getConfigDir().resolve("fabisafio_mercado.json");
	}

	public static void cargar() {
		Path f = archivo();
		if (!Files.exists(f)) {
			guardar();
			return;
		}
		try {
			Datos d = GSON.fromJson(Files.readString(f, StandardCharsets.UTF_8), Datos.class);
			if (d != null) {
				bebidas = d.bebidas;
				hierba = d.hierba;
				limiteAlcohol = Math.max(1, Math.min(20, d.limiteAlcohol));
				malViaje = Math.max(0, Math.min(100, d.malViaje));
				PRECIOS.clear();
				if (d.precios != null) {
					PRECIOS.putAll(d.precios);
				}
			}
		} catch (IOException | RuntimeException e) {
			Mercado.LOG.warn("No se pudo leer {}: {}", f, e.toString());
		}
	}

	public static void guardar() {
		Datos d = new Datos();
		d.bebidas = bebidas;
		d.hierba = hierba;
		d.limiteAlcohol = limiteAlcohol;
		d.malViaje = malViaje;
		d.precios = new LinkedHashMap<>(PRECIOS);
		try {
			Files.writeString(archivo(), GSON.toJson(d), StandardCharsets.UTF_8);
		} catch (IOException e) {
			Mercado.LOG.warn("No se pudo guardar {}: {}", archivo(), e.toString());
		}
	}

	public static int precio(String id, int porDefecto) {
		return PRECIOS.getOrDefault(id, porDefecto);
	}
}
