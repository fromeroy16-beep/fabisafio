package fabisafio.cliente.ui;

import fabisafio.Color;
import fabisafio.cliente.FabisafioCliente;
import fabisafio.cliente.Opciones;
import fabisafio.cliente.baile.Baile;
import fabisafio.cliente.ruleta.RuletaHud;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Tecla R para quien no es operador: solo cómo ver la ruleta. */
public class PantallaOpciones extends Screen {
	private static final int W = 220, H = 272;
	private final Screen padre;
	private int ox, oy;

	public PantallaOpciones(Screen padre) {
		super(Text.literal("Fabisafío"));
		this.padre = padre;
	}

	@Override
	protected void init() {
		Ui.ajustarEscala(this, 640, 360);
		ox = (width - W) / 2;
		oy = (height - H) / 2;
	}

	@Override
	public void removed() {
		Ui.restaurarEscala();
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void close() {
		if (client != null) {
			client.setScreen(padre);
		}
	}

	@Override
	public void renderBackground(DrawContext c, int mx, int my, float d) {
	}

	@Override
	public void render(DrawContext c, int mx, int my, float d) {
		c.fill(0, 0, width, height, 0xC00C0B0D);
		Ui.carta(c, ox, oy, W, H);
		RuletaHud.icono(c, ox + 12, oy + 10, 22, Color.ROJO);
		Ui.tx(c, "FABISAFÍO", ox + 40, oy + 21, Ui.ORO, Ui.CABECERA);
		Ui.etiqueta(c, "RULETA", ox + 14, oy + 48);
		int bw = (W - 34) / 2;
		Ui.chip(c, mx, my, ox + 14, oy + 58, bw, 22, "HD", Opciones.ruletaHd, 0xF2B83A);
		Ui.chip(c, mx, my, ox + 20 + bw, oy + 58, bw, 22, "Simple", !Opciones.ruletaHd, 0xF2B83A);
		Ui.etiqueta(c, "MOMENTO CHAMIS", ox + 14, oy + 92);
		Ui.chip(c, mx, my, ox + 14, oy + 102, bw, 22, "Ver", Opciones.verChamis, 0xF538E6);
		Ui.chip(c, mx, my, ox + 20 + bw, oy + 102, bw, 22, "No ver", !Opciones.verChamis, 0xF538E6);
		Ui.etiqueta(c, "SALDO", ox + 14, oy + 136);
		Ui.chip(c, mx, my, ox + 14, oy + 146, bw, 22, "Ver", Opciones.verSaldo, 0xF2B83A);
		Ui.chip(c, mx, my, ox + 20 + bw, oy + 146, bw, 22, "No ver", !Opciones.verSaldo, 0xF2B83A);
		Ui.etiqueta(c, "EFECTOS", ox + 14, oy + 180);
		int tw = (W - 40) / 3;
		String[] nombres = {"Baja", "Media", "Alta"};
		for (int k = 0; k < 3; k++) {
			Ui.chip(c, mx, my, ox + 14 + k * (tw + 6), oy + 190, tw, 22, nombres[k], Opciones.calidad == k, 0xF28A3A);
		}
		Ui.etiqueta(c, "CIELO", ox + 14, oy + 224);
		Ui.chip(c, mx, my, ox + 14, oy + 234, bw, 22, "Normal", !Opciones.cieloMorado, 0xB55AE0);
		Ui.chip(c, mx, my, ox + 20 + bw, oy + 234, bw, 22, "Morado", Opciones.cieloMorado, 0xB55AE0);
		super.render(c, mx, my, d);
	}

	@Override
	public boolean mouseClicked(double mx, double my, int b) {
		int bw = (W - 34) / 2;
		if (b == 0 && Ui.sobre(mx, my, ox + 14, oy + 58, bw, 22)) {
			Opciones.ruletaHd = true;
			Opciones.guardar();
			return true;
		}
		if (b == 0 && Ui.sobre(mx, my, ox + 20 + bw, oy + 58, bw, 22)) {
			Opciones.ruletaHd = false;
			Opciones.guardar();
			return true;
		}
		if (b == 0 && Ui.sobre(mx, my, ox + 14, oy + 102, bw, 22)) {
			Opciones.verChamis = true;
			Opciones.guardar();
			return true;
		}
		if (b == 0 && Ui.sobre(mx, my, ox + 20 + bw, oy + 102, bw, 22)) {
			Opciones.verChamis = false;
			Opciones.guardar();
			if (Baile.activo()) {
				Baile.parar();
			}
			return true;
		}
		if (b == 0 && Ui.sobre(mx, my, ox + 14, oy + 146, bw, 22)) {
			Opciones.verSaldo = true;
			Opciones.guardar();
			return true;
		}
		if (b == 0 && Ui.sobre(mx, my, ox + 20 + bw, oy + 146, bw, 22)) {
			Opciones.verSaldo = false;
			Opciones.guardar();
			return true;
		}
		int tw = (W - 40) / 3;
		for (int k = 0; k < 3; k++) {
			if (b == 0 && Ui.sobre(mx, my, ox + 14 + k * (tw + 6), oy + 190, tw, 22)) {
				Opciones.calidad = k;
				Opciones.guardar();
				return true;
			}
		}
		if (b == 0 && Ui.sobre(mx, my, ox + 14, oy + 234, bw, 22)) {
			Opciones.cieloMorado = false;
			Opciones.guardar();
			return true;
		}
		if (b == 0 && Ui.sobre(mx, my, ox + 20 + bw, oy + 234, bw, 22)) {
			Opciones.cieloMorado = true;
			Opciones.guardar();
			return true;
		}
		if (b == 0 && !Ui.sobre(mx, my, ox, oy, W, H)) {
			close();
			return true;
		}
		return super.mouseClicked(mx, my, b);
	}

	@Override
	public boolean keyPressed(int key, int scan, int mods) {
		if (FabisafioCliente.ABRIR.matchesKey(key, scan)) {
			close();
			return true;
		}
		return super.keyPressed(key, scan, mods);
	}
}
