package fabisafio.cliente.economia;

import fabisafio.cliente.Opciones;
import fabisafio.economia.Fabitas;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** El saldo arriba a la derecha, con las monedas que lo forman. */
public final class CajeroHud {
	private static final int MARGEN = 4;
	private static final int ALTO = 17;
	private static final int RELLENO = 5;
	private static final int ENTRE_TEXTO_Y_FICHA = 3;
	private static final int ENTRE_PARTES = 6;

	private CajeroHud() {
	}

	public static void dibujar(DrawContext g) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || mc.options.hudHidden || !Opciones.verSaldo) {
			return;
		}
		TextRenderer f = mc.textRenderer;
		long[] p = Fabitas.partes(CajeroCliente.saldo);
		boolean[] ver = {p[0] > 0L, p[1] > 0L, p[2] > 0L};
		if (!ver[0] && !ver[1] && !ver[2]) {
			ver[2] = true;
		}
		int contenido = 0;
		int n = 0;
		for (int i = 0; i < 3; i++) {
			if (ver[i]) {
				contenido += f.getWidth(Long.toString(p[i])) + ENTRE_TEXTO_Y_FICHA + CajeroCliente.FICHA;
				n++;
			}
		}
		contenido += (n - 1) * ENTRE_PARTES;
		int w = contenido + RELLENO * 2 + 2;
		int x = g.getScaledWindowWidth() - w - MARGEN;
		int y = MARGEN;
		caja(g, x, y, w, ALTO);
		int cx = x + 1 + RELLENO;
		for (int i = 0; i < 3; i++) {
			if (ver[i]) {
				String t = Long.toString(p[i]);
				g.drawText(f, t, cx, y + 5, -1, true);
				cx += f.getWidth(t) + ENTRE_TEXTO_Y_FICHA;
				g.drawTexture(CajeroCliente.icono(i), cx, y + 2, 0.0F, 0.0F, CajeroCliente.FICHA, CajeroCliente.FICHA, CajeroCliente.FICHA, CajeroCliente.FICHA);
				cx += CajeroCliente.FICHA + ENTRE_PARTES;
			}
		}
	}

	private static void caja(DrawContext g, int x, int y, int w, int h) {
		g.fill(x + 1, y, x + w - 1, y + h, -16777216);
		g.fill(x, y + 1, x + w, y + h - 1, -16777216);
		g.fill(x + 2, y + 1, x + w - 2, y + h - 1, -7697782);
		g.fill(x + 1, y + 2, x + w - 1, y + h - 2, -7697782);
		g.fill(x + 2, y + 2, x + w - 2, y + h - 2, -266724581);
	}
}
