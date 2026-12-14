package fabisafio.cliente.aldeano;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fabisafio.aldeano.AldeanoRed;
import fabisafio.cliente.economia.CajeroCliente;
import fabisafio.cliente.ui.Ui;
import fabisafio.economia.FabitaItem;
import fabisafio.economia.Fabitas;
import java.text.NumberFormat;
import java.util.List;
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
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * Los tratos del Aldeano Fabisafío, con la disposición del aldeano normal (y del Phora del prototipo): la lista a la izquierda, las casillas
 * del trato elegido, el resultado, el nivel y el inventario. Solo dibuja lo que manda el servidor y le pide acciones; los pagos,
 * los objetos y los usos se deciden allá.
 */
public class PantallaAldeano extends Screen {
	private static final int W = 302;
	private static final int H = 166;
	private static final int FILAS = 7;
	private static final int TINTA = 0xFF3A3638;
	private static final int GRIS = 0xFF6E6A62;
	private static final int VERDE = 0xFF168A3A;
	private static final int ROJO = 0xFFC82838;
	private static final int ORO = 0xFFF2B83A;
	private static final NumberFormat FORMATO = NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CL"));
	private static final Identifier FONDO = tex("fondo");
	private static final Identifier FILA_BLOQUEADA = tex("fila_bloqueada");
	private static final Identifier REGENERAR = tex("regenerar");
	private static final Identifier REGENERAR_ROJO = tex("regenerar_rojo");

	private final int entidad;
	private JsonObject e = new JsonObject();
	private int desde;
	private int elegido = -1;
	private int gx;
	private int gy;
	private String aviso = "";
	private long avisoHasta;
	private boolean avisoBueno;
	private boolean confirmando;
	private boolean primera = true;

	public PantallaAldeano(int entidad, String json) {
		super(Text.literal("Aldeano Fabisafío"));
		this.entidad = entidad;
		actualizar(json);
	}

	private static Identifier tex(String n) {
		return Identifier.of("fabisafio", "textures/gui/aldeano/" + n + ".png");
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

	private JsonObject trato(int i) {
		JsonArray ts = tratos();
		return i >= 0 && i < ts.size() ? ts.get(i).getAsJsonObject() : null;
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
			poner(av, false);
			sonar(SoundEvents.ENTITY_VILLAGER_NO, 1.0F);
		} else if (!primera && n(o, "nivel") > n(e, "nivel")) {
			poner("El aldeano subió a nivel " + n(o, "nivel"), true);
			sonar(SoundEvents.ENTITY_PLAYER_LEVELUP, 0.8F);
		} else if (!primera) {
			sonar(SoundEvents.ENTITY_VILLAGER_YES, 1.0F);
		}
		e = o;
		int total = tratos().size();
		desde = Math.max(0, Math.min(desde, total - FILAS));
		if (primera && total > 0) {
			elegido = 0;
		}
		if (elegido >= total) {
			elegido = total - 1;
		}
		primera = false;
	}

	/** Algún trato ya usó algo de sus usos. */
	private boolean hayGasto() {
		for (int i = 0; i < tratos().size(); i++) {
			JsonObject t = trato(i);
			if (t != null && n(t, "quedan") < n(t, "usos")) {
				return true;
			}
		}
		return false;
	}

	private void poner(String texto, boolean bueno) {
		aviso = texto;
		avisoBueno = bueno;
		avisoHasta = System.currentTimeMillis() + 3200L;
	}

	private static String fmt(long v) {
		return FORMATO.format(v);
	}

