package fabisafio.reglas;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.CommandNode;
import fabisafio.Fabisafio;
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
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.TypedActionResult;

/**
 * Reglas para quienes no administran: qué objetos no pueden tener en el creativo y qué comandos pueden usar.
 * Hay tres clases de gente: los jefes (sin ninguna regla), los roleplayers y los jugadores; cada grupo tiene sus listas.
 * Todo se decide aquí, en el servidor; a la vista solo le llega la lista de objetos para esconderlos de la pestaña.
 * Vive en config/fabisafio_reglas.json y se maneja con /reglas.
 */
public final class Reglas {
	/** Para quién se está armando el árbol de comandos (el autocompletado), mientras dura esa llamada. */
	public static final ThreadLocal<ServerPlayerEntity> ARBOL = new ThreadLocal<>();
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final List<String> BASICOS = List.of("help", "list", "me", "msg", "tell", "w", "teammsg", "tm", "trigger");
	private static Datos datos;
	private static boolean filtroVisto;

	private Reglas() {
	}

	public static final class Grupo {
		public List<String> objetos = new ArrayList<>();
		public List<String> comandos = new ArrayList<>(BASICOS);
	}

	public static final class Datos {
		/** Quienes no tienen ninguna regla (por nombre de jugador). */
		public List<String> jefes = new ArrayList<>(List.of("R0m3roUndPanzer"));
		public List<String> roleplayers = new ArrayList<>();
		/** Si está apagado nadie pierde ningún comando. */
		public boolean comandosActivo = false;
		public boolean objetosActivo = true;
		public Grupo jugador = new Grupo();
		public Grupo roleplayer = new Grupo();

		Datos() {
			jugador.objetos.add("*_spawn_egg");
		}
	}

	// ---- archivo ----

	private static Path ruta() {
		return FabricLoader.getInstance().getConfigDir().resolve("fabisafio_reglas.json");
	}

	private static synchronized Datos datos() {
		if (datos == null) {
			Datos d = null;
			if (Files.exists(ruta())) {
				try (Reader r = Files.newBufferedReader(ruta())) {
					d = GSON.fromJson(r, Datos.class);
				} catch (Exception e) {
					Fabisafio.LOG.error("No se pudo leer {}; se usan las reglas por defecto", ruta(), e);
				}
			}
			if (d == null) {
				d = new Datos();
			}
			datos = sanear(d);
			guardar();
		}
		return datos;
	}

	private static Datos sanear(Datos d) {
		if (d.jefes == null) {
			d.jefes = new ArrayList<>();
		}
		if (d.roleplayers == null) {
			d.roleplayers = new ArrayList<>();
		}
		if (d.jugador == null) {
			d.jugador = new Grupo();
		}
		if (d.roleplayer == null) {
			d.roleplayer = new Grupo();
		}
		for (Grupo g : new Grupo[] {d.jugador, d.roleplayer}) {
			if (g.objetos == null) {
				g.objetos = new ArrayList<>();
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

	/** Las reglas que le tocan a este jugador, o null si no tiene ninguna (los jefes). */
	private static Grupo grupoDe(ServerPlayerEntity p) {
		Datos d = datos();
		String nombre = p.getGameProfile().getName();
		if (esta(d.jefes, nombre)) {
			return null;
		}
		return esta(d.roleplayers, nombre) ? d.roleplayer : d.jugador;
	}

	private static Grupo grupo(String nombre) {
		return nombre.equals("roleplayer") ? datos().roleplayer : (nombre.equals("jugador") ? datos().jugador : null);
	}

	/** Lo que este jugador tiene prohibido en el creativo (vacío si no tiene reglas). */
	private static List<String> objetosDe(ServerPlayerEntity p) {
		Datos d = datos();
		Grupo g = d.objetosActivo ? grupoDe(p) : null;
		return g == null ? List.of() : g.objetos;
	}

	// ---- registro ----

	public static void registrar() {
		ServerTickEvents.END_SERVER_TICK.register(Reglas::tick);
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
		return p.isCreative() && !pila.isEmpty() && Patrones.coincide(pila, objetosDe(p));
	}

	private static void tick(MinecraftServer s) {
		if ((s.getTicks() & 1) != 0 || !datos().objetosActivo) {
			return;
		}
		for (ServerPlayerEntity p : s.getPlayerManager().getPlayerList()) {
			if (!p.isCreative()) {
				continue;
			}
			List<String> lista = objetosDe(p);
			if (lista.isEmpty()) {
				continue;
			}
			PlayerInventory inv = p.getInventory();
			boolean quito = false;
			for (int i = 0; i < inv.size(); i++) {
				ItemStack pila = inv.getStack(i);
				if (!pila.isEmpty() && Patrones.coincide(pila, lista)) {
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
			ServerPlayNetworking.send(p, new ReglasS2C(new ArrayList<>(objetosDe(p))));
		}
	}

	/** Después de cambiar algo: a cada jugador se le vuelve a mandar su lista y su árbol de comandos. */
	private static void refrescar(MinecraftServer s) {
		for (ServerPlayerEntity p : s.getPlayerManager().getPlayerList()) {
			enviar(p);
			s.getPlayerManager().sendCommandTree(p);
		}
	}

	// ---- comandos ----

	/** Lo llama el mixin antes de ejecutar cualquier comando; true = no se ejecuta. Solo mira a quien lo escribió, no a las entidades que ejecutan por otro. */
	public static boolean bloquear(ServerCommandSource fuente, String comando) {
		filtroVisto = true;
		Datos d = datos();
		if (!d.comandosActivo) {
			return false;
		}
		ServerPlayerEntity p = fuente.getPlayer();
		if (p == null) {
			return false;
		}
		Grupo g = grupoDe(p);
		if (g == null || g.comandos.contains(raiz(comando))) {
			return false;
		}
		p.sendMessage(Text.literal("Comando no permitido").formatted(Formatting.RED), false);
		return true;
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
			if (para != null && datos().comandosActivo && fuente.getEntity() == para) {
				Grupo g = grupoDe(para);
				if (g != null && !g.comandos.contains(nombre)) {
					return false;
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
			.requires(s -> s.getPlayer() == null || s.hasPermissionLevel(2))
			.executes(c -> estado(c.getSource()))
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
								Grupo g = grupo(StringArgumentType.getString(c, "grupo"));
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
								Grupo g = grupo(StringArgumentType.getString(c, "grupo"));
								if (g != null) {
									g.comandos.forEach(b::suggest);
								}
								return b.buildFuture();
							})
							.executes(c -> comando(c.getSource(), StringArgumentType.getString(c, "grupo"), StringArgumentType.getString(c, "nombre"), false)))))
				.then(CommandManager.literal("lista")
					.then(grupoArg().executes(c -> lista(c.getSource(), StringArgumentType.getString(c, "grupo"), false)))))
			.then(personas("roleplayer", false))
			.then(personas("jefe", true)));
	}

