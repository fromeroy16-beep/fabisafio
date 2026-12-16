package fabisafio.reglas;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.CommandNode;
import fabisafio.Fabisafio;
import fabisafio.red.ReglasDatosS2C;
import fabisafio.red.ReglasEditarC2S;
import fabisafio.red.ReglasPedirC2S;
import fabisafio.red.ReglasS2C;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;

/**
 * Reglas para quienes no administran: qué objetos no pueden tener en el creativo y qué comandos pueden usar.
 * Hay tres clases de gente: el dueño (sin ninguna regla y el único que las maneja), los roleplayers y los jugadores; cada grupo tiene sus listas.
 * Todo se decide aquí, en el servidor; a la vista solo le llega la lista de objetos para esconderlos de la pestaña.
 * Vive en config/fabisafio_reglas.json y se maneja con /reglas.
 */
public final class Reglas {
	/** Para quién se está armando el árbol de comandos (el autocompletado), mientras dura esa llamada. */
	public static final ThreadLocal<ServerPlayerEntity> ARBOL = new ThreadLocal<>();
	/**
	 * Comandos en curso (pueden ir uno dentro de otro, como /c que corre /gamemode): el jugador si el comando era de su lista,
	 * null si no. Mientras el de afuera sea de su lista, el jugador cuenta como operador de nivel 2 (ServerCommandSourceMixin).
	 */
	private static final java.util.ArrayDeque<java.util.Optional<ServerPlayerEntity>> EN_CURSO = new java.util.ArrayDeque<>();
	/** El jugador cuyo comando de su lista se está leyendo ahora (antes de ejecutarse): Minecraft revisa los selectores al leerlo. */
	private static ServerPlayerEntity leyendo;
	/**
	 * Comandos del juego que son de todos: el filtro de /reglas no los toca (cada uno revisa lo suyo; /r, por ejemplo, solo deja a
	 * los roleplayers). /skin y /tamano son del mod de roleplay.
	 */
	private static final java.util.Set<String> DEL_JUEGO = java.util.Set.of("r", "montana", "hermandad", "fabitas", "pagar", "skin", "tamano", "casa", "palo");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
		private static ReglasDatos datos;
	private static boolean filtroVisto;

	private Reglas() {
	}

	// ---- archivo ----

	private static Path ruta() {
		return FabricLoader.getInstance().getConfigDir().resolve("fabisafio_reglas.json");
	}

	static synchronized ReglasDatos datos() {
		if (datos == null) {
			ReglasDatos d = null;
			if (Files.exists(ruta())) {
				try (Reader r = Files.newBufferedReader(ruta())) {
					d = GSON.fromJson(r, ReglasDatos.class);
				} catch (Exception e) {
					Fabisafio.LOG.error("No se pudo leer {}; se usan las reglas por defecto", ruta(), e);
				}
			}
			if (d == null) {
				d = new ReglasDatos();
			}
			datos = sanear(d);
			guardar();
		}
		return datos;
	}

	private static ReglasDatos sanear(ReglasDatos d) {
		if (d.dueno == null) {
			d.dueno = "R0m3roUndPanzer";
		}
		if (d.vigilados == null) {
			d.vigilados = new ArrayList<>();
		}
		if (d.roleplayers == null) {
			d.roleplayers = new ArrayList<>();
		}
		if (d.jugador == null) {
			d.jugador = new ReglasDatos.Grupo();
		}
		if (d.roleplayer == null) {
			d.roleplayer = new ReglasDatos.Grupo();
		}
		for (ReglasDatos.Grupo g : new ReglasDatos.Grupo[] {d.jugador, d.roleplayer}) {
			if (g.objetos == null) {
				g.objetos = new ArrayList<>();
			}
			if (g.excepciones == null) {
				g.excepciones = new ArrayList<>();
			}
			if (g.comandos == null) {
				g.comandos = new ArrayList<>();
			}
		}
		return d;
	}

