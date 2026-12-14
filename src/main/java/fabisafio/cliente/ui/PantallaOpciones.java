package fabisafio.cliente.ui;

import fabisafio.Color;
import fabisafio.cliente.FabisafioCliente;
import fabisafio.cliente.Opciones;
import fabisafio.cliente.ruleta.RuletaHud;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Opciones de cada jugador (ruleta, saldo, calidad de efectos, cielo y volumen de la ruleta). Tecla R, o el botón Opciones del panel de operador. */
public class PantallaOpciones extends Screen {
	private static final int W = 240, H = 272;
	private boolean arrastrando;
	/** Orden de los botones de EFECTOS (de menos a más): mínima, baja, media, alta. */
	private static final int[] NIVELES = {Opciones.MINIMA, 0, 1, 2};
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
		Ui.etiqueta(c, "SALDO", ox + 14, oy + 92);
		Ui.chip(c, mx, my, ox + 14, oy + 102, bw, 22, "Ver", Opciones.verSaldo, 0xF2B83A);
		Ui.chip(c, mx, my, ox + 20 + bw, oy + 102, bw, 22, "No ver", !Opciones.verSaldo, 0xF2B83A);
		Ui.etiqueta(c, "EFECTOS", ox + 14, oy + 136);
		int tw = (W - 46) / 4;
		String[] nombres = {"Mínima", "Baja", "Media", "Alta"};
		for (int k = 0; k < 4; k++) {
			Ui.chip(c, mx, my, ox + 14 + k * (tw + 6), oy + 146, tw, 22, nombres[k], Opciones.calidad == NIVELES[k], 0xF28A3A);
		}
		Ui.etiqueta(c, "CIELO", ox + 14, oy + 180);
		Ui.chip(c, mx, my, ox + 14, oy + 190, bw, 22, "Normal", !Opciones.cieloMorado, 0xB55AE0);
		Ui.chip(c, mx, my, ox + 20 + bw, oy + 190, bw, 22, "Morado", Opciones.cieloMorado, 0xB55AE0);
		Ui.etiqueta(c, "SONIDO DE LA RULETA", ox + 14, oy + 224);
		int bx = barraX(), by = oy + 240, bl = barraW();
		int lleno = bl * (Opciones.volumenRuleta - Opciones.VOLUMEN_MIN) / (100 - Opciones.VOLUMEN_MIN);
		Ui.rr(c, bx, by - 2, bl, 5, 2, 0xFF2A272C);
		if (lleno > 0) {
			Ui.rr(c, bx, by - 2, Math.max(4, lleno), 5, 2, 0xFFF2B83A);
		}
		boolean hov = arrastrando || Ui.sobre(mx, my, bx - 6, by - 9, bl + 12, 18);
		Ui.rr(c, bx + lleno - 5, by - 6, 10, 13, 4, hov ? 0xFFFFE08A : 0xFFF2B83A);
		Ui.tx(c, Opciones.volumenRuleta + "%", bx + bl + 12, by + 1, Ui.TXT, Ui.SEMI);
		super.render(c, mx, my, d);
	}

	private int barraX() {
		return ox + 20;
	}

	private int barraW() {
		return W - 96;
	}

	private void volumenEn(double mx) {
		int min = Opciones.VOLUMEN_MIN;
		int v = (int) Math.round((min + (mx - barraX()) * (100.0 - min) / barraW()) / 5.0) * 5;
		Opciones.volumenRuleta = Math.max(min, Math.min(100, v));
	}

	@Override
	public boolean mouseDragged(double mx, double my, int b, double dx, double dy) {
		if (arrastrando) {
			volumenEn(mx);
			return true;
		}
		return super.mouseDragged(mx, my, b, dx, dy);
	}

	@Override
	public boolean mouseReleased(double mx, double my, int b) {
		if (arrastrando) {
			arrastrando = false;
			Opciones.guardar();
			if (client != null) {
				client.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.master(
					net.minecraft.sound.SoundEvent.of(net.minecraft.util.Identifier.of("fabisafio", "notificacion_mensaje")), 1.0F));
			}
			return true;
		}
		return super.mouseReleased(mx, my, b);
	}

	@Override
	public boolean mouseClicked(double mx, double my, int b) {
		int bw = (W - 34) / 2;
		if (b == 0 && Ui.sobre(mx, my, barraX() - 6, oy + 231, barraW() + 12, 18)) {
			arrastrando = true;
			volumenEn(mx);
			return true;
		}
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
			Opciones.verSaldo = true;
			Opciones.guardar();
			return true;
		}
		if (b == 0 && Ui.sobre(mx, my, ox + 20 + bw, oy + 102, bw, 22)) {
			Opciones.verSaldo = false;
			Opciones.guardar();
			return true;
		}
		int tw = (W - 46) / 4;
		for (int k = 0; k < 4; k++) {
			if (b == 0 && Ui.sobre(mx, my, ox + 14 + k * (tw + 6), oy + 146, tw, 22)) {
				Opciones.calidad = NIVELES[k];
				Opciones.guardar();
				return true;
			}
		}
		if (b == 0 && Ui.sobre(mx, my, ox + 14, oy + 190, bw, 22)) {
			Opciones.cieloMorado = false;
			Opciones.guardar();
			return true;
		}
		if (b == 0 && Ui.sobre(mx, my, ox + 20 + bw, oy + 190, bw, 22)) {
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
