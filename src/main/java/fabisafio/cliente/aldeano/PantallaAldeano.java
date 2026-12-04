package fabisafio.cliente.aldeano;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fabisafio.aldeano.AldeanoRed;
import fabisafio.cliente.economia.CajeroCliente;
import fabisafio.cliente.ui.Ui;
import fabisafio.economia.FabitaItem;
import java.text.NumberFormat;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * Los tratos del Aldeano Fabisafío. Solo dibuja lo que manda el servidor (nivel, tratos, cuánto queda de cada uno)
 * y le pide acciones; los pagos, los objetos y los usos se deciden allá.
 */
public class PantallaAldeano extends Screen {
	private static final int W = 440;
	private static final int H = 276;
	private static final int FILA = 34;
	private static final int VISIBLES = 6;
	private static final int VERDE = 0xFF58E07A;
	private static final int ROJO = 0xFFFF6B5E;
	private static final int ROJO_BORDE = 0xFF9E2B38;
	private static final NumberFormat FORMATO = NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CL"));

	private final int entidad;
	private JsonObject e = new JsonObject();
	private int desde;
	private int ox;
	private int oy;
	private String aviso = "";
	private long avisoHasta;
	private boolean confirmando;
	private ItemStack tip = ItemStack.EMPTY;

	public PantallaAldeano(int entidad, String json) {
		super(Text.literal("Aldeano Fabisafío"));
		this.entidad = entidad;
		actualizar(json);
	}

	public boolean es(int id) {
		return entidad == id;
	}

	// ---- lo que llega del servidor ----

	private static int n(JsonObject o, String c) {
		JsonElement x = o.get(c);
		return x == null || x.isJsonNull() ? 0 : x.getAsInt();
	}

	private static float f(JsonObject o, String c) {
		JsonElement x = o.get(c);
		return x == null || x.isJsonNull() ? 0.0F : x.getAsFloat();
	}

	private static String s(JsonObject o, String c) {
		JsonElement x = o.get(c);
		return x == null || x.isJsonNull() ? "" : x.getAsString();
	}

	private static boolean b(JsonObject o, String c) {
		JsonElement x = o.get(c);
		return x != null && !x.isJsonNull() && x.getAsBoolean();
	}

	private JsonArray tratos() {
		JsonElement x = e.get("tratos");
		return x != null && x.isJsonArray() ? x.getAsJsonArray() : new JsonArray();
	}

	public void actualizar(String json) {
		JsonObject o;
		try {
			o = JsonParser.parseString(json).getAsJsonObject();
		} catch (RuntimeException ex) {
			return;
		}
		if (b(o, "cerrar")) {
			close();
			return;
		}
		String av = s(o, "aviso");
		if (!av.isEmpty()) {
			aviso = av;
			avisoHasta = System.currentTimeMillis() + 3200L;
			sonar(SoundEvents.ENTITY_VILLAGER_NO, 1.0F);
		} else if (e.size() > 0 && n(o, "nivel") > n(e, "nivel")) {
			aviso = "El aldeano subió a nivel " + n(o, "nivel");
			avisoHasta = System.currentTimeMillis() + 3200L;
			sonar(SoundEvents.ENTITY_PLAYER_LEVELUP, 0.8F);
		}
		e = o;
		desde = Math.max(0, Math.min(desde, tratos().size() - VISIBLES));
	}

	private static String fmt(long v) {
		return FORMATO.format(v);
	}

	private static ItemStack pila(String id, int cantidad) {
		Identifier rl = Identifier.tryParse(id);
		Item item = rl == null ? null : Registries.ITEM.getOrEmpty(rl).orElse(null);
		return item == null ? new ItemStack(Items.BARRIER) : new ItemStack(item, Math.max(1, cantidad));
	}

	private int cuantos(Item item) {
		ClientPlayerEntity p = MinecraftClient.getInstance().player;
		if (p == null) {
			return 0;
		}
		int total = 0;
		for (ItemStack st : p.getInventory().main) {
			if (st.isOf(item)) {
				total += st.getCount();
			}
		}
		for (ItemStack st : p.getInventory().offHand) {
			if (st.isOf(item)) {
				total += st.getCount();
			}
		}
		return total;
	}

