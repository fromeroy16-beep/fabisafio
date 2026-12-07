package fabisafio.cliente.ui;

import fabisafio.red.ReglasEditarC2S;
import fabisafio.red.ReglasPedirC2S;
import fabisafio.reglas.ReglasDatos;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * Las reglas de quienes no administran: qué objetos no pueden tener en el creativo y qué comandos pueden usar. Un clic en un
 * objeto lo prohíbe o lo permite; los botones de abajo actúan sobre todo lo que se ve (con la búsqueda y el mod elegidos).
 */
public class PantallaReglas extends PantallaEditor {
	private static final int CELDA = 26;
	private static final String[] GRUPOS = {"jugador", "roleplayer"};
	private static final String[] GRUPOS_NOMBRE = {"Jugadores", "Roleplayers"};
	private ReglasDatos datos;
	private List<String> raices = new ArrayList<>();
	private List<String> registro = new ArrayList<>();
	private List<String> conectados = new ArrayList<>();
	private long ultimoPedido;
	private int grupo;
	private int pestana;
	private final List<Item> todos = new ArrayList<>();
	private List<Item> vista = new ArrayList<>();
	private final List<String> mods = new ArrayList<>();
	private int modElegido;
	private TextFieldWidget busqueda;

	private PantallaReglas(Screen padre, ReglasDatos datos, List<String> raices) {
		super("Reglas", padre, 680, 420);
		this.datos = datos;
		this.raices = raices;
		for (Item i : Registries.ITEM) {
			if (i != Items.AIR) {
				todos.add(i);
			}
		}
		vista = todos;
		mods.add("");
		List<String> espacios = new ArrayList<>();
		for (Item i : todos) {
			String ns = Registries.ITEM.getId(i).getNamespace();
			if (!espacios.contains(ns)) {
				espacios.add(ns);
			}
		}
		espacios.sort((a, b) -> a.equals("minecraft") ? -1 : b.equals("minecraft") ? 1 : a.compareTo(b));
		mods.addAll(espacios);
	}

	public static void pedir() {
		if (ClientPlayNetworking.canSend(ReglasPedirC2S.ID)) {
			ClientPlayNetworking.send(new ReglasPedirC2S());
		}
	}

