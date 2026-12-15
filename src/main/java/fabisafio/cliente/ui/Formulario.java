package fabisafio.cliente.ui;

import fabisafio.mobs.MobsNuevos;
import net.minecraft.util.Identifier;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import fabisafio.Color;
import fabisafio.cambios.Catalogo;
import fabisafio.cliente.ClienteDatos;
import fabisafio.cliente.ruleta.RuletaHud;
import fabisafio.red.LanzarC2S;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.EditBoxWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Formulario de un color, igual a los diseños: anuncio a la izquierda, tarjetas a la derecha y LANZAR abajo. */
public class Formulario extends Screen {
	private static final int W = Selector.W, H = Selector.H;
	private static final int MAX_TITULO = 48, MAX_MENSAJE = 1000;
	private static final String[] TIEMPOS = {"15m", "30m", "1h", "6h", "1d"};
	private static final String[] TIEMPOS_TXT = {"15 m", "30 m", "1 h", "6 h", "1 día"};
	private static final String[] MATERIALES = {"cuero", "cota", "hierro", "oro", "diamante", "netherita"};
	private static final String[] MATERIALES_TXT = {"Cuero", "Cota", "Hierro", "Oro", "Diamante", "Netherita"};
	private static final int[] MATERIALES_W = {34, 30, 36, 28, 50, 52};
	private static final String[] TIPOS_TXT = {"Presentar objeto", "Armadura completa", "Logro"};
	private static final String[] TIPOS = {"objeto", "armadura", "logro"};
	private static final int MAX_PREMIOS = 4;

	/** Un número con − y +. */
	static final class Num {
		int v;
		final int min, max;

		Num(int v, int min, int max) {
			this.v = v;
			this.min = min;
			this.max = max;
		}

		void sumar(int d) {
			v = Math.max(min, Math.min(max, v + d));
		}
	}

	static final class Premio {
		Item item;
		final Num n;

		Premio(Item item, int n) {
			this.item = item;
			this.n = new Num(n, 1, 64 * 36);
		}
	}

	/** Lo que se va llenando; se guarda por color mientras el juego esté abierto. */
	static final class Estado {
		String titulo = "";
		String mensaje = "";
		String para;
		boolean mini;
		// morado
		String objetivo;
		int castigo = 1;
		int tiempo = 2;
		String tiempoOtro = "";
		// rosa
		boolean conMensaje = true, conBaile = true, conMision = true;
		Item entregar = Items.DIAMOND;
		final Num entregarN = new Num(16, 1, 99999);
		Item premioMini = Items.TOTEM_OF_UNDYING;
		final Num premioMiniN = new Num(1, 1, 64 * 36);
		// cian
		int tipo = 1;
		int material = 4;
		Item objeto = Items.DIAMOND;
		final Num objetoN = new Num(16, 1, 99999);
		String logro;
		final List<Premio> premios = new ArrayList<>(List.of(new Premio(Items.GOLDEN_APPLE, 3), new Premio(Items.DIAMOND, 16)));
		// naranja
		int pestana;
		final Set<String> elegidos = new LinkedHashSet<>();
		final Num corazones = new Num(2, 1, 100);
		// rojo
		boolean conAnimacion = true, conCielo = true;
		/** Cinemática elegida (-1 = al azar). */
		int cine = -1;
		String contador = "05:00";
		String autoTexto = "";
		/** Amarillo: cuál de las frases ya escritas se usa. */
		int frase;
		/** Bloque maldito y palabra prohibida. */
		Item bloque = Items.OAK_LOG;
		String palabra = "Peñis";
		// verde y azul: contador y marca de destino
		String contadorAviso = "";
		String marcaNombre = "", marcaX = "", marcaY = "", marcaZ = "";
	}

	private static final Estado[] ESTADOS = new Estado[8];

	private record Zona(int x, int y, int w, int h, Runnable accion) {
	}

	private record Opcion(String id, Text nombre, ItemStack icono, PlayerListEntry cabeza) {
	}

	private final Color color;
	private final boolean paraTodos;
	private final Estado e;
	private int ox, oy;
	private TextFieldWidget titulo;
	private EditBoxWidget mensaje;
	private TextFieldWidget tiempoOtro;
	private TextFieldWidget contador;
	private TextFieldWidget contadorAviso, marcaNombre, marcaX, marcaY, marcaZ;
	private TextFieldWidget buscar;
	private final List<Zona> zonas = new ArrayList<>();
	private final List<Zona> zonasPopup = new ArrayList<>();
	private List<PlayerListEntry> jugadores = new ArrayList<>();

	// desplegable abierto
	private String popup;
	private int popX, popY, popW;
	private boolean popBuscar;
	private List<Opcion> todas = List.of();
	private List<Opcion> filtradas = List.of();
	private Consumer<String> alElegir;
	private int popScroll;
	private int popFilas;

	// número que se está escribiendo
	private Num editando;
	private String buffer = "";

	public Formulario(Color color) {
		super(Text.literal(color.nombre));
		this.color = color;
		this.paraTodos = color == Color.ROSA || color == Color.CIAN || color == Color.NARANJA || color == Color.AMARILLO || color == Color.MORADO;
		if (ESTADOS[color.ordinal()] == null) {
			ESTADOS[color.ordinal()] = new Estado();
		}
		this.e = ESTADOS[color.ordinal()];
	}

	private static final class Caja extends EditBoxWidget {
		Caja(net.minecraft.client.font.TextRenderer tr, int x, int y, int w, int h) {
			super(tr, x, y, w, h, Text.empty(), Text.empty());
		}

		@Override
		protected void drawBox(DrawContext c) {
		}
	}

	@Override
	protected void init() {
		Ui.ajustarEscala(this, W, H);
		ox = (width - W) / 2;
		oy = (height - H) / 2;
		jugadores = new ArrayList<>();
		if (client != null && client.getNetworkHandler() != null) {
			jugadores.addAll(client.getNetworkHandler().getPlayerList());
			jugadores.sort(Comparator.comparing(p -> p.getProfile().getName().toLowerCase(Locale.ROOT)));
		}
		guardarCampos();

		titulo = new TextFieldWidget(textRenderer, ox + 32, oy + 86, 216, 12, Text.empty());
		titulo.setMaxLength(MAX_TITULO);
		titulo.setDrawsBackground(false);
		// el encabezado del anuncio es siempre el de la ruleta: se ve pero no se edita
		titulo.setText(color.encabezado);
		titulo.setEditable(false);
		titulo.setFocusUnlocked(false);
		titulo.setUneditableColor(Ui.GRIS);
		addDrawableChild(titulo);

		mensaje = new Caja(textRenderer, ox + 28, oy + 108, 222, 212);
		mensaje.setMaxLength(MAX_MENSAJE);
		mensaje.setText(e.mensaje);
		mensaje.setChangeListener(s -> e.mensaje = s);
		addDrawableChild(mensaje);

		if (color == Color.MORADO) {
			tiempoOtro = new TextFieldWidget(textRenderer, ox + 588, oy + 182, 26, 10, Text.empty());
			tiempoOtro.setMaxLength(8);
			tiempoOtro.setDrawsBackground(false);
			tiempoOtro.setText(e.tiempoOtro);
			tiempoOtro.setChangedListener(s -> {
				e.tiempoOtro = s;
				if (!s.isBlank()) {
					e.tiempo = -1;
				} else if (e.tiempo < 0) {
					e.tiempo = 2;
				}
			});
			addDrawableChild(tiempoOtro);
		}

		if (color == Color.ROJO) {
			contador = new TextFieldWidget(textRenderer, ox + 341, oy + 334, 36, 10, Text.empty());
			contador.setMaxLength(8);
			contador.setDrawsBackground(false);
			contador.setTextPredicate(t -> t.matches("[0-9:]*"));
			contador.setEditableColor(Ui.ORO);
			contador.setPlaceholder(Text.literal("--:--").withColor(Ui.TENUE));
			contador.setText(e.contador);
			contador.setChangedListener(t -> e.contador = t);
			addDrawableChild(contador);
			palabraCampo = new TextFieldWidget(textRenderer, ox + 364, oy, 184, 10, Text.empty());
			palabraCampo.setMaxLength(32);
			palabraCampo.setDrawsBackground(false);
			palabraCampo.setPlaceholder(Text.literal("palabra").withColor(Ui.TENUE));
			palabraCampo.setText(e.palabra);
			palabraCampo.setChangedListener(t -> {
				e.palabra = t;
				refrescarAuto();
			});
			palabraCampo.visible = false;
			addDrawableChild(palabraCampo);
		}

		if (color == Color.VERDE || color == Color.AZUL) {
			// tarjetas de contador (y = oy + 119) y marca (y = oy + 182), ver tarjetaContadorAviso y tarjetaMarca
			contadorAviso = campoTexto(ox + 294, oy + 149, 64, 8, "[0-9:]*", "--:--", e.contadorAviso, t -> e.contadorAviso = t);
			contadorAviso.setEditableColor(Ui.ORO);
			marcaNombre = campoTexto(ox + 294, oy + 212, 184, 32, null, "Nombre", e.marcaNombre, t -> e.marcaNombre = t);
			marcaX = campoTexto(ox + 306, oy + 240, 62, 9, "-?[0-9]*", "X", e.marcaX, t -> e.marcaX = t);
			marcaY = campoTexto(ox + 412, oy + 240, 62, 9, "-?[0-9]*", "Y", e.marcaY, t -> e.marcaY = t);
			marcaZ = campoTexto(ox + 518, oy + 240, 62, 9, "-?[0-9]*", "Z", e.marcaZ, t -> e.marcaZ = t);
		}

		buscar = new TextFieldWidget(textRenderer, 0, 0, 100, 12, Text.empty());
		buscar.setDrawsBackground(false);
		buscar.setMaxLength(40);
		buscar.setChangedListener(s -> filtrar());
		buscar.visible = false;
		addSelectableChild(buscar);
		popup = null;
		setInitialFocus(mensaje);
	}

