package fabisafio.guia;

import fabisafio.mobs.TextosAviso;
import fabisafio.red.GuiaDatosS2C;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/**
 * La guía (tecla G): enseña a todos los jugadores solo lo que la ruleta amarilla ya desbloqueó: los crafteos por familia y los
 * mobs nuevos. Todo lo demás sigue escondido, en el servidor.
 */
public final class Guia {
	public static final String SEP = "\u001f";
	/** Prefijo con el que el panel nombra una familia de crafteos entre los "mobs" de la ruleta amarilla. */
	public static final String PREFIJO = "craft:";
	private static volatile Set<String> desbloqueadas = Set.of();
	/** Recetas del juego de las familias aún cerradas: no funcionan. */
	private static volatile Set<Identifier> bloqueadasVanilla = Set.of();

	private Guia() {
	}

	public static void registrar() {
		RecetaGuia.registrar();
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> enviar(handler.player));
	}

	public static void cargar(MinecraftServer server) {
		Recetas.cargar();
		GuiaEstado e = GuiaEstado.get(server);
		if (!e.sembrado) {
			sembrar(e);
			e.markDirty();
		}
		recalcular(e);
		for (Identifier id : Recetas.vanilla().keySet()) {
			if (server.getRecipeManager().get(id).isEmpty()) {
				fabisafio.Fabisafio.LOG.warn("Guía: la receta {} no existe en este juego (no se oculta ni se bloquea)", id);
			}
		}
	}

	/** Las familias iniciales (lo básico: madera, piedra, cuero) empiezan abiertas. */
	private static void sembrar(GuiaEstado e) {
		for (Recetas.Familia f : Recetas.familias()) {
			if (f.inicial()) {
				e.familias.add(f.id());
			}
		}
		e.sembrado = true;
	}

	private static void recalcular(GuiaEstado e) {
		desbloqueadas = Set.copyOf(e.familias);
		Set<Identifier> cerradas = new java.util.HashSet<>();
		for (java.util.Map.Entry<Identifier, String> v : Recetas.vanilla().entrySet()) {
			if (!e.familias.contains(v.getValue())) {
				cerradas.add(v.getKey());
			}
		}
		bloqueadasVanilla = Set.copyOf(cerradas);
	}

	/** true si es una receta del juego que esta tabla maneja (se esconde de JEI aunque esté abierta). */
	public static boolean esVanillaOculta(Identifier id) {
		return Recetas.vanilla().containsKey(id);
	}

	/** true si es una receta del juego cuya familia sigue cerrada. */
	public static boolean bloqueada(Identifier id) {
		return bloqueadasVanilla.contains(id);
	}

	public static void limpiar() {
		desbloqueadas = Set.of();
		bloqueadasVanilla = Set.of();
	}

	/** Las familias abiertas (ids de familia, sin prefijo). */
	public static Set<String> desbloqueadas() {
		return desbloqueadas;
	}

	public static boolean esCrafteo(String id) {
		return id != null && id.startsWith(PREFIJO) && Recetas.familia(id.substring(PREFIJO.length())) != null;
	}

	public static boolean desbloqueado(String id) {
		return id != null && id.startsWith(PREFIJO) && desbloqueadas.contains(id.substring(PREFIJO.length()));
	}

	/** ids con o sin prefijo. Avisa a la guía de todos. */
	public static void desbloquear(MinecraftServer server, List<String> ids) {
		GuiaEstado e = GuiaEstado.get(server);
		for (String id : ids) {
			String f = id.startsWith(PREFIJO) ? id.substring(PREFIJO.length()) : id;
			if (Recetas.familia(f) != null) {
				e.familias.add(f);
			}
		}
		e.markDirty();
		recalcular(e);
		enviarATodos(server);
	}

	/** id null = todas. */
	public static boolean bloquear(MinecraftServer server, String id) {
		GuiaEstado e = GuiaEstado.get(server);
		boolean ok;
		if (id == null) {
			ok = !e.familias.isEmpty();
			e.familias.clear();
		} else {
			ok = e.familias.remove(id.startsWith(PREFIJO) ? id.substring(PREFIJO.length()) : id);
		}
		e.markDirty();
		recalcular(e);
		enviarATodos(server);
		return ok;
	}

	/** Vuelve la guía a su estado inicial: crafteos bloqueados (menos lo básico) y mobs ocultos (no apaga ni enciende ningún mob). */
	public static void reiniciar(MinecraftServer server) {
		GuiaEstado e = GuiaEstado.get(server);
		e.familias.clear();
		e.filas.clear();
		sembrar(e);
		e.markDirty();
		recalcular(e);
		enviarATodos(server);
	}

	/** Abre todos los crafteos y revela todos los mobs nuevos en la guía (los mobs ya revelados conservan su fila). */
	public static int desbloquearTodo(MinecraftServer server) {
		List<String> fam = new ArrayList<>();
		for (Recetas.Familia f : Recetas.familias()) {
			fam.add(f.id());
		}
		List<String> mobs = new ArrayList<>();
		for (fabisafio.mobs.MobsNuevos.Grupo g : fabisafio.mobs.MobsNuevos.grupos()) {
			mobs.addAll(g.ids());
		}
		desbloquear(server, fam);
		revelarMobs(server, mobs);
		return fam.size() + mobs.size();
	}

	/** La ruleta amarilla anunció estos mobs: pasan a la guía (en una fila nueva por cada cinco). */
	public static void revelarMobs(MinecraftServer server, List<String> ids) {
		GuiaEstado e = GuiaEstado.get(server);
		List<String> nuevos = new ArrayList<>();
		for (String id : ids) {
			if (!e.revelado(id) && !nuevos.contains(id)) {
				nuevos.add(id);
			}
		}
		for (int i = 0; i < nuevos.size(); i += 5) {
			e.filas.add(new ArrayList<>(nuevos.subList(i, Math.min(nuevos.size(), i + 5))));
		}
		if (!nuevos.isEmpty()) {
			e.markDirty();
			enviarATodos(server);
		}
	}

	/** Para el panel: las familias como un grupo más de la ruleta amarilla. */
	public static List<String> gruposTexto() {
		java.util.Map<String, List<String>> grupos = new java.util.LinkedHashMap<>();
		for (Recetas.Familia f : Recetas.familias()) {
			grupos.computeIfAbsent(f.grupo(), k -> new ArrayList<>()).add(PREFIJO + f.id());
		}
		List<String> l = new ArrayList<>();
		grupos.forEach((nombre, ids) -> l.add(nombre + "|" + String.join(",", ids)));
		return l;
	}

	/** Para el panel: las familias ya abiertas, como los mobs encendidos. */
	public static List<String> activos() {
		List<String> l = new ArrayList<>();
		for (Recetas.Familia f : Recetas.familias()) {
			if (desbloqueadas.contains(f.id())) {
				l.add(PREFIJO + f.id());
			}
		}
		return l;
	}

	/** Para el panel: el nombre de cada familia, con el mismo formato que los textos de los mobs. */
	public static List<String> lineasPanel() {
		List<String> l = new ArrayList<>();
		for (Recetas.Familia f : Recetas.familias()) {
			l.add("M" + SEP + PREFIJO + f.id() + SEP + f.nombre() + SEP + "false" + SEP);
		}
		return l;
	}

	public static void enviarATodos(MinecraftServer server) {
		for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
			enviar(p);
		}
	}

	public static void enviar(ServerPlayerEntity p) {
		MinecraftServer server = p.getServer();
		if (server == null) {
			return;
		}
		List<String> l = new ArrayList<>();
		GuiaEstado e = GuiaEstado.get(server);
		for (String fid : e.familias) {
			Recetas.Familia f = Recetas.familia(fid);
			if (f == null) {
				continue;
			}
			for (String rid : f.recetas()) {
				Recetas.Receta r = Recetas.receta(rid);
				if (r == null) {
					continue;
				}
				StringBuilder b = new StringBuilder("R").append(SEP).append(f.id()).append(SEP).append(f.nombre()).append(SEP)
					.append(net.minecraft.registry.Registries.ITEM.getId(r.resultado())).append(SEP).append(r.cantidad());
				for (String g : r.mesa()) {
					b.append(SEP).append(g);
				}
				l.add(b.toString());
			}
		}
		// las familias aún cerradas: solo cuántos objetos esconden, para dibujar esas incógnitas y ninguna más
		for (Recetas.Familia f : Recetas.familias()) {
			if (!e.familias.contains(f.id())) {
				java.util.Set<String> res = new java.util.HashSet<>();
				for (String rid : f.recetas()) {
					Recetas.Receta r = Recetas.receta(rid);
					if (r != null) {
						res.add(net.minecraft.registry.Registries.ITEM.getId(r.resultado()).toString());
					}
				}
				l.add("P" + SEP + Math.min(6, res.size()));
			}
		}
		for (int fila = 0; fila < e.filas.size(); fila++) {
			for (String mob : e.filas.get(fila)) {
				String nombre = TextosAviso.nombre(mob);
				String desc = TextosAviso.descripcion(mob);
				l.add("M" + SEP + mob + SEP + (nombre == null ? "" : nombre) + SEP + (desc == null ? "" : desc) + SEP + fila);
			}
		}
		// cuántos mobs nuevos faltan por revelar (las incógnitas de la pestaña de mobs); el cliente no tiene la lista
		java.util.Set<String> faltan = new java.util.HashSet<>();
		for (fabisafio.mobs.MobsNuevos.Grupo g : fabisafio.mobs.MobsNuevos.grupos()) {
			for (String id : g.ids()) {
				if (!e.revelado(id)) {
					faltan.add(id);
				}
			}
		}
		l.add("MP" + SEP + faltan.size());
		ServerPlayNetworking.send(p, new GuiaDatosS2C(l));
	}
}