	private boolean monedaEnMano() {
		ClientPlayerEntity p = MinecraftClient.getInstance().player;
		return p != null && (p.getMainHandStack().getItem() instanceof FabitaItem || p.getOffHandStack().getItem() instanceof FabitaItem);
	}

	private void sonar(net.minecraft.sound.SoundEvent ev, float tono) {
		MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(ev, tono, 0.7F));
	}

	private void click() {
		MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK.value(), 1.0F));
	}

	private void enviar(String accion) {
		if (ClientPlayNetworking.canSend(AldeanoRed.AccionC2S.ID)) {
			ClientPlayNetworking.send(new AldeanoRed.AccionC2S(entidad, accion));
		}
	}

	// ---- ventana ----

	@Override
	protected void init() {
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
		enviar("cerrar");
		Ui.restaurarEscala();
	}

	@Override
	public void renderBackground(DrawContext c, int mx, int my, float d) {
	}

	private int listaY() {
		return oy + 56;
	}

	private int filaX() {
		return ox + 12;
	}

	private int filaAncho() {
		return W - 36;
	}

	@Override
	public void render(DrawContext c, int mx, int my, float d) {
		c.fill(0, 0, width, height, 0xC00C0B0D);
		tip = ItemStack.EMPTY;
		Ui.rrb(c, ox, oy, W, H, 10, Ui.FONDO, Ui.LINEA);
		int mxl = confirmando ? -1000 : mx;
		int myl = confirmando ? -1000 : my;

		// cabecera
		int nivel = Math.max(1, n(e, "nivel"));
		float progreso = f(e, "progreso");
		Ui.tx(c, "ALDEANO FABISAFÍO", ox + 16, oy + 17, Ui.ORO, Ui.CABECERA);
		Ui.tx(c, "Nivel " + nivel, ox + 16, oy + 33, Ui.GRIS, Ui.CHICA);
		Ui.rr(c, ox + 66, oy + 30, 96, 6, 3, 0xFF262326);
		int lleno = Math.round(96 * progreso);
		if (lleno > 0) {
			Ui.rr(c, ox + 66, oy + 30, Math.max(3, lleno), 6, 3, Ui.ORO);
		}
		Ui.tx(c, (int) Math.floor(progreso * 100.0F) + " %", ox + 168, oy + 33, Ui.GRIS, Ui.CHICA);
		boolean hovCerrar = Ui.sobre(mxl, myl, ox + W - 86, oy + 10, 70, 19);
		Ui.rrb(c, ox + W - 86, oy + 10, 70, 19, 6, hovCerrar ? 0xFF2C282D : Ui.CARTA2, Ui.LINEA);
		Ui.txc(c, "Cerrar", ox + W - 51, oy + 20, Ui.TXT, Ui.SEMI);
		if (b(e, "op")) {
			boolean hov = Ui.sobre(mxl, myl, ox + W - 206, oy + 10, 112, 19);
			Ui.rrb(c, ox + W - 206, oy + 10, 112, 19, 6, hov ? 0xFF5E1A23 : 0xFF4A141B, ROJO_BORDE);
			Ui.txc(c, "Volver a bloque", ox + W - 150, oy + 20, 0xFFFFC4CA, Ui.SEMI);
		}
		String saldo = fmt(CajeroCliente.saldo);
		int sx = ox + W - 16 - Ui.ancho(saldo, Ui.H2) - CajeroCliente.FICHA - 4;
		c.drawTexture(CajeroCliente.icono(2), sx, oy + 29, 0.0F, 0.0F, CajeroCliente.FICHA, CajeroCliente.FICHA, CajeroCliente.FICHA, CajeroCliente.FICHA);
		Ui.tx(c, saldo, sx + CajeroCliente.FICHA + 4, oy + 36, Ui.ORO, Ui.H2);
		c.fill(ox + 1, oy + 46, ox + W - 1, oy + 47, Ui.LINEA);

		// tratos
		JsonArray ts = tratos();
		boolean monedas = monedaEnMano();
		for (int i = 0; i < VISIBLES && i + desde < ts.size(); i++) {
			fila(c, ts.get(i + desde).getAsJsonObject(), filaX(), listaY() + i * FILA, nivel, monedas, mxl, myl);
		}
		if (ts.isEmpty()) {
			Ui.txc(c, "Este aldeano no tiene tratos", ox + W / 2, oy + 130, Ui.GRIS, Ui.MEDIO);
		}
		if (ts.size() > VISIBLES) {
			int alto = FILA * VISIBLES - 4;
			int barra = Math.max(16, alto * VISIBLES / ts.size());
			int by = listaY() + (alto - barra) * desde / (ts.size() - VISIBLES);
			Ui.rr(c, ox + W - 20, listaY(), 3, alto, 1, 0xFF262326);
			Ui.rr(c, ox + W - 20, by, 3, barra, 1, Ui.GRIS);
		}

		// pie
		c.fill(ox + 1, oy + H - 30, ox + W - 1, oy + H - 29, Ui.LINEA);
		if (System.currentTimeMillis() < avisoHasta) {
			Ui.tx(c, aviso, ox + 16, oy + H - 15, aviso.startsWith("El aldeano subió") ? VERDE : ROJO, Ui.SEMI);
		} else {
			Ui.tx(c, monedas ? "Pagas con tus monedas." : "Pagas con tu saldo (con una moneda en la mano, con monedas).", ox + 16, oy + H - 15, Ui.GRIS, Ui.CHICA);
			Ui.txd(c, "Los usos se reponen con el tiempo", ox + W - 16, oy + H - 15, Ui.TENUE, Ui.CHICA);
		}

		if (confirmando) {
			dialogo(c, mx, my);
		} else if (!tip.isEmpty()) {
			c.drawItemTooltip(textRenderer, tip, mx, my);
		}
		super.render(c, mx, my, d);
	}

	private void fila(DrawContext c, JsonObject t, int x, int y, int nivel, boolean monedas, int mx, int my) {
		boolean compra = !"venta".equals(s(t, "tipo"));
		int nt = n(t, "nivel");
		boolean bloqueado = nt > nivel;
		int quedan = n(t, "quedan");
		int usos = Math.max(1, n(t, "usos"));
		boolean agotado = quedan <= 0;
		boolean ok = !bloqueado && !agotado;
		int w = filaAncho();
		int h = FILA - 4;
		boolean hov = ok && Ui.sobre(mx, my, x, y, w, h);
		int color = compra ? 0xFF3C6A4A : 0xFF6B5420;
		Ui.rrb(c, x, y, w, h, 6, hov ? 0xFF2C282D : Ui.CARTA, ok ? color : Ui.LINEA);
		int cy = y + h / 2;
		Ui.tx(c, compra ? "COMPRAR" : "VENDER", x + 10, cy, ok ? (compra ? VERDE : Ui.ORO) : Ui.TENUE, Ui.SEMI);

		ItemStack st = pila(s(t, "item"), n(t, "n"));
		long precio = n(t, "precio");
		boolean falta;
		if (compra) {
			falta = !monedas && CajeroCliente.saldo < precio;
		} else {
			falta = cuantos(st.getItem()) < st.getCount();
		}
		int xi = compra ? x + 218 : x + 80;
		int xp = compra ? x + 84 : x + 266;
		// el objeto
		c.drawItem(st, xi, y + (h - 16) / 2);
		if (Ui.sobre(mx, my, xi - 2, y + 2, 20, h - 4)) {
			tip = st;
		}
		String nombre = st.getItem().getName().getString();
		int maxNombre = compra ? 150 : 118;
		while (nombre.length() > 3 && Ui.ancho(st.getCount() + "× " + nombre, Ui.MEDIO) > maxNombre) {
			nombre = nombre.substring(0, nombre.length() - 2);
		}
		boolean lleva = compra || !falta;
		Ui.tx(c, st.getCount() + "× " + nombre, xi + 22, cy, ok ? (lleva ? Ui.TXT : ROJO) : Ui.TENUE, Ui.MEDIO);
		// las fabitas
		c.drawTexture(CajeroCliente.icono(2), xp, cy - 6, 0.0F, 0.0F, CajeroCliente.FICHA, CajeroCliente.FICHA, CajeroCliente.FICHA, CajeroCliente.FICHA);
		Ui.tx(c, fmt(precio), xp + 16, cy, ok ? (compra && falta ? ROJO : Ui.ORO) : Ui.TENUE, Ui.H2);
		// la flecha
		int ax = compra ? x + 192 : x + 232;
		Ui.txc(c, "›", ax, cy, ok ? Ui.GRIS : Ui.TENUE, Ui.H2);

		if (bloqueado) {
			Ui.txd(c, "Nivel " + nt, x + w - 10, cy, 0xFFE0B040, Ui.SEMI);
		} else if (agotado) {
			Ui.txd(c, "Agotado", x + w - 10, cy, ROJO, Ui.SEMI);
		} else {
			Ui.txd(c, "quedan " + quedan + "/" + usos, x + w - 10, cy, Ui.GRIS, Ui.CHICA);
		}
		if (bloqueado) {
			c.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0x55000000);
		}
	}

	private int dx() {
		return ox + W / 2 - 100;
	}

	private int dy() {
		return oy + 94;
	}

	private void dialogo(DrawContext c, int mx, int my) {
		int x = dx();
		int y = dy();
		c.getMatrices().push();
		c.getMatrices().translate(0.0F, 0.0F, 300.0F);
		c.fill(ox, oy, ox + W, oy + H, 0xB0000000);
		Ui.rrb(c, x, y, 200, 92, 8, Ui.CARTA, ROJO_BORDE);
		Ui.txc(c, "Volver a bloque", x + 100, y + 14, ROJO, Ui.H2);
		Ui.txc(c, "El aldeano perderá su nivel y sus usos.", x + 100, y + 34, Ui.TXT, Ui.CHICA);
		Ui.txc(c, "Al activarlo saldrá con otra lista.", x + 100, y + 47, Ui.GRIS, Ui.CHICA);
		boolean hc = Ui.sobre(mx, my, x + 14, y + 64, 80, 20);
		Ui.rrb(c, x + 14, y + 64, 80, 20, 6, hc ? 0xFF5E1A23 : 0xFF4A141B, ROJO_BORDE);
		Ui.txc(c, "Confirmar", x + 54, y + 74, 0xFFFFC4CA, Ui.SEMI);
		boolean hn = Ui.sobre(mx, my, x + 106, y + 64, 80, 20);
		Ui.rrb(c, x + 106, y + 64, 80, 20, 6, hn ? 0xFF2C282D : Ui.CARTA2, Ui.LINEA);
		Ui.txc(c, "Cancelar", x + 146, y + 74, Ui.TXT, Ui.SEMI);
		c.getMatrices().pop();
	}

	@Override
	public boolean mouseClicked(double mx, double my, int b) {
		if (b != 0) {
			return super.mouseClicked(mx, my, b);
		}
		if (confirmando) {
			int x = dx();
			int y = dy();
			if (Ui.sobre(mx, my, x + 14, y + 64, 80, 20)) {
				click();
				confirmando = false;
				enviar("regenerar");
			} else if (Ui.sobre(mx, my, x + 106, y + 64, 80, 20)) {
				click();
				confirmando = false;
			}
			return true;
		}
		if (Ui.sobre(mx, my, ox + W - 86, oy + 10, 70, 19)) {
			click();
			close();
			return true;
		}
		if (b(e, "op") && Ui.sobre(mx, my, ox + W - 206, oy + 10, 112, 19)) {
			click();
			confirmando = true;
			return true;
		}
		JsonArray ts = tratos();
		int nivel = Math.max(1, n(e, "nivel"));
		for (int i = 0; i < VISIBLES && i + desde < ts.size(); i++) {
			if (Ui.sobre(mx, my, filaX(), listaY() + i * FILA, filaAncho(), FILA - 4)) {
				JsonObject t = ts.get(i + desde).getAsJsonObject();
				if (n(t, "nivel") <= nivel && n(t, "quedan") > 0) {
					click();
					enviar("tratar:" + (i + desde));
				}
				return true;
			}
		}
		return super.mouseClicked(mx, my, b);
	}

	@Override
	public boolean keyPressed(int tecla, int codigo, int mods) {
		if (confirmando) {
			if (tecla == 256) {
				confirmando = false;
			}
			return true;
		}
		return super.keyPressed(tecla, codigo, mods);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double h, double v) {
		if (!confirmando && Ui.sobre(mx, my, ox, listaY(), W, FILA * VISIBLES)) {
			desde = Math.max(0, Math.min(Math.max(0, tratos().size() - VISIBLES), desde - (int) Math.signum(v)));
			return true;
		}
		return super.mouseScrolled(mx, my, h, v);
	}
}