	private TextFieldWidget campoTexto(int x, int y, int w, int max, String patron, String vacio, String valor,
		java.util.function.Consumer<String> alCambiar) {
		TextFieldWidget t = new TextFieldWidget(textRenderer, x, y, w, 10, Text.empty());
		t.setMaxLength(max);
		t.setDrawsBackground(false);
		if (patron != null) {
			t.setTextPredicate(s -> s.matches(patron));
		}
		t.setPlaceholder(Text.literal(vacio).withColor(Ui.TENUE));
		t.setText(valor);
		t.setChangedListener(alCambiar);
		addDrawableChild(t);
		return t;
	}

	private void guardarCampos() {
		e.titulo = "";
		if (mensaje != null) {
			e.mensaje = mensaje.getText();
		}
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void removed() {
		guardarCampos();
		Ui.restaurarEscala();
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

	private void zona(int x, int y, int w, int h, Runnable r) {
		zonas.add(new Zona(x, y, w, h, r));
	}

	/** Lo que se pueda pinchar de la columna desplazada solo cuenta en la parte que se ve. */
	private void recortarZonas(int desde, int arriba, int abajo) {
		for (int i = zonas.size() - 1; i >= desde; i--) {
			Zona z = zonas.get(i);
			int y1 = Math.max(z.y, arriba), y2 = Math.min(z.y + z.h, abajo);
			if (y2 <= y1) {
				zonas.remove(i);
			} else if (y1 != z.y || y2 != z.y + z.h) {
				zonas.set(i, new Zona(z.x, y1, z.w, y2 - y1, z.accion));
			}
		}
	}

	private static final int ROJO_ARRIBA = 56, ROJO_ABAJO = 318, BARRA_X = 629;
	private int scrollRojo, altoRojo;
	private boolean arrastrandoBarra;

	private int[] pulgar() {
		int visible = ROJO_ABAJO - ROJO_ARRIBA;
		if (altoRojo <= visible) {
			return null;
		}
		int alto = Math.max(24, visible * visible / altoRojo);
		int y = oy + ROJO_ARRIBA + (visible - alto) * scrollRojo / Math.max(1, altoRojo - visible);
		return new int[] {y, alto};
	}

	private void barraRojo(DrawContext c, int mx, int my) {
		int[] p = pulgar();
		if (p == null) {
			return;
		}
		Ui.rr(c, ox + BARRA_X, oy + ROJO_ARRIBA, 4, ROJO_ABAJO - ROJO_ARRIBA, 2, 0xFF1C1A1E);
		boolean hov = arrastrandoBarra || Ui.sobre(mx, my, ox + BARRA_X - 3, p[0], 10, p[1]);
		Ui.rr(c, ox + BARRA_X, p[0], 4, p[1], 2, hov ? Ui.argb(color.rgb) : 0xFF5A5558);
	}

	/** Mover la barra a la altura del ratón. */
	private void moverBarra(double my) {
		int[] p = pulgar();
		if (p == null) {
			return;
		}
		int visible = ROJO_ABAJO - ROJO_ARRIBA;
		double k = (my - (oy + ROJO_ARRIBA) - p[1] / 2.0) / Math.max(1, visible - p[1]);
		scrollRojo = (int) Math.round(Math.max(0.0, Math.min(1.0, k)) * (altoRojo - visible));
	}

	// ================= dibujo =================

	@Override
	public void render(DrawContext c, int mx, int my, float d) {
		zonas.clear();
		zonasPopup.clear();
		int col = color.rgb;
		c.fill(0, 0, width, height, 0xF00E0D0F);
		// brillo bajo el botón
		for (int i = 0; i < 10; i++) {
			int r = 70 - i * 6;
			Ui.rr(c, ox + 511 - r, oy + 338 - r / 2, r * 2, r, r / 2, (Math.max(0, 6 - i / 2) << 24) | col);
		}
		cabecera(c, mx, my);
		izquierda(c, mx, my);
		int y = oy + 56;
		switch (color) {
			case MORADO -> {
				y = tarjetaJugador(c, mx, my, y);
				tarjetaCastigo(c, mx, my, y);
			}
			case ROSA -> {
				y = tarjetaPara(c, mx, my, y);
				y = tarjetaQueSale(c, mx, my, y);
				if (e.conMision) {
					tarjetaMini(c, mx, my, y);
				}
			}
			case CIAN -> {
				y = tarjetaPara(c, mx, my, y);
				y = tarjetaMision(c, mx, my, y);
				tarjetaPremios(c, mx, my, y);
			}
			case NARANJA -> {
				y = tarjetaPara(c, mx, my, y);
				tarjetaCambios(c, mx, my, y);
			}
			case AMARILLO -> {
				y = tarjetaPara(c, mx, my, y);
				tarjetaMobs(c, mx, my, y);
			}
			case ROJO -> {
				// la columna de la derecha se desplaza con la ruedita para que el botón LANZAR no tape nada
				int desde = zonas.size();
				c.enableScissor(ox + 270, ROJO_ARRIBA + oy, ox + W, ROJO_ABAJO + oy);
				int y0 = y - scrollRojo;
				y = tarjetaPara(c, mx, my, y0);
				y = tarjetaQueSaleRojo(c, mx, my, y);
				y = tarjetaMomentos(c, mx, my, y);
				if (palabraCampo != null) {
					palabraCampo.visible = false;
				}
				y = tarjetaMaldiciones(c, mx, my, y);
				c.disableScissor();
				altoRojo = y - 9 - y0;
				int visible = ROJO_ABAJO - ROJO_ARRIBA;
				scrollRojo = Math.max(0, Math.min(scrollRojo, Math.max(0, altoRojo - visible)));
				recortarZonas(desde, oy + ROJO_ARRIBA, oy + ROJO_ABAJO);
				barraRojo(c, mx, my);
				pieContador(c, mx, my);
			}
			case VERDE, AZUL -> {
				y = tarjetaPara(c, mx, my, y);
				y = tarjetaContadorAviso(c, mx, my, y);
				tarjetaMarca(c, mx, my, y);
			}
			default -> tarjetaPara(c, mx, my, y);
		}
		boolean ok = listo();
		Ui.rr(c, ox + 396, oy + 326, 230, 24, 10, ok ? Ui.argb(col) : 0xFF3A3638);
		if (ok && Ui.sobre(mx, my, ox + 396, oy + 326, 230, 24)) {
			Ui.rr(c, ox + 396, oy + 326, 230, 24, 10, 0x22FFFFFF);
		}
		Ui.txc(c, "LANZAR " + color.nombre.toUpperCase(Locale.ROOT), ox + 511, oy + 338, ok ? Ui.sobreColor(col) : Ui.GRIS, Ui.H2);
		zona(ox + 396, oy + 326, 230, 24, this::lanzar);

		if (tiempoOtro != null) {
			tiempoOtro.visible = e.castigo == 1;
		}
		super.render(c, mx, my, d);
		if (popup != null) {
			dibujarPopup(c, mx, my);
		}
	}

	private void cabecera(DrawContext c, int mx, int my) {
		int col = color.rgb;
		int bandas = 40;
		for (int i = 0; i < bandas; i++) {
			int x0 = ox + W * i / bandas, x1 = ox + W * (i + 1) / bandas;
			float k = (float) i / (bandas - 1);
			int fondo = Ui.mezcla(Ui.mezcla(0xFF0E0D0F, col, 0.42F), 0xFF141215, (float) Math.pow(k, 0.8));
			c.fill(x0, oy, x1, oy + 46, fondo);
		}
		RuletaHud.icono(c, ox + 15, oy + 10, 26, color);
		Ui.tx(c, color.nombre.toUpperCase(Locale.ROOT), ox + 50, oy + 17, Ui.BLANCO, Ui.CABECERA);
		Ui.tx(c, "Ruleta " + color.id, ox + 50, oy + 31, Ui.mezcla(0xFFFFFFFF, col, 0.25F), Ui.CHICA);
		boolean hov = Ui.sobre(mx, my, ox + 599, oy + 11, 27, 24);
		Ui.rrb(c, ox + 599, oy + 11, 27, 24, 7, hov ? 0xFF1C1A1E : 0xFF050506, Ui.mezcla(0xFF050506, col, 0.6F));
		// flecha ←
		int ax = ox + 612, ay = oy + 23;
		c.fill(ax - 4, ay, ax + 5, ay + 1, Ui.BLANCO);
		for (int i = 0; i < 4; i++) {
			c.fill(ax - 4 + i, ay - i, ax - 3 + i, ay - i + 1, Ui.BLANCO);
			c.fill(ax - 4 + i, ay + i, ax - 3 + i, ay + i + 1, Ui.BLANCO);
		}
		zona(ox + 599, oy + 11, 27, 24, this::close);
	}

	private void izquierda(DrawContext c, int mx, int my) {
		int x = ox + 14, y = oy + 56;
		Ui.rrb(c, x, y, 250, 290, 12, Ui.CARTA, Ui.LINEA);
		Ui.etiqueta(c, "ANUNCIO", x + 12, y + 13);
		if (color == Color.AMARILLO && !e.elegidos.isEmpty()) {
			int bx = x + 158, bw = 80;
			boolean hov = Ui.sobre(mx, my, bx, y + 5, bw, 16);
			Ui.rrb(c, bx, y + 5, bw, 16, 6, hov ? 0xFF2C282D : Ui.CARTA2, Ui.LINEA);
			Ui.txc(c, "Otra frase", bx + bw / 2, y + 13, hov ? Ui.BLANCO : Ui.GRIS, Ui.CHICA);
			zona(bx, y + 5, bw, 16, () -> {
				e.frase++;
				refrescarAviso(true);
			});
		}
		Ui.rrb(c, x + 12, y + 24, 226, 20, 7, 0xFF0E0D0F, Ui.LINEA);
		Ui.candado(c, x + 227, y + 36, Ui.TENUE);
		Ui.rrb(c, x + 12, y + 50, 226, 226, 7, 0xFF0E0D0F, mensaje != null && mensaje.isFocused() ? Ui.argb(color.rgb) : Ui.LINEA);
		String n = e.mensaje.length() + " / " + MAX_MENSAJE;
		Ui.txd(c, n, x + 232, y + 269, e.mensaje.length() >= MAX_MENSAJE ? 0xFFE0606C : Ui.TENUE, Ui.CHICA);
		zona(x + 12, y + 50, 226, 226, () -> enfocar(mensaje));
	}

	private void enfocar(net.minecraft.client.gui.Element w) {
		setFocused(w);
	}

	private int carta(DrawContext c, int y, int h) {
		Ui.rrb(c, ox + 274, y, 352, h, 12, Ui.CARTA, Ui.LINEA);
		return y + h + 9;
	}

	private int tarjetaPara(DrawContext c, int mx, int my, int y) {
		int fin = carta(c, y, 54);
		int x = ox + 286;
		Ui.etiqueta(c, "PARA QUIÉN", x, y + 13);
		if (paraTodos) {
			campo(c, mx, my, x, y + 24, 160, 20, false);
			Ui.tx(c, "Todos los jugadores", x + 8, y + 34, Ui.GRIS, Ui.MEDIO);
			Ui.candado(c, x + 149, y + 34, Ui.GRIS);
		} else {
			campo(c, mx, my, x, y + 24, 160, 20, true);
			if (e.para == null) {
				Ui.tx(c, "Todos los jugadores", x + 8, y + 34, Ui.TXT, Ui.MEDIO);
			} else {
				cabeza(c, e.para, x + 6, y + 28, 12);
				Ui.tx(c, e.para, x + 22, y + 34, Ui.TXT, Ui.MEDIO);
			}
			flechita(c, x + 150, y + 34);
			zona(x, y + 24, 160, 20, () -> abrirJugadores("para", x, y + 46, 160, true, s -> e.para = s.isEmpty() ? null : s));
		}
		if (color != Color.MORADO) {
			Ui.etiqueta(c, "TAMAÑO", ox + 460, y + 13);
			segmentado(c, mx, my, ox + 460, y + 24, 154, 20, new String[]{"Mini", "Normal"}, e.mini ? 0 : 1, i -> e.mini = i == 0);
		}
		return fin;
	}

	private static final int NARANJA_SEL = 0xFF442408, NARANJA_OSC = 0xFF2E1200, ACTIVO_FONDO = 0xFF161416, ACTIVO_BORDE = 0xFF2A2729;

	private void tarjetaCambios(DrawContext c, int mx, int my, int y) {
		int x2 = ox + 274, w2 = 352;
		carta(c, y, 200);
		int col = Ui.argb(color.rgb);
		Ui.etiqueta(c, "ACTIVAR CAMBIOS", x2 + 12, y + 13);
		e.elegidos.removeIf(ClienteDatos.activos::contains);
		if (!e.elegidos.isEmpty()) {
			int n = e.elegidos.size();
			Ui.txd(c, n + (n == 1 ? " elegido" : " elegidos"), x2 + w2 - 12, y + 13, col, Ui.CHICA);
		}
		// pestañas
		Ui.rrb(c, x2 + 12, y + 20, w2 - 24, 20, 7, Ui.CARTA2, Ui.LINEA);
		int tw = (w2 - 28) / 4;
		for (int i = 0; i < Catalogo.PESTANAS.length; i++) {
			int tx = x2 + 14 + i * tw;
			boolean on = e.pestana == i;
			if (on) {
				Ui.rr(c, tx, y + 22, tw, 16, 5, col);
			} else if (Ui.sobre(mx, my, tx, y + 22, tw, 16)) {
				Ui.rr(c, tx, y + 22, tw, 16, 5, 0xFF2A272C);
			}
			String t = Catalogo.PESTANAS[i];
			Ui.txc(c, t, tx + tw / 2 - 6, y + 30, on ? NARANJA_OSC : Ui.GRIS, on ? Ui.SEMI : Ui.MEDIO);
			Ui.tx(c, String.valueOf(Catalogo.cuantos(i)), tx + tw / 2 + 4 + Math.round(t.length() * 2.6F), y + 30, on ? NARANJA_OSC : Ui.TENUE, Ui.CHICA);
			int k = i;
			zona(tx, y + 22, tw, 16, () -> e.pestana = k);
		}
		// casillas
		int cw = (w2 - 24 - 6) / 2;
		int i = 0;
		for (Catalogo.Cambio cam : Catalogo.LISTA) {
			if (cam.pestana() != e.pestana) {
				continue;
			}
			int cx = x2 + 12 + (i % 2) * (cw + 6), cy = y + 48 + (i / 2) * 21;
			i++;
			boolean activo = ClienteDatos.activos.contains(cam.id());
			boolean elegido = e.elegidos.contains(cam.id());
			boolean hov = !activo && Ui.sobre(mx, my, cx, cy, cw, 18);
			int fondo = elegido ? NARANJA_SEL : activo ? ACTIVO_FONDO : hov ? 0xFF2A272C : Ui.CARTA2;
			Ui.rrb(c, cx, cy, cw, 18, 5, fondo, elegido ? col : activo ? ACTIVO_BORDE : Ui.LINEA);
			int bx = cx + 5, by = cy + 4;
			if (activo) {
				Ui.rr(c, bx, by, 10, 10, 3, 0xFF2E6B3A);
				palomita(c, bx, by, 0xFFA8E6B4);
			} else if (elegido) {
				Ui.rr(c, bx, by, 10, 10, 3, col);
				palomita(c, bx, by, NARANJA_OSC);
			} else {
				Ui.rrb(c, bx, by, 10, 10, 3, fondo, 0xFF5A5558);
			}
			Ui.tx(c, cam.nombre(), cx + 20, cy + 9, elegido ? Ui.BLANCO : activo ? Ui.TENUE : Ui.TXT, elegido ? Ui.SEMI : Ui.MEDIO);
			if (!activo) {
				String id = cam.id();
				zona(cx, cy, cw, 18, () -> alternarAviso(id));
			}
		}
		// probabilidad de los corazones, solo si ese cambio está elegido
		if (e.elegidos.contains("corazones-mobs") && Catalogo.de("corazones-mobs").pestana() == e.pestana) {
			int py = y + 48 + ((i + 1) / 2) * 21 + 4;
			Ui.tx(c, "Probabilidad de corazón (%)", x2 + 12, py + 9, Ui.GRIS, Ui.MEDIO);
			numero(c, mx, my, x2 + w2 - 12 - 96, py, 18, e.corazones, false);
		}
	}

	private static final int AMARILLO_SEL = 0xFF3E3606, AMARILLO_OSC = 0xFF2B2500;

	/** Amarillo: mobs nuevos de los mods Fabisafio (una pestaña por mod). Los encendidos salen con ✓ verde. */
	private void tarjetaMobs(DrawContext c, int mx, int my, int y) {
		int x2 = ox + 274, w2 = 352;
		List<MobsNuevos.Grupo> grupos = ClienteDatos.gruposMobs();
		carta(c, y, 200);
		int col = Ui.argb(color.rgb);
		Ui.etiqueta(c, "MOBS NUEVOS Y CRAFTEOS", x2 + 12, y + 13);
		e.elegidos.removeIf(ClienteDatos.mobs::contains);
		if (!e.elegidos.isEmpty()) {
			int n = e.elegidos.size();
			Ui.txd(c, n + (n == 1 ? " elegido" : " elegidos"), x2 + w2 - 12, y + 13, col, Ui.CHICA);
		}
		if (grupos.isEmpty()) {
			return;
		}
		if (e.pestana >= grupos.size()) {
			e.pestana = 0;
		}
		// con muchas pestañas van en dos filas, para que se lean todas (mobs y crafteos)
		int filas = grupos.size() > 5 ? 2 : 1;
		int porFila = (grupos.size() + filas - 1) / filas;
		int baja = (filas - 1) * 18;
		Ui.rrb(c, x2 + 12, y + 20, w2 - 24, 20 + baja, 7, Ui.CARTA2, Ui.LINEA);
		int tw = (w2 - 28) / porFila;
		for (int i = 0; i < grupos.size(); i++) {
			int tx = x2 + 14 + (i % porFila) * tw, ty = y + 22 + (i / porFila) * 18;
			boolean on = e.pestana == i;
			if (on) {
				Ui.rr(c, tx, ty, tw, 16, 5, col);
			} else if (Ui.sobre(mx, my, tx, ty, tw, 16)) {
				Ui.rr(c, tx, ty, tw, 16, 5, 0xFF2A272C);
			}
			String n = String.valueOf(grupos.get(i).ids().size());
			java.util.function.Function<String, Integer> an = x -> Ui.ancho(x, on ? Ui.SEMI : Ui.MEDIO);
			int libre = tw - 10 - Ui.ancho(n, Ui.CHICA) - 3;
			String t = grupos.get(i).nombre();
			if (an.apply(t) > libre) {
				while (t.length() > 1 && an.apply(t + "…") > libre) {
					t = t.substring(0, t.length() - 1).stripTrailing();
				}
				t = t + "…";
			}
			int total = an.apply(t) + 3 + Ui.ancho(n, Ui.CHICA);
			int x0 = tx + (tw - total) / 2;
			Ui.tx(c, t, x0, ty + 8, on ? AMARILLO_OSC : Ui.GRIS, on ? Ui.SEMI : Ui.MEDIO);
			Ui.tx(c, n, x0 + an.apply(t) + 3, ty + 8, on ? AMARILLO_OSC : Ui.TENUE, Ui.CHICA);
			int k = i;
			zona(tx, ty, tw, 16, () -> e.pestana = k);
		}
		int cw = (w2 - 24 - 6) / 2;
		int i = 0;
		for (String id : grupos.get(e.pestana).ids()) {
			int cx = x2 + 12 + (i % 2) * (cw + 6), cy = y + 48 + baja + (i / 2) * 21;
			i++;
			boolean activo = ClienteDatos.mobs.contains(id);
			boolean elegido = e.elegidos.contains(id);
			boolean hov = !activo && Ui.sobre(mx, my, cx, cy, cw, 18);
			int fondo = elegido ? AMARILLO_SEL : activo ? ACTIVO_FONDO : hov ? 0xFF2A272C : Ui.CARTA2;
			Ui.rrb(c, cx, cy, cw, 18, 5, fondo, elegido ? col : activo ? ACTIVO_BORDE : Ui.LINEA);
			int bx = cx + 5, by = cy + 4;
			if (activo) {
				Ui.rr(c, bx, by, 10, 10, 3, 0xFF2E6B3A);
				palomita(c, bx, by, 0xFFA8E6B4);
			} else if (elegido) {
				Ui.rr(c, bx, by, 10, 10, 3, col);
				palomita(c, bx, by, AMARILLO_OSC);
			} else {
				Ui.rrb(c, bx, by, 10, 10, 3, fondo, 0xFF5A5558);
			}
			Ui.tx(c, nombreMob(id), cx + 20, cy + 9, elegido ? Ui.BLANCO : activo ? Ui.TENUE : Ui.TXT, elegido ? Ui.SEMI : Ui.MEDIO);
			if (!activo) {
				zona(cx, cy, cw, 18, () -> alternarAviso(id));
			}
		}
	}

	/** Elegir o quitar un cambio / mob: el anuncio ya escrito se arma solo (si no se escribió otro). */
	private void alternarAviso(String id) {
		if (!e.elegidos.remove(id)) {
			e.elegidos.add(id);
		}
		refrescarAviso(false);
	}

	/** Amarillo y naranja: pone en el anuncio el texto ya escrito de lo elegido. forzar = aunque se haya escrito otro. */
	private void refrescarAviso(boolean forzar) {
		guardarCampos();
		if (!forzar && !e.mensaje.isBlank() && !e.mensaje.equals(e.autoTexto)) {
			return;
		}
		List<String> ids = new ArrayList<>(e.elegidos);
		String t;
		if (color == Color.AMARILLO) {
			// los crafteos viajan entre los "mobs" con el prefijo craft: y llevan su propio texto
			List<String> crafteos = new ArrayList<>(), mobs = new ArrayList<>();
			for (String id : ids) {
				(id.startsWith("craft:") ? crafteos : mobs).add(id);
			}
			String tm = mobs.isEmpty() ? "" : fabisafio.mobs.TextosAviso.mobs(mobs, e.frase, Formulario::nombreMob);
			t = (tm + " " + textoCrafteos(crafteos)).trim();
		} else {
			t = fabisafio.mobs.TextosAviso.cambios(ids);
		}
		if (t.length() > MAX_MENSAJE) {
			t = t.substring(0, MAX_MENSAJE);
		}
		e.autoTexto = t;
		e.mensaje = t;
		if (mensaje != null) {
			mensaje.setText(t);
		}
	}

	/** El anuncio de una o varias familias de crafteos desbloqueadas. */
	private static String textoCrafteos(List<String> ids) {
		if (ids.isEmpty()) {
			return "";
		}
		List<String> n = new ArrayList<>();
		for (String id : ids) {
			n.add(nombreMob(id));
		}
		String lista = n.size() == 1 ? n.get(0) : String.join(", ", n.subList(0, n.size() - 1)) + " y " + n.get(n.size() - 1);
		return n.size() == 1 ? "Nuevo crafteo desbloqueado: " + lista + ". Míralo en la guía (G)."
			: "Nuevos crafteos desbloqueados: " + lista + ". Míralos en la guía (G).";
	}

	private static String nombreMob(String id) {
		String propio = fabisafio.mobs.TextosAviso.nombre(id);
		if (propio != null) {
			return propio;
		}
		Identifier i = Identifier.tryParse(id);
		return i != null && Registries.ENTITY_TYPE.containsId(i) ? Registries.ENTITY_TYPE.get(i).getName().getString() : id;
	}

	/** ✓ dentro de una casilla de 10×10. */
	private static void palomita(DrawContext c, int x, int y, int col) {
		int[][] p = {{2, 5}, {3, 6}, {4, 7}, {5, 6}, {6, 5}, {7, 4}, {8, 3}};
		for (int[] q : p) {
			c.fill(x + q[0], y + q[1], x + q[0] + 1, y + q[1] + 2, col);
		}
	}

	private int tarjetaJugador(DrawContext c, int mx, int my, int y) {
		int fin = carta(c, y, 54);
		int x = ox + 286;
		Ui.etiqueta(c, "JUGADOR", x, y + 13);
		campo(c, mx, my, x, y + 24, 328, 20, true);
		if (e.objetivo != null) {
			cabeza(c, e.objetivo, x + 6, y + 28, 12);
			Ui.tx(c, e.objetivo, x + 24, y + 34, Ui.TXT, Ui.MEDIO);
		}
		flechita(c, x + 318, y + 34);
		zona(x, y + 24, 328, 20, () -> abrirJugadores("objetivo", x, y + 46, 328, false, s -> e.objetivo = s));
		return fin;
	}

	private void tarjetaCastigo(DrawContext c, int mx, int my, int y) {
		int h = e.castigo == 1 ? 89 : 54;
		carta(c, y, h);
		int x = ox + 286;
		Ui.etiqueta(c, "CASTIGO", x, y + 13);
		segmentado(c, mx, my, x, y + 24, 328, 22, new String[]{"Expulsar", "Ban"}, e.castigo, i -> e.castigo = i);
		if (e.castigo != 1) {
			return;
		}
		Ui.tx(c, "Tiempo", x, y + 68, Ui.GRIS, Ui.MEDIO);
		for (int i = 0; i < 5; i++) {
			int bx = ox + 356 + i * 46;
			int k = i;
			pastilla(c, mx, my, bx, y + 58, 42, 20, TIEMPOS_TXT[i], e.tiempo == i, () -> {
				e.tiempo = k;
				e.tiempoOtro = "";
				if (tiempoOtro != null) {
					tiempoOtro.setText("");
				}
				e.tiempo = k;
			});
		}
		boolean otro = e.tiempo < 0;
		Ui.rrb(c, ox + 586, y + 58, 28, 20, 7, 0xFF0E0D0F, otro || (tiempoOtro != null && tiempoOtro.isFocused()) ? Ui.argb(color.rgb) : Ui.LINEA);
		if (tiempoOtro != null) {
			tiempoOtro.setX(ox + 590);
			tiempoOtro.setY(y + 64);
			tiempoOtro.setWidth(22);
			TextFieldWidget tf = tiempoOtro;
			zona(ox + 586, y + 58, 28, 20, () -> enfocar(tf));
		}
	}

	private int tarjetaQueSale(DrawContext c, int mx, int my, int y) {
		int fin = carta(c, y, 46);
		Ui.etiqueta(c, "QUÉ SALE", ox + 286, y + 13);
		interruptor(c, mx, my, ox + 286, y + 25, "Mensaje", e.conMensaje, v -> e.conMensaje = v);
		interruptor(c, mx, my, ox + 384, y + 25, "Baile Chamis", e.conBaile, v -> e.conBaile = v);
		interruptor(c, mx, my, ox + 500, y + 25, "Mini misión", e.conMision, v -> e.conMision = v);
		return fin;
	}

	private boolean cieloBloqueado() {
		return e.para != null || fabisafio.momento.Momentos.sinCielo(e.elegidos)
			|| fabisafio.cliente.MomentoCliente.activos().contains(fabisafio.momento.Momentos.LUNA);
	}

	/** Ya en curso (se ve marcado y no se puede volver a lanzar). */
	private static boolean enCurso(String id) {
		return fabisafio.cliente.MomentoCliente.activos().contains(id);
	}

	private int tarjetaQueSaleRojo(DrawContext c, int mx, int my, int y) {
		boolean escoger = fabisafio.momento.MomentoPenis.VIDEOS && e.conAnimacion && e.cine >= 0;
		boolean videos = fabisafio.momento.MomentoPenis.VIDEOS;
		int fin = carta(c, y, !e.conAnimacion || !videos ? 46 : escoger ? 116 : 72);
		if (videos && e.conAnimacion) {
			Ui.etiqueta(c, "CINEMÁTICA", ox + 286, y + 54);
			pastilla(c, mx, my, ox + 380, y + 45, 72, 17, "Al azar", !escoger, () -> e.cine = -1);
			pastilla(c, mx, my, ox + 456, y + 45, 72, 17, "Escoger", escoger, () -> {
				if (e.cine < 0) {
					e.cine = 0;
				}
			});
			if (escoger) {
				String[] nombres = fabisafio.momento.Cinematicas.CORTOS;
				for (int i = 0; i < nombres.length; i++) {
					int k = i;
					pastilla(c, mx, my, ox + 286 + (i % 5) * 66, y + 70 + (i / 5) * 21, 62, 17, nombres[i], e.cine == i, () -> e.cine = k);
				}
			}
		}
		Ui.etiqueta(c, "QUÉ SALE", ox + 286, y + 13);
		interruptor(c, mx, my, ox + 286, y + 25, "Mensaje", e.conMensaje, v -> e.conMensaje = v);
		interruptor(c, mx, my, ox + 398, y + 25, fabisafio.momento.MomentoPenis.VIDEOS ? "Animación" : "Entrada", e.conAnimacion, v -> e.conAnimacion = v);
		if (cieloBloqueado()) {
			Ui.rr(c, ox + 510, y + 25, 24, 13, 6, 0xFF2A272A);
			Ui.rr(c, ox + 512, y + 27, 9, 9, 4, 0xFF5E5A55);
			Ui.tx(c, "Cielo rojo", ox + 540, y + 32, Ui.TENUE, Ui.MEDIO);
		} else {
			interruptor(c, mx, my, ox + 510, y + 25, "Cielo rojo", e.conCielo, v -> e.conCielo = v);
		}
		return fin;
	}

	private boolean momentoBloqueado(fabisafio.momento.Momentos.Momento m) {
		if (e.elegidos.contains(m.id())) {
			return false;
		}
		return e.para != null || !m.listo() || fabisafio.momento.Momentos.chocaCon(m.id(), e.elegidos)
			|| enCurso(m.id()) || fabisafio.momento.Momentos.chocaCon(m.id(), fabisafio.cliente.MomentoCliente.activos())
			|| fabisafio.momento.Momentos.LUNA.equals(m.id()) && fabisafio.cliente.CieloRojo.puesto();
	}

	private void reloj(DrawContext c, int x, int cy, int col, int fondo) {
		Ui.rr(c, x, cy - 3, 7, 7, 3, col);
		Ui.rr(c, x + 1, cy - 2, 5, 5, 2, fondo);
	}

	private static List<fabisafio.momento.Momentos.Momento> lista(boolean maldiciones) {
		List<fabisafio.momento.Momentos.Momento> l = new ArrayList<>();
		for (fabisafio.momento.Momentos.Momento m : fabisafio.momento.Momentos.TODOS) {
			if (fabisafio.momento.Momentos.esMaldicion(m.id()) == maldiciones) {
				l.add(m);
			}
		}
		return l;
	}

	/** Las pastillas de una lista de momentos, de 3 en 3. */
	private void pastillasMomentos(DrawContext c, int mx, int my, int y, List<fabisafio.momento.Momentos.Momento> todos, boolean cortos) {
		for (int i = 0; i < todos.size(); i++) {
			fabisafio.momento.Momentos.Momento m = todos.get(i);
			int x = ox + 286 + (i % 3) * 112, yy = y + 24 + (i / 3) * 27, w = 104, h = 21;
			boolean sel = e.elegidos.contains(m.id());
			boolean bloq = momentoBloqueado(m);
			boolean hov = !bloq && Ui.sobre(mx, my, x, yy, w, h);
			int fondo;
			if (sel) {
				fondo = Ui.mezcla(0xFF0E0D0F, color.rgb, 0.3F);
				Ui.rrb(c, x, yy, w, h, 7, fondo, Ui.argb(color.rgb));
			} else if (bloq) {
				fondo = 0xFF141215;
				Ui.rrb(c, x, yy, w, h, 7, fondo, 0xFF262326);
			} else {
				fondo = hov ? 0xFF2A272C : 0xFF201E22;
				Ui.rrb(c, x, yy, w, h, 7, fondo, Ui.LINEA);
			}
			if (enCurso(m.id()) && !sel) {
				// en curso: borde del color, apagado
				Ui.rrb(c, x, yy, w, h, 7, fondo, Ui.mezcla(0xFF141215, color.rgb, 0.45F));
			}
			String nombre = cortos ? fabisafio.momento.Momentos.corto(m) : m.nombre();
			Ui.tx(c, recortar(nombre, Ui.CHICA, m.reloj() ? w - 24 : w - 14), x + 8, yy + h / 2, sel ? Ui.BLANCO : bloq ? Ui.TENUE : Ui.TXT, Ui.CHICA);
			if (m.reloj()) {
				reloj(c, x + w - 13, yy + h / 2, sel ? Ui.BLANCO : bloq ? 0xFF4A4642 : Ui.GRIS, fondo);
			}
			if (!bloq) {
				zona(x, yy, w, h, () -> alternarMomento(m.id()));
			}
		}
	}

	private TextFieldWidget palabraCampo;

	/** Maldiciones (como la de la Luna): hasta que alguien cae. Con bloque o palabra, se eligen debajo. */
	private int tarjetaMaldiciones(DrawContext c, int mx, int my, int y) {
		List<fabisafio.momento.Momentos.Momento> todos = lista(true);
		boolean conBloque = e.elegidos.contains(fabisafio.momento.Momentos.BLOQUE);
		boolean conPalabra = e.elegidos.contains(fabisafio.momento.Momentos.PALABRA);
		int filas = (todos.size() + 2) / 3;
		int extra = (conBloque ? 30 : 0) + (conPalabra ? 30 : 0);
		int fin = carta(c, y, 24 + filas * 27 + extra + 4);
		Ui.etiqueta(c, "MALDICIONES", ox + 286, y + 13);
		Ui.txd(c, "hasta que alguien caiga", ox + 614, y + 13, Ui.GRIS, Ui.CHICA);
		pastillasMomentos(c, mx, my, y, todos, true);
		int fy = y + 24 + filas * 27 + 2;
		if (conBloque) {
			Ui.tx(c, "Bloque", ox + 286, fy + 11, Ui.GRIS, Ui.MEDIO);
			selectorItem(c, mx, my, ox + 356, fy, 200, 22, e.bloque, true, it -> {
				e.bloque = it;
				refrescarAuto();
			});
			fy += 30;
		}
		if (conPalabra) {
			Ui.tx(c, "Palabra", ox + 286, fy + 11, Ui.GRIS, Ui.MEDIO);
			boolean foco = palabraCampo != null && palabraCampo.isFocused();
			boolean mala = e.palabra.isBlank();
			Ui.rrb(c, ox + 356, fy, 200, 22, 7, 0xFF0E0D0F, mala ? 0xFFE0606C : foco ? Ui.argb(color.rgb) : Ui.LINEA);
			if (palabraCampo != null) {
				palabraCampo.setX(ox + 364);
				palabraCampo.setY(fy + 7);
				palabraCampo.visible = fy >= oy + ROJO_ARRIBA && fy + 22 <= oy + ROJO_ABAJO;
			}
			zona(ox + 356, fy, 200, 22, () -> enfocar(palabraCampo));
		}
		return fin;
	}

	private int tarjetaMomentos(DrawContext c, int mx, int my, int y) {
		int filas = lista(false).size() / 3 + 1;
		int fin = carta(c, y, 24 + filas * 27 + 4);
		Ui.etiqueta(c, "MOMENTOS PEÑIS", ox + 286, y + 13);
		int curso = fabisafio.cliente.MomentoCliente.activos().size();
		Ui.txd(c, e.elegidos.size() + (e.elegidos.size() == 1 ? " elegido" : " elegidos")
			+ (curso > 0 ? " · " + curso + " en curso" : " · los que chocan se bloquean"), ox + 614, y + 13,
			Ui.GRIS, Ui.CHICA);
		List<fabisafio.momento.Momentos.Momento> todos = lista(false);
		pastillasMomentos(c, mx, my, y, todos, false);
		int i = todos.size();
		int x = ox + 286 + (i % 3) * 112, yy = y + 24 + (i / 3) * 27;
		reloj(c, x + 4, yy + 10, Ui.TENUE, Ui.CARTA);
		Ui.tx(c, "= con contador", x + 15, yy + 10, Ui.TENUE, Ui.CHICA);
		return fin;
	}

	private void alternarMomento(String id) {
		if (!e.elegidos.remove(id)) {
			e.elegidos.add(id);
		}
		guardarCampos();
		refrescarAuto();
	}

	/** El anuncio automático (si no se escribió otro), con el bloque y la palabra elegidos. */
	private void refrescarAuto() {
		guardarCampos();
		if (e.mensaje.isBlank() || e.mensaje.equals(e.autoTexto)) {
			String t = fabisafio.momento.Momentos.textoDe(e.elegidos).replace("{bloque}", e.bloque.getName().getString())
				.replace("{palabra}", e.palabra.trim());
			if (t.length() > MAX_MENSAJE) {
				t = t.substring(0, MAX_MENSAJE);
			}
			e.autoTexto = t;
			e.mensaje = t;
			if (mensaje != null) {
				mensaje.setText(t);
			}
		}
	}

	/** Verde y azul: contador arriba al centro que arranca con el anuncio (vacío = sin contador). */
	private int tarjetaContadorAviso(DrawContext c, int mx, int my, int y) {
		int fin = carta(c, y, 54);
		Ui.etiqueta(c, "CONTADOR", ox + 286, y + 13);
		boolean malo = fabisafio.momento.Momentos.leerContador(e.contadorAviso) < 0;
		boolean foco = contadorAviso != null && contadorAviso.isFocused();
		Ui.rrb(c, ox + 286, y + 24, 80, 20, 7, 0xFF0E0D0F, malo ? 0xFFE0606C : foco ? Ui.ORO : Ui.LINEA);
		zona(ox + 286, y + 24, 80, 20, () -> enfocar(contadorAviso));
		return fin;
	}

	/** Verde y azul: la marca de destino ("Búnker · 200 m") que ven todos cuando sale el anuncio. */
	private void tarjetaMarca(DrawContext c, int mx, int my, int y) {
		carta(c, y, 112);
		Ui.etiqueta(c, "MARCA", ox + 286, y + 13);
		Ui.rrb(c, ox + 286, y + 24, 200, 20, 7, 0xFF0E0D0F, marcaNombre != null && marcaNombre.isFocused() ? Ui.argb(color.rgb) : Ui.LINEA);
		zona(ox + 286, y + 24, 200, 20, () -> enfocar(marcaNombre));
		boolean hov = Ui.sobre(mx, my, ox + 496, y + 24, 118, 20);
		Ui.rrb(c, ox + 496, y + 24, 118, 20, 7, hov ? 0xFF2C282D : 0xFF201E22, Ui.LINEA);
		Ui.txc(c, "Mi posición", ox + 555, y + 34, Ui.GRIS, Ui.SEMI);
		zona(ox + 496, y + 24, 118, 20, this::marcaAqui);
		String[] ejes = {"X", "Y", "Z"};
		TextFieldWidget[] campos = {marcaX, marcaY, marcaZ};
		for (int i = 0; i < 3; i++) {
			int bx = ox + 286 + i * 106;
			Ui.tx(c, ejes[i], bx + 2, y + 62, Ui.GRIS, Ui.MEDIO);
			TextFieldWidget f = campos[i];
			Ui.rrb(c, bx + 12, y + 52, 90, 20, 7, 0xFF0E0D0F, f != null && f.isFocused() ? Ui.argb(color.rgb) : Ui.LINEA);
			zona(bx + 12, y + 52, 90, 20, () -> enfocar(f));
		}
		boolean hq = Ui.sobre(mx, my, ox + 286, y + 82, 118, 18);
		Ui.rrb(c, ox + 286, y + 82, 118, 18, 6, hq ? 0xFF2C282D : 0xFF201E22, Ui.LINEA);
		Ui.txc(c, "Quitar marca", ox + 345, y + 91, Ui.GRIS, Ui.SEMI);
		zona(ox + 286, y + 82, 118, 18, () -> ClientPlayNetworking.send(new LanzarC2S(-6, "", "", "", false, 0, "", "", "")));
	}

	private void marcaAqui() {
		if (client == null || client.player == null) {
			return;
		}
		e.marcaX = String.valueOf((int) Math.floor(client.player.getX()));
		e.marcaY = String.valueOf((int) Math.floor(client.player.getY()));
		e.marcaZ = String.valueOf((int) Math.floor(client.player.getZ()));
		marcaX.setText(e.marcaX);
		marcaY.setText(e.marcaY);
		marcaZ.setText(e.marcaZ);
	}

	/** La marca está si X y Z son números (Y vacía = a la altura del que lanza). */
	private boolean conMarca() {
		return entero(e.marcaX) != null && entero(e.marcaZ) != null;
	}

	private static Integer entero(String s) {
		try {
			return s == null || s.isBlank() ? null : Integer.parseInt(s.trim());
		} catch (NumberFormatException ex) {
			return null;
		}
	}

	private void pieContador(DrawContext c, int mx, int my) {
		Ui.tx(c, "Contador", ox + 276, oy + 338, Ui.GRIS, Ui.MEDIO);
		boolean foco = contador != null && contador.isFocused();
		boolean malo = fabisafio.momento.Momentos.leerContador(e.contador) < 0;
		Ui.rrb(c, ox + 330, oy + 326, 56, 24, 7, 0xFF0E0D0F, malo ? 0xFFE0606C : foco ? Ui.ORO : Ui.mezcla(0xFF0E0D0F, 0xF2B83A, 0.55F));
		zona(ox + 330, oy + 326, 56, 24, () -> enfocar(contador));
	}

	private void tarjetaMini(DrawContext c, int mx, int my, int y) {
		carta(c, y, 122);
		Ui.etiqueta(c, "MINI MISIÓN", ox + 286, y + 13);
		Ui.tx(c, "Entregar", ox + 286, y + 38, Ui.GRIS, Ui.MEDIO);
		selectorItem(c, mx, my, ox + 356, y + 25, 150, 26, e.entregar, it -> e.entregar = it);
		numero(c, mx, my, ox + 516, y + 25, 26, e.entregarN, false);
		Ui.tx(c, "Recompensa", ox + 286, y + 72, Ui.GRIS, Ui.MEDIO);
		selectorItem(c, mx, my, ox + 356, y + 59, 150, 26, e.premioMini, it -> e.premioMini = it);
		numero(c, mx, my, ox + 516, y + 59, 26, e.premioMiniN, false);
		boolean hov = Ui.sobre(mx, my, ox + 356, y + 94, 84, 18);
		Ui.rrb(c, ox + 356, y + 94, 84, 18, 6, hov ? 0xFF2C282D : 0xFF201E22, Ui.LINEA);
		Ui.txc(c, "De mi mano", ox + 398, y + 103, Ui.GRIS, Ui.SEMI);
		zona(ox + 356, y + 94, 84, 18, this::deMiMano);
		Ui.rrb(c, ox + 446, y + 94, 168, 18, 6, Ui.mezcla(0xFF161418, color.rgb, 0.12F), Ui.mezcla(0xFF161418, color.rgb, 0.55F));
		String mesa = ClienteDatos.pilares.isEmpty() ? "Sin mesa de misiones" : "Mesa de misiones · " + ClienteDatos.pilares.get(0);
		Ui.txc(c, recortar(mesa, Ui.SEMI, 160), ox + 530, y + 103, Ui.mezcla(0xFFFFFFFF, color.rgb, 0.2F), Ui.SEMI);
	}

	private void deMiMano() {
		if (client == null || client.player == null) {
			return;
		}
		ItemStack s = client.player.getMainHandStack();
		if (!s.isEmpty()) {
			e.premioMini = s.getItem();
			e.premioMiniN.v = s.getCount();
		}
	}

	private int tarjetaMision(DrawContext c, int mx, int my, int y) {
		int fin = carta(c, y, 80);
		Ui.etiqueta(c, "MISIÓN", ox + 286, y + 13);
		segmentado(c, mx, my, ox + 286, y + 22, 328, 21, TIPOS_TXT, e.tipo, i -> e.tipo = i);
		int ry = y + 50;
		switch (e.tipo) {
			case 0 -> {
				Ui.tx(c, "Objeto", ox + 286, ry + 12, Ui.GRIS, Ui.MEDIO);
				selectorItem(c, mx, my, ox + 356, ry, 150, 24, e.objeto, it -> e.objeto = it);
				numero(c, mx, my, ox + 516, ry, 24, e.objetoN, false);
			}
			case 1 -> {
				Ui.tx(c, "Material", ox + 286, ry + 12, Ui.GRIS, Ui.MEDIO);
				int bx = ox + 356;
				for (int i = 0; i < MATERIALES.length; i++) {
					int k = i;
					pastilla(c, mx, my, bx, ry + 2, MATERIALES_W[i], 20, MATERIALES_TXT[i], e.material == i, () -> e.material = k);
					bx += MATERIALES_W[i] + 4;
				}
			}
			default -> {
				Ui.tx(c, "Logro", ox + 286, ry + 12, Ui.GRIS, Ui.MEDIO);
				campo(c, mx, my, ox + 356, ry, 258, 24, true);
				Text t = e.logro == null ? Text.empty() : ClienteDatos.tituloLogro(e.logro);
				Ui.tx(c, recortar(t.getString(), Ui.MEDIO, 230), ox + 364, ry + 12, Ui.TXT, Ui.MEDIO);
				flechita(c, ox + 604, ry + 12);
				zona(ox + 356, ry, 258, 24, () -> abrirLogros(ox + 356, ry + 26, 258));
			}
		}
		return fin;
	}

	private void tarjetaPremios(DrawContext c, int mx, int my, int y) {
		int filas = e.premios.size();
		boolean anadir = filas < MAX_PREMIOS;
		int h = 26 + filas * 30 + (anadir ? 22 : 0);
		carta(c, y, h);
		Ui.etiqueta(c, "RECOMPENSA", ox + 286, y + 13);
		for (int i = 0; i < filas; i++) {
			Premio p = e.premios.get(i);
			int ry = y + 22 + i * 30;
			selectorItem(c, mx, my, ox + 286, ry, 200, 24, p.item, it -> p.item = it);
			numero(c, mx, my, ox + 492, ry, 24, p.n, filas > 1);
			if (filas > 1) {
				zona(ox + 592, ry, 22, 24, () -> e.premios.remove(p));
			}
		}
		if (anadir) {
			int ay = y + 22 + filas * 30;
			boolean hov = Ui.sobre(mx, my, ox + 286, ay, 328, 16);
			Ui.rrb(c, ox + 286, ay, 328, 16, 6, hov ? 0xFF2C282D : 0xFF201E22, Ui.LINEA);
			Ui.txc(c, "+", ox + 450, ay + 8, Ui.GRIS, Ui.H2);
			zona(ox + 286, ay, 328, 16, () -> e.premios.add(new Premio(Items.DIAMOND, 1)));
		}
	}

	// ================= piezas =================

	private void campo(DrawContext c, int mx, int my, int x, int y, int w, int h, boolean activo) {
		boolean hov = activo && Ui.sobre(mx, my, x, y, w, h);
		Ui.rrb(c, x, y, w, h, 7, hov ? 0xFF151317 : 0xFF0E0D0F, Ui.LINEA);
	}

	private void flechita(DrawContext c, int x, int cy) {
		for (int i = 0; i < 3; i++) {
			c.fill(x - 2 + i, cy - 1 + i, x + 3 - i, cy + i, Ui.GRIS);
		}
	}

	private void cabeza(DrawContext c, String nombre, int x, int y, int lado) {
		for (PlayerListEntry p : jugadores) {
			if (p.getProfile().getName().equals(nombre)) {
				PlayerSkinDrawer.draw(c, p.getSkinTextures(), x, y, lado);
				return;
			}
		}
	}

	private void segmentado(DrawContext c, int mx, int my, int x, int y, int w, int h, String[] op, int sel, java.util.function.IntConsumer al) {
		Ui.rrb(c, x, y, w, h, 7, 0xFF201E22, Ui.LINEA);
		int n = op.length;
		for (int i = 0; i < n; i++) {
			int x0 = x + 2 + (w - 4) * i / n, x1 = x + 2 + (w - 4) * (i + 1) / n;
			boolean on = i == sel;
			boolean hov = Ui.sobre(mx, my, x0, y, x1 - x0, h);
			if (on) {
				Ui.rr(c, x0, y + 2, x1 - x0, h - 4, 6, Ui.argb(color.rgb));
			} else if (hov) {
				Ui.rr(c, x0, y + 2, x1 - x0, h - 4, 6, 0xFF2A272C);
			}
			Ui.txc(c, op[i], (x0 + x1) / 2, y + h / 2, on ? Ui.sobreColor(color.rgb) : Ui.GRIS, on ? Ui.SEMI : Ui.MEDIO);
			int k = i;
			zona(x0, y, x1 - x0, h, () -> al.accept(k));
		}
	}

	private void pastilla(DrawContext c, int mx, int my, int x, int y, int w, int h, String s, boolean on, Runnable r) {
		boolean hov = Ui.sobre(mx, my, x, y, w, h);
		if (on && color == Color.MORADO) {
			Ui.rr(c, x, y, w, h, 7, Ui.argb(color.rgb));
		} else if (on) {
			Ui.rrb(c, x, y, w, h, 7, Ui.mezcla(0xFF0E0D0F, color.rgb, 0.3F), Ui.argb(color.rgb));
		} else {
			Ui.rrb(c, x, y, w, h, 7, hov ? 0xFF2A272C : 0xFF201E22, Ui.LINEA);
		}
		Ui.txc(c, s, x + w / 2, y + h / 2, on ? Ui.BLANCO : Ui.GRIS, on ? Ui.SEMI : Ui.MEDIO);
		zona(x, y, w, h, r);
	}

	private void interruptor(DrawContext c, int mx, int my, int x, int y, String s, boolean on, Consumer<Boolean> al) {
		Ui.rr(c, x, y, 24, 13, 6, on ? Ui.argb(color.rgb) : 0xFF3A3638);
		Ui.rr(c, on ? x + 12 : x + 2, y + 2, 9, 9, 4, Ui.BLANCO);
		Ui.tx(c, s, x + 30, y + 7, Ui.TXT, Ui.MEDIO);
		zona(x, y - 2, 30 + Ui.ancho(s, Ui.MEDIO), 17, () -> al.accept(!on));
	}

	private void selectorItem(DrawContext c, int mx, int my, int x, int y, int w, int h, Item it, Consumer<Item> al) {
		selectorItem(c, mx, my, x, y, w, h, it, false, al);
	}

	private void selectorItem(DrawContext c, int mx, int my, int x, int y, int w, int h, Item it, boolean bloques, Consumer<Item> al) {
		campo(c, mx, my, x, y, w, h, true);
		int lado = h - 6;
		Ui.rr(c, x + 3, y + 3, lado, lado, 5, 0xFF2A272C);
		c.getMatrices().push();
		float k = (lado - 2) / 16.0F;
		c.getMatrices().translate(x + 4, y + 4, 0);
		c.getMatrices().scale(k, k, 1.0F);
		c.drawItem(new ItemStack(it), 0, 0);
		c.getMatrices().pop();
		Ui.tx(c, recortar(it.getName().getString(), Ui.MEDIO, w - lado - 22), x + lado + 10, y + h / 2, Ui.TXT, Ui.MEDIO);
		flechita(c, x + w - 10, y + h / 2);
		zona(x, y, w, h, () -> abrirItems(x, y + h + 2, Math.max(w, 200), bloques, id -> al.accept(Registries.ITEM.get(net.minecraft.util.Identifier.of(id)))));
	}

	/** − [n] + (y × si se puede quitar la fila). */
	private void numero(DrawContext c, int mx, int my, int x, int y, int h, Num n, boolean conQuitar) {
		boton(c, mx, my, x, y, 22, h, "–", () -> n.sumar(-paso()));
		boolean ed = editando == n;
		Ui.rrb(c, x + 26, y, 44, h, 7, 0xFF0E0D0F, ed ? Ui.BLANCO : Ui.mezcla(0xFF0E0D0F, color.rgb, 0.7F));
		String v = ed ? buffer + ((System.currentTimeMillis() / 400) % 2 == 0 ? "_" : " ") : String.valueOf(n.v);
		Ui.txc(c, v, x + 48, y + h / 2, Ui.argb(color.rgb), Ui.SEMI);
		zona(x + 26, y, 44, h, () -> {
			confirmarNumero();
			editando = n;
			buffer = "";
		});
		boton(c, mx, my, x + 74, y, 22, h, "+", () -> n.sumar(paso()));
		if (conQuitar) {
			boton(c, mx, my, x + 100, y, 22, h, "×", null);
		}
	}

	private static int paso() {
		return Screen.hasShiftDown() ? 10 : 1;
	}

	private void boton(DrawContext c, int mx, int my, int x, int y, int w, int h, String s, Runnable r) {
		boolean hov = Ui.sobre(mx, my, x, y, w, h);
		Ui.rrb(c, x, y, w, h, 7, hov ? 0xFF2C282D : 0xFF201E22, Ui.LINEA);
		Ui.txc(c, s, x + w / 2, y + h / 2, Ui.TXT, Ui.SEMI);
		if (r != null) {
			zona(x, y, w, h, r);
		}
	}

	private static String recortar(String s, net.minecraft.util.Identifier f, int max) {
		if (Ui.ancho(s, f) <= max) {
			return s;
		}
		while (s.length() > 1 && Ui.ancho(s + "…", f) > max) {
			s = s.substring(0, s.length() - 1);
		}
		return s + "…";
	}

	// ================= desplegables =================

	private void abrirJugadores(String id, int x, int y, int w, boolean conTodos, Consumer<String> al) {
		List<Opcion> l = new ArrayList<>();
		if (conTodos) {
			l.add(new Opcion("", Text.literal("Todos los jugadores"), null, null));
		}
		for (PlayerListEntry p : jugadores) {
			l.add(new Opcion(p.getProfile().getName(), Text.literal(p.getProfile().getName()), null, p));
		}
		abrir(id, x, y, w, false, l, al);
	}

	private static List<Opcion> ITEMS, BLOQUES;

	private void abrirItems(int x, int y, int w, boolean bloques, Consumer<String> al) {
		if (bloques) {
			if (BLOQUES == null) {
				List<Opcion> l = new ArrayList<>();
				for (Item it : Registries.ITEM) {
					if (it instanceof net.minecraft.item.BlockItem) {
						l.add(new Opcion(Registries.ITEM.getId(it).toString(), it.getName(), new ItemStack(it), null));
					}
				}
				BLOQUES = l;
			}
			abrir("bloque", x, y, w, true, BLOQUES, al);
			return;
		}
		if (ITEMS == null) {
			List<Opcion> l = new ArrayList<>();
			for (Item it : Registries.ITEM) {
				if (it != Items.AIR) {
					l.add(new Opcion(Registries.ITEM.getId(it).toString(), it.getName(), new ItemStack(it), null));
				}
			}
			ITEMS = l;
		}
		abrir("item", x, y, w, true, ITEMS, al);
	}

	private void abrirLogros(int x, int y, int w) {
		List<Opcion> l = new ArrayList<>();
		for (int i = 0; i < ClienteDatos.logros.size(); i++) {
			l.add(new Opcion(ClienteDatos.logros.get(i), ClienteDatos.tituloLogro(ClienteDatos.logros.get(i)), null, null));
		}
		abrir("logro", x, y, w, true, l, s -> e.logro = s);
	}

	private void abrir(String id, int x, int y, int w, boolean conBuscar, List<Opcion> opciones, Consumer<String> al) {
		confirmarNumero();
		popup = id;
		popX = x;
		popW = w;
		popBuscar = conBuscar;
		todas = opciones;
		alElegir = al;
		popScroll = 0;
		popFilas = Math.min(8, Math.max(1, opciones.size()));
		int alto = (popBuscar ? 22 : 0) + popFilas * 16 + 4;
		popY = y + alto > oy + H - 4 ? Math.max(oy + 4, y - alto - 28) : y;
		buscar.setText("");
		buscar.visible = popBuscar;
		if (popBuscar) {
			buscar.setX(popX + 8);
			buscar.setY(popY + 7);
			buscar.setWidth(popW - 16);
			setFocused(buscar);
			buscar.setFocused(true);
		}
		filtrar();
	}

	private void cerrarPopup() {
		popup = null;
		buscar.visible = false;
		buscar.setFocused(false);
		if (getFocused() == buscar) {
			setFocused(null);
		}
	}

	private void filtrar() {
		String q = buscar == null ? "" : buscar.getText().trim().toLowerCase(Locale.ROOT);
		if (q.isEmpty()) {
			filtradas = todas;
		} else {
			List<Opcion> l = new ArrayList<>();
			for (Opcion o : todas) {
				if (o.nombre().getString().toLowerCase(Locale.ROOT).contains(q) || o.id().toLowerCase(Locale.ROOT).contains(q)) {
					l.add(o);
				}
			}
			filtradas = l;
		}
		popScroll = 0;
	}

	private void dibujarPopup(DrawContext c, int mx, int my) {
		c.getMatrices().push();
		c.getMatrices().translate(0, 0, 300);
		int cab = popBuscar ? 22 : 0;
		int alto = cab + popFilas * 16 + 4;
		Ui.rrb(c, popX, popY, popW, alto, 7, 0xFF151317, Ui.mezcla(0xFF151317, color.rgb, 0.6F));
		if (popBuscar) {
			Ui.rrb(c, popX + 4, popY + 3, popW - 8, 16, 5, 0xFF0E0D0F, Ui.LINEA);
			if (buscar.getText().isEmpty()) {
				Ui.tx(c, "…", popX + 9, popY + 11, Ui.TENUE, Ui.MEDIO);
			}
		}
		int max = Math.max(0, filtradas.size() - popFilas);
		popScroll = Math.max(0, Math.min(popScroll, max));
		for (int k = 0; k < popFilas && popScroll + k < filtradas.size(); k++) {
			Opcion o = filtradas.get(popScroll + k);
			int y = popY + cab + 2 + k * 16;
			boolean hov = Ui.sobre(mx, my, popX + 2, y, popW - 4, 16);
			if (hov) {
				c.fill(popX + 3, y, popX + popW - 3, y + 16, Ui.mezcla(0xFF151317, color.rgb, 0.25F));
			}
			int tx = popX + 8;
			if (o.icono() != null) {
				c.getMatrices().push();
				c.getMatrices().translate(popX + 6, y + 2, 0);
				c.getMatrices().scale(0.75F, 0.75F, 1.0F);
				c.drawItem(o.icono(), 0, 0);
				c.getMatrices().pop();
				tx = popX + 22;
			} else if (o.cabeza() != null) {
				PlayerSkinDrawer.draw(c, o.cabeza().getSkinTextures(), popX + 6, y + 2, 12);
				tx = popX + 22;
			}
			Ui.tx(c, recortar(o.nombre().getString(), Ui.MEDIO, popW - (tx - popX) - 8), tx, y + 8, Ui.TXT, Ui.MEDIO);
			zonasPopup.add(new Zona(popX + 2, y, popW - 4, 16, () -> {
				alElegir.accept(o.id());
				cerrarPopup();
			}));
		}
		if (filtradas.size() > popFilas) {
			int altoL = popFilas * 16;
			int barra = Math.max(8, altoL * popFilas / filtradas.size());
			int pos = (altoL - barra) * popScroll / Math.max(1, max);
			c.fill(popX + popW - 5, popY + cab + 2 + pos, popX + popW - 3, popY + cab + 2 + pos + barra, 0xFF5A5558);
		}
		if (popBuscar) {
			buscar.render(c, mx, my, 0);
		}
		c.getMatrices().pop();
	}

	// ================= entrada =================

	@Override
	public boolean mouseDragged(double mx, double my, int b, double dx, double dy) {
		if (arrastrandoBarra) {
			moverBarra(my);
			return true;
		}
		return super.mouseDragged(mx, my, b, dx, dy);
	}

	@Override
	public boolean mouseReleased(double mx, double my, int b) {
		arrastrandoBarra = false;
		return super.mouseReleased(mx, my, b);
	}

	@Override
	public boolean mouseClicked(double mx, double my, int b) {
		if (popup != null) {
			int alto = (popBuscar ? 22 : 0) + popFilas * 16 + 4;
			if (Ui.sobre(mx, my, popX, popY, popW, alto)) {
				if (b == 0) {
					for (Zona z : zonasPopup) {
						if (Ui.sobre(mx, my, z.x, z.y, z.w, z.h)) {
							z.accion.run();
							return true;
						}
					}
				}
				if (popBuscar && Ui.sobre(mx, my, popX, popY, popW, 22)) {
					setFocused(buscar);
					buscar.setFocused(true);
				}
				return true;
			}
			cerrarPopup();
			return true;
		}
		confirmarNumero();
		if (b == 0 && color == Color.ROJO && pulgar() != null && Ui.sobre(mx, my, ox + BARRA_X - 4, oy + ROJO_ARRIBA, 12, ROJO_ABAJO - ROJO_ARRIBA)) {
			arrastrandoBarra = true;
			moverBarra(my);
			return true;
		}
		if (b == 0) {
			for (int i = zonas.size() - 1; i >= 0; i--) {
				Zona z = zonas.get(i);
				if (Ui.sobre(mx, my, z.x, z.y, z.w, z.h)) {
					z.accion.run();
					if (client == null || client.currentScreen != this) {
						return true;
					}
					// los cuadros de texto también reciben el clic (para poner el cursor)
					if (editando == null && (titulo.isMouseOver(mx, my) || mensaje.isMouseOver(mx, my)
						|| (tiempoOtro != null && tiempoOtro.visible && tiempoOtro.isMouseOver(mx, my))
						|| (palabraCampo != null && palabraCampo.visible && palabraCampo.isMouseOver(mx, my)))) {
						return super.mouseClicked(mx, my, b);
					}
					if (editando != null) {
						setFocused(null);
					}
					return true;
				}
			}
		}
		return super.mouseClicked(mx, my, b);
	}

	private void confirmarNumero() {
		if (editando != null && !buffer.isEmpty()) {
			try {
				editando.v = Math.max(editando.min, Math.min(editando.max, Integer.parseInt(buffer)));
			} catch (NumberFormatException ignored) {
			}
		}
		editando = null;
		buffer = "";
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double h, double v) {
		if (popup != null) {
			popScroll -= (int) Math.signum(v) * 2;
			return true;
		}
		if (color == Color.ROJO && Ui.sobre(mx, my, ox + 270, oy + ROJO_ARRIBA, W - 270, ROJO_ABAJO - ROJO_ARRIBA)) {
			scrollRojo = Math.max(0, scrollRojo - (int) Math.round(v * 24.0));
			return true;
		}
		return super.mouseScrolled(mx, my, h, v);
	}

	@Override
	public boolean charTyped(char ch, int mods) {
		if (editando != null) {
			if (Character.isDigit(ch) && buffer.length() < 5) {
				buffer += ch;
			}
			return true;
		}
		return super.charTyped(ch, mods);
	}

	@Override
	public boolean keyPressed(int key, int scan, int mods) {
		if (editando != null) {
			if (key == GLFW.GLFW_KEY_BACKSPACE && !buffer.isEmpty()) {
				buffer = buffer.substring(0, buffer.length() - 1);
			} else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_TAB) {
				confirmarNumero();
			} else if (key == GLFW.GLFW_KEY_ESCAPE) {
				editando = null;
				buffer = "";
			}
			return true;
		}
		if (popup != null && key == GLFW.GLFW_KEY_ESCAPE) {
			cerrarPopup();
			return true;
		}
		if (popup != null && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) && !filtradas.isEmpty()) {
			alElegir.accept(filtradas.get(popScroll).id());
			cerrarPopup();
			return true;
		}
		if ((key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) && (mods & GLFW.GLFW_MOD_CONTROL) != 0) {
			lanzar();
			return true;
		}
		return super.keyPressed(key, scan, mods);
	}

