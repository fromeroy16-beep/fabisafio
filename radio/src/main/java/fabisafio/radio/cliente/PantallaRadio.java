package fabisafio.radio.cliente;

import fabisafio.radio.Radio;
import fabisafio.radio.RadioBE;
import fabisafio.radio.UrlC2S;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

/** Dónde se escribe la dirección de la radio: un campo y dos botones. */
public class PantallaRadio extends Screen {
	private final BlockPos pos;
	private TextFieldWidget campo;

	public PantallaRadio(BlockPos pos) {
		super(Text.literal("Radio"));
		this.pos = pos;
	}

	@Override
	protected void init() {
		int ancho = Math.min(320, width - 20);
		int x = (width - ancho) / 2;
		int y = height / 2 - 20;
		campo = new TextFieldWidget(textRenderer, x, y, ancho, 20, Text.literal("URL"));
		campo.setMaxLength(Radio.MAX_URL);
		campo.setPlaceholder(Text.literal("https://..."));
		if (client != null && client.world != null && client.world.getBlockEntity(pos) instanceof RadioBE be) {
			campo.setText(be.getUrl());
		}
		addDrawableChild(campo);
		addDrawableChild(ButtonWidget.builder(Text.literal("Reproducir"), b -> enviar(campo.getText()))
			.dimensions(x, y + 26, ancho / 2 - 2, 20).build());
		addDrawableChild(ButtonWidget.builder(Text.literal("Apagar"), b -> enviar(""))
			.dimensions(x + ancho / 2 + 2, y + 26, ancho / 2 - 2, 20).build());
		setInitialFocus(campo);
	}

	private void enviar(String url) {
		if (ClientPlayNetworking.canSend(UrlC2S.ID)) {
			ClientPlayNetworking.send(new UrlC2S(pos, url.strip()));
		}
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

	/** Atajo para abrirla. */
	public static void abrir(BlockPos pos) {
		MinecraftClient.getInstance().setScreen(new PantallaRadio(pos));
	}
}
