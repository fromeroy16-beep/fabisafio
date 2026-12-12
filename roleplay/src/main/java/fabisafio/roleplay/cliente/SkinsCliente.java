package fabisafio.roleplay.cliente;

import fabisafio.roleplay.red.ElegidaS2C;
import fabisafio.roleplay.red.ElegirC2S;
import fabisafio.roleplay.red.Entrada;
import fabisafio.roleplay.red.ListaS2C;
import fabisafio.roleplay.red.PanelC2S;
import fabisafio.roleplay.red.PedirTexturaC2S;
import fabisafio.roleplay.red.TexturaS2C;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/**
 * Lado del jugador de las skins de roleplay: recibe las imágenes y quién lleva cuál, y se las pone a los jugadores al dibujarlos
 * (por el mixin de PlayerListEntry). Guarda cada imagen como una textura propia. Abre el panel con la tecla K.
 */
public final class SkinsCliente implements ClientModInitializer {
	/** Una skin ya descargada y registrada como textura. */
	private record Lista(Identifier textura, boolean fina, int huella) {
	}

	/** Qué skin lleva cada jugador (id y huella). */
	private record Puesta(String id, int huella) {
	}

	private static final Map<String, Lista> TEXTURAS = new HashMap<>();
	private static final Map<UUID, Puesta> ELEGIDAS = new HashMap<>();
	private static final Set<String> PEDIDAS = new HashSet<>();
	private static int contador;