	// ================= lanzar =================

	private boolean listo() {
		if (color != Color.ROSA && color != Color.ROJO || e.conMensaje) {
			if (e.mensaje.isBlank()) {
				return false;
			}
		}
		switch (color) {
			case MORADO -> {
				if (e.objetivo == null) {
					return false;
				}
				if (e.castigo == 1 && e.tiempo < 0 && e.tiempoOtro.isBlank()) {
					return false;
				}
			}
			case ROJO -> {
				if (fabisafio.momento.Momentos.leerContador(e.contador) < 0) {
					return false;
				}
				if (e.para == null && e.elegidos.contains(fabisafio.momento.Momentos.PALABRA) && e.palabra.isBlank()) {
					return false;
				}
			}
			case VERDE, AZUL -> {
				if (fabisafio.momento.Momentos.leerContador(e.contadorAviso) < 0) {
					return false;
				}
				boolean algo = !e.marcaX.isBlank() || !e.marcaY.isBlank() || !e.marcaZ.isBlank();
				if (algo && !conMarca()) {
					return false;
				}
			}
			case CIAN -> {
				if (e.tipo == 2 && e.logro == null) {
					return false;
				}
				if (e.premios.isEmpty()) {
					return false;
				}
			}
			default -> {
			}
		}
		return true;
	}