	private static synchronized void guardar() {
		try (Writer w = Files.newBufferedWriter(ruta())) {
			GSON.toJson(datos, w);
		} catch (IOException e) {
			Fabisafio.LOG.error("No se pudo guardar {}", ruta(), e);
		}
	}

	// ---- quién es quién ----

	private static boolean esta(List<String> lista, String nombre) {
		for (String s : lista) {
			if (s.equalsIgnoreCase(nombre)) {
				return true;
			}
		}
		return false;
	}

	/** Las reglas que le tocan a este jugador, o null si no tiene ninguna (el dueño). */
	private static ReglasDatos.Grupo grupoDe(ServerPlayerEntity p) {
		ReglasDatos d = datos();
		String nombre = p.getGameProfile().getName();
		if (nombre.equalsIgnoreCase(d.dueno)) {
			return null;
		}
		return esta(d.roleplayers, nombre) ? d.roleplayer : d.jugador;
	}

	private static ReglasDatos.Grupo grupo(String nombre) {
		return nombre.equals("roleplayer") ? datos().roleplayer : (nombre.equals("jugador") ? datos().jugador : null);
	}

	/** Las reglas de objetos que le tocan a este jugador, o null si no tiene (el dueño, o las reglas de objetos apagadas). */
	private static ReglasDatos.Grupo objetosDe(ServerPlayerEntity p) {
		return datos().objetosActivo ? grupoDe(p) : null;
	}

	/** Está en la lista de roleplayers de /reglas (el dueño no cuenta). */
	static boolean roleplayerDeReglas(ServerPlayerEntity p) {
		return esta(datos().roleplayers, p.getGameProfile().getName());
	}

	/** /r es de los roleplayers (y del dueño) y tiene su propio permiso: el filtro de comandos no lo toca. */
	static boolean puedeEspiar(ServerPlayerEntity p) {
		return esta(datos().roleplayers, p.getGameProfile().getName()) || p.getGameProfile().getName().equalsIgnoreCase(datos().dueno);
	}

	/** El dueño: el único sin reglas y el único que las maneja. */
	private static boolean esDueno(ServerPlayerEntity p) {
		return p.hasPermissionLevel(2) && p.getGameProfile().getName().equalsIgnoreCase(datos().dueno);
	}

	/** Para los demás módulos del dueño (caja negra). */
	public static boolean esDuenoJugador(ServerPlayerEntity p) {
		return esDueno(p);
	}

	public static String nombreDueno() {
		return datos().dueno;
	}

	/** El dueño escribiendo el comando, o la consola. */
	public static boolean esDuenoFuente(ServerCommandSource f) {
		return esDueno(f);
	}

	private static boolean esDueno(ServerCommandSource f) {
		ServerPlayerEntity p = f.getPlayer();
		return p == null ? f.getEntity() == null : esDueno(p);
	}

	// ---- registro ----

