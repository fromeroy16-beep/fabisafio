package fabisafio.cliente.ui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.Window;

/** Ajusta la escala de la GUI mientras hay una pantalla abierta y la devuelve al cerrarla (igual que el prototipo). */
public final class EscalaGui {
	private static double original = -1.0;
	private static double aplicada = -1.0;
	private static final double REF_ANCHO = 960.0;
	private static final double REF_ALTO = 540.0;

	private EscalaGui() {
	}

	public static void ajustar(Screen pantalla, int anchoNec, int altoNec) {
		Window w = MinecraftClient.getInstance().getWindow();
		double actual = w.getScaleFactor();
		if (aplicada > 0.0 && Math.abs(actual - aplicada) > 1.0E-6) {
			original = -1.0;
			aplicada = -1.0;
		}
		double base = original > 0.0 ? original : actual;
		double ideal = Math.min((double) w.getFramebufferWidth() / Math.max(1, anchoNec), (double) w.getFramebufferHeight() / Math.max(1, altoNec));
		double deVentana = Math.min(w.getFramebufferWidth() / REF_ANCHO, w.getFramebufferHeight() / REF_ALTO);
		double objetivo = Math.max(0.75, Math.min(6.0, Math.min(deVentana, ideal)));
		if (Math.abs(objetivo - actual) > 1.0E-6) {
			if (original < 0.0) {
				original = base;
			}
			w.setScaleFactor(objetivo);
			aplicada = objetivo;
			if (Math.abs(objetivo - original) < 1.0E-6) {
				original = -1.0;
				aplicada = -1.0;
			}
			pantalla.width = w.getScaledWidth();
			pantalla.height = w.getScaledHeight();
		}
	}

	public static void restaurar() {
		if (original > 0.0) {
			MinecraftClient.getInstance().getWindow().setScaleFactor(original);
		}
		original = -1.0;
		aplicada = -1.0;
	}
}