	private String datos() {
		JsonObject j = new JsonObject();
		if (color == Color.ROSA) {
			j.addProperty("mensaje", e.conMensaje);
			j.addProperty("baile", e.conBaile);
			j.addProperty("mision", e.conMision);
			j.addProperty("entregar", Registries.ITEM.getId(e.entregar).toString());
			j.addProperty("cantidad", e.entregarN.v);
			JsonArray pr = new JsonArray();
			JsonArray uno = new JsonArray();
			uno.add(Registries.ITEM.getId(e.premioMini).toString());
			uno.add(e.premioMiniN.v);
			pr.add(uno);
			j.add("premios", pr);
		} else if (color == Color.CIAN) {
			j.addProperty("tipo", TIPOS[e.tipo]);
			j.addProperty("item", Registries.ITEM.getId(e.objeto).toString());
			j.addProperty("cantidad", e.objetoN.v);
			j.addProperty("material", MATERIALES[e.material]);
			if (e.logro != null) {
				j.addProperty("logro", e.logro);
			}
			JsonArray pr = new JsonArray();
			for (Premio p : e.premios) {
				JsonArray a = new JsonArray();
				a.add(Registries.ITEM.getId(p.item).toString());
				a.add(p.n.v);
				pr.add(a);
			}
			j.add("premios", pr);
		} else if (color == Color.NARANJA) {
			JsonArray cs = new JsonArray();
			e.elegidos.forEach(cs::add);
			j.add("cambios", cs);
			j.addProperty("corazones", e.corazones.v);
		} else if (color == Color.ROJO) {
			j.addProperty("mensaje", e.conMensaje);
			j.addProperty("animacion", e.conAnimacion);
			j.addProperty("cine", e.cine >= 0 ? fabisafio.momento.Cinematicas.IDS[e.cine] : "");
			j.addProperty("cielo", e.conCielo && !cieloBloqueado());
			JsonArray ms = new JsonArray();
			if (e.para == null) {
				e.elegidos.forEach(ms::add);
			}
			j.add("momentos", ms);
			j.addProperty("contador", Math.max(0, fabisafio.momento.Momentos.leerContador(e.contador)));
			j.addProperty("bloque", Registries.ITEM.getId(e.bloque).toString());
			j.addProperty("palabra", e.palabra.trim());
		} else if (color == Color.AMARILLO) {
			JsonArray ms = new JsonArray();
			e.elegidos.forEach(ms::add);
			j.add("mobs", ms);
		} else if (color == Color.VERDE || color == Color.AZUL) {
			j.addProperty("contador", Math.max(0, fabisafio.momento.Momentos.leerContador(e.contadorAviso)));
			if (conMarca()) {
				JsonObject mk = new JsonObject();
				mk.addProperty("nombre", e.marcaNombre.trim());
				mk.addProperty("x", entero(e.marcaX) + 0.5);
				Integer my = entero(e.marcaY);
				mk.addProperty("y", my != null ? my : (client != null && client.player != null ? Math.floor(client.player.getY()) : 64));
				mk.addProperty("z", entero(e.marcaZ) + 0.5);
				j.add("marca", mk);
			}
		}
		return j.toString();
	}

	private void lanzar() {
		confirmarNumero();
		guardarCampos();
		if (!listo()) {
			return;
		}
		String t = "";
		if (color == Color.MORADO && e.castigo == 1) {
			t = e.tiempo >= 0 ? TIEMPOS[e.tiempo] : e.tiempoOtro.trim();
		}
		boolean todos = paraTodos || e.para == null;
		ClientPlayNetworking.send(new LanzarC2S(color.ordinal(), e.titulo, e.mensaje, todos ? "" : e.para, e.mini,
			color == Color.MORADO ? e.castigo : 0, color == Color.MORADO ? e.objetivo : "", t, datos()));
		e.titulo = "";
		e.mensaje = "";
		e.elegidos.clear();
		e.autoTexto = "";
		mensaje.setText("");
		if (client != null) {
			client.setScreen(null);
		}
	}
}