	/** Lo que muestra la vista previa del panel en el jugador local: null = nada, "" = la de siempre. */
	private static String vistaPrevia;
	static List<Entrada> lista = List.of();
	static String miElegida = "";

	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(TexturaS2C.ID, (m, ctx) -> ctx.client().execute(() -> recibirTextura(m)));
		ClientPlayNetworking.registerGlobalReceiver(ElegidaS2C.ID, (m, ctx) -> ctx.client().execute(() -> recibirElegida(m)));
		ClientPlayNetworking.registerGlobalReceiver(ListaS2C.ID, (m, ctx) -> ctx.client().execute(() -> recibirLista(m)));
		ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> mc.execute(SkinsCliente::olvidarTodo));

		KeyBinding tecla = KeyBindingHelper.registerKeyBinding(
			new KeyBinding("key.fabisafio_roleplay.skins", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, KeyBinding.MISC_CATEGORY));
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (tecla.wasPressed()) {
				if (mc.player == null || mc.currentScreen != null) {
					continue;
				}
				if (ClientPlayNetworking.canSend(PanelC2S.ID)) {
					ClientPlayNetworking.send(new PanelC2S());
				} else {
					mc.player.sendMessage(Text.literal("Este servidor no tiene el panel de skins."), true);
				}
			}
		});
	}

	// ------------------------------------------------------------------ recibir

	private static void recibirLista(ListaS2C m) {
		lista = m.skins();
		miElegida = m.elegida();
		MinecraftClient mc = MinecraftClient.getInstance();
		for (Entrada e : lista) {
			Lista t = TEXTURAS.get(e.id());
			if (t == null || t.huella() != e.huella()) {
				pedir(e.id());
			}
		}
		if (m.abrir()) {
			mc.setScreen(new SkinsPantalla());
		}
	}

	private static void recibirElegida(ElegidaS2C m) {
		if (m.id().isEmpty()) {
			ELEGIDAS.remove(m.jugador());
		} else {
			ELEGIDAS.put(m.jugador(), new Puesta(m.id(), m.huella()));
			Lista t = TEXTURAS.get(m.id());
			if (t == null || t.huella() != m.huella()) {
				pedir(m.id());
			}
		}
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player != null && mc.player.getUuid().equals(m.jugador())) {
			miElegida = m.id();
		}
	}

	private static void recibirTextura(TexturaS2C m) {
		PEDIDAS.remove(m.id());
		try {
			NativeImage img = NativeImage.read(new ByteArrayInputStream(m.png()));
			if (img.getWidth() != 64 || img.getHeight() != 64) {
				img.close();
				return;
			}
			MinecraftClient mc = MinecraftClient.getInstance();
			Identifier id = Identifier.of("fabisafio_roleplay", "skin/" + m.id() + "_" + (++contador));
			mc.getTextureManager().registerTexture(id, new NativeImageBackedTexture(img));
			Lista antes = TEXTURAS.put(m.id(), new Lista(id, m.fina(), m.huella()));
			if (antes != null) {
				mc.getTextureManager().destroyTexture(antes.textura());
			}
		} catch (IOException | RuntimeException ex) {
			// imagen dañada: se queda con la skin de siempre
		}
	}

	private static void pedir(String id) {
		if (esForma(id)) {
			return;
		}
		if (PEDIDAS.add(id) && ClientPlayNetworking.canSend(PedirTexturaC2S.ID)) {
			ClientPlayNetworking.send(new PedirTexturaC2S(id));
		}
	}

	private static void olvidarTodo() {
		MinecraftClient mc = MinecraftClient.getInstance();
		for (Lista t : TEXTURAS.values()) {
			mc.getTextureManager().destroyTexture(t.textura());
		}
		TEXTURAS.clear();
		ELEGIDAS.clear();
		PEDIDAS.clear();
		lista = List.of();
		miElegida = "";
		vistaPrevia = null;
	}

	// ------------------------------------------------------------------ lo que usa el mixin y el panel

	/** La skin con la que hay que dibujar a este jugador, o la original si no lleva ninguna. */
	public static SkinTextures aplicar(UUID jugador, SkinTextures original) {
		String id = null;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (vistaPrevia != null && mc.player != null && mc.player.getUuid().equals(jugador)) {
			id = vistaPrevia;
		} else {
			Puesta p = ELEGIDAS.get(jugador);
			if (p != null) {
				id = p.id();
			}
		}
		if (id == null || id.isEmpty()) {
			return original;
		}
		if (esForma(id)) {
			// el panda y la nutria traen su propio cuerpo: la skin humana se deja transparente
			return new SkinTextures(PandaModelo.transparente(), null, original.capeTexture(), original.elytraTexture(),
				SkinTextures.Model.WIDE, original.secure());
		}
		Lista t = TEXTURAS.get(id);
		if (t == null) {
			pedir(id);
			return original;
		}
		return new SkinTextures(t.textura(), null, original.capeTexture(), original.elytraTexture(),
			t.fina() ? SkinTextures.Model.SLIM : SkinTextures.Model.WIDE, original.secure());
	}

	/** El id de la forma de panda rojo, que viene incluida en el mod. */
	public static final String PANDA = "panda_rojo";
	/** El id de la forma de nutria de traje, que viene incluida en el mod. */
	public static final String NUTRIA = "nutria_traje";

	/** ¿Es una de las formas que trae el mod (con cuerpo propio, sin imagen de skin)? */
	public static boolean esForma(String id) {
		return PANDA.equals(id) || NUTRIA.equals(id);
	}

	/** La skin que lleva puesta este jugador (o la que está probando en su panel), o null. */
	private static String puesta(UUID jugador) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (vistaPrevia != null && mc.player != null && mc.player.getUuid().equals(jugador)) {
			return vistaPrevia;
		}
		Puesta p = ELEGIDAS.get(jugador);
		return p == null ? null : p.id();
	}

	/** ¿Este jugador lleva puesto el panda rojo (o lo está probando en su panel)? */
	public static boolean esPanda(UUID jugador) {
		return PANDA.equals(puesta(jugador));
	}

	/** ¿Este jugador lleva puesta la nutria de traje (o la está probando en su panel)? */
	public static boolean esNutria(UUID jugador) {
		return NUTRIA.equals(puesta(jugador));
	}

	/** ¿Este jugador lleva una forma con cuerpo propio (panda o nutria)? */
	public static boolean llevaForma(UUID jugador) {
		return esForma(puesta(jugador));
	}

	static void vistaPrevia(String id) {
		vistaPrevia = id;
		if (id != null && !id.isEmpty() && !TEXTURAS.containsKey(id)) {
			pedir(id);
		}
	}

	static void elegir(String id) {
		if (ClientPlayNetworking.canSend(ElegirC2S.ID)) {
			ClientPlayNetworking.send(new ElegirC2S(id));
		}
	}
}
