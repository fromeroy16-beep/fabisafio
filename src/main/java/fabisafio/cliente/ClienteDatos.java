package fabisafio.cliente;

import fabisafio.red.CatalogoS2C;
import fabisafio.red.PanelS2C;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

/** Lo último que mandó el servidor para el panel. */
public final class ClienteDatos {
	public static List<String> pilares = List.of();
	public static List<String> logros = List.of();
	public static List<Text> titulos = List.of();
	public static List<String> activos = List.of();
	public static List<String> mobs = List.of();
	/** Mobs nuevos que existen en el servidor (el panel no los lee de los mods del cliente). */
	public static List<fabisafio.mobs.MobsNuevos.Grupo> grupos = List.of();
	/** id → {vida, daño, velocidad, probabilidad %}, -1 = vanilla. */
	public static java.util.Map<String, double[]> vida = java.util.Map.of();

	private ClienteDatos() {
	}

	public static void recibir(PanelS2C p) {
		pilares = p.pilares();
		logros = p.logros();
		activos = p.activos();
		mobs = p.mobs();
		grupos = fabisafio.mobs.MobsNuevos.gruposDeTexto(p.grupos());
		java.util.Map<String, double[]> v = new java.util.HashMap<>();
		for (String l : p.vida()) {
			String[] x = l.split(" ");
			if (x.length == 4 || x.length == 5) {
				try {
					v.put(x[0], new double[] {Double.parseDouble(x[1]), Double.parseDouble(x[2]), Double.parseDouble(x[3]),
						x.length == 5 ? Double.parseDouble(x[4]) : -1.0});
				} catch (NumberFormatException ignorado) {
					// línea rara
				}
			}
		}
		vida = v;
		List<Text> t = new ArrayList<>();
		MinecraftClient mc = MinecraftClient.getInstance();
		for (String j : p.titulos()) {
			Text x;
			try {
				x = mc.world != null ? Text.Serialization.fromJson(j, mc.world.getRegistryManager()) : Text.literal(j);
			} catch (Exception e) {
				x = Text.literal("?");
			}
			t.add(x == null ? Text.literal("?") : x);
		}
		titulos = t;
	}

	/** El catálogo de la ruleta (cambios, momentos, descripciones de mobs): llega del servidor, el panel no lo trae escrito. */
	public static void recibirCatalogo(CatalogoS2C p) {
		fabisafio.cambios.Catalogo.cargar(p.pestanas(), p.cambios());
		fabisafio.mobs.TextosAviso.cargar(p.textos());
		fabisafio.momento.Momentos.cargar(p.momentos());
	}

	public static void olvidarCatalogo() {
		fabisafio.cambios.Catalogo.cargar(List.of(), List.of());
		fabisafio.mobs.TextosAviso.cargar(List.of());
		fabisafio.momento.Momentos.cargar(List.of());
	}

	/** Los grupos de mobs nuevos: los del servidor; si todavía no llegaron, los de los mods de este cliente. */
	public static List<fabisafio.mobs.MobsNuevos.Grupo> gruposMobs() {
		return grupos.isEmpty() ? fabisafio.mobs.MobsNuevos.grupos() : grupos;
	}

	public static Text tituloLogro(String id) {
		int i = logros.indexOf(id);
		return i >= 0 && i < titulos.size() ? titulos.get(i) : Text.literal(id == null ? "" : id);
	}
}
