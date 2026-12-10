package fabisafio.radio.cliente;

import fabisafio.radio.Radio;
import fabisafio.radio.RadioBE;
import fabisafio.radio.UrlC2S;
import fabisafio.radio.UrlManoC2S;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

/** Dónde se escribe la dirección de la radio y se ajusta su volumen: un campo, un deslizador y dos botones. */
public class PantallaRadio extends Screen {
	private final String inicial;
	private final int volumenInicial;
	private final BiConsumer<String, Integer> alEnviar;
	private TextFieldWidget campo;
	private Deslizador volumen;

	/** inicial y volumenInicial: lo que ya tenía; alEnviar: qué hacer con la dirección ("" es apagar) y el volumen (0 a 200). */
	public PantallaRadio(String inicial, int volumenInicial, BiConsumer<String, Integer> alEnviar) {
		super(Text.literal("Radio"));
		this.inicial = inicial;
		this.volumenInicial = volumenInicial;
		this.alEnviar = alEnviar;
	}

	/** El deslizador del volumen: de 0 a 200 por ciento, de diez en diez. */
	private static final class Deslizador extends SliderWidget {
		Deslizador(int x, int y, int ancho, int porcentaje) {
			super(x, y, ancho, 20, Text.empty(), porcentaje / (double) Radio.VOL_MAX);
			updateMessage();
		}

		int porcentaje() {
			return (int) Math.round(value * Radio.VOL_MAX / 10.0) * 10;
		}

		@Override
		protected void updateMessage() {
			setMessage(Text.literal("Volumen: " + porcentaje() + "%"));
		}

		@Override
		protected void applyValue() {
		}
	}

	@Override
	protected void init() {
		int ancho = Math.min(320, width - 20);
		int x = (width - ancho) / 2;
		int y = height / 2 - 33;
		campo = new TextFieldWidget(textRenderer, x, y, ancho, 20, Text.literal("URL"));
		campo.setMaxLength(Radio.MAX_URL);
		campo.setPlaceholder(Text.literal("https://..."));
		campo.setText(inicial);
		addDrawableChild(campo);
		volumen = new Deslizador(x, y + 26, ancho, volumenInicial);
		addDrawableChild(volumen);
		addDrawableChild(ButtonWidget.builder(Text.literal("Reproducir"), b -> enviar(campo.getText()))
			.dimensions(x, y + 52, ancho / 2 - 2, 20).build());
		addDrawableChild(ButtonWidget.builder(Text.literal("Apagar"), b -> enviar(""))
			.dimensions(x + ancho / 2 + 2, y + 52, ancho / 2 - 2, 20).build());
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
		alEnviar.accept(limpia, volumen.porcentaje());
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
		g.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 51, 0xFFFFFF);
	}

	/** La radio puesta en el suelo. */
	public static void abrir(BlockPos pos) {
		MinecraftClient mc = MinecraftClient.getInstance();
		String actual = "";
		int vol = 100;
		if (mc.world != null && mc.world.getBlockEntity(pos) instanceof RadioBE be) {
			actual = be.getUrl();
			vol = be.getVolumen();
		}
		mc.setScreen(new PantallaRadio(actual, vol, (url, v) -> {
			if (ClientPlayNetworking.canSend(UrlC2S.ID)) {
				ClientPlayNetworking.send(new UrlC2S(pos, url, v));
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
		int vol = mc.player.getStackInHand(mano).getOrDefault(Radio.VOLUMEN_ITEM, 100);
		mc.setScreen(new PantallaRadio(actual, vol, (url, v) -> {
			if (ClientPlayNetworking.canSend(UrlManoC2S.ID)) {
				ClientPlayNetworking.send(new UrlManoC2S(mano == Hand.MAIN_HAND, url, v));
			} else {
				mc.inGameHud.setOverlayMessage(Text.literal("Radio: este servidor no tiene el mod de la radio"), false);
			}
		}));
	}
}
