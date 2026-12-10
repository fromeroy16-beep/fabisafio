package fabisafio.radio.cliente;

import fabisafio.radio.Radio;
import fabisafio.radio.RadioBE;
import fabisafio.radio.UrlC2S;
import fabisafio.radio.UrlManoC2S;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import java.util.function.Consumer;

/** Dónde se escribe la dirección de la radio: un campo y dos botones. */
public class PantallaRadio extends Screen {
	private final String inicial;
	private final Consumer<String> alEnviar;
	private TextFieldWidget campo;

	/** inicial: lo que ya tenía escrito; alEnviar: qué hacer con la dirección ("" es apagar). */
	public PantallaRadio(String inicial, Consumer<String> alEnviar) {
		super(Text.literal("Radio"));
		this.inicial = inicial;
		this.alEnviar = alEnviar;
	}

	@Override
	protected void init() {
		int ancho = Math.min(320, width - 20);
		int x = (width - ancho) / 2;
		int y = height / 2 - 20;
		campo = new TextFieldWidget(textRenderer, x, y, ancho, 20, Text.literal("URL"));
		campo.setMaxLength(Radio.MAX_URL);
		campo.setPlaceholder(Text.literal("https://..."));
		campo.setText(inicial);
		addDrawableChild(campo);
		addDrawableChild(ButtonWidget.builder(Text.literal("Reproducir"), b -> enviar(campo.getText()))
			.dimensions(x, y + 26, ancho / 2 - 2, 20).build());
		addDrawableChild(ButtonWidget.builder(Text.literal("Apagar"), b -> enviar(""))
			.dimensions(x + ancho / 2 + 2, y + 26, ancho / 2 - 2, 20).build());
		setInitialFocus(campo);
	}

	private void enviar(String url) {
		String limpia = url.strip();
		if (Radio.limpiar(limpia) == null) {
			if (client != null) {
				client.inGameHud.setOverlayMessage(Text.literal("Radio: la dirección debe empezar con http:// o https:// y no llevar espacios"), false);
			}
			return;
		}
		if (!limpia.isEmpty()) {
			Sonido.avisarEstado();
		}
		alEnviar.accept(limpia);
		close();
	}

	@Override
	public boolean keyPressed(int tecla, int escaneo, int mods) {
		if (tecla == 257 || tecla == 335) {
			enviar(campo.getText());
			return true;
		}
		return super.keyPressed(tecla, escaneo, mods);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void render(DrawContext g, int mx, int my, float delta) {
		super.render(g, mx, my, delta);
		g.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 38, 0xFFFFFF);
	}

	/** La radio puesta en el suelo. */
	public static void abrir(BlockPos pos) {
		MinecraftClient mc = MinecraftClient.getInstance();
		String actual = mc.world != null && mc.world.getBlockEntity(pos) instanceof RadioBE be ? be.getUrl() : "";
		mc.setScreen(new PantallaRadio(actual, url -> {
			if (ClientPlayNetworking.canSend(UrlC2S.ID)) {
				ClientPlayNetworking.send(new UrlC2S(pos, url));
			} else {
				mc.inGameHud.setOverlayMessage(Text.literal("Radio: este servidor no tiene el mod de la radio"), false);
			}
		}));
	}

	/** La radio que lleva en la mano. */
	public static void abrirMano(Hand mano) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) {
			return;
		}
		String actual = mc.player.getStackInHand(mano).getOrDefault(Radio.URL_ITEM, "");
		mc.setScreen(new PantallaRadio(actual, url -> {
			if (ClientPlayNetworking.canSend(UrlManoC2S.ID)) {
				ClientPlayNetworking.send(new UrlManoC2S(mano == Hand.MAIN_HAND, url));
			} else {
				mc.inGameHud.setOverlayMessage(Text.literal("Radio: este servidor no tiene el mod de la radio"), false);
			}
		}));
	}
}
