package fabisafio;

import com.mojang.brigadier.CommandDispatcher;
import fabisafio.red.AvisoS2C;
import fabisafio.red.BaileS2C;
import fabisafio.red.CambiosS2C;
import fabisafio.cambios.Ojos;
import fabisafio.mobs.MobsNuevos;
import fabisafio.mobs.MobsVida;
import fabisafio.red.VidaC2S;
import net.minecraft.command.argument.IdentifierArgumentType;
import com.google.gson.JsonObject;
import fabisafio.cambios.Cambios;
import fabisafio.cambios.Catalogo;
import fabisafio.cambios.Efectos;
import fabisafio.misiones.Misiones;
import com.google.gson.JsonElement;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.ArrayList;
import fabisafio.pilar.Pilar;
import fabisafio.aurorita.Aurorita;
import fabisafio.red.LanzarC2S;
import fabisafio.red.PanelC2S;
import fabisafio.red.PanelS2C;
import fabisafio.red.RuletaS2C;
import fabisafio.red.SkinS2C;
import java.util.List;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Fabisafio implements ModInitializer {
	public static final String MOD_ID = "fabisafio";
	public static final Logger LOG = LoggerFactory.getLogger("fabisafio");

	@Override
	public void onInitialize() {
		PayloadTypeRegistry.playS2C().register(RuletaS2C.ID, RuletaS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(AvisoS2C.ID, AvisoS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(SkinS2C.ID, SkinS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(BaileS2C.ID, BaileS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(CambiosS2C.ID, CambiosS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(fabisafio.red.PenisS2C.ID, fabisafio.red.PenisS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(fabisafio.red.ReglasS2C.ID, fabisafio.red.ReglasS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(fabisafio.red.GuiaDatosS2C.ID, fabisafio.red.GuiaDatosS2C.CODEC);
		fabisafio.hermandad.Candados.registrar();
		fabisafio.hermandad.Hermandades.registrar();
		fabisafio.granjas.Granjas.registrar();
		fabisafio.guia.Guia.registrar();
		fabisafio.reglas.Reglas.registrar();
		Ojos.cargar();
		fabisafio.bunker.ZonaSegura.cargar();
		fabisafio.red.PanelRed.registrar();
		Pilar.registrar();
		fabisafio.silvestrita.Silvestrita.registrar();
		Aurorita.registrar();
		fabisafio.estelita.Estelita.registrar();
		fabisafio.corazones.Corazones.registrar();
		fabisafio.totem.Totems.registrar();
		fabisafio.bunker.PuertaBunker.registrar();
		fabisafio.bunker.Bunkers.registrar();
		fabisafio.coliseo.Coliseo.registrar();
		fabisafio.bunker.MomentoBunker.registrar();
		fabisafio.economia.Economia.registrar();
		fabisafio.aldeano.Aldeano.registrar();
		fabisafio.pool.Pool.registrar();
		fabisafio.meteoritos.Meteoritos.registrar();
		fabisafio.meteoritos.Meteoritos.iniciar();
		fabisafio.momento.Destruccion.iniciar();
		fabisafio.supernova.Supernova.registrar();
		fabisafio.supernova.Supernova.iniciar();
		fabisafio.agujero.Agujeros.registrar();
		fabisafio.agujero.Agujeros.iniciar();
		Efectos.registrar();
		ServerPlayNetworking.registerGlobalReceiver(PanelC2S.ID, (m, ctx) -> Panel.responder(ctx.player()));
		PanelAcceso.registrar();
		ServerPlayNetworking.registerGlobalReceiver(VidaC2S.ID, (m, ctx) -> {
			if (ctx.player().hasPermissionLevel(2)) {
				MobsVida.cambiar(ctx.server(), m.id(), m.campo(), m.valor());
				Panel.responder(ctx.player());
			}
		});
		fabisafio.reglas.Reglas.registrarRed();
		MobsVida.registrar();
		fabisafio.reglas.ApagarFuego.registrar();
		fabisafio.reglas.Espiar.registrar();
		fabisafio.reglas.PaloEnvio.registrar();
		fabisafio.marca.Marca.registrar();
		fabisafio.caja.CajaNegra.registrar();
		fabisafio.mobs.Saltarina.registrar();
		fabisafio.mobs.SinAparicion.registrar();
		fabisafio.momento.Maldiciones.registrar();
		fabisafio.zonas.Zonas.registrar();
		fabisafio.guia.Activos.registrar();
		fabisafio.bunker.BombaNuclear.registrar();
		fabisafio.bunker.CineManual.registrar();
		fabisafio.reglas.OcultoTab.registrar();
		fabisafio.mobs.Reemplazos.registrar();

		ServerPlayNetworking.registerGlobalReceiver(LanzarC2S.ID, (m, ctx) -> lanzar(ctx.player(), m));
		// los datos de cambios y mobs se cargan apenas existe el Overworld, antes de que se carguen los mobs guardados en el mundo
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents.LOAD.register((s, w) -> {
			if (w.getRegistryKey() == net.minecraft.world.World.OVERWORLD) {
				Cambios.cargar(s);
				MobsNuevos.cargar(s);
				MobsVida.cargar(s);
				fabisafio.guia.Guia.cargar(s);
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(s -> {
			Skins.recargar();
			Cambios.cargar(s);
			MobsNuevos.cargar(s);
			MobsVida.cargar(s);
			fabisafio.guia.Guia.cargar(s);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			Cambios.limpiar();
			MobsNuevos.limpiar();
			fabisafio.guia.Guia.limpiar();
			MobsVida.limpiar();
			Sanciones.limpiar();
			Misiones.limpiar();
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(fabisafio.momento.MomentoPenis::alApagar);
		Muertes.registrar();
		net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register(
			(e, fuente, cuanto) -> !(e instanceof ServerPlayerEntity) || !fabisafio.momento.MomentoPenis.inmunes()
				|| fabisafio.momento.MomentoPenis.FUENTE_MALDICION.equals(fuente.getName()));
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			Anuncios.tick(s);
			fabisafio.momento.MomentoPenis.tick(s);
			Sanciones.tick(s);
			Misiones.tick(s);
			Cambios.tick(s);
			for (ServerPlayerEntity p : s.getPlayerManager().getPlayerList()) {
				Efectos.tickJugador(p);
			}
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			Skins.enviar(handler.player);
			fabisafio.momento.MomentoPenis.alEntrar(handler.player);
			Contador.alEntrar(handler.player);
			if (fabisafio.mobs.MobsVida.hayViejo() && handler.player.hasPermissionLevel(2)) {
				handler.player.sendMessage(Text.literal("[Fabisafío] Quita el mod fabisafio-mobs de la carpeta mods: choca con el panel de mobs.")
					.formatted(net.minecraft.util.Formatting.RED), false);
			}
		});
		CommandRegistrationCallback.EVENT.register((d, reg, env) -> comandos(d));
	}

	private static void comandos(CommandDispatcher<ServerCommandSource> d) {
		Atajos.registrar(d);
		Contador.registrar(d);
		fabisafio.hermandad.Hermandades.comandos(d);
		fabisafio.caja.Clips.comandos(d);
		d.register(CommandManager.literal("fabisafio")
			.requires(s -> s.hasPermissionLevel(2))
			.then(CommandManager.literal("skins").executes(c -> {
				int n = Skins.recargar();
				Skins.enviarATodos(c.getSource().getServer());
				c.getSource().sendFeedback(() -> Text.literal("Skins: " + n), false);
				return n;
			}))
			.then(CommandManager.literal("muerte").executes(c -> {
				// prueba: la animación de muerte para todos, sin que nadie muera
				ServerPlayerEntity yo = c.getSource().getPlayer();
				if (yo != null) {
					Muertes.anunciar(c.getSource().getServer(), yo);
				}
				return 1;
			}))
			.then(CommandManager.literal("guia")
				.then(CommandManager.literal("reiniciar").executes(c -> {
					fabisafio.guia.Guia.reiniciar(c.getSource().getServer());
					c.getSource().sendFeedback(() -> Text.literal("Guía reiniciada: crafteos bloqueados y mobs ocultos."), true);
					return 1;
				}))
				.then(CommandManager.literal("desbloquear").executes(c -> {
					int n = fabisafio.guia.Guia.desbloquearTodo(c.getSource().getServer());
					c.getSource().sendFeedback(() -> Text.literal("Guía desbloqueada: todos los crafteos y mobs (" + n + ")."), true);
					return n;
				})))
			.then(CommandManager.literal("parar").executes(c -> {
				Anuncios.parar(c.getSource().getServer());
				fabisafio.momento.MomentoPenis.parar(c.getSource().getServer());
				return 1;
			}))
			.then(CommandManager.literal("cambio")
				.then(CommandManager.literal("lista").executes(c -> {
					List<String> a = Cambios.activos();
					c.getSource().sendFeedback(() -> Text.literal(a.isEmpty() ? "Sin cambios activos." : String.join(", ", a)), false);
					return a.size();
				}))
				.then(CommandManager.literal("quitar")
					.then(CommandManager.literal("todos").executes(c -> quitarCambio(c.getSource(), null)))
					.then(CommandManager.argument("id", StringArgumentType.word())
						.suggests((c, b) -> {
							Cambios.activos().forEach(b::suggest);
							return b.buildFuture();
						})
						.executes(c -> quitarCambio(c.getSource(), StringArgumentType.getString(c, "id"))))))
			.then(CommandManager.literal("mob")
				.then(CommandManager.literal("lista").executes(c -> {
					List<String> a = MobsNuevos.encendidos();
					c.getSource().sendFeedback(() -> Text.literal(a.isEmpty() ? "Sin mobs nuevos encendidos." : String.join(", ", a)), false);
					return a.size();
				}))
				.then(CommandManager.literal("apagar")
					.then(CommandManager.literal("todos").executes(c -> apagarMob(c.getSource(), null)))
					.then(CommandManager.argument("id", IdentifierArgumentType.identifier())
						.suggests((c, b) -> {
							MobsNuevos.encendidos().forEach(b::suggest);
							return b.buildFuture();
						})
						.executes(c -> apagarMob(c.getSource(), IdentifierArgumentType.getIdentifier(c, "id").toString())))))
			.then(fabisafio.granjas.Granjas.comando())
			.then(CommandManager.literal("mision")
				.then(CommandManager.literal("quitar")
					.executes(c -> quitarMision(c.getSource(), "todas"))
					.then(CommandManager.literal("mini").executes(c -> quitarMision(c.getSource(), "mini")))
					.then(CommandManager.literal("dia").executes(c -> quitarMision(c.getSource(), "dia"))))));
	}

	private static int apagarMob(ServerCommandSource src, String id) {
		boolean ok = MobsNuevos.apagar(src.getServer(), id);
		src.sendFeedback(() -> Text.literal(ok ? "Mob apagado." : "Ese mob no estaba encendido."), false);
		return ok ? 1 : 0;
	}

	private static int quitarCambio(ServerCommandSource src, String id) {
		boolean ok = Cambios.quitar(src.getServer(), id);
		src.sendFeedback(() -> Text.literal(ok ? "Cambio quitado." : "Ese cambio no estaba activo."), false);
		return ok ? 1 : 0;
	}

	private static int quitarMision(ServerCommandSource src, String cual) {
		boolean algo = Misiones.get(src.getServer()).quitar(cual);
		src.sendFeedback(() -> Text.literal(algo ? "Misión quitada." : "No había misión."), false);
		return algo ? 1 : 0;
	}

	private static String limpio(String s) {
		if (s == null) {
			return null;
		}
		String r = s.replace("\r", "").trim();
		return r.isEmpty() ? null : r;
	}

	private static void error(ServerPlayerEntity p, String t) {
		p.sendMessage(Text.literal(t).formatted(Formatting.RED));
	}

	static void lanzar(ServerPlayerEntity jugador, LanzarC2S m) {
		if (jugador == null || m == null) {
			return;
		}
		MinecraftServer server = jugador.getServer();
		if (server == null || !jugador.hasPermissionLevel(2)) {
			return;
		}
		if (m.color() == -1) {
			Anuncios.parar(server);
			fabisafio.momento.MomentoPenis.parar(server);
			return;
		}
		if (m.color() == -2) {
			// terminar el Momento Peñis: música, cielo, cinemática y momentos (y la ruleta roja si va girando)
			if (Anuncios.esRojo()) {
				Anuncios.parar(server);
			}
			fabisafio.momento.MomentoPenis.acabar(server);
			return;
		}
		if (m.color() == -6) {
			// quitar la marca de destino
			fabisafio.marca.Marca.quitar(server);
			return;
		}
		if (m.color() == -5) {
			// quitar solo la música del Momento Peñis (el cielo y los efectos siguen)
			fabisafio.momento.MomentoPenis.quitarMusica(server);
			return;
		}
		if (m.color() == -3 || m.color() == -4) {
			// encender o apagar a mano un cambio (-3) o un mob nuevo (-4); "*" = apagar todos
			String id = m.titulo() == null ? "" : m.titulo().trim();
			boolean todos = id.equals("*");
			if (m.color() == -3) {
				if (todos) {
					Cambios.quitar(server, null);
				} else if (fabisafio.cambios.Catalogo.de(id) != null) {
					if (m.mini()) {
						Cambios.activar(server, List.of(id));
					} else {
						Cambios.quitar(server, id);
					}
				}
			} else if (todos) {
				MobsNuevos.apagar(server, null);
			} else if (fabisafio.guia.Guia.esCrafteo(id)) {
				// una familia de crafteos: a mano se abre o se cierra sin anuncio
				if (m.mini()) {
					fabisafio.guia.Guia.desbloquear(server, List.of(id));
				} else {
					fabisafio.guia.Guia.bloquear(server, id);
				}
			} else if (MobsNuevos.esNuevo(id)) {
				if (m.mini()) {
					MobsNuevos.encender(server, List.of(id));
				} else {
					MobsNuevos.apagar(server, id);
				}
			}
			Panel.responder(jugador);
			return;
		}
		if (m.color() < 0 || m.color() >= Color.VALUES.length) {
			return;
		}
		if (Anuncios.ocupado()) {
			error(jugador, "Ya hay una ruleta girando.");
			return;
		}
		Color color = Color.byIndex(m.color());
		// el encabezado del anuncio es siempre el de la ruleta (el panel ya no deja cambiarlo)
		String titulo = null;
		String texto = limpio(m.mensaje());
		String quien = jugador.getGameProfile().getName();

		List<ServerPlayerEntity> destino = null;
		boolean paraTodos = color == Color.ROSA || color == Color.CIAN || color == Color.NARANJA || color == Color.AMARILLO
			|| color == Color.MORADO;
		String para = limpio(m.para());
		if (!paraTodos && para != null) {
			ServerPlayerEntity elegido = server.getPlayerManager().getPlayer(para);
			if (elegido == null) {
				error(jugador, para + " no está conectado.");
				return;
			}
			destino = List.of(elegido);
		}

		Runnable accion = null;
		int secuencia = 0;
		String cineElegida = "";
		JsonObject datos = Misiones.json(m.datos());
		if (color == Color.ROSA) {
			if (datos.has("mensaje") && !datos.get("mensaje").getAsBoolean()) {
				texto = null;
			}
			if (!datos.has("mision") || datos.get("mision").getAsBoolean()) {
				String err = Misiones.revisarMini(datos);
				if (err != null) {
					error(jugador, err);
					return;
				}
				accion = () -> Misiones.get(server).empezarMini(datos);
			}
			if (!datos.has("baile") || datos.get("baile").getAsBoolean()) {
				// primero el baile; al terminar, el mensaje y la mini misión
				Runnable mision = accion;
				String tit = titulo;
				String txt = texto;
				texto = null;
				accion = () -> {
					Anuncios.baile(server, quien);
					Anuncios.despues(Anuncios.TICKS_BAILE, () -> {
						Anuncios.anunciar(server, Color.ROSA, tit, txt, quien);
						if (mision != null) {
							mision.run();
						}
					});
				};
			}
		}
		if (color == Color.CIAN) {
			String err = Misiones.revisarDia(server, datos);
			if (err != null) {
				error(jugador, err);
				return;
			}
			accion = () -> Misiones.get(server).empezarDia(datos);
		}
		if (color == Color.NARANJA && datos.has("cambios")) {
			List<String> ids = new ArrayList<>();
			for (JsonElement el : datos.getAsJsonArray("cambios")) {
				String id = el.getAsString();
				if (Catalogo.de(id) != null && !Cambios.activo(id)) {
					ids.add(id);
				}
			}
			if (!ids.isEmpty()) {
				int pct = datos.has("corazones") ? datos.get("corazones").getAsInt() : Cambios.probCorazones();
				String mensajeNaranja = texto;
				accion = () -> {
					if (ids.contains("corazones-mobs")) {
						Cambios.ponerCorazones(server, pct);
					}
					Cambios.activar(server, ids, mensajeNaranja);
				};
			}
		}
		if (color == Color.AMARILLO && datos.has("mobs")) {
			List<String> ids = new ArrayList<>();
			List<String> crafteos = new ArrayList<>();
			for (JsonElement el : datos.getAsJsonArray("mobs")) {
				String id = el.getAsString();
				if (fabisafio.guia.Guia.esCrafteo(id)) {
					if (!fabisafio.guia.Guia.desbloqueado(id)) {
						crafteos.add(id);
					}
				} else if (MobsNuevos.esNuevo(id) && !MobsNuevos.encendido(id)) {
					ids.add(id);
				}
			}
			if (!ids.isEmpty() || !crafteos.isEmpty()) {
				// el anuncio de solo crafteos lleva su propio encabezado; el de mobs sigue siendo NUEVO MOB
				if (ids.isEmpty()) {
					titulo = "NUEVO CRAFTEO:";
				}
				accion = () -> {
					if (!ids.isEmpty()) {
						MobsNuevos.encender(server, ids);
						fabisafio.guia.Guia.revelarMobs(server, ids);
					}
					if (!crafteos.isEmpty()) {
						fabisafio.guia.Guia.desbloquear(server, crafteos);
					}
				};
			}
		}
		if (color == Color.ROJO) {
			List<String> momentos = new ArrayList<>();
			if (datos.has("momentos")) {
				for (JsonElement el : datos.getAsJsonArray("momentos")) {
					String id = el.getAsString();
					fabisafio.momento.Momentos.Momento mo = fabisafio.momento.Momentos.de(id);
					if (mo == null) {
						error(jugador, "Este servidor no conoce el momento «" + id + "»: el mod Fabisafío del servidor no es la misma versión que el tuyo.");
						return;
					}
					if (momentos.contains(id)) {
						continue;
					}
					if (!mo.listo()) {
						error(jugador, mo.nombre() + " todavía no está disponible.");
						return;
					}
					if (fabisafio.momento.Momentos.chocaCon(id, momentos)) {
						error(jugador, mo.nombre() + " se contradice con otro momento elegido.");
						return;
					}
					momentos.add(id);
				}
			}
			// encima de un Momento Peñis en marcha se suman, como en el prototipo: sin repetir ni contradecir a los que están
			if (destino == null) {
				for (String id : momentos) {
					fabisafio.momento.Momentos.Momento mo = fabisafio.momento.Momentos.de(id);
					if (fabisafio.momento.MomentoPenis.activo(id)) {
						error(jugador, fabisafio.momento.Momentos.LUNA.equals(id)
							? "La Maldición de la Luna ya está lanzada: se quita sola cuando alguien mire la Luna."
							: mo.nombre() + " ya está en curso.");
						return;
					}
					for (String otro : fabisafio.momento.MomentoPenis.activos()) {
						if (fabisafio.momento.Momentos.chocan(otro, id)) {
							error(jugador, "No se puede: " + mo.nombre() + " se contradice con «" + fabisafio.momento.Momentos.de(otro).nombre() + "».");
							return;
						}
					}
					if (fabisafio.momento.Momentos.LUNA.equals(id) && fabisafio.momento.MomentoPenis.conCielo()) {
						error(jugador, "La Maldición de la Luna no se puede con el cielo rojo.");
						return;
					}
				}
			}
			int contador = datos.has("contador") ? datos.get("contador").getAsInt() : 0;
			if (contador < 0 || contador > 86400) {
				error(jugador, "Contador no válido.");
				return;
			}
			// bloque maldito y palabra prohibida
			java.util.Map<String, String> extra = new java.util.HashMap<>();
			String nombreBloque = "", palabra = "";
			if (momentos.contains(fabisafio.momento.Momentos.BLOQUE)) {
				net.minecraft.util.Identifier bi = net.minecraft.util.Identifier.tryParse(datos.has("bloque") ? datos.get("bloque").getAsString() : "");
				if (bi == null || !(net.minecraft.registry.Registries.ITEM.get(bi) instanceof net.minecraft.item.BlockItem b)) {
					error(jugador, "Elige el bloque maldito.");
					return;
				}
				extra.put("bloque", net.minecraft.registry.Registries.BLOCK.getId(b.getBlock()).toString());
				nombreBloque = b.getBlock().getName().getString();
			}
			if (momentos.contains(fabisafio.momento.Momentos.PALABRA)) {
				palabra = datos.has("palabra") ? datos.get("palabra").getAsString().trim() : "";
				if (palabra.isEmpty() || palabra.length() > 32 || fabisafio.momento.Maldiciones.normalizar(palabra).isEmpty()) {
					error(jugador, "Escribe la palabra prohibida.");
					return;
				}
				extra.put("palabra", palabra);
			}
			boolean conBunker = false;
			for (String id : momentos) {
				conBunker |= fabisafio.momento.Momentos.delBunker(id);
			}
			if (conBunker && destino == null && !fabisafio.bunker.Bunkers.hay(server)) {
				error(jugador, "No hay ningún búnker. Constrúyelo con /bunker set y /bunker build.");
				return;
			}
			String coordBunker = conBunker && destino == null ? fabisafio.bunker.MomentoBunker.preparar(jugador) : "";
			if (texto != null) {
				texto = texto.replace("{bloque}", nombreBloque).replace("{palabra}", palabra).replace("{búnker}", coordBunker);
			}
			if (datos.has("mensaje") && !datos.get("mensaje").getAsBoolean()) {
				texto = null;
			}
			boolean animacion = !datos.has("animacion") || datos.get("animacion").getAsBoolean();
			boolean cielo = !datos.has("cielo") || datos.get("cielo").getAsBoolean();
			String cine = animacion && fabisafio.momento.MomentoPenis.VIDEOS ? fabisafio.momento.Cinematicas.elegir(datos.has("cine") ? datos.get("cine").getAsString() : "") : "";
			accion = fabisafio.momento.MomentoPenis.secuencia(server, titulo, texto, quien, destino, animacion, cielo,
				destino == null ? momentos : List.of(), contador, cine, extra);
			// encima de otro también va la pista entera: la canción vuelve a empezar (el cielo sigue)
			secuencia = animacion ? (destino != null ? 1 : 2) : 0;
			cineElegida = cine;
			texto = null;
		}
		if (color == Color.MORADO) {
			ServerPlayerEntity obj = limpio(m.objetivo()) == null ? null : server.getPlayerManager().getPlayer(m.objetivo().trim());
			if (obj == null) {
				error(jugador, "Elige un jugador conectado.");
				return;
			}
			if (Sanciones.protegido(server, obj)) {
				error(jugador, obj.getGameProfile().getName() + " es operador.");
				return;
			}
			int tipo = m.sancion() == Sanciones.BAN ? Sanciones.BAN : Sanciones.EXPULSAR;
			long segs = Sanciones.leerTiempo(m.tiempo());
			if (tipo == Sanciones.BAN && segs <= 0L) {
				error(jugador, "Tiempo de ban no válido.");
				return;
			}
			accion = () -> Sanciones.programar(obj, tipo, segs, quien);
		}

		if (color == Color.VERDE || color == Color.AZUL) {
			// anuncios: contador arriba al centro y marca de destino, cuando sale el mensaje
			int segundos = datos.has("contador") ? Math.max(0, datos.get("contador").getAsInt()) : 0;
			JsonObject mk = datos.has("marca") && datos.get("marca").isJsonObject() ? datos.getAsJsonObject("marca") : null;
			if (segundos > 0 || mk != null) {
				Runnable antes = accion;
				List<ServerPlayerEntity> aQuien = destino;
				net.minecraft.server.world.ServerWorld mundo = jugador.getServerWorld();
				accion = () -> {
					if (antes != null) {
						antes.run();
					}
					if (segundos > 0) {
						fabisafio.red.PenisS2C c = new fabisafio.red.PenisS2C("contador", segundos);
						for (ServerPlayerEntity j : aQuien != null ? aQuien : server.getPlayerManager().getPlayerList()) {
							net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(j, c);
						}
					}
					if (mk != null) {
						fabisafio.marca.Marca.poner(server, mk.has("nombre") ? mk.get("nombre").getAsString() : "", mundo,
							mk.get("x").getAsDouble(), mk.get("y").getAsDouble(), mk.get("z").getAsDouble());
					}
				};
			}
		}
		Anuncios.lanzar(server, color, quien, titulo, texto, m.mini(), destino, accion, secuencia, cineElegida);
	}
}
