package fabisafio.cliente.ui;

import fabisafio.Color;
import fabisafio.cliente.ruleta.RuletaHud;
import fabisafio.red.LanzarC2S;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.EditBoxWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Formulario de un color: anuncio + opciones propias del color. */
public class Formulario extends Screen {
	private static final int W = Selector.W, H = Selector.H;
	private static final int MAX_TITULO = 48, MAX_MENSAJE = 400;
	private static final String[] TIEMPOS = {"15m", "30m", "1h", "6h", "1d"};
	private static final String[] TIEMPOS_TXT = {"15 min", "30 min", "1 h", "6 h", "1 día"};
	private static final int FILA = 18;

	private final Color color;
	private final boolean paraTodos;
	private final boolean sancion;
	private int ox, oy;
	private TextFieldWidget titulo;
	private EditBoxWidget mensaje;
	private TextFieldWidget tiempoOtro;
	private boolean mini;
	private String para; // null = todos
	private String objetivo;
	private int castigo; // 0 expulsar, 1 ban
	private int tiempo = 2;
	private int scroll;
	private List<PlayerListEntry> jugadores = new ArrayList<>();

	// recordados mientras el juego esté abierto
	private static final String[] TITULOS = new String[8];
	private static final String[] MENSAJES = new String[8];

	public Formulario(Color color) {
		super(Text.literal(color.nombre));
		this.color = color;
		this.sancion = color == Color.MORADO;
		this.paraTodos = color == Color.ROSA || color == Color.CIAN || color == Color.NARANJA || color == Color.AMARILLO || sancion;
	}

	// zonas
	private int lx() { return ox + 12; }
	private int ly() { return oy + 46; }
	private int lw() { return 400; }
	private int lh() { return H - 58; }
	private int rx() { return ox + 424; }
	private int ry() { return oy + 46; }
	private int rw() { return W - 436; }
	private int rh() { return H - 58; }
	private int listaY() { return ry() + 24; }
	private int filasLista() { return sancion ? 6 : 10; }

	@Override
	protected void init() {
		Ui.ajustarEscala(this, W, H);
		ox = (width - W) / 2;
		oy = (height - H) / 2;
		jugadores = new ArrayList<>();
		if (client != null && client.getNetworkHandler() != null) {
			jugadores.addAll(client.getNetworkHandler().getPlayerList());
			jugadores.sort(Comparator.comparing(e -> e.getProfile().getName().toLowerCase()));
		}

		String t0 = titulo != null ? titulo.getText() : (TITULOS[color.ordinal()] != null ? TITULOS[color.ordinal()] : "");
		String m0 = mensaje != null ? mensaje.getText() : (MENSAJES[color.ordinal()] != null ? MENSAJES[color.ordinal()] : "");
		String o0 = tiempoOtro != null ? tiempoOtro.getText() : "";

		titulo = new TextFieldWidget(textRenderer, lx() + 16, ly() + 30, lw() - 32, 18, Text.empty());
		titulo.setMaxLength(MAX_TITULO);
		titulo.setDrawsBackground(false);
		titulo.setPlaceholder(Text.literal(color.encabezado).withColor(Ui.TENUE));
		titulo.setText(t0);
		titulo.setX(lx() + 22);
		titulo.setY(ly() + 35);
		titulo.setWidth(lw() - 44);
		addDrawableChild(titulo);

		mensaje = new EditBoxWidget(textRenderer, lx() + 16, ly() + 82, lw() - 32, 170, Text.empty(), Text.empty());
		mensaje.setMaxLength(MAX_MENSAJE);
		mensaje.setText(m0);
		addDrawableChild(mensaje);

		if (sancion) {
			int ty = tiempoY();
			tiempoOtro = new TextFieldWidget(textRenderer, rx() + 64, ty + 30, rw() - 80, 12, Text.empty());
			tiempoOtro.setMaxLength(12);
			tiempoOtro.setDrawsBackground(false);
			tiempoOtro.setPlaceholder(Text.literal("2d 3h").withColor(Ui.TENUE));
			tiempoOtro.setText(o0);
			tiempoOtro.setChangedListener(s -> {
				if (!s.isBlank()) {
					tiempo = -1;
				} else if (tiempo < 0) {
					tiempo = 2;
				}
			});
			addDrawableChild(tiempoOtro);
		}
		setInitialFocus(titulo);
	}

