package fabisafio.cliente.ui;

import fabisafio.Color;
import fabisafio.cliente.ruleta.RuletaHud;
import fabisafio.red.LanzarC2S;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.RotationAxis;
import org.lwjgl.glfw.GLFW;

/** Pantalla principal (tecla R): ruleta HD sin aguja para elegir el color. */
public class Selector extends Screen {
	static final int W = 640, H = 360;
	private static int elegido = 0;
	private int ox, oy;
	private float giro;
	private long ultimo = System.nanoTime();
	private final float[] luz = new float[8];

	public Selector() {
		super(Text.literal("Fabisafío"));
	}

	@Override
	protected void init() {
		if (ClientPlayNetworking.canSend(fabisafio.red.PanelC2S.ID)) {
			ClientPlayNetworking.send(new fabisafio.red.PanelC2S());
		}
		Ui.ajustarEscala(this, W, H);
		ox = (width - W) / 2;
		oy = (height - H) / 2;
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void removed() {
		Ui.restaurarEscala();
	}

	private int sector(double mx, double my) {
		double dx = mx - (ox + 300), dy = my - (oy + 186);
		double r = Math.sqrt(dx * dx + dy * dy);
		if (r < 30 || r > 122) {
			return -1;
		}
		double ang = Math.toDegrees(Math.atan2(dx, -dy)) - giro;
		return Math.floorMod((int) Math.floor((ang + 22.5) / 45.0), 8);
	}

	@Override
	public void render(DrawContext c, int mx, int my, float d) {
		long ahora = System.nanoTime();
		float dt = Math.min(0.1F, (ahora - ultimo) / 1.0E9F);
		ultimo = ahora;
		giro = (giro + dt * 4.0F) % 360.0F;
		c.fill(0, 0, width, height, 0xE00C0B0D);
		int x0 = ox, y0 = oy;
		// cabecera
		c.fill(x0, y0, x0 + W, y0 + 34, 0xFF131113);
		c.fill(x0, y0 + 34, x0 + W, y0 + 35, Ui.LINEA);
		RuletaHud.icono(c, x0 + 12, y0 + 6, 22, Color.byIndex(elegido));
		Ui.tx(c, "FABISAFÍO", x0 + 40, y0 + 14, Ui.ORO, Ui.CABECERA);
		Ui.tx(c, "Ruleta · elige un color", x0 + 40, y0 + 26, Ui.GRIS, Ui.CHICA);
		boolean hovStop = Ui.sobre(mx, my, x0 + 528, y0 + 8, 100, 19);
		Ui.rrb(c, x0 + 528, y0 + 8, 100, 19, 9, hovStop ? 0xFF5E1A23 : 0xFF4A141B, 0xFF9E2B38);
		Ui.txc(c, "Detener ruleta", x0 + 578, y0 + 18, 0xFFFFC4CA, Ui.SEMI);
		boolean hovMesas = Ui.sobre(mx, my, x0 + 160, y0 + 8, 68, 19);
		Ui.rrb(c, x0 + 160, y0 + 8, 68, 19, 9, hovMesas ? 0xFF2C282D : Ui.CARTA2, Ui.LINEA);
		Ui.txc(c, "Apuestas", x0 + 194, y0 + 18, Ui.TXT, Ui.SEMI);
		boolean hovCas = Ui.sobre(mx, my, x0 + 236, y0 + 8, 100, 19);
		Ui.rrb(c, x0 + 236, y0 + 8, 100, 19, 9, hovCas ? 0xFF2C282D : Ui.CARTA2, Ui.LINEA);
		Ui.txc(c, "Tragamonedas", x0 + 286, y0 + 18, Ui.TXT, Ui.SEMI);
		boolean hovVida = Ui.sobre(mx, my, x0 + 344, y0 + 8, 88, 19);
		Ui.rrb(c, x0 + 344, y0 + 8, 88, 19, 9, hovVida ? 0xFF2C282D : Ui.CARTA2, Ui.LINEA);
		Ui.txc(c, "Vida y daño", x0 + 388, y0 + 18, Ui.TXT, Ui.SEMI);
		boolean hovVista = Ui.sobre(mx, my, x0 + 440, y0 + 8, 80, 19);
		Ui.rrb(c, x0 + 440, y0 + 8, 80, 19, 9, hovVista ? 0xFF2C282D : Ui.CARTA2, Ui.LINEA);
		Ui.txc(c, "Opciones", x0 + 480, y0 + 18, Ui.TXT, Ui.SEMI);

		// rueda
		int hov = sector(mx, my);
		for (int i = 0; i < 8; i++) {
			float meta = i == hov ? 1.0F : (i == elegido ? 0.6F : 0.0F);
			luz[i] += (meta - luz[i]) * Math.min(1.0F, dt * 10.0F);
		}
		c.draw();
		MatrixStack m = c.getMatrices();
		float px = 122.0F / 256.0F;
		for (int i = 0; i < 8; i++) {
			m.push();
			m.translate(x0 + 300, y0 + 186, 0.0F);
			m.scale(px, px, 1.0F);
			m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(giro + i * 45.0F));
			float s = 1.0F + 0.035F * luz[i];
			m.scale(s, s, 1.0F);
			RuletaHud.casillaLanzador(m.peek().getPositionMatrix(), i, luz[i]);
			m.pop();
		}

		// tarjeta del color
		Color col = Color.byIndex(elegido);
		int cx = x0 + 452, cy = y0 + 64, cw = 176, ch = 150;
		Ui.carta(c, cx, cy, cw, ch);
		Ui.rr(c, cx + 1, cy + 1, cw - 2, 4, 2, Ui.argb(col.rgb));
		RuletaHud.icono(c, cx + 12, cy + 16, 26, col);
		Ui.tx(c, col.id.toUpperCase(), cx + 44, cy + 20, Ui.GRIS, Ui.CHICA);
		Ui.tx(c, col.nombre, cx + 44, cy + 33, Ui.argb(col.rgb), Ui.H2);
		Ui.boton(c, mx, my, cx + 12, cy + ch - 38, cw - 24, 24, "Preparar  ›", col.rgb, true);

		// arreglos a mano: cambios y mobs, y terminar el Momento Peñis
		boolean hovAj = Ui.sobre(mx, my, cx, cy + ch + 8, cw, 21);
		Ui.rrb(c, cx, cy + ch + 8, cw, 21, 9, hovAj ? 0xFF2C282D : Ui.CARTA2, Ui.LINEA);
		Ui.txc(c, "Cambios y mobs", cx + cw / 2, cy + ch + 19, Ui.TXT, Ui.SEMI);
		boolean hovFin = Ui.sobre(mx, my, cx, cy + ch + 34, cw, 21);
		Ui.rrb(c, cx, cy + ch + 34, cw, 21, 9, hovFin ? 0xFF5E1A23 : 0xFF4A141B, 0xFF9E2B38);
		Ui.txc(c, "Terminar Momento Peñis", cx + cw / 2, cy + ch + 45, 0xFFFFC4CA, Ui.SEMI);
		boolean hovMus = Ui.sobre(mx, my, cx, cy + ch + 60, cw, 21);
		Ui.rrb(c, cx, cy + ch + 60, cw, 21, 9, hovMus ? 0xFF2C282D : Ui.CARTA2, Ui.LINEA);
		Ui.txc(c, "Quitar música y efectos", cx + cw / 2, cy + ch + 71, Ui.TXT, Ui.SEMI);
		boolean hovAld = Ui.sobre(mx, my, cx, cy + ch + 86, cw, 21);
		Ui.rrb(c, cx, cy + ch + 86, cw, 21, 9, hovAld ? 0xFF2C282D : Ui.CARTA2, Ui.LINEA);
		Ui.txc(c, "Aldeano Fabisafío", cx + cw / 2, cy + ch + 97, Ui.TXT, Ui.SEMI);

		boolean hovReg = Ui.sobre(mx, my, cx, cy + ch + 112, cw, 21);
		Ui.rrb(c, cx, cy + ch + 112, cw, 21, 9, hovReg ? 0xFF2C282D : Ui.CARTA2, Ui.LINEA);
		Ui.txc(c, "Reglas", cx + cw / 2, cy + ch + 123, Ui.TXT, Ui.SEMI);

		// atajos 1-8
		for (int i = 0; i < 8; i++) {
			Color k = Color.byIndex(i);
			int bx = x0 + 300 - 84 + i * 21 + 1, by = y0 + 326;
			boolean sel = i == elegido;
			Ui.rrb(c, bx, by, 19, 19, 5, sel ? Ui.argb(k.rgb) : Ui.CARTA, Ui.argb(k.rgb));
			Ui.txc(c, String.valueOf(i + 1), bx + 10, by + 10, sel ? 0xFF101010 : Ui.argb(k.rgb), Ui.SEMI);
		}
		super.render(c, mx, my, d);
	}