	private static LiteralArgumentBuilder<ServerCommandSource> personas(String nombre, boolean jefes) {
		return CommandManager.literal(nombre)
			.then(CommandManager.literal("agregar")
				.then(CommandManager.argument("jugador", StringArgumentType.word())
					.suggests((c, b) -> {
						c.getSource().getServer().getPlayerManager().getPlayerList().forEach(p -> b.suggest(p.getGameProfile().getName()));
						return b.buildFuture();
					})
					.executes(c -> persona(c.getSource(), jefes, StringArgumentType.getString(c, "jugador"), true))))
			.then(CommandManager.literal("quitar")
				.then(CommandManager.argument("jugador", StringArgumentType.word())
					.suggests((c, b) -> {
						(jefes ? datos().jefes : datos().roleplayers).forEach(b::suggest);
						return b.buildFuture();
					})
					.executes(c -> persona(c.getSource(), jefes, StringArgumentType.getString(c, "jugador"), false))))
			.then(CommandManager.literal("lista").executes(c -> {
				List<String> l = jefes ? datos().jefes : datos().roleplayers;
				decir(c.getSource(), l.isEmpty() ? "Nadie" : String.join(", ", l));
				return l.size();
			}));
	}

	private static int estado(ServerCommandSource f) {
		Datos d = datos();
		decir(f, "Objetos: " + (d.objetosActivo ? "on" : "off") + " · Comandos: " + (d.comandosActivo ? "on" : "off")
			+ (filtroVisto ? "" : " · filtro de comandos sin comprobar"));
		decir(f, "Jefes: " + (d.jefes.isEmpty() ? "nadie" : String.join(", ", d.jefes)));
		decir(f, "Roleplayers: " + (d.roleplayers.isEmpty() ? "nadie" : String.join(", ", d.roleplayers)));
		return 1;
	}

	private static int lista(ServerCommandSource f, String nombre, boolean objetos) {
		Grupo g = grupo(nombre);
		if (g == null) {
			decir(f, "Grupo: jugador o roleplayer");
			return 0;
		}
		List<String> l = objetos ? g.objetos : g.comandos;
		decir(f, l.isEmpty() ? "Vacío" : String.join(", ", l));
		return l.size();
	}

	/** Bloquea o permite un objeto de un grupo; sin patrón toma el objeto que el jefe tiene en la mano. */
	private static int objeto(ServerCommandSource f, String nombre, String patron, boolean bloquear) {
		Grupo g = grupo(nombre);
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
		boolean cambio = bloquear ? (!g.objetos.contains(p) && g.objetos.add(p)) : g.objetos.remove(p);
		guardar();
		refrescar(f.getServer());
		decir(f, cambio ? (bloquear ? "Bloqueado: " : "Permitido: ") + p : (bloquear ? "Ya estaba: " : "No estaba: ") + p);
		return cambio ? 1 : 0;
	}

	private static int comando(ServerCommandSource f, String nombre, String cual, boolean permitir) {
		Grupo g = grupo(nombre);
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

	private static int persona(ServerCommandSource f, boolean jefes, String jugador, boolean agregar) {
		Datos d = datos();
		List<String> l = jefes ? d.jefes : d.roleplayers;
		if (!agregar && jefes && l.size() <= 1 && esta(l, jugador)) {
			decir(f, "Tiene que quedar al menos un jefe");
			return 0;
		}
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
