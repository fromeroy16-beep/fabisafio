package fabisafio.cliente.economia;

import com.mojang.blaze3d.systems.RenderSystem;
import fabisafio.cliente.ui.EscalaGui;
import fabisafio.economia.CajeroRed;
import fabisafio.economia.Fabitas;
import java.util.Arrays;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.Window;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** La pantalla del cajero: ingresar o sacar monedas. Solo dibuja y pide; las cuentas las hace el servidor. */
public class PantallaCajero extends Screen {
	private static final Identifier MARCO = CajeroCliente.tex("marco");
	private static final Identifier BOTON = CajeroCliente.tex("boton");
	private static final Identifier FICHAS = CajeroCliente.tex("fichas");
	private static final Identifier FLECHA_ARRIBA = CajeroCliente.tex("flecha_arriba");
	private static final Identifier FLECHA_ABAJO = CajeroCliente.tex("flecha_abajo");
	private static final int W = 176;
	private static final int H = 176;
	private static final int BTN_W = 61;
	private static final int BTN_H = 16;
	private static final int FLECHA_W = 12;
	private static final int FLECHA_H = 10;
	private static final int[] COLX = {51, 87, 124};
	private static final int FLECHA_ARRIBA_Y = 56;
	private static final int FILA_Y = 70;
	private static final int FLECHA_ABAJO_Y = 87;
	private static final int ORO = -19456;
	private static final int BTN_MENU_Y = 132;
	private static final int BTN_OK_X = 57;
	private static final int BTN_OK_Y = 140;

	private enum Modo {
		MENU,
		SACAR,
		INGRESAR
	}

	private final BlockPos pos;
	private Modo modo = Modo.MENU;
	private final int[] cant = new int[3];
	private String mensaje = "";
	private boolean mensajeOk;
	private long mensajeHasta;
	private long bloqueadoHasta;
	private int mantenerCol = -1;
	private int mantenerDir;
	private int mantenerTicks;
	private double gs = 1.0;
	private int k = 1;
	private int px0;
	private int py0;

	public PantallaCajero(BlockPos pos) {
		super(Text.literal("Cajero"));
		this.pos = pos;
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	private void medir() {
		Window ventana = MinecraftClient.getInstance().getWindow();
		gs = ventana.getScaleFactor();
		int kAlto = (int) Math.floor(0.8 * ventana.getFramebufferHeight() / H);
		int kAncho = (int) Math.floor(0.9 * ventana.getFramebufferWidth() / W);
		k = Math.max(1, Math.min(kAlto, kAncho));
		px0 = (ventana.getFramebufferWidth() - W * k) / 2;
		py0 = (ventana.getFramebufferHeight() - H * k) / 2;
	}

	private double localX(double mx) {
		return (mx * gs - px0) / k;
	}

	private double localY(double my) {
		return (my * gs - py0) / k;
	}

	private static boolean dentro(double x, double y, int rx, int ry, int rw, int rh) {
		return x >= rx && x < rx + rw && y >= ry && y < ry + rh;
	}

	private int btnIngresarX() {
		return 22;
	}

	private int btnSacarX() {
		return 92;
	}

	private int contarEnInventario(int i) {
		PlayerEntity jugador = MinecraftClient.getInstance().player;
		if (jugador == null) {
			return 0;
		}
		Item item = Fabitas.fichas()[i];
		int n = 0;
		for (ItemStack s : jugador.getInventory().main) {
			if (s.isOf(item)) {
				n += s.getCount();
			}
		}
		for (ItemStack s : jugador.getInventory().offHand) {
			if (s.isOf(item)) {
				n += s.getCount();
			}
		}
		return n;
	}

	private int max(int i) {
		if (modo == Modo.SACAR) {
			if (!CajeroCliente.circula(i)) {
				return 0;
			}
			long usado = 0L;
			for (int j = 0; j < 3; j++) {
				if (j != i) {
					usado += cant[j] * Fabitas.VALOR[j];
				}
			}
			long libre = CajeroCliente.saldo - usado;
			return libre <= 0L ? 0 : (int) Math.min(99L, libre / Fabitas.VALOR[i]);
		}
		return Math.min(99, contarEnInventario(i));
	}

	private boolean cambiar(int col, int delta) {
		int antes = cant[col];
		cant[col] = Math.max(0, Math.min(max(col), antes + delta));
		return cant[col] != antes;
	}

	private void sonido(SoundEvent s, float tono) {
		MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(s, tono));
	}