	private static String compacto(long v) {
		if (v < 1000L) {
			return String.valueOf(v);
		}
		double k = v / 1000.0;
		String t = String.format(Locale.forLanguageTag("es-CL"), v % 1000L == 0L ? "%.0f" : "%.1f", k);
		return t + "k";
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

	/** Lo que valen las monedas que lleva en el inventario (con eso se paga). */
	private long monedas() {
		ClientPlayerEntity p = MinecraftClient.getInstance().player;
		if (p == null) {
			return 0L;
		}
		long t = 0L;
		for (ItemStack s : p.getInventory().main) {
			if (s.getItem() instanceof FabitaItem f) {
				t += f.valor() * s.getCount();
			}
		}
		for (ItemStack s : p.getInventory().offHand) {
			if (s.getItem() instanceof FabitaItem f) {
				t += f.valor() * s.getCount();
			}
		}
		return t;
	}

	private void sonar(SoundEvent ev, float tono) {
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
		Ui.ajustarEscala(this, W + 20, H + 40);
		gx = (width - W) / 2;
		gy = (height - H) / 2;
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

	private boolean sobre(double mx, double my, int x, int y, int w, int h) {
		return mx >= gx + x && my >= gy + y && mx < gx + x + w && my < gy + y + h;
	}

	/** Lo que paga el jugador y lo que recibe, como pilas para dibujar. */
	private ItemStack pilaFabitas(int precio) {
		return new ItemStack(Fabitas.DE_1);
	}

	private void objeto(DrawContext c, ItemStack st, String texto, int x, int y, boolean opaco) {
		c.drawItem(st, x, y);
		c.drawItemInSlot(textRenderer, st, x, y, texto);
		if (!opaco) {
			c.fill(x, y, x + 16, y + 16, 0x66E3E0D9);
		}
	}

	@Override
	public void render(DrawContext c, int mx, int my, float d) {
		super.render(c, mx, my, d);
		int mxl = confirmando ? -1000 : mx;
		int myl = confirmando ? -1000 : my;
		ItemStack tip = ItemStack.EMPTY;
		String tipTexto = null;
		c.drawTexture(FONDO, gx, gy, 0.0F, 0.0F, W, H, W, H);
		String titulo = "Aldeano Fabisafío";
		c.drawText(textRenderer, titulo, gx + 138 - textRenderer.getWidth(titulo) / 2, gy - 12, 0xFFFFFFFF, true);

		int nivel = Math.max(1, n(e, "nivel"));
		float progreso = f(e, "progreso");
		boolean op = b(e, "op");
		// nivel y experiencia
		int lleno = Math.round(64.0F * progreso);
		c.fill(gx + 5, gy + 6, gx + 5 + lleno, gy + 11, nivel < 2 ? 0xFFF2B83A : 0xFF1EC84A);
		c.fill(gx + 149, gy + 19, gx + 149 + Math.round(90.0F * progreso), gy + 25, ORO);
		c.drawText(textRenderer, "Nivel " + nivel, gx + 149, gy + 8, TINTA, false);
		String pct = (int) Math.floor(progreso * 100.0F) + "%";
		float k = textRenderer.getWidth(pct) > 18 ? 0.75F : 1.0F;
		c.getMatrices().push();
		c.getMatrices().translate(gx + 292, gy + 10, 0.0F);
		c.getMatrices().scale(k, k, 1.0F);
		c.drawText(textRenderer, pct, -textRenderer.getWidth(pct) / 2, -4, TINTA, false);
		c.getMatrices().pop();
		// saldo
		String saldo = fmt(monedas());
		int sx = gx + 262 - textRenderer.getWidth(saldo);
		c.drawText(textRenderer, saldo, sx, gy + 8, 0xFFA8761A, false);
		c.drawTexture(CajeroCliente.icono(2), sx - 14, gy + 6, 0.0F, 0.0F, CajeroCliente.FICHA, CajeroCliente.FICHA, CajeroCliente.FICHA, CajeroCliente.FICHA);
		if (op) {
			c.drawTexture(confirmando ? REGENERAR_ROJO : REGENERAR, gx + 72, gy + 3, 0.0F, 0.0F, 10, 10, 10, 10);
		}
		// recargar los usos (cualquiera, paga fabitas): la ficha chica; apagada si no hay nada que recargar
		boolean hayGasto = hayGasto();
		c.getMatrices().push();
		c.getMatrices().translate(gx + 85, gy + 3, 0.0F);
		float ke = 10.0F / CajeroCliente.FICHA;
		c.getMatrices().scale(ke, ke, 1.0F);
		c.drawTexture(CajeroCliente.icono(2), 0, 0, 0.0F, 0.0F, CajeroCliente.FICHA, CajeroCliente.FICHA, CajeroCliente.FICHA, CajeroCliente.FICHA);
		if (!hayGasto) {
			c.fill(0, 0, CajeroCliente.FICHA, CajeroCliente.FICHA, 0xAA2A2830);
		}
		c.getMatrices().pop();
		c.drawText(textRenderer, "Inventario", gx + 107, gy + 72, GRIS, false);

		// lista de tratos
		JsonArray ts = tratos();
		long monedas = monedas();
		for (int fl = 0; fl < FILAS && fl + desde < ts.size(); fl++) {
			int i = fl + desde;
			JsonObject t = ts.get(i).getAsJsonObject();
			int fy = gy + 16 + 20 * fl;
			boolean compra = !"venta".equals(s(t, "tipo"));
			boolean bloqueado = n(t, "nivel") > nivel;
			boolean agotado = n(t, "quedan") <= 0;
			boolean ok = !bloqueado && !agotado;
			boolean sel = i == elegido && ok;
			boolean hov = ok && !confirmando && sobre(mxl, myl, 5, 16 + 20 * fl, 88, 20);
			if (bloqueado) {
				c.drawTexture(FILA_BLOQUEADA, gx + 5, fy, 0.0F, 0.0F, 88, 20, 88, 20);
			} else {
				c.fill(gx + 5, fy, gx + 93, fy + 20, 0xFFC9C5BC);
				c.fill(gx + 6, fy + 1, gx + 92, fy + 19, agotado ? 0xFFE3E0D9 : (sel || hov ? 0xFFFFF1CC : 0xFFFAF9F6));
				c.fill(gx + 6, fy + 1, gx + 8, fy + 19, compra ? 0xFF1EC84A : 0xFFF2B83A);
			}
			ItemStack st = pila(s(t, "item"), n(t, "n"));
			int precio = n(t, "precio");
			ItemStack mon = pilaFabitas(precio);
			boolean claro = !bloqueado;
			if (compra) {
				objeto(c, mon, compacto(precio), gx + 9, fy + 2, claro);
				objeto(c, st, st.getCount() > 1 ? null : "", gx + 70, fy + 2, claro);
			} else {
				objeto(c, st, st.getCount() > 1 ? null : "", gx + 9, fy + 2, claro);
				objeto(c, mon, compacto(precio), gx + 70, fy + 2, claro);
			}
			String medio = bloqueado ? "Nv " + n(t, "nivel") : (agotado ? "✖" : ">");
			int col = bloqueado ? 0xFFB07818 : (agotado ? ROJO : GRIS);
			c.drawText(textRenderer, medio, gx + 47 - textRenderer.getWidth(medio) / 2, fy + 6, col, false);
			if (!confirmando) {
				if (sobre(mx, my, 9, 16 + 20 * fl + 2, 16, 16)) {
					if (compra) {
						tipTexto = fmt(precio) + (precio == 1 ? " fabita" : " fabitas");
					} else {
						tip = st;
					}
				} else if (sobre(mx, my, 70, 16 + 20 * fl + 2, 16, 16)) {
					if (compra) {
						tip = st;
					} else {
						tipTexto = fmt(precio) + (precio == 1 ? " fabita" : " fabitas");
					}
				}
			}
		}
		if (ts.isEmpty()) {
			c.drawText(textRenderer, "Sin tratos", gx + 49 - textRenderer.getWidth("Sin tratos") / 2, gy + 80, GRIS, false);
		}
		if (ts.size() > FILAS) {
			int alto = Math.max(8, 980 / ts.size());
			int pos = (140 - alto) * desde / (ts.size() - FILAS);
			c.fill(gx + 94, gy + 16 + pos, gx + 96, gy + 16 + pos + alto, 0xFF9C988F);
		}

		// el trato elegido: casilla de pago, flecha y resultado
		JsonObject t = trato(elegido);
		boolean puede = false;
		boolean falta = false;
		if (t != null) {
			boolean compra = !"venta".equals(s(t, "tipo"));
			boolean bloqueado = n(t, "nivel") > nivel;
			boolean agotado = n(t, "quedan") <= 0;
			ItemStack st = pila(s(t, "item"), n(t, "n"));
			int precio = n(t, "precio");
			ItemStack mon = pilaFabitas(precio);
			falta = compra ? monedas < precio : cuantos(st.getItem()) < st.getCount();
			puede = !bloqueado && !agotado && !falta;
			if (compra) {
				objeto(c, mon, compacto(precio), gx + 135, gy + 37, true);
				objeto(c, st, st.getCount() > 1 ? null : "", gx + 219, gy + 37, true);
			} else {
				objeto(c, st, st.getCount() > 1 ? null : "", gx + 135, gy + 37, true);
				objeto(c, mon, compacto(precio), gx + 219, gy + 37, true);
			}
			if (falta) {
				c.fill(gx + 135, gy + 37, gx + 151, gy + 53, 0x66FF3040);
			}
			if (!puede) {
				c.drawText(textRenderer, "✖", gx + 197 - textRenderer.getWidth("✖") / 2, gy + 41, ROJO, false);
			}
			if (!confirmando) {
				if (sobre(mx, my, 135, 37, 16, 16)) {
					if (compra) {
						tipTexto = fmt(precio) + (precio == 1 ? " fabita" : " fabitas");
					} else {
						tip = st;
					}
				} else if (sobre(mx, my, 219, 37, 16, 16)) {
					if (puede) {
						c.fill(gx + 219, gy + 37, gx + 235, gy + 53, 0x88FFFFFF);
					}
					if (compra) {
						tip = st;
					} else {
						tipTexto = fmt(precio) + (precio == 1 ? " fabita" : " fabitas");
					}
				}
			}
			String usos = bloqueado ? "Se abre en nivel " + n(t, "nivel") : (agotado ? "Agotado por ahora" : "Quedan " + n(t, "quedan") + " de " + Math.max(1, n(t, "usos")));
			c.drawText(textRenderer, usos, gx + 106, gy + 56, bloqueado ? 0xFFB07818 : (agotado ? ROJO : GRIS), false);
		}
		if (System.currentTimeMillis() < avisoHasta) {
			c.fill(gx + 104, gy + 53, gx + 266, gy + 64, 0xFFFAF9F6);
			c.drawText(textRenderer, aviso, gx + 106, gy + 56, avisoBueno ? VERDE : ROJO, false);
		}

		// inventario (solo se mira)
		ClientPlayerEntity jug = MinecraftClient.getInstance().player;
		if (jug != null) {
			Item vende = t != null && "venta".equals(s(t, "tipo")) ? pila(s(t, "item"), 1).getItem() : null;
			for (int fl = 0; fl < 4; fl++) {
				for (int col = 0; col < 9; col++) {
					int idx = fl == 3 ? col : 9 + fl * 9 + col;
					ItemStack st = jug.getInventory().main.get(idx);
					int ix = gx + 107 + 18 * col;
					int iy = gy + (fl == 3 ? 142 : 84 + 18 * fl);
					if (vende != null && st.isOf(vende)) {
						c.fill(ix, iy, ix + 16, iy + 16, 0x66F2B83A);
					}
					if (!st.isEmpty()) {
						c.drawItem(st, ix, iy);
						c.drawItemInSlot(textRenderer, st, ix, iy);
						if (!confirmando && tip.isEmpty() && tipTexto == null && mx >= ix && my >= iy && mx < ix + 16 && my < iy + 16) {
							tip = st;
						}
					}
				}
			}
		}

		if (op && !confirmando && sobre(mx, my, 72, 3, 10, 10)) {
			c.drawTooltip(textRenderer, List.of(Text.literal("Volver a bloque: " + fmt(n(e, "pBloque")) + " fab"), Text.literal("Sale otra lista al activarlo")), mx, my);
		}
		if (!confirmando && sobre(mx, my, 85, 3, 10, 10)) {
			c.drawTooltip(textRenderer, List.of(Text.literal("Recargar los usos: " + fmt(n(e, "pRecarga")) + " fab")), mx, my);
		}
		if (confirmando) {
			dialogo(c, mx, my);
		} else if (!tip.isEmpty()) {
			c.drawItemTooltip(textRenderer, tip, mx, my);
		} else if (tipTexto != null) {
			c.drawTooltip(textRenderer, Text.literal(tipTexto), mx, my);
		}
	}

	private int dx() {
		return gx + 66;
	}

	private int dy() {
		return gy + 36;
	}

	private void dialogo(DrawContext c, int mx, int my) {
		int x = dx();
		int y = dy();
		c.getMatrices().push();
		c.getMatrices().translate(0.0F, 0.0F, 300.0F);
		c.fill(gx, gy, gx + 276, gy + H, 0xB0000000);
		int ancho = 160;
		int caja = x + 72 - ancho / 2;
		c.fill(caja, y, caja + ancho, y + 72, 0xFFFAF9F6);
		c.drawBorder(caja, y, ancho, 72, 0xFFC82838);
		c.drawCenteredTextWithShadow(textRenderer, "¡ADVERTENCIA!", x + 72, y + 7, 0xFFC82838);
		c.drawText(textRenderer, "El aldeano perderá su nivel", x + 72 - textRenderer.getWidth("El aldeano perderá su nivel") / 2, y + 21, TINTA, false);
		String cuesta = "y sus usos. Cuesta " + fmt(n(e, "pBloque")) + " fab";
		c.drawText(textRenderer, cuesta, x + 72 - textRenderer.getWidth(cuesta) / 2, y + 31, TINTA, false);
		boton(c, x + 14, y + 48, "Confirmar", 0xFFFFD8DC, 0xFFC82838, mx, my);
		boton(c, x + 82, y + 48, "Cancelar", 0xFFE3E0D9, 0xFF8C887F, mx, my);
		c.getMatrices().pop();
	}

	private void boton(DrawContext c, int x, int y, String texto, int fondo, int borde, int mx, int my) {
		boolean encima = mx >= x && my >= y && mx < x + 48 && my < y + 14;
		c.fill(x, y, x + 48, y + 14, fondo);
		c.drawBorder(x, y, 48, 14, encima ? 0xFF000000 : borde);
		c.drawText(textRenderer, texto, x + 24 - textRenderer.getWidth(texto) / 2, y + 3, TINTA, false);
	}

	@Override
	public boolean mouseClicked(double mx, double my, int b) {
		if (b != 0) {
			return super.mouseClicked(mx, my, b);
		}
		if (confirmando) {
			int x = dx();
			int y = dy();
			if (mx >= x + 14 && mx < x + 62 && my >= y + 48 && my < y + 62) {
				click();
				confirmando = false;
				enviar("regenerar");
			} else if (mx >= x + 82 && mx < x + 130 && my >= y + 48 && my < y + 62) {
				click();
				confirmando = false;
			}
			return true;
		}
		if (b(e, "op") && sobre(mx, my, 72, 3, 10, 10)) {
			click();
			confirmando = true;
			return true;
		}
		if (sobre(mx, my, 85, 3, 10, 10)) {
			if (hayGasto()) {
				click();
				enviar("recargar");
			}
			return true;
		}
		int nivel = Math.max(1, n(e, "nivel"));
		for (int fl = 0; fl < FILAS && fl + desde < tratos().size(); fl++) {
			if (sobre(mx, my, 5, 16 + 20 * fl, 88, 20)) {
				JsonObject t = trato(fl + desde);
				if (n(t, "nivel") <= nivel && n(t, "quedan") > 0) {
					click();
					elegido = fl + desde;
				}
				return true;
			}
		}
		// el resultado: hacer el trato
		if (sobre(mx, my, 218, 36, 18, 18)) {
			JsonObject t = trato(elegido);
			if (t != null && n(t, "nivel") <= nivel && n(t, "quedan") > 0) {
				enviar("tratar:" + elegido);
			}
			return true;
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
		if (!confirmando && sobre(mx, my, 0, 16, 98, 140)) {
			desde = Math.max(0, Math.min(Math.max(0, tratos().size() - FILAS), desde - (int) Math.signum(v)));
			return true;
		}
		return super.mouseScrolled(mx, my, h, v);
	}
}
