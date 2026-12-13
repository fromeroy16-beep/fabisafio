package fabisafio.bestias.cliente;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/** La pantalla azul del creeper rojo, igual que la del prototipo. No se puede cerrar: dura lo que dura el efecto. */
public class PantallaAzul extends Screen {
	private static final int AZUL = 0xFF0078D7;
	private static final Identifier FUENTE = BestiasVista.id("bsod");
	private static final Identifier FUENTE_CARA = BestiasVista.id("bsod_cara");
	private static final Identifier QR = BestiasVista.id("textures/bsod_qr.png");
	private static final float TAM = 11.0F, TAM_CARA = 40.0F;

	public PantallaAzul() {
		super(Text.literal("Error fatal"));
	}

	static float progreso() {
		return MathHelper.clamp(1.0F - Efectos.azulRestante() / 400.0F, 0.0F, 1.0F);
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public boolean keyPressed(int k, int s, int m) {
		return true;
	}

	@Override
	public boolean mouseClicked(double x, double y, int b) {
		return true;
	}

	@Override
	public void renderBackground(DrawContext g, int mx, int my, float d) {
	}

	@Override
	public void render(DrawContext g, int mx, int my, float d) {
		int w = this.width, h = this.height;
		g.fill(0, 0, w, h, AZUL);
		float u = Math.min(h, w * 9.0F / 16.0F);
		float x = 0.137F * u;
		float alto = 0.033F * u;
		texto(g, FUENTE_CARA, TAM_CARA, ":(", x, 0.085F * u, 0.11F * u);
		texto(g, FUENTE, TAM, "Tu dispositivo se ha encontrado con un problema y necesita reiniciarse. Solo estamos", x, 0.326F * u, alto);
		texto(g, FUENTE, TAM, "recopilando información del error, y luego reiniciaremos por ti.", x, 0.366F * u, alto);
		int pct = Math.min(100, (int) (progreso() * 100.0F));
		texto(g, FUENTE, TAM, pct + "% completado", x, 0.435F * u, alto);
		texto(g, FUENTE, TAM, "Para más información sobre este problema y posibles soluciones, visita", x, 0.505F * u, alto);
		texto(g, FUENTE, TAM, "https://www.windows.com/stopcode", x, 0.546F * u, alto);
		int lado = Math.round(0.19F * u);
		g.drawTexture(QR, Math.round(x), Math.round(0.61F * u), lado, lado, 0.0F, 0.0F, 31, 31, 31, 31);
		float x2 = x + lado + 0.036F * u;
		texto(g, FUENTE, TAM, "Si llamas a soporte, dales esta información:", x2, 0.635F * u, alto);
		texto(g, FUENTE, TAM, "Código de detención: CRITICAL_PROCESS_DIED", x2, 0.68F * u, alto);
	}

	private void texto(DrawContext g, Identifier fuente, float tam, String s, float x, float y, float alto) {
		float k = alto / tam;
		g.getMatrices().push();
		g.getMatrices().translate(x, y, 0.0F);
		g.getMatrices().scale(k, k, 1.0F);
		g.drawText(this.textRenderer, Text.literal(s).setStyle(Style.EMPTY.withFont(fuente)), 0, 0, -1, false);
		g.getMatrices().pop();
	}
}
