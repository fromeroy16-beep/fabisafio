package fabisafio.cliente.candado;

import com.mojang.blaze3d.systems.RenderSystem;
import fabisafio.hermandad.CandadoRed;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * El menú pequeño del candado: tres filas (Cualquiera, Hermandad, Solo propietario). Mismo aire que las ventanas pequeñas de la
 * hermandad del prototipo (papel con borde marrón) y sus iconos de candado y de rango.
 */
public final class PantallaCandado extends Screen {
	private static final int ANCHO = 146, ALTO = 116;
	private static final Identifier[] ICONOS = {
		Identifier.of("fabisafio", "textures/gui/candado/abierto.png"),
		Identifier.of("fabisafio", "textures/gui/candado/hermandad.png"),
		Identifier.of("fabisafio", "textures/gui/candado/cerrado.png")
	};
	private static final int[] ICONO_TAM = {10, 8, 10};

	private final CandadoRed.AbrirS2C datos;
	private int modo;

	public PantallaCandado(CandadoRed.AbrirS2C datos) {
		super(Text.literal("Candado"));
		this.datos = datos;
		this.modo = datos.modo();
	}

	private int x() {
		return (width - ANCHO) / 2;
	}

	private int y() {
		return (height - ALTO) / 2 - 12;
	}

	private String etiqueta(int i) {
		return switch (i) {
			case 0 -> "Cualquiera";
			case 1 -> datos.hermandad().isEmpty() ? "Hermandad" : datos.hermandad();
			default -> "Solo propietario";
		};
	}

	private boolean activa(int i) {
		return i != 1 || !datos.hermandad().isEmpty();
	}

	private int filaX() {
		return x() + 12;
	}

	private int filaY(int i) {
		return y() + 34 + i * 24;
	}

	private int filaAncho() {
		return ANCHO - 24;
	}

	private int bajo(double mx, double my) {
		for (int i = 0; i < 3; i++) {
			if (mx >= filaX() && mx < filaX() + filaAncho() && my >= filaY(i) && my < filaY(i) + 20) {
				return i;
			}
		}
		return -1;
	}

	@Override
	public void render(DrawContext g, int mx, int my, float parcial) {
		super.render(g, mx, my, parcial);
		int x = x(), y = y();
		g.fill(x + 3, y, x + ANCHO - 3, y + ALTO, 0xFF3A2A0C);
		g.fill(x, y + 3, x + ANCHO, y + ALTO - 3, 0xFF3A2A0C);
		g.fill(x + 2, y + 2, x + ANCHO - 2, y + ALTO - 2, 0xFF8A6A26);
		g.fill(x + 6, y + 6, x + ANCHO - 6, y + ALTO - 6, 0xFFFBF1DC);
		g.fill(x + ANCHO - 10, y + 6, x + ANCHO - 6, y + ALTO - 6, 0xFFEAD7B8);
		g.drawText(textRenderer, datos.dueno(), x + 12, y + 14, 0xFF202020, false);
		int hover = bajo(mx, my);
		RenderSystem.enableBlend();
		for (int i = 0; i < 3; i++) {
			int fx = filaX(), fy = filaY(i), fw = filaAncho();
			boolean elegido = i == modo;
			int fondo = elegido ? 0xFFD9B66A : (hover == i && activa(i) ? 0xFFEBD3A0 : 0xFFF3E4C2);
			g.fill(fx, fy, fx + fw, fy + 20, elegido ? 0xFF5A3A0C : 0xFFA98B50);
			g.fill(fx + 1, fy + 1, fx + fw - 1, fy + 19, fondo);
			int tam = ICONO_TAM[i];
			RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, activa(i) ? 1.0F : 0.4F);
			g.drawTexture(ICONOS[i], fx + 6, fy + (20 - tam) / 2, tam, tam, 0.0F, 0.0F, tam, tam, tam, tam);
			RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
			String t = etiqueta(i);
			while (textRenderer.getWidth(t) > fw - 28 && t.length() > 3) {
				t = t.substring(0, t.length() - 1);
			}
			g.drawText(textRenderer, t, fx + 22, fy + 6, activa(i) ? 0xFF202020 : 0xFF8A8A8A, false);
		}
	}

	@Override
	public boolean mouseClicked(double mx, double my, int boton) {
		int i = bajo(mx, my);
		if (boton == 0 && i >= 0 && activa(i)) {
			if (i != modo) {
				modo = i;
				ClientPlayNetworking.send(new CandadoRed.ModoC2S(datos.pos(), i));
				MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0F));
			}
			close();
			return true;
		}
		return super.mouseClicked(mx, my, boton);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}
}