	public static void registrar() {
		ServerTickEvents.END_SERVER_TICK.register(Reglas::tick);
		RegistroObjetos.registrar();
		UseBlockCallback.EVENT.register((jugador, mundo, mano, golpe) -> {
			if (jugador instanceof ServerPlayerEntity p && prohibido(p, p.getStackInHand(mano))) {
				return ActionResult.FAIL;
			}
			return ActionResult.PASS;
		});
		UseItemCallback.EVENT.register((jugador, mundo, mano) -> {
			ItemStack pila = jugador.getStackInHand(mano);
			if (jugador instanceof ServerPlayerEntity p && prohibido(p, pila)) {
				return TypedActionResult.fail(pila);
			}
			return TypedActionResult.pass(pila);
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> enviar(handler.player));
		ServerLifecycleEvents.SERVER_STARTED.register(Reglas::arrancar);
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, recursos, ok) -> arrancar(server));
		CommandRegistrationCallback.EVENT.register((d, reg, env) -> comandos(d));
	}

	private static void arrancar(MinecraftServer s) {
		instalarFiltro(s);
		refrescar(s);
	}

	// ---- objetos ----

	private static boolean prohibido(ServerPlayerEntity p, ItemStack pila) {
		ReglasDatos.Grupo g = p.isCreative() && !pila.isEmpty() ? objetosDe(p) : null;
		return g != null && g.prohibido(pila);
	}

	private static void tick(MinecraftServer s) {
		EN_CURSO.clear();   // por si un comando cortó con una excepción y no alcanzó a cerrarse
		leyendo = null;
		if (s.getTicks() % 20 == 0) {
			NombresOcultos.tick(s);
		}

		if ((s.getTicks() & 1) != 0 || !datos().objetosActivo) {
			return;
		}
		for (ServerPlayerEntity p : s.getPlayerManager().getPlayerList()) {
			if (!p.isCreative()) {
				continue;
			}
			ReglasDatos.Grupo g = objetosDe(p);
			if (g == null || (!g.soloEsos && g.objetos.isEmpty())) {
				continue;
			}
			PlayerInventory inv = p.getInventory();
			boolean quito = false;
			for (int i = 0; i < inv.size(); i++) {
				ItemStack pila = inv.getStack(i);
				if (!pila.isEmpty() && g.prohibido(pila)) {
					inv.setStack(i, ItemStack.EMPTY);
					quito = true;
				}
			}
			if (quito) {
				p.currentScreenHandler.syncState();
				p.sendMessage(Text.literal("Objeto bloqueado").formatted(Formatting.RED), true);
			}
		}
	}

	private static void enviar(ServerPlayerEntity p) {
		if (ServerPlayNetworking.canSend(p, ReglasS2C.ID)) {
			ReglasDatos.Grupo g = objetosDe(p);
			ServerPlayNetworking.send(p, g == null ? new ReglasS2C(false, List.of(), List.of())
				: new ReglasS2C(g.soloEsos, new ArrayList<>(g.objetos), new ArrayList<>(g.excepciones)));
		}
	}

	/** Después de cambiar algo: a cada jugador se le vuelve a mandar su lista y su árbol de comandos. */
	private static void refrescar(MinecraftServer s) {
		for (ServerPlayerEntity p : s.getPlayerManager().getPlayerList()) {
			enviar(p);
			s.getPlayerManager().sendCommandTree(p);
		}
	}

	// ---- panel ----

	/** Los paquetes del panel (hay que llamarlo cuando ya están registrados los tipos). */
	public static void registrarRed() {
		ServerPlayNetworking.registerGlobalReceiver(ReglasPedirC2S.ID, (m, ctx) -> panel(ctx.player()));
		ServerPlayNetworking.registerGlobalReceiver(ReglasEditarC2S.ID, (m, ctx) -> editar(ctx.player(), m));
	}

	private static void panel(ServerPlayerEntity p) {
		if (esDueno(p) && ServerPlayNetworking.canSend(p, ReglasDatosS2C.ID)) {
			List<String> conectados = new ArrayList<>();
			for (ServerPlayerEntity o : p.getServer().getPlayerManager().getPlayerList()) {
				conectados.add(o.getGameProfile().getName());
			}
			ServerPlayNetworking.send(p, new ReglasDatosS2C(ReglasDatos.aJson(datos(), raices(p.getServer()), RegistroObjetos.recientes(), conectados)));
		}
	}

	private static void editar(ServerPlayerEntity quien, ReglasEditarC2S m) {
		if (!esDueno(quien)) {
			return;
		}
		ReglasDatos d = datos();
		ReglasDatos.Grupo g = grupo(m.grupo());
		boolean arbol = false;
		switch (m.accion()) {
			case "obj-on", "obj-off" -> d.objetosActivo = m.accion().equals("obj-on");
			case "cmd-on", "cmd-off" -> {
				d.comandosActivo = m.accion().equals("cmd-on");
				arbol = true;
			}
			case "prohibir", "permitir" -> {
				if (g != null) {
					for (String id : m.items()) {
						Identifier rl = Identifier.tryParse(id);
						Item item = rl == null ? null : Registries.ITEM.getOrEmpty(rl).orElse(null);
						if (item != null) {
							g.poner(new ItemStack(item), rl.toString(), m.accion().equals("prohibir"));
						}
					}
				}
			}
			case "todo-prohibido" -> {
				if (g != null) {
					g.todoProhibido();
				}
			}
			case "todo-permitido" -> {
				if (g != null) {
					g.todoPermitido();
				}
			}
			case "cmd+", "cmd-" -> {
				if (g != null) {
					for (String c : m.items()) {
						String n = c.trim().toLowerCase(Locale.ROOT);
						if (m.accion().equals("cmd+")) {
							if (!n.isEmpty() && !g.comandos.contains(n)) {
								g.comandos.add(n);
							}
						} else {
							g.comandos.remove(n);
						}
					}
					arbol = true;
				}
			}
			case "cmd-todos" -> {
				if (g != null) {
					g.comandos = new ArrayList<>(raices(quien.getServer()));
					arbol = true;
				}
			}
			case "vig+", "vig-" -> {
				for (String n : m.items()) {
					String nombre = n.trim();
					if (m.accion().equals("vig+")) {
						if (!nombre.isEmpty() && !esta(d.vigilados, nombre)) {
							d.vigilados.add(nombre);
						}
					} else {
						d.vigilados.removeIf(v -> v.equalsIgnoreCase(nombre));
					}
				}
			}
			case "vivo-on", "vivo-off" -> d.enVivo = m.accion().equals("vivo-on");
			case "cmd-basicos" -> {
				if (g != null) {
					g.comandos = new ArrayList<>(ReglasDatos.BASICOS);
					arbol = true;
				}
			}
			default -> {
				return;
			}
		}
		guardar();
		MinecraftServer s = quien.getServer();
		for (ServerPlayerEntity p : s.getPlayerManager().getPlayerList()) {
			enviar(p);
			if (arbol) {
				s.getPlayerManager().sendCommandTree(p);
			}
		}
		panel(quien);
	}

	// ---- comandos ----

	/** Lo llama el mixin antes de ejecutar cualquier comando; true = no se ejecuta. Solo mira a quien lo escribió, no a las entidades que ejecutan por otro. */
	public static boolean bloquear(ServerCommandSource fuente, String comando) {
		filtroVisto = true;
		ReglasDatos d = datos();
		if (!d.comandosActivo) {
			return false;
		}
		ServerPlayerEntity p = fuente.getPlayer();
		if (p == null) {
			return false;
		}
		ReglasDatos.Grupo g = grupoDe(p);
		if (g == null || DEL_JUEGO.contains(raiz(comando)) || g.comandos.contains(raiz(comando)) || permitidoAhora(p)) {
			return false;
		}
		p.sendMessage(Text.literal("Comando no permitido").formatted(Formatting.RED), false);
		return true;
	}

	/** ¿Está corriendo, para este jugador, un comando de su lista (este u otro que lo contiene)? */
	private static boolean permitidoAhora(ServerPlayerEntity p) {
		for (java.util.Optional<ServerPlayerEntity> o : EN_CURSO) {
			if (o.isPresent() && o.get() == p) {
				return true;
			}
		}
		return false;
	}

	/** Lo llama el mixin al empezar un comando que no se frenó. */
	public static void empezarComando(ServerCommandSource fuente, String comando) {
		ServerPlayerEntity p = fuente.getPlayer();
		ServerPlayerEntity permitido = null;
		if (p != null && datos().comandosActivo) {
			ReglasDatos.Grupo g = grupoDe(p);
			if (g != null && (g.comandos.contains(raiz(comando)) || permitidoAhora(p))) {
				permitido = p;
			}
		}
		EN_CURSO.push(java.util.Optional.ofNullable(permitido));
		leyendo = null;
	}

	public static void terminarComando() {
		EN_CURSO.poll();
	}

	/** Para ServerCommandSourceMixin: ¿esta fuente es de un jugador que está corriendo un comando de su lista? */
	public static boolean ejecutandoPermitido(ServerCommandSource fuente) {
		if (EN_CURSO.isEmpty() && leyendo == null) {
			return false;
		}
		net.minecraft.entity.Entity e = fuente.getEntity();
		return e instanceof ServerPlayerEntity p && (p == leyendo || permitidoAhora(p));
	}

	private static String raiz(String comando) {
		String c = comando.strip();
		if (c.startsWith("/")) {
			c = c.substring(1);
		}
		int i = 0;
		while (i < c.length() && !Character.isWhitespace(c.charAt(i))) {
			i++;
		}
		return c.substring(0, i).toLowerCase(Locale.ROOT);
	}

	/** El requisito de cada comando de la raíz, con un filtro que lo esconde del autocompletado de quien no lo tiene permitido. */
	private static final class Filtro implements Predicate<ServerCommandSource> {
		final String nombre;
		final Predicate<ServerCommandSource> original;

		Filtro(String nombre, Predicate<ServerCommandSource> original) {
			this.nombre = nombre;
			this.original = original;
		}

		@Override
		public boolean test(ServerCommandSource fuente) {
			ServerPlayerEntity para = ARBOL.get();
			if (datos().comandosActivo && !DEL_JUEGO.contains(nombre)) {
				if (para != null && fuente.getEntity() == para) {
					// armando el autocompletado: lo que no tiene permitido se esconde, lo permitido se muestra
					ReglasDatos.Grupo g = grupoDe(para);
					if (g != null) {
						return g.comandos.contains(nombre);
					}
				} else if (para == null && fuente.getEntity() instanceof ServerPlayerEntity quien) {
					// al ejecutar: un comando de su lista funciona aunque en vanilla pida ser operador
					ReglasDatos.Grupo g = grupoDe(quien);
					if (g != null && g.comandos.contains(nombre)) {
						leyendo = quien;
						return true;
					}
				}
			}
			return original.test(fuente);
		}
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static void instalarFiltro(MinecraftServer s) {
		try {
			Field campo = CommandNode.class.getDeclaredField("requirement");
			campo.setAccessible(true);
			for (CommandNode<ServerCommandSource> n : s.getCommandManager().getDispatcher().getRoot().getChildren()) {
				Object actual = campo.get(n);
				if (!(actual instanceof Filtro)) {
					campo.set(n, new Filtro(n.getName(), (Predicate) actual));
				}
			}
		} catch (ReflectiveOperationException | RuntimeException e) {
			Fabisafio.LOG.error("[reglas] no se pudo esconder los comandos del autocompletado (el filtro al escribirlos sigue funcionando)", e);
		}
	}

	private static List<String> raices(MinecraftServer s) {
		List<String> l = new ArrayList<>();
		for (CommandNode<ServerCommandSource> n : s.getCommandManager().getDispatcher().getRoot().getChildren()) {
			l.add(n.getName());
		}
		l.sort(String::compareTo);
		return l;
	}

	private static void decir(ServerCommandSource fuente, String texto) {
		fuente.sendFeedback(() -> Text.literal(texto), false);
	}

	private static LiteralArgumentBuilder<ServerCommandSource> encender(String nombre, boolean objetos) {
		return CommandManager.literal(nombre)
			.then(CommandManager.literal("on").executes(c -> cambiarInterruptor(c.getSource(), objetos, true)))
			.then(CommandManager.literal("off").executes(c -> cambiarInterruptor(c.getSource(), objetos, false)));
	}

	private static int cambiarInterruptor(ServerCommandSource f, boolean objetos, boolean valor) {
		if (objetos) {
			datos().objetosActivo = valor;
		} else {
			datos().comandosActivo = valor;
		}
		guardar();
		refrescar(f.getServer());
		decir(f, valor ? "Encendido" : "Apagado");
		return 1;
	}

	private static com.mojang.brigadier.builder.RequiredArgumentBuilder<ServerCommandSource, String> grupoArg() {
		return CommandManager.argument("grupo", StringArgumentType.word()).suggests((c, b) -> {
			b.suggest("jugador");
			b.suggest("roleplayer");
			return b.buildFuture();
		});
	}

	private static void comandos(CommandDispatcher<ServerCommandSource> d) {
		d.register(CommandManager.literal("reglas")
			.requires(Reglas::esDueno)
			.executes(c -> abrir(c.getSource()))
			.then(encender("comandos", false))
			.then(encender("objetos", true))
			.then(CommandManager.literal("objeto")
				.then(CommandManager.literal("bloquear")
					.then(grupoArg()
						.executes(c -> objeto(c.getSource(), StringArgumentType.getString(c, "grupo"), null, true))
						.then(CommandManager.argument("objeto", StringArgumentType.greedyString())
							.suggests((c, b) -> {
								Registries.ITEM.getIds().forEach(id -> b.suggest(id.toString()));
								return b.buildFuture();
							})
							.executes(c -> objeto(c.getSource(), StringArgumentType.getString(c, "grupo"), StringArgumentType.getString(c, "objeto"), true)))))
				.then(CommandManager.literal("permitir")
					.then(grupoArg()
						.executes(c -> objeto(c.getSource(), StringArgumentType.getString(c, "grupo"), null, false))
						.then(CommandManager.argument("objeto", StringArgumentType.greedyString())
							.suggests((c, b) -> {
								ReglasDatos.Grupo g = grupo(StringArgumentType.getString(c, "grupo"));
								if (g != null) {
									g.objetos.forEach(b::suggest);
								}
								return b.buildFuture();
							})
							.executes(c -> objeto(c.getSource(), StringArgumentType.getString(c, "grupo"), StringArgumentType.getString(c, "objeto"), false)))))
				.then(CommandManager.literal("lista")
					.then(grupoArg().executes(c -> lista(c.getSource(), StringArgumentType.getString(c, "grupo"), true)))))
			.then(CommandManager.literal("comando")
				.then(CommandManager.literal("permitir")
					.then(grupoArg()
						.then(CommandManager.argument("nombre", StringArgumentType.word())
							.suggests((c, b) -> {
								raices(c.getSource().getServer()).forEach(b::suggest);
								return b.buildFuture();
							})
							.executes(c -> comando(c.getSource(), StringArgumentType.getString(c, "grupo"), StringArgumentType.getString(c, "nombre"), true)))))
				.then(CommandManager.literal("quitar")
					.then(grupoArg()
						.then(CommandManager.argument("nombre", StringArgumentType.word())
							.suggests((c, b) -> {
								ReglasDatos.Grupo g = grupo(StringArgumentType.getString(c, "grupo"));
								if (g != null) {
									g.comandos.forEach(b::suggest);
								}
								return b.buildFuture();
							})
							.executes(c -> comando(c.getSource(), StringArgumentType.getString(c, "grupo"), StringArgumentType.getString(c, "nombre"), false)))))
				.then(CommandManager.literal("lista")
					.then(grupoArg().executes(c -> lista(c.getSource(), StringArgumentType.getString(c, "grupo"), false)))))
			.then(CommandManager.literal("estado").executes(c -> estado(c.getSource())))
			.then(personas()));
	}

	private static LiteralArgumentBuilder<ServerCommandSource> personas() {
		return CommandManager.literal("roleplayer")
			.then(CommandManager.literal("agregar")
				.then(CommandManager.argument("jugador", StringArgumentType.word())
					.suggests((c, b) -> {
						c.getSource().getServer().getPlayerManager().getPlayerList().forEach(p -> b.suggest(p.getGameProfile().getName()));
						return b.buildFuture();
					})
					.executes(c -> persona(c.getSource(), StringArgumentType.getString(c, "jugador"), true))))
			.then(CommandManager.literal("quitar")
				.then(CommandManager.argument("jugador", StringArgumentType.word())
					.suggests((c, b) -> {
						datos().roleplayers.forEach(b::suggest);
						return b.buildFuture();
					})
					.executes(c -> persona(c.getSource(), StringArgumentType.getString(c, "jugador"), false))))
			.then(CommandManager.literal("lista").executes(c -> {
				List<String> l = datos().roleplayers;
				decir(c.getSource(), l.isEmpty() ? "Nadie" : String.join(", ", l));
				return l.size();
			}));
	}

	/** /reglas: le abre al dueño su pantalla (los datos llegan al panel y este la abre). */
	private static int abrir(ServerCommandSource f) {
		ServerPlayerEntity p = f.getPlayer();
		if (p == null) {
			return estado(f);
		}
		if (!ServerPlayNetworking.canSend(p, ReglasDatosS2C.ID)) {
			decir(f, "Falta el panel");
			return 0;
		}
		panel(p);
		return 1;
	}

	private static int estado(ServerCommandSource f) {
		ReglasDatos d = datos();
		decir(f, "Objetos: " + (d.objetosActivo ? "on" : "off") + " · Comandos: " + (d.comandosActivo ? "on" : "off")
			+ (filtroVisto ? "" : " · filtro de comandos sin comprobar"));
		decir(f, "Roleplayers: " + (d.roleplayers.isEmpty() ? "nadie" : String.join(", ", d.roleplayers)));
		return 1;
	}

	private static int lista(ServerCommandSource f, String nombre, boolean objetos) {
		ReglasDatos.Grupo g = grupo(nombre);
		if (g == null) {
			decir(f, "Grupo: jugador o roleplayer");
			return 0;
		}
		List<String> l = objetos ? g.objetos : g.comandos;
		String modo = objetos ? (g.soloEsos ? "Solo estos: " : "Bloqueados: ") : "";
		decir(f, l.isEmpty() ? modo + "vacío" : modo + String.join(", ", l));
		return l.size();
	}

	/** Bloquea o permite un objeto de un grupo; sin patrón toma el objeto que el dueño tiene en la mano. */
	private static int objeto(ServerCommandSource f, String nombre, String patron, boolean bloquear) {
		ReglasDatos.Grupo g = grupo(nombre);
		if (g == null) {
			decir(f, "Grupo: jugador o roleplayer");
			return 0;
		}
		String p = patron;
		if (p == null) {
			ServerPlayerEntity yo = f.getPlayer();
			ItemStack mano = yo == null ? ItemStack.EMPTY : yo.getMainHandStack();
			if (mano.isEmpty()) {
				decir(f, "Pon el objeto en la mano o escribe su id");
				return 0;
			}
			p = Registries.ITEM.getId(mano.getItem()).toString();
		}
		p = p.trim().toLowerCase(Locale.ROOT);
		if (p.isEmpty()) {
			return 0;
		}
		boolean cambio = true;
		g.ponerPatron(p, bloquear);
		guardar();
		refrescar(f.getServer());
		decir(f, (bloquear ? "Bloqueado: " : "Permitido: ") + p);
		return cambio ? 1 : 0;
	}

	private static int comando(ServerCommandSource f, String nombre, String cual, boolean permitir) {
		ReglasDatos.Grupo g = grupo(nombre);
		if (g == null) {
			decir(f, "Grupo: jugador o roleplayer");
			return 0;
		}
		String c = cual.toLowerCase(Locale.ROOT);
		boolean cambio = permitir ? (!g.comandos.contains(c) && g.comandos.add(c)) : g.comandos.remove(c);
		guardar();
		refrescar(f.getServer());
		decir(f, cambio ? (permitir ? "Permitido: " : "Quitado: ") + c : (permitir ? "Ya estaba: " : "No estaba: ") + c);
		return cambio ? 1 : 0;
	}

	private static int persona(ServerCommandSource f, String jugador, boolean agregar) {
		ReglasDatos d = datos();
		List<String> l = d.roleplayers;
		boolean cambio;
		if (agregar) {
			cambio = !esta(l, jugador) && l.add(jugador);
		} else {
			cambio = l.removeIf(s -> s.equalsIgnoreCase(jugador));
		}
		guardar();
		refrescar(f.getServer());
		decir(f, cambio ? (agregar ? "Agregado: " : "Quitado: ") + jugador : (agregar ? "Ya estaba: " : "No estaba: ") + jugador);
		return cambio ? 1 : 0;
	}
}
