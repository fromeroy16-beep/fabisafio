package fabisafio.cliente.ui;

import fabisafio.economia.Fabitas;
import fabisafio.economia.casino.ConfigTragamonedas;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Para elegir un objeto de todos los que hay (con búsqueda). */
public class PantallaObjeto extends PantallaEditor {
	private static final int CELDA = 26;
	private final Consumer<String> alElegir;
	private final boolean comodin;
	private final boolean fabitas;
	private final List<Item> todos = new ArrayList<>();
	private List<Item> vista = new ArrayList<>();
	private TextFieldWidget busqueda;
	/** Para filtrar por mod: "" son todos. */
	private final List<String> mods = new ArrayList<>();
	private int modElegido;

	public PantallaObjeto(Screen padre, String titulo, boolean comodin, boolean fabitas, Consumer<String> alElegir) {
		super(titulo, padre, 560, 380);
		this.alElegir = alElegir;
		this.comodin = comodin;
		this.fabitas = fabitas;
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

	/** El objeto (o la moneda de fabitas) que representa un id del editor. */
	public static ItemStack pila(String id) {
		if (id == null || ConfigTragamonedas.COMODIN.equals(id)) {
			return ItemStack.EMPTY;
		}
		if (ConfigTragamonedas.FABITAS.equals(id)) {
			return new ItemStack(Fabitas.DE_100);
		}
		Identifier rl = Identifier.tryParse(id);
		Item item = rl == null ? null : Registries.ITEM.getOrEmpty(rl).orElse(null);
		return item == null ? new ItemStack(Items.BARRIER) : new ItemStack(item);
	}

	public static String nombre(String id) {
		if (id == null || ConfigTragamonedas.COMODIN.equals(id)) {
			return "Cualquiera";
		}
		if (ConfigTragamonedas.FABITAS.equals(id)) {
			return "Fabitas";
		}
		return pila(id).getName().getString();
	}

	@Override
	protected void init() {
		super.init();
		busqueda = new TextFieldWidget(textRenderer, ox + 24, oy + 49, 240, 14, Text.literal("Buscar"));
		busqueda.setDrawsBackground(false);
		busqueda.setMaxLength(40);
		busqueda.setPlaceholder(Text.literal("Buscar objeto…"));
		busqueda.setChangedListener(this::filtrar);
		addDrawableChild(busqueda);
		setInitialFocus(busqueda);
	}

	private void filtrar(String texto) {
		String q = texto.trim().toLowerCase(Locale.ROOT);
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

	private void elegir(String id) {
		alElegir.accept(id);
		close();
	}

	@Override
	protected void dibujar(DrawContext c, int mx, int my, float d) {
		cabecera(c, "ELEGIR OBJETO", "Haz clic en el que quieras");
		boton(c, mx, my, ox + ancho - 84, oy + 8, 68, 19, "Volver", false, this::close);
		Ui.rrb(c, ox + 16, oy + 44, 252, 24, 7, Ui.CARTA, Ui.LINEA);
		int x = ox + 282;
		if (comodin) {
			chip(c, mx, my, x, oy + 44, 100, 24, "Cualquiera", false, Ui.ORO, false, () -> elegir(ConfigTragamonedas.COMODIN));
			x += 108;
		}
		if (fabitas) {
			chip(c, mx, my, x, oy + 44, 100, 24, "Fabitas", false, Ui.ORO, false, () -> elegir(ConfigTragamonedas.FABITAS));
			c.drawItem(new ItemStack(Fabitas.DE_100), x + 4, oy + 48);
		}
		if (mods.size() > 2) {
			String mod = mods.get(modElegido);
			chip(c, mx, my, ox + ancho - 136, oy + 44, 120, 24, mod.isEmpty() ? "Mod: todos" : "Mod: " + mod, !mod.isEmpty(), Ui.ORO, false, () -> {
				modElegido = (modElegido + 1) % mods.size();
				filtrar(busqueda.getText());
			});
		}
		int columnas = (ancho - 40) / CELDA;
		int filas = (vista.size() + columnas - 1) / columnas;
		int gx = ox + 16;
		abrirLista(c, gx, oy + 80, columnas * CELDA, alto - 80 - 36, filas * CELDA);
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
				boolean hov = Ui.sobre(mx, my, cx, cy, CELDA - 2, CELDA - 2) && Ui.sobre(mx, my, vx, vy, vw, vh);
				Ui.rrb(c, cx, cy, CELDA - 2, CELDA - 2, 4, hov ? 0xFF2C282D : Ui.CARTA, hov ? Ui.ORO : Ui.LINEA);
				Item item = vista.get(idx);
				c.drawItem(new ItemStack(item), cx + 4, cy + 4);
				if (hov) {
					encima = item;
				}
				zonaLista(cx, cy, CELDA - 2, CELDA - 2, () -> elegir(Registries.ITEM.getId(item).toString()));
			}
		}
		cerrarLista(c);
		Ui.tx(c, vista.size() + (vista.size() == 1 ? " objeto" : " objetos"), ox + 16, oy + alto - 18, Ui.GRIS, Ui.CHICA);
		if (encima != null) {
			c.drawTooltip(Ui.tr(), new ItemStack(encima).getName(), mx, my);
		}
	}
}
