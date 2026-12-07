package fabisafio.cliente.economia;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fabisafio.Color;
import fabisafio.cliente.ui.EscalaGui;
import fabisafio.economia.mesa.JuegoMesa;
import fabisafio.economia.mesa.MesaRed;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.Window;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

/**
 * La pantalla de una mesa de apuestas. Solo dibuja lo que manda el servidor y le pide acciones;
 * las cartas, los dados, los pagos y el saldo se deciden allá.
 */
public class PantallaMesa extends Screen {
	private static final int W = 256;
	private static final int H = 180;
	private static final long[] FICHAS = {1L, 10L, 100L};
	private static final int VERDE = 0xFF58E07A;
	private static final int ROJO = 0xFFFF6B5E;
	private static final int GRIS = 0xFFA9B8AE;
	private static final NumberFormat FORMATO = NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CL"));

	private record Boton(int x, int y, int w, int h, Runnable izq, Runnable der) {
	}

	private final BlockPos pos;
	private final JuegoMesa juego;
	private JsonObject e = new JsonObject();
	private final List<Boton> botones = new ArrayList<>();

	// lo que el jugador va armando
	private long apuesta;
	private final long[] zona = new long[4];
	private int ficha = 1;
	private int desplazar;

	// animaciones
	private int nPrevio = -1;
	private long animIni = -1L;
	private long animDur;
	private long revelar;
	private long bloqueo;
	private boolean cerrarAlGirar;
	/** Se mandó una acción de la ruleta rusa y falta su respuesta (para cerrar el menú y mirar la escena en la mesa). */
	private boolean esperaRusa;
	private boolean estiloAbierto;
	private long golpe;
	private boolean sonidoPendiente;
	private long netoPendiente;
	private final Map<String, Long> aparece = new HashMap<>();
	private final Set<String> sonadas = new HashSet<>();
	private String fasePrevia;
	private String firma = "";
	private long saldoVis;
	private long monedasVis;

	private String mensaje = "";
	private int mensajeColor = ROJO;
	private long mensajeHasta;
	private long saldoAntes = -1L;

	// medidas de la ventana
	private double gs = 1.0;
	private int k = 1;
	private int px0;
	private int py0;
	private double lx;
	private double ly;

	public PantallaMesa(BlockPos pos, JuegoMesa juego, String json) {
		super(Text.literal(juego.nombre));
		this.pos = pos;
		this.juego = juego;
		if (juego == JuegoMesa.RULETA_RUSA) {
			RusaRender.mesaActual = pos;
		}
		actualizar(json);
	}

	public boolean es(BlockPos otra) {
		return pos.equals(otra);
	}

	// ---- lo que llega del servidor ----

	private static long l(JsonObject o, String c) {
		JsonElement x = o.get(c);
		return x == null || x.isJsonNull() ? 0L : x.getAsLong();
	}

	private static String s(JsonObject o, String c) {
		JsonElement x = o.get(c);
		return x == null || x.isJsonNull() ? "" : x.getAsString();
	}

	private static boolean b(JsonObject o, String c) {
		JsonElement x = o.get(c);
		return x != null && !x.isJsonNull() && x.getAsBoolean();
	}

	private static JsonArray a(JsonObject o, String c) {
		JsonElement x = o.get(c);
		return x != null && x.isJsonArray() ? x.getAsJsonArray() : new JsonArray();
	}

	private static long ahora() {
		return System.currentTimeMillis();
	}

	private static String fmt(long n) {
		return FORMATO.format(n);
	}

	/** Un pago en décimas (23 = ×2,3). */
	private static String mult(long dec) {
		return dec % 10L == 0L ? "×" + dec / 10L : "×" + dec / 10L + "," + dec % 10L;
	}

	public void actualizar(String json) {
		JsonObject o;
		try {
			o = JsonParser.parseString(json).getAsJsonObject();
		} catch (RuntimeException ex) {
			return;
		}
		long t = ahora();
		boolean primera = e.size() == 0;
		JsonObject previo = e;
		e = o;
		long dur = 0L;
		bloqueo = 0L;
		switch (juego) {
			case MONEDA -> {
				int n = (int) l(o, "n");
				if (primera) {
					apuesta = l(o, "apuesta");
				} else if (n > nPrevio) {
					dur = 1500L;
					netoPendiente = l(o, "recibido") - l(o, "apuesta");
				}
				nPrevio = n;
			}
			case RULETA -> {
				int n = (int) l(o, "n");
				if (primera) {
					apuesta = l(o, "apuesta");
				} else if (n > nPrevio) {
					dur = 7000L;
					netoPendiente = l(o, "recibido") - l(o, "apuesta");
					// la apuesta entró: se cierra el menú para mirar la rueda en la mesa (el resultado llega sobre la barra de objetos)
					cerrarAlGirar = true;
				}
				nPrevio = n;
				// otro jugador está girando: las apuestas esperan a que termine
				bloqueo = Math.max(bloqueo, t + l(o, "resto"));
			}
			case RULETA_RUSA -> {
				if (primera || (!s(o, "fase").equals("apuesta") && !s(o, "fase").equals("fin"))) {
					apuesta = l(o, "apuesta");
				}
				// el revólver se mueve en la mesa: se cierra el menú para mirarlo y los botones esperan a que termine
				bloqueo = Math.max(bloqueo, t + l(o, "resto"));
				if (!primera && esperaRusa && l(o, "resto") > 0L && s(o, "aviso").isEmpty()) {
					cerrarAlGirar = true;
				}
				esperaRusa = false;
			}
			case DADOS -> {
				int n = (int) l(o, "n");
				JsonArray ap = a(o, "apuestas");
				if (primera) {
					for (int i = 0; i < 4 && i < ap.size(); i++) {
						zona[i] = ap.get(i).getAsLong();
					}
				} else if (n > nPrevio) {
					dur = 1200L;
					long total = 0L;
					for (JsonElement x : ap) {
						total += x.getAsLong();
					}
					netoPendiente = l(o, "recibido") - total;
				}
				nPrevio = n;
			}
			case BLACKJACK -> {
				if (primera) {
					apuesta = l(o, "ultima");
				}
				dur = cartas(o, primera, previo, t);
			}
			case COLOR -> {
				if (!primera && a(previo, "apuestas").size() > 0 && a(o, "apuestas").size() == 0 && !b(o, "girando")) {
					long dif = l(o, "saldo") - saldoAntes;
					if (dif > 0L) {
						poner("Ganaste " + fmt(dif) + " fabitas", VERDE);
						sonar(SoundEvents.ENTITY_PLAYER_LEVELUP, 1.3F, 0.6F);
					} else {
						poner("Esta vez no salió tu color", GRIS);
					}
				}
				saldoAntes = l(o, "saldo");
			}
			default -> {
			}
		}
		if (dur > 0L) {
			animIni = t;
			animDur = dur;
			revelar = t + dur;
			bloqueo = Math.max(revelar, bloqueo);
			sonidoPendiente = true;
			if (juego == JuegoMesa.MONEDA) {
				sonar(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.5F, 0.7F);
			}
		}
		if (primera || t >= revelar) {
			saldoVis = l(o, "saldo");
			monedasVis = l(o, "monedas");
		}
		String av = s(o, "aviso");
		if (!av.isEmpty()) {
			poner(av, ROJO);
			sonar(SoundEvents.ENTITY_VILLAGER_NO, 1.0F, 0.8F);
		}
	}

