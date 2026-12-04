package fabisafio.cliente.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Base de las pantallas de edición del panel: zonas de clic, números editables y avisos. */
public abstract class PantallaEditor extends Screen {
	protected static final int ROJO = 0xFFE5484D;
	protected static final int VERDE = 0xFF46C37B;
	protected final Screen padre;
	protected final int ancho;
	protected final int alto;
	protected int ox;
	protected int oy;
	protected double scroll;
	protected int scrollMax;
	/** Ventana de la lista que se desplaza (la rueda solo la mueve si el ratón está encima). */
	protected int vx;
	protected int vy;
	protected int vw;
	protected int vh;
	protected String aviso = "";
	protected long avisoHasta;
	private final List<Zona> zonas = new ArrayList<>();
	private Object editClave;
	private final StringBuilder buf = new StringBuilder();
	private IntConsumer editAplicar;
	private int editMin;
	private int editMax;

	private record Zona(int x, int y, int w, int h, boolean enLista, Runnable accion) {
	}

	protected PantallaEditor(String titulo, Screen padre, int ancho, int alto) {
		super(Text.literal(titulo));
		this.padre = padre;
		this.ancho = ancho;
		this.alto = alto;
	}

	@Override
	protected void init() {
		Ui.ajustarEscala(this, ancho, alto);
		ox = (width - ancho) / 2;
		oy = (height - alto) / 2;
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void removed() {
		Ui.restaurarEscala();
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

	protected abstract void dibujar(DrawContext c, int mx, int my, float d);

	@Override
	public void render(DrawContext c, int mx, int my, float d) {
		zonas.clear();
		c.fill(0, 0, width, height, 0xE00C0B0D);
		Ui.rrb(c, ox, oy, ancho, alto, 12, Ui.FONDO, Ui.LINEA);
		dibujar(c, mx, my, d);
		super.render(c, mx, my, d);
	}

	protected void avisar(String s) {
		aviso = s;
		avisoHasta = System.currentTimeMillis() + 3500L;
	}

	protected void zona(int x, int y, int w, int h, Runnable accion) {
		zonas.add(new Zona(x, y, w, h, false, accion));
	}

	/** Una zona dentro de la lista que se desplaza: solo cuenta si queda dentro de la ventana. */
	protected void zonaLista(int x, int y, int w, int h, Runnable accion) {
		zonas.add(new Zona(x, y, w, h, true, accion));
	}

	/** Cabecera común: título, subtítulo y línea. */
	protected void cabecera(DrawContext c, String titulo, String sub) {
		c.fill(ox + 1, oy + 1, ox + ancho - 1, oy + 34, 0xFF131113);
		c.fill(ox + 1, oy + 34, ox + ancho - 1, oy + 35, Ui.LINEA);
		Ui.tx(c, titulo, ox + 16, oy + 14, Ui.ORO, Ui.CABECERA);
		Ui.tx(c, sub, ox + 16, oy + 27, Ui.GRIS, Ui.CHICA);
	}

	/** Botón de contorno; devuelve si el ratón está encima. */
	protected boolean boton(DrawContext c, int mx, int my, int x, int y, int w, int h, String s, boolean enLista, Runnable accion) {
		boolean hov = Ui.sobre(mx, my, x, y, w, h) && (!enLista || Ui.sobre(mx, my, vx, vy, vw, vh));
		Ui.rrb(c, x, y, w, h, 6, hov ? 0xFF2C282D : Ui.CARTA2, Ui.LINEA);
		Ui.txc(c, s, x + w / 2, y + h / 2, Ui.TXT, Ui.SEMI);
		if (enLista) {
			zonaLista(x, y, w, h, accion);
		} else {
			zona(x, y, w, h, accion);
		}
		return hov;
	}

	/** Botón de acción principal, relleno de color. */
	protected void principal(DrawContext c, int mx, int my, int x, int y, int w, int h, String s, int rgb, boolean activo, Runnable accion) {
		Ui.boton(c, mx, my, x, y, w, h, s, rgb, activo);
		if (activo) {
			zona(x, y, w, h, accion);
		}
	}

	protected void chip(DrawContext c, int mx, int my, int x, int y, int w, int h, String s, boolean on, int rgb, boolean enLista, Runnable accion) {
		Ui.chip(c, mx, my, x, y, w, h, s, on, rgb);
		if (enLista) {
			zonaLista(x, y, w, h, accion);
		} else {
			zona(x, y, w, h, accion);
		}
	}

	/** Casilla con un número que se edita al hacer clic. */
	protected void numero(DrawContext c, int mx, int my, int x, int y, int w, int h, Object clave, int valor, int min, int max, boolean enLista,
		IntConsumer aplicar) {
		boolean ed = clave.equals(editClave);
		boolean hov = Ui.sobre(mx, my, x, y, w, h) && (!enLista || Ui.sobre(mx, my, vx, vy, vw, vh));
		Ui.rrb(c, x, y, w, h, 5, Ui.CARTA, ed ? Ui.ORO : (hov ? Ui.GRIS : Ui.LINEA));
		String s = ed ? buf + ((System.currentTimeMillis() / 400) % 2 == 0 ? "_" : " ") : String.valueOf(valor);
		Ui.txc(c, s, x + w / 2, y + h / 2, ed ? Ui.BLANCO : Ui.TXT, Ui.SEMI);
		Runnable accion = () -> {
			editClave = clave;
			buf.setLength(0);
			editAplicar = aplicar;
			editMin = min;
			editMax = max;
		};
		if (enLista) {
			zonaLista(x, y, w, h, accion);
		} else {
			zona(x, y, w, h, accion);
		}
	}

	private void confirmarEdicion() {
		if (editClave != null && editAplicar != null && buf.length() > 0) {
			try {
				long v = Long.parseLong(buf.toString());
				editAplicar.accept((int) Math.max(editMin, Math.min(editMax, v)));
			} catch (NumberFormatException ignorada) {
				// no se aplica nada
			}
		}
		editClave = null;
		editAplicar = null;
		buf.setLength(0);
	}

	protected boolean editando() {
		return editClave != null;
	}

	/** Dibuja una lista con desplazamiento: recorta a la ventana y calcula el tope. */
	protected void abrirLista(DrawContext c, int x, int y, int w, int h, int altoContenido) {
		vx = x;
		vy = y;
		vw = w;
		vh = h;
		scrollMax = Math.max(0, altoContenido - h);
		scroll = Math.max(0, Math.min(scrollMax, scroll));
		c.enableScissor(x, y, x + w, y + h);
	}

	protected void cerrarLista(DrawContext c) {
		c.disableScissor();
		if (scrollMax > 0) {
			int barra = Math.max(18, (int) ((long) vh * vh / (vh + scrollMax)));
			int by = vy + (int) ((vh - barra) * (scroll / scrollMax));
			Ui.rr(c, vx + vw + 4, vy, 3, vh, 1, 0xFF262326);
			Ui.rr(c, vx + vw + 4, by, 3, barra, 1, Ui.GRIS);
		}
	}

	protected void pieAviso(DrawContext c, int x, int cy) {
		if (System.currentTimeMillis() < avisoHasta) {
			Ui.tx(c, aviso, x, cy, Ui.ORO, Ui.MEDIO);
		}
	}

	@Override
	public boolean mouseClicked(double mx, double my, int b) {
		if (b == 0) {
			boolean estabaEditando = editando();
			if (estabaEditando) {
				confirmarEdicion();
			}
			for (int i = zonas.size() - 1; i >= 0; i--) {
				Zona z = zonas.get(i);
				if (Ui.sobre(mx, my, z.x, z.y, z.w, z.h) && (!z.enLista || Ui.sobre(mx, my, vx, vy, vw, vh))) {
					z.accion.run();
					return true;
				}
			}
		}
		return super.mouseClicked(mx, my, b);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double h, double v) {
		if (scrollMax > 0 && Ui.sobre(mx, my, vx, vy, vw + 8, vh)) {
			scroll = Math.max(0, Math.min(scrollMax, scroll - v * 24.0));
			return true;
		}
		return super.mouseScrolled(mx, my, h, v);
	}

	@Override
	public boolean charTyped(char ch, int mods) {
		if (editando()) {
			if (ch >= '0' && ch <= '9' && buf.length() < 7) {
				buf.append(ch);
			}
			return true;
		}
		return super.charTyped(ch, mods);
	}

	@Override
	public boolean keyPressed(int key, int scan, int mods) {
		if (editando()) {
			if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_TAB) {
				confirmarEdicion();
			} else if (key == GLFW.GLFW_KEY_ESCAPE) {
				editClave = null;
				editAplicar = null;
				buf.setLength(0);
			} else if (key == GLFW.GLFW_KEY_BACKSPACE && buf.length() > 0) {
				buf.setLength(buf.length() - 1);
			}
			return true;
		}
		return super.keyPressed(key, scan, mods);
	}
}
