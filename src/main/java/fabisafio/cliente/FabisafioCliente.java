package fabisafio.cliente;

import fabisafio.Color;
import fabisafio.Mensajes;
import fabisafio.cliente.pilar.PilarEfecto;
import fabisafio.cliente.ruleta.Pintor;
import fabisafio.pilar.Pilar;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.render.RenderLayer;
import fabisafio.cliente.ruleta.RuletaHud;
import fabisafio.cliente.ui.PantallaOpciones;
import fabisafio.red.AvisoS2C;
import fabisafio.red.BaileS2C;
import fabisafio.red.CambiosS2C;
import fabisafio.cambios.Recursos;
import java.util.Set;
import fabisafio.cliente.baile.Baile;
import fabisafio.red.RuletaS2C;
import fabisafio.red.SkinS2C;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.InputUtil;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class FabisafioCliente implements ClientModInitializer {
	public static final KeyBinding ABRIR = new KeyBinding("key.fabisafio.ruleta", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.fabisafio");
	/** Lo pone el panel de operador (otro jar) si está instalado; sin él, todos ven solo las opciones. */
	public static java.util.function.Supplier<net.minecraft.client.gui.screen.Screen> panelOperador;
	private static final SoundEvent CAMPANA = SoundEvent.of(Identifier.of("fabisafio", "notificacion_mensaje"));

	@Override
	public void onInitializeClient() {
		Opciones.cargar();
		fabisafio.cliente.reglas.ReglasCliente.registrar();
		GladiadorKit.registrar();
		GolemKit.registrar();
		ReyKit.registrar();
		KeyBindingHelper.registerKeyBinding(ABRIR);
		KeyBindingHelper.registerKeyBinding(AvisoHud.OCULTAR);
		fabisafio.cliente.guia.GuiaCliente.registrar();
		fabisafio.cliente.candado.CandadoCliente.registrar();

		CoreShaderRegistrationCallback.EVENT.register(ctx -> {
			ctx.register(Identifier.of("fabisafio", "ruleta_hd"), VertexFormats.POSITION_TEXTURE_COLOR, RuletaHud::shader);
			ctx.register(Identifier.of("fabisafio", "pilar_rueda"), VertexFormats.POSITION_TEXTURE_COLOR, PilarEfecto::shaderRueda);
			ctx.register(Identifier.of("fabisafio", "pilar_cielo"), VertexFormats.POSITION, PilarEfecto::shaderCielo);
			ctx.register(Identifier.of("fabisafio", "baile_skin"), VertexFormats.POSITION_TEXTURE_COLOR, Baile::shader);
			ctx.register(Identifier.of("fabisafio", "cielo_penis"), VertexFormats.POSITION, CieloRojo::shader);
			ctx.register(Identifier.of("fabisafio", "meteoritos"), VertexFormats.POSITION_TEXTURE_COLOR, fabisafio.cliente.meteoritos.MeteoritosCliente::shader);
			fabisafio.cliente.supernova.SupernovaRender.registrarShaders(ctx);
			CieloMorado.registrarShader(ctx);
			fabisafio.cliente.agujero.AgujeroCliente.registrarShaders(ctx);
			ctx.register(Identifier.of("fabisafio", "cine_3d"), VertexFormats.POSITION_TEXTURE_COLOR_NORMAL, fabisafio.cliente.cine.Cine::shader3d);
			ctx.register(Identifier.of("fabisafio", "cine_capa"), VertexFormats.POSITION_TEXTURE_COLOR, fabisafio.cliente.cine.Cine::shaderCapa);
		});
		BlockRenderLayerMap.INSTANCE.putBlock(Pilar.BLOQUE, RenderLayer.getCutout());
		BlockRenderLayerMap.INSTANCE.putBlock(fabisafio.economia.Cajero.BLOQUE, RenderLayer.getCutout());
		BlockRenderLayerMap.INSTANCE.putBlock(fabisafio.economia.Tragamonedas.BLOQUE, RenderLayer.getCutout());
		BlockRenderLayerMap.INSTANCE.putBlock(fabisafio.economia.Tragamonedas.AURORITA, RenderLayer.getCutout());
		BlockRenderLayerMap.INSTANCE.putBlock(fabisafio.economia.Tragamonedas.NEGRA, RenderLayer.getCutout());
		for (fabisafio.economia.mesa.MesaBloque mesa : fabisafio.economia.mesa.Mesa.BLOQUES.values()) {
			BlockRenderLayerMap.INSTANCE.putBlock(mesa, RenderLayer.getCutout());
		}
		net.minecraft.client.render.block.entity.BlockEntityRendererFactories.register(fabisafio.bunker.PuertaBunker.BE, fabisafio.cliente.bunker.PuertaBunkerRenderer::new);
		WorldRenderEvents.END.register(CieloMorado::alDibujarMundo);
		WorldRenderEvents.END.register(fabisafio.cliente.agujero.AgujeroCliente::alDibujarMundo);
		ClientPlayNetworking.registerGlobalReceiver(fabisafio.agujero.AgujeroNet.TYPE, (m, ctx) -> fabisafio.cliente.agujero.AgujeroCliente.recibir(m));
		WorldRenderEvents.END.register(CieloRojo::alDibujarMundo);
		WorldRenderEvents.END.register(fabisafio.cliente.meteoritos.MeteoritosCliente::alDibujar);
		WorldRenderEvents.END.register(fabisafio.cliente.supernova.SupernovaRender::alDibujar);
		net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(fabisafio.supernova.Supernova.SUPERNOVA,
			net.minecraft.client.render.entity.EmptyEntityRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(fabisafio.agujero.AgujeroNegro.TIPO,
			net.minecraft.client.render.entity.EmptyEntityRenderer::new);
		ClientPlayNetworking.registerGlobalReceiver(fabisafio.supernova.SupernovaNet.SyncMessage.TYPE,
			(m, ctx) -> fabisafio.cliente.supernova.SupernovaGhosts.apply(m));
		net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(fabisafio.meteoritos.Meteoritos.METEORITO,
			net.minecraft.client.render.entity.EmptyEntityRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(fabisafio.coliseo.PenisEntity.TIPO, PenisRenderer::new);
		WorldRenderEvents.LAST.register(PilarEfecto::alDibujarMundo);
		// la bomba nuclear y las cinemáticas desde afuera
		WorldRenderEvents.END.register(fabisafio.cliente.bomba.NukeCliente::alDibujar);
		HudRenderCallback.EVENT.register((ctx, tick) -> fabisafio.cliente.cine.CineExterior.dibujar(ctx));
		ClientTickEvents.END_CLIENT_TICK.register(fabisafio.cliente.bomba.NukeCliente::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> fabisafio.cliente.cine.CineExterior.alSalir());

		ClientPlayNetworking.registerGlobalReceiver(RuletaS2C.ID, (p, ctx) -> {
			MomentoCliente.secuencia(p.secuencia(), p.cine());
			if (Opciones.ruletaHd) {
				RuletaHud.empezar(p);
			} else {
				RuletaSimple.empezar(p);
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(fabisafio.red.JabalinaS2C.ID, (m, ctx) -> JabalinasCliente.marcar(m.entidad()));
		ClientPlayNetworking.registerGlobalReceiver(fabisafio.red.PenisFinalS2C.ID, (m, ctx) -> fabisafio.cliente.PenisHud.recibir(m));
		HudRenderCallback.EVENT.register((ctx, tick) -> fabisafio.cliente.PenisHud.dibujar(ctx));
		// la marca de destino ("Búnker · 200 m")
		WorldRenderEvents.LAST.register(MarcaCliente::alDibujarMundo);
		HudRenderCallback.EVENT.register((ctx, tick) -> MarcaCliente.dibujar(ctx));
		ClientPlayNetworking.registerGlobalReceiver(fabisafio.red.SacudidaS2C.ID, (m, ctx) -> fabisafio.cliente.Sacudida.golpe(m.grados()));
		ClientPlayNetworking.registerGlobalReceiver(AvisoS2C.ID, (p, ctx) -> {
			switch (p.tipo()) {
				case 0 -> {
					Color c = Color.byIndex(p.color());
					AvisoHud.poner(Mensajes.tituloAviso(c, p.titulo()), Mensajes.cuerpoAviso(c, p.texto(), p.quien()), c.titulo);
					ctx.client().getSoundManager().play(PositionedSoundInstance.master(CAMPANA, 1.0F, 1.0F));
				}
				case 1 -> AvisoHud.quitar();
				case 2 -> {
					RuletaHud.parar();
					RuletaSimple.parar();
					MomentoCliente.pararSecuencia();
					Baile.parar();
					AvisoHud.quitar();
				}
				default -> {
				}
			}
		});
		fabisafio.cliente.economia.CajeroCliente.registrar();
		fabisafio.cliente.aldeano.AldeanoCliente.registrar();
		fabisafio.cliente.economia.MesaCliente.registrar();
		net.minecraft.client.render.block.entity.BlockEntityRendererFactories.register(fabisafio.economia.Tragamonedas.BE, fabisafio.cliente.economia.TragamonedasRenderer::new);
		fabisafio.cliente.pool.PoolCliente.registrar();
		ClientPlayNetworking.registerGlobalReceiver(fabisafio.red.PenisS2C.ID, (p, ctx) -> MomentoCliente.recibir(p));
		ClientPlayNetworking.registerGlobalReceiver(BaileS2C.ID, (p, ctx) -> Baile.empezar(p));
		ClientPlayNetworking.registerGlobalReceiver(CambiosS2C.ID, (p, ctx) -> Recursos.activosCliente = Set.copyOf(p.ids()));
		ClientPlayNetworking.registerGlobalReceiver(SkinS2C.ID, (p, ctx) -> SkinsCliente.recibir(p));
		ClientPlayConnectionEvents.JOIN.register((h, s, c) -> {
			Pintor.precargar();
			MuerteCliente.precargar();
		});
		ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> MarcaCliente.limpiar());
		ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> {
			Baile.parar();
			MisOjos.salir();
			MomentoCliente.salir();
			fabisafio.cliente.meteoritos.MeteoritosCliente.limpiar();
			fabisafio.cliente.supernova.SupernovaGhosts.limpiar();
			fabisafio.cliente.agujero.AgujeroCliente.alSalir();
			fabisafio.cliente.supernova.SupernovaSonidos.limpiar();
			fabisafio.cliente.Sacudida.limpiar();
			MuerteCliente.salir();
			Recursos.activosCliente = Set.of();
			fabisafio.cliente.economia.CajeroCliente.saldo = 0L;
		});

		HudRenderCallback.EVENT.register((ctx, tick) -> {
			fabisafio.cliente.cine.Cine.dibujar(ctx);
			MuerteCliente.dibujar(ctx);
			MomentoCliente.tinte(ctx);
			fabisafio.cliente.meteoritos.MeteoritosCliente.tinte(ctx);
			fabisafio.cliente.supernova.SupernovaAviso.dibujar(ctx, ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight());
			Baile.dibujar(ctx);
			RuletaHud.dibujar(ctx);
			RuletaSimple.dibujar(ctx);
			AvisoHud.render(ctx);
			MomentoCliente.dibujarContador(ctx);
			fabisafio.cliente.economia.CajeroHud.dibujar(ctx);
		});

		ClientTickEvents.END_CLIENT_TICK.register(c -> {
			Pintor.subirPendientes();
			MomentoCliente.tick();
			fabisafio.cliente.meteoritos.MeteoritosCliente.alTick();
			fabisafio.cliente.supernova.SupernovaSonidos.alTick();
			MuerteCliente.tick();
			fabisafio.cliente.guia.GuiaCliente.alTick(c);
			while (AvisoHud.OCULTAR.wasPressed()) {
				AvisoHud.alternar();
			}
			while (ABRIR.wasPressed()) {
				if (c.currentScreen == null && c.player != null) {
					c.setScreen(panelOperador != null && c.player.hasPermissionLevel(2) ? panelOperador.get() : new PantallaOpciones(null));
				}
			}
		});
	}

	public static MinecraftClient mc() {
		return MinecraftClient.getInstance();
	}
}