	/** Cuenta las cartas nuevas para animar su reparto; devuelve cuánto dura todo el reparto. */
	private long cartas(JsonObject o, boolean primera, JsonObject previo, long t) {
		String fase = s(o, "fase");
		JsonArray ms = a(o, "manos");
		JsonArray cr = a(o, "crupier");
		StringBuilder f = new StringBuilder();
		for (JsonElement x : cr) {
			f.append(x.getAsString()).append(',');
		}
		for (JsonElement x : ms) {
			for (JsonElement c : a(x.getAsJsonObject(), "cartas")) {
				f.append(c.getAsString()).append(',');
			}
			f.append('|');
		}
		// un reparto nuevo (cartas distintas después de una mano terminada) vuelve a animarse desde cero
		boolean nueva = fasePrevia != null && !fasePrevia.equals("jugando") && !fase.equals("apuesta") && !firma.equals(f.toString());
		if (nueva) {
			aparece.clear();
			sonadas.clear();
		}
		firma = f.toString();
		fasePrevia = fase;
		List<String> claves = new ArrayList<>();
		if (ms.size() > 0 && a(ms.get(0).getAsJsonObject(), "cartas").size() > 0) {
			claves.add("m0_0");
		}
		if (cr.size() > 0) {
			claves.add("c0");
		}
		if (ms.size() > 0 && a(ms.get(0).getAsJsonObject(), "cartas").size() > 1) {
			claves.add("m0_1");
		}
		if (cr.size() > 1) {
			claves.add("c1");
		}
		for (int h = 0; h < ms.size(); h++) {
			int n = a(ms.get(h).getAsJsonObject(), "cartas").size();
			for (int i = 0; i < n; i++) {
				String c = "m" + h + "_" + i;
				if (!claves.contains(c)) {
					claves.add(c);
				}
			}
		}
		for (int i = 0; i < cr.size(); i++) {
			String c = "c" + i;
			if (!claves.contains(c)) {
				claves.add(c);
			}
		}
		long ultimo = t;
		int orden = 0;
		for (String c : claves) {
			if (!aparece.containsKey(c)) {
				long inicio = primera ? 0L : t + orden * 190L;
				aparece.put(c, inicio);
				orden++;
				ultimo = Math.max(ultimo, inicio);
			}
		}
		if (orden == 0) {
			return 0L;
		}
		if (fase.equals("fin")) {
			long total = 0L;
			for (JsonElement x : ms) {
				JsonObject m = x.getAsJsonObject();
				total += l(m, "pago") - l(m, "apuesta");
			}
			netoPendiente = total;
		} else {
			netoPendiente = Long.MIN_VALUE;
		}
		return primera ? 0L : ultimo - t + 330L;
	}

	private void poner(String texto, int color) {
		mensaje = texto;
		mensajeColor = color;
		mensajeHasta = ahora() + 3000L;
	}