	/** Llegan las reglas del servidor (al abrir y después de cada cambio). */
	public static void recibir(String json) {
		ReglasDatos.Paquete p = ReglasDatos.leer(json);
		if (p == null) {
			return;
		}
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.currentScreen instanceof PantallaReglas pr) {
			pr.datos = p.d;
			pr.raices = p.r;
			pr.registro = p.reg == null ? new ArrayList<>() : p.reg;
			pr.conectados = p.conectados == null ? new ArrayList<>() : p.conectados;
		} else if (!(mc.currentScreen instanceof PantallaEditor)) {
			PantallaReglas nueva = new PantallaReglas(mc.currentScreen, p.d, p.r);
			nueva.registro = p.reg == null ? new ArrayList<>() : p.reg;
			nueva.conectados = p.conectados == null ? new ArrayList<>() : p.conectados;
			mc.setScreen(nueva);
		}
	}

	private ReglasDatos.Grupo g() {
		return grupo == 0 ? datos.jugador : datos.roleplayer;
	}

	private void enviar(String accion, List<String> items) {
		if (!ClientPlayNetworking.canSend(ReglasEditarC2S.ID)) {
			return;
		}
		if (items.isEmpty()) {
			ClientPlayNetworking.send(new ReglasEditarC2S(accion, GRUPOS[grupo], items));
			return;
		}
		for (int i = 0; i < items.size(); i += ReglasEditarC2S.MAXIMO) {
			ClientPlayNetworking.send(new ReglasEditarC2S(accion, GRUPOS[grupo], items.subList(i, Math.min(items.size(), i + ReglasEditarC2S.MAXIMO))));
		}
	}

	@Override
	protected void init() {
		super.init();
		busqueda = new TextFieldWidget(textRenderer, ox + 24, oy + 84, 176, 14, Text.literal("Buscar"));
		busqueda.setDrawsBackground(false);
		busqueda.setMaxLength(40);
		busqueda.setPlaceholder(Text.literal("Buscar objeto…"));
		busqueda.setChangedListener(t -> filtrar());
		addDrawableChild(busqueda);
	}

	private void filtrar() {
		String q = busqueda == null ? "" : busqueda.getText().trim().toLowerCase(Locale.ROOT);
		String mod = mods.get(modElegido);
		if (q.isEmpty() && mod.isEmpty()) {
			vista = todos;
		} else {
			List<Item> l = new ArrayList<>();
			for (Item i : todos) {
				Identifier id = Registries.ITEM.getId(i);
				if (!mod.isEmpty() && !id.getNamespace().equals(mod)) {
					continue;
				}
				if (q.isEmpty() || new ItemStack(i).getName().getString().toLowerCase(Locale.ROOT).contains(q) || id.toString().contains(q)) {
					l.add(i);
				}
			}
			vista = l;
		}
		scroll = 0;
	}

	private List<String> idsVisibles() {
		List<String> l = new ArrayList<>(vista.size());
		for (Item i : vista) {
			l.add(Registries.ITEM.getId(i).toString());
		}
		return l;
	}

	@Override
	protected void dibujar(DrawContext c, int mx, int my, float d) {
		cabecera(c, "REGLAS", "Lo que no administran");
		boton(c, mx, my, ox + ancho - 92, oy + 8, 76, 19, "Cerrar", false, this::close);
		if (pestana != 2) {
			for (int i = 0; i < GRUPOS.length; i++) {
				int idx = i;
				chip(c, mx, my, ox + 16 + i * 102, oy + 44, 96, 24, GRUPOS_NOMBRE[i], grupo == i, Ui.ORO, false, () -> grupo = idx);
			}
		}
		chip(c, mx, my, ox + 228, oy + 44, 80, 24, "Objetos", pestana == 0, Ui.ORO, false, () -> pestana = 0);
		chip(c, mx, my, ox + 312, oy + 44, 90, 24, "Comandos", pestana == 1, Ui.ORO, false, () -> pestana = 1);
		chip(c, mx, my, ox + 406, oy + 44, 80, 24, "Registro", pestana == 2, Ui.ORO, false, () -> {
			pestana = 2;
			pedir();
		});
		chip(c, mx, my, ox + 490, oy + 44, 84, 24, datos.objetosActivo ? "Objetos: sí" : "Objetos: no", datos.objetosActivo, VERDE, false,
			() -> enviar(datos.objetosActivo ? "obj-off" : "obj-on", List.of()));
		chip(c, mx, my, ox + 578, oy + 44, 90, 24, datos.comandosActivo ? "Comandos: sí" : "Comandos: no", datos.comandosActivo, VERDE, false,
			() -> enviar(datos.comandosActivo ? "cmd-off" : "cmd-on", List.of()));
		if (busqueda != null) {
			busqueda.visible = pestana == 0;
		}
		if (pestana == 0) {
			objetos(c, mx, my);
		} else if (pestana == 1) {
			comandos(c, mx, my);
		} else {
			registro(c, mx, my);
		}
	}

	// ---- objetos ----

	private void objetos(DrawContext c, int mx, int my) {
		ReglasDatos.Grupo gr = g();
		Ui.rrb(c, ox + 16, oy + 78, 190, 24, 7, Ui.CARTA, Ui.LINEA);
		if (mods.size() > 2) {
			String mod = mods.get(modElegido);
			chip(c, mx, my, ox + 214, oy + 78, 120, 24, mod.isEmpty() ? "Mod: todos" : "Mod: " + mod, !mod.isEmpty(), Ui.ORO, false, () -> {
				modElegido = (modElegido + 1) % mods.size();
				filtrar();
			});
		}
		boton(c, mx, my, ox + 346, oy + 78, 150, 24, "Prohibir los " + vista.size() + " de aquí", false, () -> enviar("prohibir", idsVisibles()));
		boton(c, mx, my, ox + 504, oy + 78, 160, 24, "Permitir los " + vista.size() + " de aquí", false, () -> enviar("permitir", idsVisibles()));
		int columnas = (ancho - 40) / CELDA;
		int filas = (vista.size() + columnas - 1) / columnas;
		int gx = ox + 16;
		abrirLista(c, gx, oy + 112, columnas * CELDA, alto - 112 - 40, filas * CELDA);
		Item encima = null;
		int desde = Math.max(0, (int) scroll / CELDA);
		int hasta = Math.min(filas, desde + (vh / CELDA) + 2);
		for (int f = desde; f < hasta; f++) {
			for (int k = 0; k < columnas; k++) {
				int idx = f * columnas + k;
				if (idx >= vista.size()) {
					break;
				}
				int cx = gx + k * CELDA;
				int cy = vy + f * CELDA - (int) scroll;
				Item item = vista.get(idx);
				ItemStack pila = new ItemStack(item);
				boolean no = gr.prohibido(pila);
				boolean hov = Ui.sobre(mx, my, cx, cy, CELDA - 2, CELDA - 2) && Ui.sobre(mx, my, vx, vy, vw, vh);
				Ui.rrb(c, cx, cy, CELDA - 2, CELDA - 2, 4, hov ? 0xFF2C282D : (no ? 0xFF2A1518 : Ui.CARTA), no ? ROJO : (hov ? Ui.ORO : Ui.LINEA));
				c.drawItem(pila, cx + 4, cy + 4);
				if (no) {
					c.fill(cx + 2, cy + 2, cx + CELDA - 4, cy + CELDA - 4, 0x66E5484D);
				}
				if (hov) {
					encima = item;
				}
				String id = Registries.ITEM.getId(item).toString();
				zonaLista(cx, cy, CELDA - 2, CELDA - 2, () -> enviar(no ? "permitir" : "prohibir", List.of(id)));
			}
		}
		cerrarLista(c);
		boton(c, mx, my, ox + 16, oy + alto - 32, 120, 22, "Prohibir todo", false, () -> enviar("todo-prohibido", List.of()));
		boton(c, mx, my, ox + 142, oy + alto - 32, 120, 22, "Permitir todo", false, () -> enviar("todo-permitido", List.of()));
		Ui.tx(c, vista.size() + (vista.size() == 1 ? " objeto" : " objetos"), ox + ancho - 100, oy + alto - 18, Ui.GRIS, Ui.CHICA);
		if (encima != null) {
			c.drawTooltip(Ui.tr(), new ItemStack(encima).getName(), mx, my);
		}
	}

	// ---- comandos ----

	private void comandos(DrawContext c, int mx, int my) {
		ReglasDatos.Grupo gr = g();
		boton(c, mx, my, ox + 16, oy + alto - 32, 130, 22, "Permitir todos", false, () -> enviar("cmd-todos", List.of()));
		boton(c, mx, my, ox + 152, oy + alto - 32, 130, 22, "Solo los de chat", false, () -> enviar("cmd-basicos", List.of()));
		int columnas = 5;
		int w = (ancho - 32) / columnas;
		int filas = (raices.size() + columnas - 1) / columnas;
		abrirLista(c, ox + 16, oy + 80, w * columnas, alto - 80 - 40, filas * 28);
		for (int i = 0; i < raices.size(); i++) {
			String nombre = raices.get(i);
			boolean si = gr.comandos.contains(nombre);
			int cx = ox + 16 + (i % columnas) * w;
			int cy = vy + (i / columnas) * 28 - (int) scroll;
			chip(c, mx, my, cx, cy, w - 6, 24, nombre, si, VERDE, true, () -> enviar(si ? "cmd-" : "cmd+", List.of(nombre)));
		}
		cerrarLista(c);
		Ui.tx(c, raices.size() + " comandos", ox + ancho - 100, oy + alto - 18, Ui.GRIS, Ui.CHICA);
	}

	// ---- registro ----

	private void registro(DrawContext c, int mx, int my) {
		long ahora = System.currentTimeMillis();
		if (ahora - ultimoPedido > 3000L) {
			ultimoPedido = ahora;
			pedir();
		}
		chip(c, mx, my, ox + 16, oy + 80, 200, 24, datos.enVivo ? "En vivo: sí" : "En vivo: no", datos.enVivo, VERDE, false,
			() -> enviar(datos.enVivo ? "vivo-off" : "vivo-on", List.of()));
		List<String> nombres = new ArrayList<>(conectados);
		for (String v : datos.vigilados) {
			if (nombres.stream().noneMatch(n -> n.equalsIgnoreCase(v))) {
				nombres.add(v);
			}
		}
		for (int i = 0; i < nombres.size() && i < 12; i++) {
			String n = nombres.get(i);
			boolean si = datos.vigilados.stream().anyMatch(v -> v.equalsIgnoreCase(n));
			chip(c, mx, my, ox + 16, oy + 112 + i * 28, 200, 24, n, si, Ui.ORO, false, () -> enviar(si ? "vig-" : "vig+", List.of(n)));
		}
		int x = ox + 232;
		int w = ancho - 248;
		abrirLista(c, x, oy + 80, w, alto - 80 - 20, registro.size() * 14);
		for (int i = 0; i < registro.size(); i++) {
			String l = registro.get(i);
			int color = l.contains(" agarró ") ? VERDE : Ui.ORO;
			Ui.tx(c, l, x + 4, vy + i * 14 + 8 - (int) scroll, color, Ui.CHICA);
		}
		cerrarLista(c);
		if (registro.isEmpty()) {
			Ui.tx(c, "Sin registros", x + 4, oy + 90, Ui.GRIS, Ui.CHICA);
		}
	}
}