	private int tiempoY() {
		return listaY() + filasLista() * FILA + 6 + 44;
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void removed() {
		guardar();
		Ui.restaurarEscala();
	}

	private boolean enviado;

	private void guardar() {
		if (enviado) {
			return;
		}
		if (titulo != null) {
			TITULOS[color.ordinal()] = titulo.getText();
		}
		if (mensaje != null) {
			MENSAJES[color.ordinal()] = mensaje.getText();
		}
	}

	@Override
	public void close() {
		if (client != null) {
			client.setScreen(new Selector());
		}
	}

	@Override
	public void renderBackground(DrawContext c, int mx, int my, float d) {
	}

	private boolean listo() {
		if (mensaje.getText().isBlank()) {
			return false;
		}
		if (sancion) {
			if (objetivo == null) {
				return false;
			}
			if (castigo == 1 && tiempo < 0 && (tiempoOtro == null || tiempoOtro.getText().isBlank())) {
				return false;
			}
		}
		return true;
	}

	@Override
	public void render(DrawContext c, int mx, int my, float d) {
		c.fill(0, 0, width, height, 0xE00C0B0D);
		int col = color.rgb;
		// cabecera
		c.fill(ox, oy, ox + W, oy + 34, 0xFF131113);
		c.fill(ox, oy + 34, ox + W, oy + 35, Ui.LINEA);
		c.fill(ox, oy + 33, ox + W, oy + 35, Ui.argb(col));
		boolean hovVolver = Ui.sobre(mx, my, ox + 10, oy + 8, 26, 19);
		Ui.rrb(c, ox + 10, oy + 8, 26, 19, 9, hovVolver ? 0xFF2C282D : Ui.CARTA2, Ui.LINEA);
		Ui.txc(c, "‹", ox + 23, oy + 18, Ui.TXT, Ui.H2);
		RuletaHud.icono(c, ox + 44, oy + 6, 22, color);
		Ui.tx(c, color.encabezado, ox + 72, oy + 14, Ui.argb(col), Ui.CABECERA);
		Ui.tx(c, color.nombre, ox + 72, oy + 26, Ui.GRIS, Ui.CHICA);

		// izquierda: anuncio
		Ui.carta(c, lx(), ly(), lw(), lh());
		Ui.etiqueta(c, "TÍTULO", lx() + 16, ly() + 18);
		Ui.rrb(c, lx() + 16, ly() + 28, lw() - 32, 20, 6, 0xFF100F11, titulo.isFocused() ? Ui.argb(col) : Ui.LINEA);
		Ui.etiqueta(c, "MENSAJE", lx() + 16, ly() + 68);
		int n = mensaje.getText().length();
		Ui.txd(c, n + "/" + MAX_MENSAJE, lx() + lw() - 16, ly() + 68, n >= MAX_MENSAJE ? 0xFFE0606C : Ui.TENUE, Ui.CHICA);
		Ui.etiqueta(c, "TAMAÑO", lx() + 16, ly() + 266);
		Ui.chip(c, mx, my, lx() + 16, ly() + 274, 90, 20, "Grande", !mini, col);
		Ui.chip(c, mx, my, lx() + 112, ly() + 274, 90, 20, "Mini", mini, col);

		// derecha
		Ui.carta(c, rx(), ry(), rw(), rh());
		if (sancion) {
			derechaSancion(c, mx, my);
		} else {
			derechaPara(c, mx, my);
		}
		Ui.boton(c, mx, my, rx() + 12, ry() + rh() - 36, rw() - 24, 24, "LANZAR", col, listo());
		super.render(c, mx, my, d);
	}

	private void derechaPara(DrawContext c, int mx, int my) {
		Ui.etiqueta(c, "PARA QUIÉN", rx() + 12, ry() + 14);
		if (paraTodos) {
			Ui.rrb(c, rx() + 12, listaY(), rw() - 24, 22, 6, Ui.CARTA2, Ui.LINEA);
			Ui.tx(c, "Todos", rx() + 22, listaY() + 11, Ui.TXT, Ui.SEMI);
			Ui.candado(c, rx() + rw() - 24, listaY() + 10, Ui.GRIS);
			return;
		}
		int total = jugadores.size() + 1;
		lista(c, mx, my, total, i -> {
			if (i == 0) {
				return new String[]{"Todos", null};
			}
			return new String[]{jugadores.get(i - 1).getProfile().getName(), ""};
		}, i -> i == 0 ? para == null : jugadores.get(i - 1).getProfile().getName().equals(para));
	}

	private void derechaSancion(DrawContext c, int mx, int my) {
		Ui.etiqueta(c, "JUGADOR", rx() + 12, ry() + 14);
		lista(c, mx, my, jugadores.size(), i -> new String[]{jugadores.get(i).getProfile().getName(), ""},
			i -> jugadores.get(i).getProfile().getName().equals(objetivo));
		int y = listaY() + filasLista() * FILA + 6;
		Ui.etiqueta(c, "CASTIGO", rx() + 12, y + 8);
		int bw = (rw() - 30) / 2;
		Ui.chip(c, mx, my, rx() + 12, y + 16, bw, 20, "Expulsar", castigo == 0, color.rgb);
		Ui.chip(c, mx, my, rx() + 18 + bw, y + 16, bw, 20, "Ban", castigo == 1, color.rgb);
		int ty = tiempoY();
		boolean ban = castigo == 1;
		if (tiempoOtro != null) {
			tiempoOtro.visible = ban;
		}
		if (!ban) {
			return;
		}
		Ui.etiqueta(c, "TIEMPO", rx() + 12, ty + 2);
		int cw = (rw() - 24 - 4 * 3) / 5;
		for (int i = 0; i < 5; i++) {
			Ui.chip(c, mx, my, rx() + 12 + i * (cw + 3), ty + 8, cw, 18, TIEMPOS_TXT[i], tiempo == i, color.rgb);
		}
		boolean otro = tiempo < 0;
		Ui.rrb(c, rx() + 12, ty + 30 - 4, rw() - 24, 18, 5, 0xFF100F11, otro || tiempoOtro.isFocused() ? Ui.argb(color.rgb) : Ui.LINEA);
		Ui.tx(c, "Otro", rx() + 20, ty + 35, otro ? Ui.TXT : Ui.GRIS, Ui.MEDIO);
	}

	private interface Fila {
		String[] de(int i);
	}

	private interface Elegida {
		boolean es(int i);
	}

	private void lista(DrawContext c, int mx, int my, int total, Fila fila, Elegida elegida) {
		int filas = filasLista();
		scroll = Math.max(0, Math.min(scroll, Math.max(0, total - filas)));
		int x = rx() + 12, w = rw() - 24, y0 = listaY();
		Ui.rrb(c, x, y0, w, filas * FILA + 2, 6, 0xFF100F11, Ui.LINEA);
		for (int k = 0; k < filas && scroll + k < total; k++) {
			int i = scroll + k;
			int y = y0 + 1 + k * FILA;
			String[] f = fila.de(i);
			boolean sel = elegida.es(i);
			boolean hov = Ui.sobre(mx, my, x + 1, y, w - 2, FILA);
			if (sel) {
				c.fill(x + 2, y, x + w - 2, y + FILA, Ui.mezcla(0xFF100F11, color.rgb, 0.3F));
				c.fill(x + 2, y + 2, x + 4, y + FILA - 2, Ui.argb(color.rgb));
			} else if (hov) {
				c.fill(x + 2, y, x + w - 2, y + FILA, 0xFF221F23);
			}
			int tx = x + 10;
			if (f[1] != null) {
				PlayerListEntry e = buscar(f[0]);
				if (e != null) {
					PlayerSkinDrawer.draw(c, e.getSkinTextures(), x + 9, y + 3, 12);
				}
				tx = x + 27;
			}
			Ui.tx(c, f[0], tx, y + FILA / 2, sel ? Ui.BLANCO : Ui.TXT, sel ? Ui.SEMI : Ui.MEDIO);
		}
		if (total > filas) {
			int alto = filas * FILA;
			int barra = Math.max(10, alto * filas / total);
			int pos = (alto - barra) * scroll / Math.max(1, total - filas);
			c.fill(x + w - 4, y0 + 1 + pos, x + w - 2, y0 + 1 + pos + barra, 0xFF4A4548);
		}
	}

	private PlayerListEntry buscar(String nombre) {
		for (PlayerListEntry e : jugadores) {
			if (e.getProfile().getName().equals(nombre)) {
				return e;
			}
		}
		return null;
	}

	private int filaEn(double mx, double my) {
		int x = rx() + 12, w = rw() - 24, y0 = listaY();
		if (!Ui.sobre(mx, my, x, y0 + 1, w, filasLista() * FILA)) {
			return -1;
		}
		return scroll + (int) ((my - y0 - 1) / FILA);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double h, double v) {
		if (Ui.sobre(mx, my, rx(), listaY(), rw(), filasLista() * FILA + 2)) {
			scroll -= (int) Math.signum(v);
			return true;
		}
		return super.mouseScrolled(mx, my, h, v);
	}

	@Override
	public boolean mouseClicked(double mx, double my, int b) {
		if (b == 0) {
			if (Ui.sobre(mx, my, ox + 10, oy + 8, 26, 19)) {
				close();
				return true;
			}
			if (Ui.sobre(mx, my, lx() + 16, ly() + 274, 90, 20)) {
				mini = false;
				return true;
			}
			if (Ui.sobre(mx, my, lx() + 112, ly() + 274, 90, 20)) {
				mini = true;
				return true;
			}
			int f = filaEn(mx, my);
			if (f >= 0) {
				if (sancion) {
					if (f < jugadores.size()) {
						objetivo = jugadores.get(f).getProfile().getName();
					}
				} else if (!paraTodos) {
					if (f == 0) {
						para = null;
					} else if (f - 1 < jugadores.size()) {
						para = jugadores.get(f - 1).getProfile().getName();
					}
				}
				return true;
			}
			if (sancion) {
				int y = listaY() + filasLista() * FILA + 6;
				int bw = (rw() - 30) / 2;
				if (Ui.sobre(mx, my, rx() + 12, y + 16, bw, 20)) {
					castigo = 0;
					return true;
				}
				if (Ui.sobre(mx, my, rx() + 18 + bw, y + 16, bw, 20)) {
					castigo = 1;
					return true;
				}
				if (castigo == 1) {
					int ty = tiempoY();
					int cw = (rw() - 24 - 4 * 3) / 5;
					for (int i = 0; i < 5; i++) {
						if (Ui.sobre(mx, my, rx() + 12 + i * (cw + 3), ty + 8, cw, 18)) {
							tiempo = i;
							tiempoOtro.setText("");
							tiempo = i;
							return true;
						}
					}
				}
			}
			if (Ui.sobre(mx, my, rx() + 12, ry() + rh() - 36, rw() - 24, 24)) {
				lanzar();
				return true;
			}
		}
		return super.mouseClicked(mx, my, b);
	}

	@Override
	public boolean keyPressed(int key, int scan, int mods) {
		if ((key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) && (mods & GLFW.GLFW_MOD_CONTROL) != 0) {
			lanzar();
			return true;
		}
		return super.keyPressed(key, scan, mods);
	}

	private void lanzar() {
		if (!listo()) {
			return;
		}
		String t = "";
		if (castigo == 1) {
			t = tiempo >= 0 ? TIEMPOS[tiempo] : tiempoOtro.getText().trim();
		}
		ClientPlayNetworking.send(new LanzarC2S(color.ordinal(), titulo.getText(), mensaje.getText(), paraTodos || para == null ? "" : para,
			mini, castigo, sancion ? objetivo : "", t, "{}"));
		TITULOS[color.ordinal()] = "";
		MENSAJES[color.ordinal()] = "";
		enviado = true;
		if (client != null) {
			client.setScreen(null);
		}
	}
}