	private void click() {
		MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK.value(), 1.0F));
	}

	private void ir(Modo nuevo) {
		modo = nuevo;
		Arrays.fill(cant, 0);
		mensaje = "";
		mantenerCol = -1;
	}

	private void confirmar() {
		if (System.currentTimeMillis() < bloqueadoHasta) {
			return;
		}
		if (cant[0] + cant[1] + cant[2] <= 0) {
			poner(false, "Elige una cantidad");
			sonido(SoundEvents.ENTITY_VILLAGER_NO, 1.0F);
			return;
		}
		bloqueadoHasta = System.currentTimeMillis() + 400L;
		ClientPlayNetworking.send(new CajeroRed.AccionC2S(pos, modo == Modo.INGRESAR, cant[0], cant[1], cant[2]));
	}

	private void poner(boolean ok, String texto) {
		mensaje = texto;
		mensajeOk = ok;
		mensajeHasta = System.currentTimeMillis() + 2500L;
	}

	public void recibirRespuesta(boolean ok, String clave) {
		String t = switch (clave) {
			case "retirado" -> "Retiro completado";
			case "ingresado" -> "Ingreso completado";
			case "saldo" -> "Saldo insuficiente";
			case "fichas" -> "No tienes esas fabitas";
			case "vacio" -> "Elige una cantidad";
			case "lejos" -> "El cajero está muy lejos";
			case "lleno" -> "El saldo ya no puede crecer más";
			default -> clave;
		};
		poner(ok, t);
		if (ok) {
			Arrays.fill(cant, 0);
			sonido(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0F);
		} else {
			sonido(SoundEvents.ENTITY_VILLAGER_NO, 1.0F);
		}
	}

	@Override
	protected void init() {
		EscalaGui.ajustar(this, 196, 200);
		super.init();
	}

	@Override
	public void renderBackground(DrawContext g, int mouseX, int mouseY, float parcial) {
	}

	@Override
	public void render(DrawContext g, int mx, int my, float pt) {
		g.fillGradient(0, 0, width, height, -1072689136, -804253680);
		medir();
		double lx = localX(mx);
		double ly = localY(my);
		g.getMatrices().push();
		g.getMatrices().translate((float) (px0 / gs), (float) (py0 / gs), 0.0F);
		float esc = (float) (k / gs);
		g.getMatrices().scale(esc, esc, 1.0F);
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		g.drawTexture(MARCO, 0, 0, 0.0F, 0.0F, W, H, W, H);

		String titulo = switch (modo) {
			case MENU -> "Cajero";
			case SACAR -> "Sacar Dinero";
			case INGRESAR -> "Ingresar Dinero";
		};
		texto(g, titulo, 88.0F, 7.0F, -1, 54.0F, 0.9F);
		if (modo == Modo.MENU) {
			g.drawTexture(FICHAS, 46, 36, 84, 64, 0.0F, 0.0F, 42, 32, 42, 32);
			boton(g, btnIngresarX(), BTN_MENU_Y, "Ingresar Dinero", lx, ly);
			boton(g, btnSacarX(), BTN_MENU_Y, "Sacar Dinero", lx, ly);
		} else {
			dibujarSaldo(g);
			for (int i = 0; i < 3; i++) {
				columna(g, i, lx, ly);
			}
			g.fill(43, 108, 133, 130, -2013265920);
			if (!mensaje.isEmpty() && System.currentTimeMillis() < mensajeHasta) {
				texto(g, mensaje, 88.0F, 119.0F, mensajeOk ? -11141291 : -43691, 84.0F, 0.8F);
			}
			boton(g, BTN_OK_X, BTN_OK_Y, modo == Modo.SACAR ? "Sacar" : "Ingresar", lx, ly);
		}
		g.getMatrices().pop();
	}

	private void texto(DrawContext g, String s, float cx, float cy, int color, float maxW, float escMax) {
		float w = textRenderer.getWidth(s);
		float sc = Math.min(escMax, maxW / Math.max(1.0F, w));
		g.getMatrices().push();
		g.getMatrices().translate(cx - w * sc / 2.0F, cy - 4.0F * sc, 0.0F);
		g.getMatrices().scale(sc, sc, 1.0F);
		g.drawText(textRenderer, s, 0, 0, color, true);
		g.getMatrices().pop();
	}

	private void boton(DrawContext g, int x, int y, String texto, double lx, double ly) {
		boolean hover = dentro(lx, ly, x, y, BTN_W, BTN_H);
		g.drawTexture(BOTON, x, y, 0.0F, hover ? 16.0F : 0.0F, BTN_W, BTN_H, BTN_W, 32);
		texto(g, texto, x + 30.5F, y + 8.0F + 0.5F, hover ? -96 : -1, 50.0F, 0.8F);
	}

	private void dibujarSaldo(DrawContext g) {
		long[] p = CajeroCliente.partes(CajeroCliente.saldo);
		boolean[] ver = {p[0] > 0L, p[1] > 0L, p[2] > 0L};
		if (!ver[0] && !ver[1] && !ver[2]) {
			ver[2] = true;
		}
		float sc = 0.85F;
		String etiqueta = "Saldo:";
		float total = textRenderer.getWidth(etiqueta) * sc + 4.0F;
		for (int i = 0; i < 3; i++) {
			if (ver[i]) {
				total += textRenderer.getWidth(Long.toString(p[i])) * sc + 2.0F + 12.0F + 4.0F;
			}
		}
		total -= 4.0F;
		float x = 88.0F - total / 2.0F;
		float cy = 44.0F;
		textoIzq(g, etiqueta, x, cy, ORO, sc);
		x += textRenderer.getWidth(etiqueta) * sc + 4.0F;
		for (int i = 0; i < 3; i++) {
			if (ver[i]) {
				String t = Long.toString(p[i]);
				textoIzq(g, t, x, cy, -1, sc);
				x += textRenderer.getWidth(t) * sc + 2.0F;
				g.drawTexture(CajeroCliente.icono(i), Math.round(x), Math.round(cy - 6.0F), 0.0F, 0.0F, 12, 12, 12, 12);
				x += 16.0F;
			}
		}
	}

	private void textoIzq(DrawContext g, String s, float x, float cy, int color, float sc) {
		g.getMatrices().push();
		g.getMatrices().translate(x, cy - 4.0F * sc, 0.0F);
		g.getMatrices().scale(sc, sc, 1.0F);
		g.drawText(textRenderer, s, 0, 0, color, true);
		g.getMatrices().pop();
	}

	private void columna(DrawContext g, int i, double lx, double ly) {
		int cx = COLX[i];
		boolean puedeSubir = cant[i] < max(i);
		boolean puedeBajar = cant[i] > 0;
		flecha(g, FLECHA_ARRIBA, cx - 6, FLECHA_ARRIBA_Y, puedeSubir, lx, ly);
		flecha(g, FLECHA_ABAJO, cx - 6, FLECHA_ABAJO_Y, puedeBajar, lx, ly);
		g.drawTexture(CajeroCliente.icono(i), cx - 12 - 1, FILA_Y, 0.0F, 0.0F, 12, 12, 12, 12);
		textoIzq(g, Integer.toString(cant[i]), cx + 3.0F, 76.5F, -1, 1.0F);
	}

	private void flecha(DrawContext g, Identifier tex, int x, int y, boolean activa, double lx, double ly) {
		boolean hover = activa && dentro(lx, ly, x, y, FLECHA_W, FLECHA_H);
		float a = !activa ? 0.3F : (hover ? 1.0F : 0.85F);
		RenderSystem.enableBlend();
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, a);
		g.drawTexture(tex, x, y - (hover ? 1 : 0), 0.0F, 0.0F, FLECHA_W, FLECHA_H, FLECHA_W, FLECHA_H);
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
	}

	private int[] flechaBajo(double lx, double ly) {
		for (int i = 0; i < 3; i++) {
			int x = COLX[i] - 6;
			if (dentro(lx, ly, x, FLECHA_ARRIBA_Y, FLECHA_W, FLECHA_H)) {
				return new int[] {i, 1};
			}
			if (dentro(lx, ly, x, FLECHA_ABAJO_Y, FLECHA_W, FLECHA_H)) {
				return new int[] {i, -1};
			}
		}
		return null;
	}

	@Override
	public boolean mouseClicked(double mx, double my, int boton) {
		if (boton != 0) {
			return super.mouseClicked(mx, my, boton);
		}
		medir();
		double lx = localX(mx);
		double ly = localY(my);
		if (modo == Modo.MENU) {
			if (dentro(lx, ly, btnIngresarX(), BTN_MENU_Y, BTN_W, BTN_H)) {
				click();
				ir(Modo.INGRESAR);
				return true;
			}
			if (dentro(lx, ly, btnSacarX(), BTN_MENU_Y, BTN_W, BTN_H)) {
				click();
				ir(Modo.SACAR);
				return true;
			}
			return super.mouseClicked(mx, my, boton);
		}
		int[] f = flechaBajo(lx, ly);
		if (f != null) {
			if (cambiar(f[0], f[1] * (hasShiftDown() ? 10 : 1))) {
				click();
			}
			mantenerCol = f[0];
			mantenerDir = f[1];
			mantenerTicks = 0;
			return true;
		}
		if (dentro(lx, ly, BTN_OK_X, BTN_OK_Y, BTN_W, BTN_H)) {
			click();
			confirmar();
			return true;
		}
		return super.mouseClicked(mx, my, boton);
	}

	@Override
	public boolean mouseReleased(double mx, double my, int boton) {
		mantenerCol = -1;
		return super.mouseReleased(mx, my, boton);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double deltaX, double delta) {
		if (modo != Modo.MENU) {
			medir();
			double lx = localX(mx);
			double ly = localY(my);
			for (int i = 0; i < 3; i++) {
				if (dentro(lx, ly, COLX[i] - 17, FLECHA_ARRIBA_Y, 34, 41)) {
					int paso = hasShiftDown() ? 10 : 1;
					cambiar(i, delta > 0.0 ? paso : -paso);
					return true;
				}
			}
		}
		return super.mouseScrolled(mx, my, deltaX, delta);
	}

	@Override
	public void tick() {
		for (int i = 0; i < 3; i++) {
			if (cant[i] > max(i)) {
				cant[i] = max(i);
			}
		}
		if (mantenerCol >= 0) {
			mantenerTicks++;
			if (mantenerTicks > 8 && mantenerTicks % 2 == 0) {
				cambiar(mantenerCol, mantenerDir * (hasShiftDown() ? 10 : 1));
			}
		}
	}

	@Override
	public boolean keyPressed(int tecla, int escaneo, int mods) {
		if (tecla == 256 && modo != Modo.MENU) {
			ir(Modo.MENU);
			return true;
		}
		return super.keyPressed(tecla, escaneo, mods);
	}

	@Override
	public void removed() {
		EscalaGui.restaurar();
		super.removed();
	}
}