	private void sonar(SoundEvent ev, float tono, float vol) {
		MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(ev, tono, vol));
	}

	private void click() {
		MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK.value(), 1.0F));
	}

	private void ficha() {
		sonar(SoundEvents.ENTITY_ITEM_PICKUP, 1.5F, 0.7F);
	}

	// ---- cuentas de la pantalla ----

	private boolean fisico() {
		return b(e, "fisico");
	}

	private long dispo() {
		return fisico() ? monedasVis : saldoVis;
	}

	private long min() {
		return Math.max(1L, l(e, "min"));
	}

	private long max() {
		return Math.max(min(), l(e, "max"));
	}

	private boolean ocupado() {
		return ahora() < bloqueo;
	}

	private void enviar(String accion) {
		if (ocupado()) {
			return;
		}
		bloqueo = ahora() + 300L;
		esperaRusa = juego == JuegoMesa.RULETA_RUSA;
		ClientPlayNetworking.send(new MesaRed.AccionC2S(pos, accion));
	}

	private void sumar(long v) {
		long nuevo = Math.min(Math.min(max(), Math.max(dispo(), 0L)), apuesta + v);
		if (nuevo != apuesta) {
			apuesta = nuevo;
			ficha();
		}
	}

	private long totalZonas() {
		long t = 0L;
		for (long z : zona) {
			t += z;
		}
		return t;
	}

	// ---- ventana ----

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	protected void init() {
		EscalaGui.ajustar(this, 276, 196);
		super.init();
	}

	@Override
	public void removed() {
		EscalaGui.restaurar();
		super.removed();
	}

	@Override
	public void renderBackground(DrawContext g, int mouseX, int mouseY, float parcial) {
	}

	private void medir() {
		Window v = MinecraftClient.getInstance().getWindow();
		gs = v.getScaleFactor();
		int kAlto = (int) Math.floor(0.86 * v.getFramebufferHeight() / H);
		int kAncho = (int) Math.floor(0.92 * v.getFramebufferWidth() / W);
		k = Math.max(1, Math.min(kAlto, kAncho));
		px0 = (v.getFramebufferWidth() - W * k) / 2;
		py0 = (v.getFramebufferHeight() - H * k) / 2;
	}

	private boolean sobre(int x, int y, int w, int h) {
		return lx >= x && lx < x + w && ly >= y && ly < y + h;
	}

	// ---- dibujo ----

	@Override
	public void render(DrawContext g, int mx, int my, float pt) {
		g.fillGradient(0, 0, width, height, -1072689136, -804253680);
		medir();
		lx = (mx * gs - px0) / k;
		ly = (my * gs - py0) / k;
		botones.clear();
		g.getMatrices().push();
		g.getMatrices().translate((float) (px0 / gs), (float) (py0 / gs), 0.0F);
		float esc = (float) (k / gs);
		g.getMatrices().scale(esc, esc, 1.0F);

		EstiloMesa.fondoTextura(g, W, H);
		g.fill(2, 2, W - 2, 22, EstiloMesa.barra());
		g.fill(2, 151, W - 2, H - 2, EstiloMesa.barra());
		EstiloMesa.marco(g, W, H);
		MesaDibujo.texto(g, textRenderer, juego.nombre, 8.0F, 12.0F, EstiloMesa.claro(), 1.0F);
		barraSuperior(g);

		long t = ahora();
		switch (juego) {
			case MONEDA -> mesaMoneda(g, t);
			case RULETA -> mesaRuleta(g, t);
			case RULETA_RUSA -> mesaRusa(g);
			case DADOS -> mesaDados(g, t);
			case COLOR -> mesaColor(g);
			case BLACKJACK -> mesaBlackjack(g, t);
			default -> {
			}
		}
		barraInferior(g);
		selectorEstilo(g);
		g.getMatrices().pop();
	}

	/** El botón de la paleta (arriba) y, abierto, las opciones de textura, letra y diseño. */
	private void selectorEstilo(DrawContext g) {
		boolean hover = sobre(120, 5, 14, 14);
		MesaDibujo.cajaBorde(g, 120, 5, 14, 14, estiloAbierto || hover ? EstiloMesa.botonHover() : EstiloMesa.boton(), estiloAbierto ? EstiloMesa.claro() : EstiloMesa.borde());
		int[] pt = {0xFFD63A3A, 0xFF2A5FB0, 0xFF2A8A4A, 0xFFE6C02A};
		for (int i = 0; i < 4; i++) {
			g.fill(123 + i % 2 * 4, 8 + i / 2 * 4, 126 + i % 2 * 4, 11 + i / 2 * 4, pt[i]);
		}
		if (estiloAbierto) {
			botones.clear();
		}
		botones.add(new Boton(120, 5, 14, 14, () -> {
			estiloAbierto = !estiloAbierto;
			click();
		}, null));
		if (!estiloAbierto) {
			return;
		}
		MesaDibujo.cajaBorde(g, 6, 24, 244, 125, EstiloMesa.tarjeta(), EstiloMesa.borde());
		String[][] filas = {EstiloMesa.TEXTURAS, EstiloMesa.LETRAS, EstiloMesa.DISENOS, null};
		String[] titulo = {"Textura", "Letra", "Diseño", "Mezclas"};
		int[] actual = {fabisafio.cliente.Opciones.mesaTextura, fabisafio.cliente.Opciones.mesaLetra, fabisafio.cliente.Opciones.mesaDiseno, -1};
		for (int f = 0; f < 4; f++) {
			int y = 29 + f * 30;
			MesaDibujo.texto(g, textRenderer, titulo[f], 12.0F, y + 3.0F, GRIS, 0.7F);
			int n = filas[f] == null ? EstiloMesa.COMBOS.length : filas[f].length;
			int ancho = (232 - (n - 1) * 2) / n;
			for (int i = 0; i < n; i++) {
				int x = 12 + i * (ancho + 2);
				String nombre = filas[f] == null ? (String) EstiloMesa.COMBOS[i][0] : filas[f][i];
				boolean sel = f < 3 && actual[f] == i;
				boolean hv = sobre(x, y + 8, ancho, 14);
				MesaDibujo.cajaBorde(g, x, y + 8, ancho, 14, sel || hv ? EstiloMesa.botonHover() : EstiloMesa.boton(), sel ? EstiloMesa.claro() : EstiloMesa.borde());
				float esc = Math.min(0.75F, (ancho - 3) / (float) Math.max(1, MesaDibujo.ancho(textRenderer, nombre)));
				MesaDibujo.textoC(g, textRenderer, nombre, x + ancho / 2.0F, y + 15.5F, 0xFFFFFFFF, esc);
				final int fila = f;
				final int idx = i;
				botones.add(new Boton(x, y + 8, ancho, 14, () -> {
					int t = fabisafio.cliente.Opciones.mesaTextura;
					int l = fabisafio.cliente.Opciones.mesaLetra;
					int d = fabisafio.cliente.Opciones.mesaDiseno;
					switch (fila) {
						case 0 -> t = idx;
						case 1 -> l = idx;
						case 2 -> d = idx;
						default -> {
							t = (Integer) EstiloMesa.COMBOS[idx][1];
							l = (Integer) EstiloMesa.COMBOS[idx][2];
							d = (Integer) EstiloMesa.COMBOS[idx][3];
						}
					}
					EstiloMesa.aplicar(t, l, d);
					click();
				}, null));
			}
		}
	}

	private void barraSuperior(DrawContext g) {
		long v = dispo();
		String txt = (fisico() ? "Monedas " : "Saldo ") + fmt(v);
		MesaDibujo.textoD(g, textRenderer, txt, 172.0F, 12.0F, 0xFFFFFFFF, 0.9F);
		g.drawTexture(CajeroCliente.icono(2), 175, 6, 11, 11, 0.0F, 0.0F, 12, 12, 12, 12);
		boton(g, 190, 5, 60, 14, fisico() ? "Con: monedas" : "Con: saldo", !ocupado(), false, () -> enviar("modo"));
	}

	private void barraInferior(DrawContext g) {
		String linea = switch (juego) {
			case DADOS -> "Apostado: " + fmt(totalZonas());
			case COLOR -> "Por apuesta: " + fmt(apuesta);
			default -> "Apuesta: " + fmt(apuesta);
		};
		if (juego == JuegoMesa.BLACKJACK && s(e, "fase").equals("jugando")) {
			long enJuego = 0L;
			for (JsonElement x : a(e, "manos")) {
				enJuego += l(x.getAsJsonObject(), "apuesta");
			}
			linea = "En juego: " + fmt(enJuego);
		}
		MesaDibujo.texto(g, textRenderer, linea, 8.0F, 157.0F, EstiloMesa.claro(), 0.85F);
		MesaDibujo.textoD(g, textRenderer, "mín " + fmt(min()) + " · máx " + fmt(max()), 248.0F, 157.0F, GRIS, 0.75F);
		boolean libre = !ocupado();
		boolean jugando = juego == JuegoMesa.BLACKJACK && s(e, "fase").equals("jugando");
		boolean rusaEnRonda = juego == JuegoMesa.RULETA_RUSA && (s(e, "fase").equals("cargando") || s(e, "fase").equals("listo"));
		if (jugando || rusaEnRonda) {
			return;
		}
		for (int i = 0; i < 3; i++) {
			int x = 7 + i * 17;
			boolean sel = juego == JuegoMesa.DADOS && ficha == i;
			boolean hover = libre && sobre(x, 165, 15, 14);
			MesaDibujo.cajaBorde(g, x, 165, 15, 14, hover ? EstiloMesa.botonHover() : EstiloMesa.boton(), sel ? EstiloMesa.claro() : EstiloMesa.borde());
			g.drawTexture(CajeroCliente.icono(2 - i), x + 2, 166, 12, 12, 0.0F, 0.0F, 12, 12, 12, 12);
			final int idx = i;
			if (libre) {
				botones.add(new Boton(x, 165, 15, 14, () -> {
					if (juego == JuegoMesa.DADOS) {
						ficha = idx;
						ficha();
					} else {
						sumar(FICHAS[idx]);
					}
				}, null));
			}
		}
		boton(g, 60, 165, 30, 14, "Borrar", libre, false, () -> {
			apuesta = 0L;
			java.util.Arrays.fill(zona, 0L);
			click();
		});
		if (juego != JuegoMesa.DADOS) {
			boton(g, 92, 165, 24, 14, "Máx", libre, false, () -> {
				apuesta = Math.min(max(), Math.max(0L, dispo()));
				ficha();
			});
			long ultima = l(e, juego == JuegoMesa.BLACKJACK ? "ultima" : "apuesta");
			if (ultima > 0L && juego != JuegoMesa.COLOR) {
				boton(g, 118, 165, 30, 14, "Igual", libre, false, () -> {
					apuesta = Math.min(max(), ultima);
					ficha();
				});
			}
		}
		switch (juego) {
			case MONEDA -> {
				boolean ok = libre && apuesta >= min() && apuesta <= dispo();
				boton(g, 152, 165, 46, 14, "Cara", ok, true, () -> enviar("tirar:cara:" + apuesta));
				boton(g, 202, 165, 46, 14, "Cruz", ok, true, () -> enviar("tirar:cruz:" + apuesta));
			}
			case RULETA_RUSA -> {
				boolean ok = libre && apuesta >= min() && apuesta <= dispo();
				boton(g, 152, 165, 96, 14, "Apostar y cargar", ok, true, () -> enviar("apostar:" + apuesta));
			}
			case RULETA -> {
				boolean ok = libre && apuesta >= min() && apuesta <= dispo();
				botonColor(g, 152, "Rojo", 0xFFC62828, ok, () -> enviar("girar:rojo:" + apuesta));
				botonColor(g, 184, "Negro", 0xFF1E1E22, ok, () -> enviar("girar:negro:" + apuesta));
				botonColor(g, 216, "Verde", 0xFF1B9A48, ok, () -> enviar("girar:verde:" + apuesta));
			}
			case DADOS -> {
				boolean ok = libre && totalZonas() > 0L && totalZonas() <= dispo();
				boton(g, 152, 165, 96, 14, "Tirar los dados", ok, true,
					() -> enviar("tirar:" + zona[0] + "," + zona[1] + "," + zona[2] + "," + zona[3]));
			}
			case BLACKJACK -> {
				boolean ok = libre && apuesta >= min() && apuesta <= dispo();
				boton(g, 152, 165, 96, 14, s(e, "fase").equals("fin") ? "Repartir otra vez" : "Repartir", ok, true, () -> enviar("apostar:" + apuesta));
			}
			default -> {
			}
		}
	}

	/** Dibuja un botón y, si está activo, lo deja registrado para el clic. */
	private void boton(DrawContext g, int x, int y, int w, int h, String texto, boolean activo, boolean principal, Runnable accion) {
		boolean hover = activo && sobre(x, y, w, h);
		int fondo;
		int borde;
		int letra;
		if (!activo) {
			fondo = EstiloMesa.botonApagado();
			borde = 0xFF4A5E50;
			letra = 0xFF72857A;
		} else if (principal) {
			fondo = hover ? EstiloMesa.claro() : EstiloMesa.borde();
			borde = 0xFF6E4A0C;
			letra = 0xFF2B1B00;
		} else {
			fondo = hover ? EstiloMesa.botonHover() : EstiloMesa.boton();
			borde = EstiloMesa.borde();
			letra = 0xFFFFFFFF;
		}
		MesaDibujo.cajaBorde(g, x, y, w, h, fondo, borde);
		float esc = Math.min(0.8F, (w - 4) / (float) Math.max(1, MesaDibujo.ancho(textRenderer, texto)));
		MesaDibujo.textoC(g, textRenderer, texto, x + w / 2.0F, y + h / 2.0F + 0.5F, letra, esc);
		if (activo) {
			botones.add(new Boton(x, y, w, h, () -> {
				click();
				accion.run();
			}, null));
		}
	}

	/** Un botón de color (rojo, negro o verde) de 30 de ancho en la fila de abajo. */
	private void botonColor(DrawContext g, int x, String texto, int color, boolean activo, Runnable accion) {
		boolean hover = activo && sobre(x, 165, 30, 14);
		int fondo = !activo ? EstiloMesa.botonApagado() : (hover ? MesaDibujo.mezcla(color, 0xFFFFFFFF, 0.25F) : color);
		MesaDibujo.cajaBorde(g, x, 165, 30, 14, fondo, activo ? EstiloMesa.claro() : 0xFF4A5E50);
		MesaDibujo.textoC(g, textRenderer, texto, x + 15.0F, 172.5F, activo ? 0xFFFFFFFF : 0xFF72857A, 0.75F);
		if (activo) {
			botones.add(new Boton(x, 165, 30, 14, () -> {
				click();
				accion.run();
			}, null));
		}
	}

	/** El texto de resultado (o el aviso) bajo la mesa. */
	private void mensajeFila(DrawContext g, String texto, int color) {
		if (ahora() < mensajeHasta) {
			MesaDibujo.textoC(g, textRenderer, mensaje, W / 2.0F, 143.0F, mensajeColor, 0.9F);
		} else if (texto != null) {
			MesaDibujo.textoC(g, textRenderer, texto, W / 2.0F, 143.0F, color, 0.9F);
		}
	}

	private String resumen(long neto, String ganas, String pierdes) {
		if (neto > 0L) {
			return ganas + " +" + fmt(neto);
		}
		return neto == 0L ? "Empate: recuperas lo apostado" : pierdes + " " + fmt(-neto);
	}

	// ---- cara o cruz ----

	private void mesaMoneda(DrawContext g, long t) {
		long pago = l(e, "pago");
		MesaDibujo.textoC(g, textRenderer, "Acierta el lado y cobras " + mult(pago) + " · si cae de canto pierdes", W / 2.0F, 32.0F, GRIS, 0.8F);
		String res = s(e, "resultado");
		int cx = 128;
		int cy = 82;
		boolean animando = animIni >= 0L && t < revelar;
		if (animando) {
			double p = (t - animIni) / (double) animDur;
			double subida = Math.sin(p * Math.PI) * 28.0;
			double ang = p * Math.PI * 7.0;
			double sy = Math.abs(Math.cos(ang));
			boolean arriba = Math.cos(ang) >= 0.0;
			boolean cara = arriba == res.equals("cara") || res.equals("canto") && arriba;
			if (p > 0.82 && res.equals("canto")) {
				MesaDibujo.monedaCanto(g, cx, cy - (int) subida, 22);
			} else {
				MesaDibujo.moneda(g, textRenderer, cx, cy - (int) subida, 22, Math.max(0.12, sy), cara);
			}
		} else if (res.equals("canto")) {
			MesaDibujo.monedaCanto(g, cx, cy, 22);
		} else if (res.isEmpty()) {
			MesaDibujo.moneda(g, textRenderer, cx, cy, 22, 1.0, true);
		} else {
			MesaDibujo.moneda(g, textRenderer, cx, cy, 22, 1.0, res.equals("cara"));
		}
		long racha = l(e, "racha");
		if (racha > 1L && !animando) {
			MesaDibujo.textoC(g, textRenderer, racha + " seguidas", 128.0F, 122.0F, EstiloMesa.claro(), 0.85F);
		}
		String txt = null;
		int col = GRIS;
		if (!animando && !res.isEmpty()) {
			String lado = res.equals("canto") ? "Cayó de canto" : "Salió " + res.toUpperCase(Locale.ROOT);
			long neto = l(e, "recibido") - l(e, "apuesta");
			txt = lado + " · " + (neto > 0L ? "ganaste +" + fmt(neto) : "perdiste " + fmt(l(e, "apuesta")));
			col = neto > 0L ? VERDE : ROJO;
		} else if (res.isEmpty()) {
			txt = "Elige cara o cruz";
		}
		mensajeFila(g, txt, col);
	}

	// ---- ruleta de casino ----

	private static double suave(double x) {
		double v = Math.max(0.0, Math.min(1.0, x));
		return v * v * (3.0 - 2.0 * v);
	}

	private void mesaRuleta(DrawContext g, long t) {
		String rueda = s(e, "rueda");
		if (rueda.isEmpty()) {
			rueda = "VRNRNRNRNRVNRNRNRNRN";
		}
		int n = rueda.length();
		double cas = Math.PI * 2.0 / n;
		int idx = (int) l(e, "casilla");
		String res = s(e, "resultado");
		boolean animando = animIni >= 0L && t < revelar && idx >= 0;
		double giro = 0.0;
		boolean bola = false;
		double bAng = 0.0;
		double hund = 1.0;
		if (animando) {
			double p = (t - animIni) / (double) animDur;
			double q = 1.0 - p;
			giro = 4.0 * Math.PI * (1.0 - q * q);
			bAng = (idx + 0.5) * cas - 12.0 * Math.PI * q * q;
			hund = suave((p - 0.72) / 0.28);
			bola = true;
		} else if (idx >= 0) {
			bola = true;
			bAng = (idx + 0.5) * cas;
		}
		MesaDibujo.ruedaCasino(g, MesaDibujo.CASINO_X, MesaDibujo.CASINO_Y, MesaDibujo.CASINO_R, rueda, giro, bola, bAng, hund, !animando ? idx : -1);
		int[] cuenta = new int[3];
		for (int i = 0; i < n; i++) {
			char c = rueda.charAt(i);
			cuenta[c == 'R' ? 0 : (c == 'N' ? 1 : 2)]++;
		}
		String[] nom = {"Rojo", "Negro", "Verde"};
		String[] clave = {"rojo", "negro", "verde"};
		int[] col = {0xFFC62828, 0xFF161618, 0xFF1B9A48};
		long[] pago = {l(e, "pagoRN"), l(e, "pagoRN"), l(e, "pagoV")};
		String elegido = s(e, "eleccion");
		for (int i = 0; i < 3; i++) {
			int y = 30 + i * 30;
			boolean marca = !animando && !res.isEmpty() && elegido.equals(clave[i]);
			MesaDibujo.cajaBorde(g, 158, y, 92, 26, EstiloMesa.tarjeta(), marca ? EstiloMesa.claro() : EstiloMesa.borde());
			g.fill(163, y + 5, 177, y + 21, 0xFF000000 | col[i]);
			g.fill(163, y + 5, 177, y + 6, EstiloMesa.borde());
			g.fill(163, y + 20, 177, y + 21, EstiloMesa.borde());
			MesaDibujo.texto(g, textRenderer, nom[i], 182.0F, y + 9.0F, 0xFFFFFFFF, 0.9F);
			MesaDibujo.texto(g, textRenderer, "paga " + mult(pago[i]), 182.0F, y + 19.0F, GRIS, 0.7F);
		}
		String hist = s(e, "historial");
		MesaDibujo.texto(g, textRenderer, "Últimos", 158.0F, 121.0F, GRIS, 0.7F);
		int hs = animando ? Math.max(0, hist.length() - 1) : hist.length();
		for (int i = 0; i < hs && i < 14; i++) {
			int x = 158 + i * 6;
			g.fill(x, 126, x + 5, 132, MesaDibujo.colorCasilla(hist.charAt(hist.length() - hs + i)));
		}
		String txt = null;
		int cc = GRIS;
		if (animando) {
			txt = "Gira…";
			cc = EstiloMesa.claro();
		} else if (!res.isEmpty()) {
			long neto = l(e, "recibido") - l(e, "apuesta");
			txt = "Salió " + res.toUpperCase(Locale.ROOT) + " · " + (neto > 0L ? "ganaste +" + fmt(neto) : "perdiste " + fmt(l(e, "apuesta")));
			cc = neto > 0L ? VERDE : ROJO;
		} else {
			txt = "Elige cuánto apostar y a qué color";
		}
		mensajeFila(g, txt, cc);
	}

	// ---- ruleta rusa ----

	/** Un pago en centésimas (115 = ×1,15). */
	private static String multC(long c) {
		return c % 100L == 0L ? "×" + c / 100L : "×" + c / 100L + "," + String.format("%02d", c % 100L);
	}

	private void mesaRusa(DrawContext g) {
		String fase = s(e, "fase");
		int sobrevividos = (int) l(e, "k");
		long apostado = l(e, "apuesta");
		String res = s(e, "resultado");
		String[] pag = s(e, "pagos").split(",");
		long[] pagos = new long[pag.length];
		for (int i = 0; i < pag.length; i++) {
			try {
				pagos[i] = Long.parseLong(pag[i].trim());
			} catch (NumberFormatException ex) {
				pagos[i] = 0L;
			}
		}
		boolean enRonda = fase.equals("cargando") || fase.equals("listo");
		// el tambor: seis recámaras; verdes las que ya aguantaste, la que sigue marcada y, si salió la bala, roja
		int cx = 62;
		int cy = 82;
		MesaDibujo.cajaBorde(g, 14, 30, 96, 104, EstiloMesa.tarjeta(), EstiloMesa.borde());
		for (int i = 0; i < 6; i++) {
			double an = i * Math.PI / 3.0;
			int x = (int) Math.round(cx + 28.0 * Math.sin(an)) - 7 + 0;
			int y = (int) Math.round(cy - 28.0 * Math.cos(an)) - 7 + 0;
			boolean paso = (enRonda || !res.isEmpty()) && i < sobrevividos;
			boolean salio = res.equals("bang") && i == sobrevividos;
			boolean sigue = fase.equals("listo") && i == sobrevividos && sobrevividos < 6;
			int col = salio ? 0xFFC62828 : (paso ? 0xFF2E9E55 : 0xFF1B2A22);
			g.fill(x, y, x + 14, y + 14, col);
			int borde = sigue ? EstiloMesa.claro() : (salio ? 0xFFFFB0A0 : EstiloMesa.borde());
			g.fill(x, y, x + 14, y + 1, borde);
			g.fill(x, y + 13, x + 14, y + 14, borde);
			g.fill(x, y, x + 1, y + 14, borde);
			g.fill(x + 13, y, x + 14, y + 14, borde);
			g.fill(x + 4, y + 4, x + 10, y + 10, salio ? 0xFFFFD9D0 : 0xFF0A0F0C);
		}
		g.fill(cx - 4, cy - 4, cx + 4, cy + 4, EstiloMesa.borde());
		MesaDibujo.textoC(g, textRenderer, "1 bala · 6 recámaras", cx, 124.0F, GRIS, 0.7F);
		// la escalera de lo que se cobra
		for (int i = 4; i >= 0; i--) {
			int y = 30 + (4 - i) * 21;
			boolean alcanzado = (enRonda || !res.isEmpty()) && sobrevividos > i;
			boolean actual = alcanzado && sobrevividos == i + 1;
			long m = i < pagos.length ? pagos[i] : 0L;
			MesaDibujo.cajaBorde(g, 122, y, 128, 18, actual ? EstiloMesa.boton() : EstiloMesa.tarjeta(), alcanzado ? EstiloMesa.claro() : EstiloMesa.borde());
			MesaDibujo.texto(g, textRenderer, (i + 1) + (i == 0 ? " disparo" : " disparos"), 128.0F, y + 10.0F, alcanzado ? 0xFFFFFFFF : GRIS, 0.8F);
			long monto = apostado > 0L ? apostado * m / 100L : 0L;
			MesaDibujo.textoD(g, textRenderer, multC(m) + (monto > 0L ? " · " + fmt(monto) : ""), 246.0F, y + 10.0F, alcanzado ? EstiloMesa.claro() : 0xFFFFFFFF, 0.8F);
		}
		String txt;
		int cc = GRIS;
		if (fase.equals("cargando")) {
			txt = "Cargando el revólver…";
			cc = EstiloMesa.claro();
		} else if (fase.equals("listo")) {
			txt = sobrevividos == 0 ? "Dispara: cada disparo que aguantes sube lo que cobras" : "Cobras " + multC(pagos[Math.min(pagos.length, sobrevividos) - 1]) + " si te retiras";
			cc = EstiloMesa.claro();
		} else if (res.equals("bang")) {
			txt = "¡BANG! Perdiste " + fmt(apostado);
			cc = ROJO;
		} else if (res.equals("retiro")) {
			txt = "Te retiraste: ganaste +" + fmt(l(e, "recibido") - apostado);
			cc = VERDE;
		} else {
			txt = "Una bala, seis recámaras: ¿cuántos disparos aguantas?";
		}
		mensajeFila(g, txt, cc);
		if (enRonda) {
			boolean libre = !ocupado();
			boolean puedeSeguir = fase.equals("listo") && sobrevividos < pagos.length;
			boolean puedeCobrar = fase.equals("listo") && sobrevividos > 0;
			long cobro = puedeCobrar ? apostado * pagos[sobrevividos - 1] / 100L : 0L;
			boton(g, 60, 165, 90, 14, fase.equals("cargando") ? "Cargando…" : "Disparar", libre && puedeSeguir, true, () -> enviar("disparar"));
			boton(g, 152, 165, 96, 14, puedeCobrar ? "Retirarse y cobrar " + fmt(cobro) : "Retirarse", libre && puedeCobrar, false, () -> enviar("retirar"));
		}
	}

	// ---- dados ----

	private static final String[] ZONA_NOMBRE = {"Bajo (2 a 6)", "Siete", "Alto (8 a 12)", "Dobles"};

	private void mesaDados(DrawContext g, long t) {
		boolean animando = animIni >= 0L && t < revelar;
		// antes de la primera tirada los dados esperan con una cara cualquiera
		int d1 = b(e, "jugado") ? (int) l(e, "d1") : 3;
		int d2 = b(e, "jugado") ? (int) l(e, "d2") : 4;
		int x1 = 84;
		int x2 = 136;
		int y = 38;
		if (animando) {
			double p = (t - animIni) / (double) animDur;
			long fase = t / 85L;
			int a = 1 + (int) Math.floorMod(fase * 7L + 3L, 6L);
			int b2 = 1 + (int) Math.floorMod(fase * 5L + 1L, 6L);
			int sacude = (int) Math.round(Math.sin(t / 38.0) * 4.0 * (1.0 - p));
			int salto = (int) Math.round(Math.abs(Math.sin(p * Math.PI * 3.0)) * 14.0 * (1.0 - p));
			MesaDibujo.dado(g, x1 + sacude, y - salto, a);
			MesaDibujo.dado(g, x2 - sacude, y - salto + 2, b2);
		} else {
			MesaDibujo.dado(g, x1, y, d1);
			MesaDibujo.dado(g, x2, y, d2);
			if (b(e, "jugado")) {
				MesaDibujo.textoC(g, textRenderer, "Suman " + (d1 + d2) + (d1 == d2 ? " · dobles" : ""), W / 2.0F, 82.0F, 0xFFFFFFFF, 0.9F);
			}
		}
		JsonArray pagos = a(e, "pagos");
		JsonArray ap = a(e, "apuestas");
		int suma = d1 + d2;
		boolean[] acierta = {suma <= 6, suma == 7, suma >= 8, d1 == d2};
		for (int i = 0; i < 4; i++) {
			int x = 7 + i * 62;
			int y0 = 90;
			boolean mostrarGana = !animando && b(e, "jugado") && acierta[i] && i < ap.size() && ap.get(i).getAsLong() > 0L;
			boolean hover = !ocupado() && sobre(x, y0, 56, 46);
			int borde = mostrarGana ? VERDE : (hover ? EstiloMesa.claro() : EstiloMesa.borde());
			MesaDibujo.cajaBorde(g, x, y0, 56, 46, hover ? EstiloMesa.zonaHover() : EstiloMesa.zona(), borde);
			MesaDibujo.textoC(g, textRenderer, ZONA_NOMBRE[i], x + 28.0F, y0 + 9.0F, 0xFFFFFFFF, 0.8F);
			MesaDibujo.textoC(g, textRenderer, i < pagos.size() ? mult(pagos.get(i).getAsLong()) : "", x + 28.0F, y0 + 21.0F, EstiloMesa.claro(), 1.0F);
			if (zona[i] > 0L) {
				MesaDibujo.cajaBorde(g, x + 6, y0 + 30, 44, 12, EstiloMesa.monto(), EstiloMesa.borde());
				MesaDibujo.textoC(g, textRenderer, fmt(zona[i]), x + 28.0F, y0 + 36.5F, 0xFFFFFFFF, 0.8F);
			}
			final int idx = i;
			if (!ocupado()) {
				botones.add(new Boton(x, y0, 56, 46, () -> {
					// una sola zona a la vez: al tocar otra, la anterior se quita
					for (int q = 0; q < zona.length; q++) {
						if (q != idx) {
							zona[q] = 0L;
						}
					}
					long nuevo = Math.min(max(), zona[idx] + FICHAS[ficha]);
					if (nuevo != zona[idx] && nuevo <= Math.max(dispo(), 0L)) {
						zona[idx] = nuevo;
						ficha();
					}
				}, () -> {
					zona[idx] = Math.max(0L, zona[idx] - FICHAS[ficha]);
					ficha();
				}));
			}
		}
		String txt = null;
		int col = GRIS;
		if (!animando && b(e, "jugado") && animIni >= 0L) {
			long total = 0L;
			for (JsonElement x : ap) {
				total += x.getAsLong();
			}
			long neto = l(e, "recibido") - total;
			txt = neto > 0L ? "Ganaste +" + fmt(neto) : (neto == 0L ? "Recuperas lo apostado" : "Perdiste " + fmt(-neto));
			col = neto > 0L ? VERDE : (neto == 0L ? GRIS : ROJO);
		} else if (!animando) {
			txt = "Una zona a la vez · clic derecho quita";
		}
		mensajeFila(g, txt, col);
	}

	// ---- color de la ruleta ----

	private static String nombreColor(int i) {
		String id = Color.byIndex(i).id;
		return Character.toUpperCase(id.charAt(0)) + id.substring(1);
	}

	private void mesaColor(DrawContext g) {
		JsonArray pagos = a(e, "pagos");
		boolean girando = b(e, "girando");
		boolean op = b(e, "op");
		String[] m = new String[8];
		for (int i = 0; i < 8; i++) {
			m[i] = i < pagos.size() ? mult(pagos.get(i).getAsLong()) : "";
		}
		int hover = ocupado() || girando || op ? -1 : MesaDibujo.colorEn(lx, ly);
		MesaDibujo.rueda(g, textRenderer, hover, girando || op, m);
		g.drawTexture(CajeroCliente.icono(2), MesaDibujo.RUEDA_X - 9, MesaDibujo.RUEDA_Y - 9, 18, 18, 0.0F, 0.0F, 12, 12, 12, 12);
		if (girando) {
			MesaDibujo.textoC(g, textRenderer, "Girando…", MesaDibujo.RUEDA_X, MesaDibujo.RUEDA_Y + 59.0F, EstiloMesa.claro(), 0.9F);
		}
		JsonArray lista = a(e, "apuestas");
		MesaDibujo.cajaBorde(g, 158, 28, 92, 108, EstiloMesa.tarjeta(), EstiloMesa.borde());
		MesaDibujo.textoC(g, textRenderer, "Tus apuestas (" + lista.size() + ")", 204.0F, 36.0F, EstiloMesa.claro(), 0.85F);
		long total = 0L;
		int filas = 9;
		desplazar = Math.max(0, Math.min(desplazar, Math.max(0, lista.size() - filas)));
		for (int i = 0; i < lista.size(); i++) {
			total += lista.get(i).getAsJsonObject().get("monto").getAsLong();
		}
		for (int j = 0; j < filas && j + desplazar < lista.size(); j++) {
			int idx = j + desplazar;
			JsonObject it = lista.get(idx).getAsJsonObject();
			int c = (int) l(it, "color");
			int y = 46 + j * 10;
			g.fill(163, y - 3, 169, y + 3, 0xFF000000 | Color.byIndex(c).rgb);
			MesaDibujo.texto(g, textRenderer, nombreColor(c), 172.0F, y, 0xFFFFFFFF, 0.75F);
			MesaDibujo.textoD(g, textRenderer, fmt(l(it, "monto")), 234.0F, y, EstiloMesa.claro(), 0.75F);
			boolean activo = !ocupado() && !girando;
			boolean hv = activo && sobre(238, y - 4, 8, 8);
			MesaDibujo.cajaBorde(g, 238, y - 4, 8, 8, hv ? 0xFF8A2A2A : 0xFF4A1F1F, 0xFFB85050);
			MesaDibujo.textoC(g, textRenderer, "x", 242.0F, y + 0.5F, 0xFFFFFFFF, 0.6F);
			if (activo) {
				botones.add(new Boton(238, y - 4, 8, 8, () -> {
					click();
					enviar("retirar:" + idx);
				}, null));
			}
		}
		if (lista.size() > filas) {
			MesaDibujo.textoC(g, textRenderer, "rueda del mouse: ver más", 204.0F, 129.0F, GRIS, 0.65F);
		}
		if (total > 0L) {
			MesaDibujo.textoC(g, textRenderer, "Total " + fmt(total), 204.0F, lista.size() > filas ? 122.0F : 128.0F, 0xFFFFFFFF, 0.8F);
		}
		String txt;
		if (op) {
			txt = "Los operadores no apuestan aquí";
		} else if (hover >= 0) {
			txt = nombreColor(hover) + " · paga " + m[hover] + " · apuestas " + fmt(apuesta);
		} else {
			txt = girando ? "Se cobra al terminar de girar" : "Toca un color para apostar · se paga cuando gira la ruleta";
		}
		mensajeFila(g, txt, GRIS);
	}

	// ---- blackjack ----

	private void mesaBlackjack(DrawContext g, long t) {
		String fase = s(e, "fase");
		JsonArray cr = a(e, "crupier");
		JsonArray ms = a(e, "manos");
		boolean repartiendo = t < revelar;
		MesaDibujo.texto(g, textRenderer, "Casa", 8.0F, 32.0F, EstiloMesa.claro(), 0.8F);
		if (cr.size() > 0 && !repartiendo) {
			MesaDibujo.texto(g, textRenderer, Long.toString(l(e, "crupierValor")), 8.0F, 42.0F, 0xFFFFFFFF, 1.0F);
		}
		int ancho = MesaDibujo.CARTA_W + 18 * Math.max(0, cr.size() - 1);
		for (int i = 0; i < cr.size(); i++) {
			carta(g, "c" + i, cr.get(i).getAsString(), 128 - ancho / 2 + i * 18, 28, t);
		}
		if (cr.isEmpty()) {
			MesaDibujo.textoC(g, textRenderer, "Haz tu apuesta y reparte", 128.0F, 50.0F, GRIS, 0.9F);
			MesaDibujo.textoC(g, textRenderer, "Blackjack paga 6 a 5 · la casa pide con 17 blando", 128.0F, 64.0F, GRIS, 0.75F);
		}
		int activa = (int) l(e, "activa");
		for (int h = 0; h < ms.size(); h++) {
			JsonObject m = ms.get(h).getAsJsonObject();
			JsonArray cs = a(m, "cartas");
			int centro = ms.size() == 1 ? 128 : 68 + 120 * h;
			int w = MesaDibujo.CARTA_W + 14 * Math.max(0, cs.size() - 1);
			int paso = ms.size() == 1 ? 18 : 14;
			w = MesaDibujo.CARTA_W + paso * Math.max(0, cs.size() - 1);
			for (int i = 0; i < cs.size(); i++) {
				carta(g, "m" + h + "_" + i, cs.get(i).getAsString(), centro - w / 2 + i * paso, 78, t);
			}
			if (fase.equals("jugando") && h == activa && ms.size() > 1) {
				g.fill(centro - w / 2, 115, centro - w / 2 + w, 117, EstiloMesa.claro());
			}
			if (!repartiendo) {
				String valor = "Suma " + l(m, "valor") + (b(m, "blando") && l(m, "valor") < 21L ? " (blando)" : "") + " · apuesta " + fmt(l(m, "apuesta"));
				MesaDibujo.textoC(g, textRenderer, valor, centro, 123.0F, 0xFFFFFFFF, 0.75F);
				String r = s(m, "resultado");
				if (fase.equals("fin") && !r.isEmpty()) {
					long neto = l(m, "pago") - l(m, "apuesta");
					String txt = switch (r) {
						case "blackjack" -> "¡Blackjack! +" + fmt(neto);
						case "gana" -> "Ganas +" + fmt(neto);
						case "empata" -> "Empate";
						case "pasada" -> "Te pasaste";
						default -> "Pierdes " + fmt(-neto);
					};
					int col = r.equals("blackjack") ? EstiloMesa.claro() : (r.equals("gana") ? VERDE : (r.equals("empata") ? GRIS : ROJO));
					MesaDibujo.textoC(g, textRenderer, txt, centro, 133.0F, col, 0.9F);
				}
			}
		}
		String txt = null;
		int col = GRIS;
		if (fase.equals("jugando") && !repartiendo) {
			txt = "Tu turno";
		} else if (fase.equals("fin") && !repartiendo && ms.size() > 1) {
			long total = 0L;
			for (JsonElement x : ms) {
				total += l(x.getAsJsonObject(), "pago") - l(x.getAsJsonObject(), "apuesta");
			}
			txt = resumen(total, "En total", "En total");
			col = total > 0L ? VERDE : (total == 0L ? GRIS : ROJO);
		}
		if (fase.equals("jugando") && !repartiendo) {
			acciones(g);
		}
		mensajeFila(g, ms.size() > 1 || txt != null ? txt : null, col);
	}

	private void acciones(DrawContext g) {
		boolean libre = !ocupado();
		boton(g, 7, 165, 56, 14, "Pedir", libre, true, () -> enviar("pedir"));
		boton(g, 66, 165, 56, 14, "Plantarse", libre, true, () -> enviar("plantarse"));
		boton(g, 125, 165, 56, 14, "Doblar", libre && b(e, "puedeDoblar"), false, () -> enviar("doblar"));
		boton(g, 184, 165, 64, 14, "Dividir", libre && b(e, "puedeDividir"), false, () -> enviar("dividir"));
	}

	/** Una carta que entra deslizándose desde el mazo (arriba a la derecha). */
	private void carta(DrawContext g, String clave, String c, int x, int y, long t) {
		Long inicio = aparece.get(clave);
		long ini = inicio == null ? 0L : inicio;
		if (ini > t) {
			return;
		}
		double p = Math.min(1.0, (t - ini) / 260.0);
		double q = 1.0 - Math.pow(1.0 - p, 3.0);
		int cx = (int) Math.round(236 + (x - 236) * q);
		int cy = (int) Math.round(10 + (y - 10) * q);
		MesaDibujo.carta(g, textRenderer, c, cx, cy);
	}

	// ---- entrada ----

	@Override
	public boolean mouseClicked(double mx, double my, int boton) {
		medir();
		lx = (mx * gs - px0) / k;
		ly = (my * gs - py0) / k;
		if (boton == 0 && !estiloAbierto && juego == JuegoMesa.COLOR && !ocupado() && !b(e, "girando") && !b(e, "op")) {
			int c = MesaDibujo.colorEn(lx, ly);
			if (c >= 0) {
				JsonArray mis = a(e, "apuestas");
				if (mis.size() > 0 && mis.get(0).getAsJsonObject().get("color").getAsInt() != c) {
					poner("Solo un color a la vez: retira tu apuesta para cambiar", ROJO);
					sonar(SoundEvents.ENTITY_VILLAGER_NO, 1.0F, 0.7F);
				} else if (apuesta < min() || apuesta > dispo()) {
					poner(apuesta <= 0L ? "Elige cuánto apostar con las fichas" : "No te alcanza", ROJO);
					sonar(SoundEvents.ENTITY_VILLAGER_NO, 1.0F, 0.7F);
				} else {
					click();
					enviar("apostar:" + c + ":" + apuesta);
				}
				return true;
			}
		}
		for (int i = botones.size() - 1; i >= 0; i--) {
			Boton bt = botones.get(i);
			if (lx >= bt.x() && lx < bt.x() + bt.w() && ly >= bt.y() && ly < bt.y() + bt.h()) {
				Runnable r = boton == 1 ? bt.der() : bt.izq();
				if (boton <= 1 && r != null) {
					r.run();
					return true;
				}
			}
		}
		return super.mouseClicked(mx, my, boton);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double delta) {
		if (juego == JuegoMesa.COLOR) {
			desplazar -= (int) Math.signum(delta);
			return true;
		}
		return super.mouseScrolled(mx, my, dx, delta);
	}

	@Override
	public void tick() {
		if (cerrarAlGirar) {
			cerrarAlGirar = false;
			close();
			return;
		}
		long t = ahora();
		if (t >= revelar) {
			saldoVis = l(e, "saldo");
			monedasVis = l(e, "monedas");
		}
		if (animIni >= 0L && t < revelar && juego == JuegoMesa.RULETA) {
			double p = (t - animIni) / (double) animDur;
			if (t - golpe > 50.0 + 360.0 * p * p) {
				golpe = t;
				sonar(SoundEvents.BLOCK_NOTE_BLOCK_HAT.value(), 1.0F + (float) (1.0 - p) * 0.4F, 0.55F);
			}
		}
		if (animIni >= 0L && t < revelar && juego == JuegoMesa.DADOS && t - golpe > 110L) {
			golpe = t;
			sonar(SoundEvents.BLOCK_WOOD_HIT, 0.8F + (float) Math.random() * 0.6F, 0.7F);
		}
		if (juego == JuegoMesa.BLACKJACK) {
			for (Map.Entry<String, Long> c : aparece.entrySet()) {
				if (c.getValue() > 0L && c.getValue() <= t && sonadas.add(c.getKey())) {
					sonar(SoundEvents.ITEM_BOOK_PAGE_TURN, 1.1F, 0.9F);
				}
			}
		}
		if (sonidoPendiente && t >= revelar) {
			sonidoPendiente = false;
			if (netoPendiente > 0L) {
				sonar(SoundEvents.ENTITY_PLAYER_LEVELUP, 1.4F, 0.6F);
				if (netoPendiente >= 100L) {
					sonar(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.2F, 1.0F);
				}
			} else if (netoPendiente < 0L && netoPendiente != Long.MIN_VALUE) {
				sonar(SoundEvents.ENTITY_VILLAGER_NO, 1.5F, 0.4F);
			}
		}
	}
}
