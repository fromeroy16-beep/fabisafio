package fabisafio.cliente.pool;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

/** La pantalla de la mesa de pool: retar con apuesta, aceptar un reto, ver la partida y, para operadores, el fieltro. */
public class PantallaPool extends Screen {
	private static final int W = 252;
	private static final int H = 196;
	private static final int FONDO = 0xFF1B4D2E;
	private static final int BARRA = 0xFF10301D;
	private static final int ORO = 0xFFD2A93A;
	private static final int ORO_CLARO = 0xFFF2C94C;
	private static final int VERDE = 0xFF58E07A;
	private static final int ROJO = 0xFFFF6B5E;
	private static final int GRIS = 0xFFA9B8AE;
	private static final int BLANCO = 0xFFFFFFFF;
	private static final int[] FIELTROS = {0xFF2F9E5C, 0xFF3560C8, 0xFF7834BE, 0xFFBE3440};
	private static final NumberFormat FORMATO = NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CL"));

	private record Boton(int x, int y, int w, int h, String texto, int color, boolean activo, Runnable accion) {
	}

	private final BlockPos pos;
	private final List<Boton> botones = new ArrayList<>();
	private TextFieldWidget campo;
	private boolean confirmarAbandono;
	private boolean confirmarReinicio;

	public PantallaPool(BlockPos pos) {
		super(Text.literal("Mesa de pool"));
		this.pos = pos;
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	protected void init() {
		int x0 = (this.width - W) / 2;
		int y0 = (this.height - H) / 2;
		this.campo = new TextFieldWidget(this.textRenderer, x0 + 18, y0 + 78, 120, 18, Text.literal("Apuesta"));
		this.campo.setMaxLength(9);
		this.campo.setTextPredicate(s -> s.matches("\\d{0,9}"));
		if (this.campo.getText().isEmpty()) {
			this.campo.setText(String.valueOf(Math.max(1L, PoolCliente.lng(PoolCliente.est, "min"))));
		}
		this.addDrawableChild(this.campo);
	}

	@Override
	public void renderBackground(DrawContext g, int mx, int my, float t) {
		g.fill(0, 0, this.width, this.height, 0xA0000000);
	}

	private static String fmt(long n) {
		return FORMATO.format(n);
	}

	private long valorCampo() {
		try {
			return this.campo.getText().isEmpty() ? 0L : Long.parseLong(this.campo.getText());
		} catch (NumberFormatException e) {
			return 0L;
		}
	}

	private void boton(int x, int y, int w, int h, String texto, int color, boolean activo, Runnable a) {
		this.botones.add(new Boton(x, y, w, h, texto, color, activo, a));
	}

	@Override
	public void render(DrawContext g, int mx, int my, float pt) {
		this.renderBackground(g, mx, my, pt);
		this.botones.clear();
		int x0 = (this.width - W) / 2;
		int y0 = (this.height - H) / 2;
		int fase = PoolCliente.fase;
		int yo = PoolCliente.yo;
		var o = PoolCliente.est;
		long min = PoolCliente.lng(o, "min");
		long max = PoolCliente.lng(o, "max");
		long saldo = PoolCliente.lng(o, "saldo");
		long monedas = PoolCliente.lng(o, "monedas");
		boolean fisico = PoolCliente.bool(o, "fisico");
		boolean op = PoolCliente.bool(o, "op");
		int comision = PoolCliente.num(o, "comision");

		g.fill(x0, y0, x0 + W, y0 + H, FONDO);
		g.fill(x0, y0, x0 + W, y0 + 24, BARRA);
		g.drawBorder(x0, y0, W, H, ORO);
		g.drawText(this.textRenderer, "MESA DE POOL", x0 + 10, y0 + 8, ORO_CLARO, true);
		String modo = fisico ? "Monedas: " + fmt(monedas) : "Saldo: " + fmt(saldo);
		g.drawText(this.textRenderer, modo, x0 + W - 10 - this.textRenderer.getWidth(modo), y0 + 8, BLANCO, true);
		this.campo.visible = fase == 0;
		this.campo.setX(x0 + 18);
		this.campo.setY(y0 + 78);

		if (fase == 0) {
			g.drawText(this.textRenderer, "1 contra 1. Antes de jugar los dos apuestan lo mismo", x0 + 10, y0 + 32, GRIS, false);
			g.drawText(this.textRenderer, "y el que gana se lleva el pozo (comisión " + comision + "%).", x0 + 10, y0 + 43, GRIS, false);
			g.drawText(this.textRenderer, "Apuesta (de " + fmt(min) + " a " + fmt(max) + " fabitas):", x0 + 18, y0 + 64, BLANCO, false);
			int bx = x0 + 146;
			boton(bx, y0 + 78, 40, 18, "Mín", BARRA, true, () -> this.campo.setText(String.valueOf(min)));
			boton(bx + 44, y0 + 78, 40, 18, "Máx", BARRA, true, () -> this.campo.setText(String.valueOf(max)));
			long v = valorCampo();
			boolean valida = v >= min && v <= max;
			boton(x0 + 18, y0 + 104, 216, 22, "RETAR  ·  apostar " + fmt(v), valida ? VERDE : GRIS, valida, () -> PoolCliente.accion("retar:" + v));
			boton(x0 + 18, y0 + 130, 216, 16, fisico ? "Pagar con: monedas (tocar para cambiar)" : "Pagar con: saldo (tocar para cambiar)", BARRA, true, () -> PoolCliente.accion("modo"));
		} else if (fase == 1) {
			long ap = PoolCliente.apuesta;
			if (yo == 0) {
				g.drawText(this.textRenderer, "Esperando a un rival…", x0 + 10, y0 + 34, ORO_CLARO, false);
				g.drawText(this.textRenderer, "Tu apuesta: " + fmt(ap) + " fabitas (en custodia).", x0 + 10, y0 + 48, BLANCO, false);
				g.drawText(this.textRenderer, "Tiempo para que alguien acepte: " + PoolCliente.restanAhora() + " s", x0 + 10, y0 + 62, GRIS, false);
				g.drawText(this.textRenderer, "Otro jugador debe tocar la mesa y aceptar.", x0 + 10, y0 + 76, GRIS, false);
				boton(x0 + 18, y0 + 104, 216, 22, "Cancelar reto (te devuelven la apuesta)", ROJO, true, () -> PoolCliente.accion("cancelar"));
			} else {
				g.drawText(this.textRenderer, PoolCliente.n0 + " te reta a una partida.", x0 + 10, y0 + 34, ORO_CLARO, false);
				g.drawText(this.textRenderer, "Apuesta de cada uno: " + fmt(ap) + " fabitas", x0 + 10, y0 + 48, BLANCO, false);
				g.drawText(this.textRenderer, "Pozo: " + fmt(PoolCliente.pozo) + "  ·  Premio: " + fmt(PoolCliente.premio), x0 + 10, y0 + 62, VERDE, false);
				g.drawText(this.textRenderer, "Quedan " + PoolCliente.restanAhora() + " s para aceptar", x0 + 10, y0 + 76, GRIS, false);
				boton(x0 + 18, y0 + 104, 216, 22, "ACEPTAR  ·  apostar " + fmt(ap), VERDE, true, () -> PoolCliente.accion("aceptar"));
				boton(x0 + 18, y0 + 130, 216, 16, fisico ? "Pagar con: monedas (tocar para cambiar)" : "Pagar con: saldo (tocar para cambiar)", BARRA, true, () -> PoolCliente.accion("modo"));
			}
		} else if (fase == 2) {
			g.drawText(this.textRenderer, PoolCliente.n0 + " (lisas)  contra  " + PoolCliente.n1 + " (rayadas)", x0 + 10, y0 + 34, ORO_CLARO, false);
			g.drawText(this.textRenderer, "Pozo: " + fmt(PoolCliente.pozo) + "  ·  Premio: " + fmt(PoolCliente.premio), x0 + 10, y0 + 48, VERDE, false);
			String turno = "Turno de " + PoolCliente.nombre(PoolCliente.turno) + "  (" + PoolCliente.restanAhora() + " s)";
			g.drawText(this.textRenderer, turno, x0 + 10, y0 + 62, BLANCO, false);
			if (!PoolCliente.msg.isEmpty()) {
				g.drawText(this.textRenderer, this.textRenderer.trimToWidth(PoolCliente.msg, W - 20), x0 + 10, y0 + 76, GRIS, false);
			}
			if (yo >= 0) {
				boton(x0 + 18, y0 + 104, 216, 22, "Volver a la mesa", VERDE, true, () -> {
					this.close();
					PoolCamara.entrar(this.pos);
				});
				boton(x0 + 18, y0 + 130, 216, 16, this.confirmarAbandono ? "¿Seguro? Pierdes la apuesta. Tocar otra vez" : "Abandonar la partida", ROJO, true, () -> {
					if (this.confirmarAbandono) {
						PoolCliente.accion("abandonar");
						this.close();
					} else {
						this.confirmarAbandono = true;
					}
				});
			} else {
				g.drawText(this.textRenderer, "Estás mirando la partida.", x0 + 10, y0 + 100, GRIS, false);
			}
		} else {
			g.drawText(this.textRenderer, "Partida terminada", x0 + 10, y0 + 34, ORO_CLARO, false);
			if (!PoolCliente.msg.isEmpty()) {
				g.drawText(this.textRenderer, this.textRenderer.trimToWidth(PoolCliente.msg, W - 20), x0 + 10, y0 + 50, BLANCO, false);
			}
			g.drawText(this.textRenderer, "Premio: " + fmt(PoolCliente.premio) + " fabitas", x0 + 10, y0 + 64, VERDE, false);
			boton(x0 + 18, y0 + 104, 216, 22, "Cerrar", BARRA, true, this::close);
		}

		if (op) {
			g.drawText(this.textRenderer, "Operador: color del paño", x0 + 10, y0 + 154, GRIS, false);
			for (int i = 0; i < FIELTROS.length; i++) {
				int cx = x0 + 128 + i * 22;
				int f = i;
				boton(cx, y0 + 150, 18, 14, "", FIELTROS[i], true, () -> PoolCliente.accion("fieltro:" + f));
			}
			if (fase == 0) {
				boton(x0 + 10, y0 + 170, 232, 16, "Práctica en solitario, sin apuesta (operador)", ORO, true, () -> PoolCliente.accion("practica"));
			}
			if (fase != 0) {
				boton(x0 + 10, y0 + 170, 232, 16, this.confirmarReinicio ? "¿Seguro? Devuelve las apuestas. Tocar otra vez" : "Reiniciar la mesa (operador)", ROJO, true, () -> {
					if (this.confirmarReinicio) {
						PoolCliente.accion("reiniciar");
						this.confirmarReinicio = false;
					} else {
						this.confirmarReinicio = true;
					}
				});
			}
		}

		long ahora = System.currentTimeMillis();
		String aviso = ahora < PoolCliente.avisoHasta ? PoolCliente.aviso : "";
		if (!aviso.isEmpty()) {
			g.drawCenteredTextWithShadow(this.textRenderer, aviso, this.width / 2, y0 + H + 8, ROJO);
		}

		for (Boton b : this.botones) {
			boolean sobre = mx >= b.x && mx < b.x + b.w && my >= b.y && my < b.y + b.h;
			int c = b.activo ? b.color : 0xFF3A4A40;
			g.fill(b.x, b.y, b.x + b.w, b.y + b.h, sobre && b.activo ? mezcla(c, 0xFFFFFFFF) : c);
			g.drawBorder(b.x, b.y, b.w, b.h, 0xFF0A1A10);
			if (!b.texto.isEmpty()) {
				int col = b.color == BARRA || !b.activo ? BLANCO : 0xFF0A1A10;
				g.drawCenteredTextWithShadow(this.textRenderer, b.texto, b.x + b.w / 2, b.y + (b.h - 8) / 2, col);
			}
		}
		super.render(g, mx, my, pt);
	}

	private static int mezcla(int a, int b) {
		int r = ((a >> 16 & 255) + (b >> 16 & 255) * 2) / 3;
		int g = ((a >> 8 & 255) + (b >> 8 & 255) * 2) / 3;
		int bl = ((a & 255) + (b & 255) * 2) / 3;
		return 0xFF000000 | r << 16 | g << 8 | bl;
	}

	@Override
	public boolean mouseClicked(double mx, double my, int boton) {
		if (boton == 0) {
			for (Boton b : this.botones) {
				if (b.activo && mx >= b.x && mx < b.x + b.w && my >= b.y && my < b.y + b.h) {
					b.accion.run();
					return true;
				}
			}
		}
		return super.mouseClicked(mx, my, boton);
	}
}