	@Override
	public void renderBackground(DrawContext c, int mx, int my, float d) {
	}

	@Override
	public boolean mouseClicked(double mx, double my, int b) {
		if (b == 0) {
			int s = sector(mx, my);
			if (s >= 0) {
				if (s == elegido) {
					abrir();
				} else {
					elegido = s;
				}
				return true;
			}
			if (Ui.sobre(mx, my, ox + 452 + 12, oy + 64 + 150 - 38, 152, 24)) {
				abrir();
				return true;
			}
			if (Ui.sobre(mx, my, ox + 452, oy + 64 + 150 + 8, 176, 21) && client != null) {
				client.setScreen(new PantallaAjustes());
				return true;
			}
			if (Ui.sobre(mx, my, ox + 452, oy + 64 + 150 + 34, 176, 21)) {
				ClientPlayNetworking.send(new LanzarC2S(-2, "", "", "", false, 0, "", "", ""));
				return true;
			}
			if (Ui.sobre(mx, my, ox + 452, oy + 64 + 150 + 60, 176, 21)) {
				ClientPlayNetworking.send(new LanzarC2S(-5, "", "", "", false, 0, "", "", ""));
				return true;
			}
			if (Ui.sobre(mx, my, ox + 452, oy + 64 + 150 + 86, 176, 21)) {
				PantallaAldeanoPanel.pedir();
				return true;
			}
			if (Ui.sobre(mx, my, ox + 452, oy + 64 + 150 + 112, 176, 21)) {
				PantallaReglas.pedir();
				return true;
			}
			if (Ui.sobre(mx, my, ox + 528, oy + 8, 100, 19)) {
				ClientPlayNetworking.send(new LanzarC2S(-1, "", "", "", false, 0, "", "", ""));
				return true;
			}
			if (Ui.sobre(mx, my, ox + 236, oy + 8, 100, 19)) {
				PantallaTragamonedas.pedir();
				return true;
			}
			if (Ui.sobre(mx, my, ox + 160, oy + 8, 68, 19)) {
				PantallaApuestas.pedir();
				return true;
			}
			if (Ui.sobre(mx, my, ox + 344, oy + 8, 88, 19) && client != null) {
				client.setScreen(new PantallaVida());
				return true;
			}
			if (Ui.sobre(mx, my, ox + 440, oy + 8, 80, 19)) {
				if (client != null) {
					client.setScreen(new PantallaOpciones(this));
				}
				return true;
			}
			for (int i = 0; i < 8; i++) {
				if (Ui.sobre(mx, my, ox + 300 - 84 + i * 21 + 1, oy + 326, 19, 19)) {
					elegido = i;
					return true;
				}
			}
		}
		return super.mouseClicked(mx, my, b);
	}

	@Override
	public boolean keyPressed(int key, int scan, int mods) {
		if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_8) {
			elegido = key - GLFW.GLFW_KEY_1;
			return true;
		}
		if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
			abrir();
			return true;
		}
		if (fabisafio.cliente.FabisafioCliente.ABRIR.matchesKey(key, scan)) {
			close();
			return true;
		}
		return super.keyPressed(key, scan, mods);
	}

	private void abrir() {
		if (client != null) {
			client.setScreen(new Formulario(Color.byIndex(elegido)));
		}
	}
}
