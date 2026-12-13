package fabisafio.cliente.guia;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import fabisafio.cliente.guia.GuiaCliente.Celda;
import fabisafio.cliente.guia.GuiaCliente.Tipo;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * La guía (tecla G). Mismo diseño que la del prototipo: lienzo virtual de 1630×965 con el marco metálico, pestañas flotantes a la
 * izquierda, rejilla de casillas con incógnitas y, al pulsar un objeto, el panel con su crafteo en una rejilla de 3×3. Solo enseña
 * lo que la ruleta ya desbloqueó.
 */
public final class PantallaGuia extends Screen {
	private static final int AN = 1630, AL = 965;
	private static final Identifier MARCO = tex("marco");
	private static final Identifier INCOGNITO = tex("incognito");
	private static final Identifier RULETA = tex("ruleta");
	private static final Identifier SLOT = tex("tab_slot");
	private static final Identifier[] PESTANAS = {tex("tab_crafteos"), tex("tab_mobs_items"), tex("tab_activos")};
	private static final Identifier[] TIP_ICONO = {tex("tip_libro"), tex("tip_flecha"), tex("tip_flecha")};
	private static final int[][] TIP_TAM = {{21, 17}, {27, 24}, {27, 24}};
	private static final String[] NOMBRES = {"Mobs", "Objetos", "Activos"};
	private static final int[] COLOR_TAB = {0xFF9A1F, 0xC8FF2E, 0xFF6A3C};
	private static final int TAB_X = 76, TAB_PASO = 216, TAB_Y0 = 72, TAB = 176;
	private static final int GRID_Y = 66, GRID_Y2 = 902, VISTA = 836, BARRA_X = 1532, BARRA_W = 14;

	private static final Map<String, ItemStack> PILAS = new HashMap<>();
	private static final Map<String, Optional<LivingEntity>> MOBS = new HashMap<>();

	private final Screen padre;
	private float s = 1.0F, ox, oy;
	private int pestana = 0;
	private final float[] objetivo = new float[3], actual = new float[3];
	private float altoActivos;
	private long ultimo = Util.getMeasuringTimeMs();
	private boolean arrastrando;
	private String panelItem, panelTip, gridTip;
	private List<Text> tipMob;
	private List<Celda> paginaCache;
	private int paginaDe = -1;

	public PantallaGuia(Screen padre) {
		super(Text.literal("Guía"));
		this.padre = padre;
		MOBS.clear();
		sonar("guia.abrir");
	}

	private static Identifier tex(String n) {
		return Identifier.of("fabisafio", "textures/gui/codex/" + n + ".png");
	}

	private static void sonar(String evento) {
		MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(SoundEvent.of(Identifier.of("fabisafio", evento)), 1.0F));
	}

	// ---------- geometría ----------

	private int celda() {
		return pestana == 0 ? 137 : 88;
	}

	private int cols() {
		return pestana == 0 ? GuiaCliente.MOB_COLS : GuiaCliente.OBJ_COLS;
	}

	private int gridX() {
		return 342 - celda() / 2;
	}

	private int gridX2() {
		return gridX() + cols() * celda();
	}

	private List<Celda> pagina() {
		if (paginaCache == null || paginaDe != pestana || ticksPagina != ticks) {
			paginaCache = pestana == 0 ? GuiaCliente.paginaMobs() : pestana == 1 ? GuiaCliente.paginaObjetos() : List.of();
			paginaDe = pestana;
			ticksPagina = ticks;
		}
		return paginaCache;
	}

	private int ticks, ticksPagina = -1;

	@Override
	public void tick() {
		ticks++;
	}

	private int filas() {
		return pagina().size() / cols();
	}

	private void calcular() {
		s = Math.min(width * 0.985F / AN, height * 0.985F / AL);
		ox = (width - AN * s) / 2.0F;
		oy = (height - AL * s) / 2.0F;
	}

	private static float flote() {
		return (float) (Math.sin(Util.getMeasuringTimeMs() / 1000.0 * 3.6) * 8.0);
	}

	private static int tabY(int i) {
		return TAB_Y0 + i * TAB_PASO;
	}

	private int pestanaBajo(double lx, double ly) {
		for (int i = 0; i < PESTANAS.length; i++) {
			if (lx >= TAB_X && lx < TAB_X + TAB && ly >= tabY(i) - 14 && ly < tabY(i) + TAB + 14) {
				return i;
			}
		}
		return -1;
	}

	private float alto() {
		if (pestana == 2) {
			return altoActivos;
		}
		return filas() * celda();
	}

	private float maximo() {
		return Math.max(0.0F, alto() - VISTA);
	}

	private boolean sobreBarra(double lx, double ly) {
		return lx >= BARRA_X - 4 && lx < BARRA_X + BARRA_W + 4 && ly >= GRID_Y && ly < GRID_Y2;
	}

	private int indiceCelda(double lx, double ly) {
		if (lx < gridX() || lx >= gridX2() || ly < GRID_Y || ly >= GRID_Y2) {
			return -1;
		}
		int fila = (int) ((ly - GRID_Y + actual[pestana]) / celda());
		int i = fila * cols() + (int) ((lx - gridX()) / celda());
		return i < pagina().size() ? i : -1;
	}

	// ---------- dibujo ----------

	private void texto(DrawContext g, String t, int x, int y, float k, int argb) {
		g.getMatrices().push();
		g.getMatrices().translate(x, y, 0.0F);
		g.getMatrices().scale(k, k, 1.0F);
		g.drawText(textRenderer, t, 0, 0, argb, true);
		g.getMatrices().pop();
	}

	private static ItemStack pila(String id) {
		return PILAS.computeIfAbsent(id, k -> {
			Identifier i = Identifier.tryParse(k);
			return i != null && Registries.ITEM.containsId(i) ? new ItemStack(Registries.ITEM.get(i)) : ItemStack.EMPTY;
		});
	}

	private static String idDe(Item it) {
		return Registries.ITEM.getId(it).toString();
	}

	/** El color del nombre de un objeto, según su mineral. */
	private static int colorDe(String id) {
		String p = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
		if (p.startsWith("silvestrita")) {
			return 0x8FA05A;
		} else if (p.startsWith("aurorita")) {
			return 0xE08AF0;
		} else if (p.startsWith("estelita")) {
			return 0x5CA8FF;
		}
		for (String[] m : new String[][] {{"wooden", "B88C55"}, {"stone", "BBBBBB"}, {"iron", "E8E8E8"}, {"golden", "FFD84A"},
			{"netherite", "A08FA8"}, {"leather", "C68642"}, {"turtle", "58C466"}}) {
			if (p.startsWith(m[0])) {
				return Integer.parseInt(m[1], 16);
			}
		}
		return 0x55E6FF;
	}

	@Override
	public void render(DrawContext g, int mouseX, int mouseY, float parcial) {
		calcular();
		long ahora = Util.getMeasuringTimeMs();
		float dt = Math.min(0.1F, (ahora - ultimo) / 1000.0F);
		ultimo = ahora;
		objetivo[pestana] = Math.max(0.0F, Math.min(objetivo[pestana], maximo()));
		for (int i = 0; i < PESTANAS.length; i++) {
			actual[i] += (objetivo[i] - actual[i]) * Math.min(1.0F, dt * 16.0F);
			if (Math.abs(objetivo[i] - actual[i]) < 0.2F) {
				actual[i] = objetivo[i];
			}
		}
		double lx = (mouseX - ox) / s, ly = (mouseY - oy) / s;
		int hoverTab = pestanaBajo(lx, ly);
		g.fill(0, 0, width, height, 0x30000000);
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		g.getMatrices().push();
		g.getMatrices().translate(ox, oy, 0.0F);
		g.getMatrices().scale(s, s, 1.0F);
		g.fill(60, 58, 1570, 903, 0x9C090C14);
		g.getMatrices().pop();

		ItemStack tip = ItemStack.EMPTY;
		tipMob = null;
		gridTip = null;
		int sx0 = pestana == 2 ? ACT_X0 : gridX(), sx1 = pestana == 2 ? ACT_X1 : gridX2();
		g.enableScissor((int) (ox + sx0 * s), (int) (oy + GRID_Y * s), (int) Math.ceil(ox + sx1 * s), (int) Math.ceil(oy + GRID_Y2 * s));
		g.getMatrices().push();
		g.getMatrices().translate(ox, oy, 0.0F);
		g.getMatrices().scale(s, s, 1.0F);
		if (pestana == 2) {
			activos(g);
		} else {
			tip = cuadricula(g, lx, ly);
		}
		g.getMatrices().pop();
		g.disableScissor();

		g.getMatrices().push();
		g.getMatrices().translate(ox, oy, 0.0F);
		g.getMatrices().scale(s, s, 1.0F);
		barra(g);
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		for (int i = 0; i < PESTANAS.length; i++) {
			int y = tabY(i);
			g.drawTexture(SLOT, TAB_X, y, TAB, TAB, 0.0F, 0.0F, 30, 30, 30, 30);
			g.getMatrices().push();
			g.getMatrices().translate(0.0F, flote(), 0.0F);
			g.drawTexture(PESTANAS[i], TAB_X, y, TAB, TAB, 0.0F, 0.0F, 30, 30, 30, 30);
			g.getMatrices().pop();
		}
		if (panelItem != null) {
			panel(g, lx, ly);
		}
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		g.drawTexture(MARCO, 0, 0, AN, AL, 0.0F, 0.0F, 815, 483, 815, 483);
		g.getMatrices().pop();

		if (hoverTab >= 0) {
			tooltipTab(g, hoverTab, mouseX, mouseY);
		} else if (panelItem != null && panelTip != null && rico(panelTip)) {
			tooltipRico(g, panelTip, mouseX, mouseY);
		} else if (panelItem == null && gridTip != null) {
			tooltipRico(g, gridTip, mouseX, mouseY);
		} else if (tipMob != null) {
			g.drawTooltip(textRenderer, tipMob, mouseX, mouseY);
		} else if (!tip.isEmpty()) {
			g.drawItemTooltip(textRenderer, tip, mouseX, mouseY);
		}
	}

	private static final int ACT_X0 = 300, ACT_X1 = 1500;

	/** Pestaña Activos: un recuadro por cada Momento Peñis (rojo) y cada cambio de dificultad (naranja), con su título y mensaje. */
	private void activos(DrawContext g) {
		List<ActivosCliente.Entrada> l = ActivosCliente.lista();
		float sc = actual[pestana];
		int y = Math.round(GRID_Y + 16 - sc);
		if (l.isEmpty()) {
			Text t = Text.literal("No hay nada activo");
			float k = 3.0F;
			int w = Math.round(textRenderer.getWidth(t) * k);
			g.getMatrices().push();
			g.getMatrices().translate((ACT_X0 + ACT_X1 - w) / 2.0F, (GRID_Y + GRID_Y2) / 2.0F - 12.0F, 0.0F);
			g.getMatrices().scale(k, k, 1.0F);
			g.drawText(textRenderer, t, 0, 0, 0xFF8A93A6, true);
			g.getMatrices().pop();
			altoActivos = 0.0F;
			return;
		}
		final float kt = 3.4F, km = 2.5F;
		final int pad = 22, ancho = ACT_X1 - ACT_X0;
		int anchoTexto = Math.round((ancho - pad * 2) / km);
		Boolean seccion = null;
		for (ActivosCliente.Entrada e : l) {
			if (seccion == null || seccion != e.rojo()) {
				seccion = e.rojo();
				texto(g, e.rojo() ? "MOMENTOS PEÑIS" : "CAMBIOS DE DIFICULTAD", ACT_X0 + 4, y, 2.6F, e.rojo() ? 0xFFFF6A5A : 0xFFFFA040);
				y += 40;
			}
			List<OrderedText> lineas = e.texto().isBlank() ? List.of() : textRenderer.wrapLines(Text.literal(e.texto()), anchoTexto);
			int alto = pad + Math.round(9 * kt) + (lineas.isEmpty() ? 0 : 12 + Math.round(lineas.size() * 10 * km)) + pad;
			int fondo = e.rojo() ? 0x8CB0141C : 0x8CD86A10, borde = e.rojo() ? 0xD0FF4040 : 0xD0FFA030;
			g.fill(ACT_X0, y, ACT_X1, y + alto, fondo);
			g.fill(ACT_X0, y, ACT_X0 + 6, y + alto, borde);
			g.fill(ACT_X0, y, ACT_X1, y + 2, borde);
			g.getMatrices().push();
			g.getMatrices().translate(ACT_X0 + pad, y + pad, 0.0F);
			g.getMatrices().scale(kt, kt, 1.0F);
			g.drawText(textRenderer, Text.literal(e.titulo()).formatted(Formatting.BOLD), 0, 0, 0xFFFFFFFF, true);
			g.getMatrices().pop();
			int ly = y + pad + Math.round(9 * kt) + 12;
			for (OrderedText o : lineas) {
				g.getMatrices().push();
				g.getMatrices().translate(ACT_X0 + pad, ly, 0.0F);
				g.getMatrices().scale(km, km, 1.0F);
				g.drawText(textRenderer, o, 0, 0, 0xFFF2F2F2, true);
				g.getMatrices().pop();
				ly += Math.round(10 * km);
			}
			y += alto + 18;
		}
		altoActivos = y + sc - GRID_Y;
	}

	private ItemStack cuadricula(DrawContext g, double lx, double ly) {
		List<Celda> lista = pagina();
		float sc = actual[pestana];
		int celda = celda(), cols = cols(), gx = gridX(), filas = filas();
		int f0 = Math.max(0, (int) (sc / celda));
		int f1 = Math.min(filas - 1, (int) ((sc + VISTA) / celda));
		int hover = panelItem != null ? -1 : indiceCelda(lx, ly);
		ItemStack tip = ItemStack.EMPTY;
		int tamInc = pestana == 0 ? 112 : 82;
		int tamRul = pestana == 0 ? 108 : 78;
		float kItem = pestana == 0 ? 6.4F : 4.6F;
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		for (int f = f0; f <= f1; f++) {
			int y = Math.round(GRID_Y + f * celda - sc);
			for (int c = 0; c < cols; c++) {
				int i = f * cols + c;
				if (i >= lista.size()) {
					break;
				}
				Celda ca = lista.get(i);
				int x = gx + c * celda;
				boolean encima = hover == i;
				if (encima && ca.tipo() != Tipo.RULETA && ca.tipo() != Tipo.VACIO) {
					g.fill(x, y, x + celda, y + celda, 0x20406A99);
				}
				switch (ca.tipo()) {
					case INCOGNITA -> {
						int tt = encima ? tamInc + 6 : tamInc;
						g.drawTexture(INCOGNITO, x + (celda - tt) / 2, y + (celda - tt) / 2, tt, tt, 0.0F, 0.0F, 16, 16, 16, 16);
					}
					case RULETA -> ruleta(g, x + (celda - tamRul) / 2, y + (celda - tamRul) / 2, tamRul);
					case MOB -> {
						LivingEntity vivo = mob(ca.id());
						boolean dibujado = vivo != null && panelItem == null
							&& dibujarMob(g, vivo, x + celda / 2.0F, y + celda / 2.0F, celda * 0.86F);
						RenderSystem.enableBlend();
						RenderSystem.defaultBlendFunc();
						if (!dibujado) {
							ItemStack huevo = huevo(ca.id());
							if (!huevo.isEmpty()) {
								float k = kItem * 1.1F;
								g.getMatrices().push();
								g.getMatrices().translate(x + (celda - 16.0F * k) / 2.0F, y + (celda - 16.0F * k) / 2.0F, 0.0F);
								g.getMatrices().scale(k, k, 1.0F);
								g.drawItem(huevo, 0, 0);
								g.getMatrices().pop();
								RenderSystem.enableBlend();
								RenderSystem.defaultBlendFunc();
							} else {
								g.drawTexture(INCOGNITO, x + (celda - tamInc) / 2, y + (celda - tamInc) / 2, tamInc, tamInc, 0.0F, 0.0F, 16, 16, 16, 16);
							}
						}
						if (encima) {
							tipMob = tooltipMob(ca.id());
						}
					}
					case ITEM -> {
						ItemStack st = pila(ca.id());
						if (!st.isEmpty()) {
							g.getMatrices().push();
							g.getMatrices().translate(x + (celda - 16.0F * kItem) / 2.0F, y + (celda - 16.0F * kItem) / 2.0F, 0.0F);
							g.getMatrices().scale(kItem, kItem, 1.0F);
							g.drawItem(st, 0, 0);
							g.getMatrices().pop();
							RenderSystem.enableBlend();
							RenderSystem.defaultBlendFunc();
							if (encima) {
								tip = st;
								if (rico(ca.id())) {
									gridTip = ca.id();
								}
							}
						} else {
							g.drawTexture(INCOGNITO, x + (celda - tamInc) / 2, y + (celda - tamInc) / 2, tamInc, tamInc, 0.0F, 0.0F, 16, 16, 16, 16);
						}
					}
					default -> {
					}
				}
			}
		}
		// las líneas finas entre casillas: solo alrededor de las que tienen algo (ni huecos ni la ruleta)
		int linea = 0x1E3F6FD0;
		for (int f = f0; f <= Math.min(filas - 1, f1 + 1); f++) {
			int y = Math.round(GRID_Y + f * celda - sc);
			for (int c = 0; c < cols; c++) {
				int i = f * cols + c;
				if (i >= lista.size() || sinBorde(lista, i)) {
					continue;
				}
				int x = gx + c * celda;
				boolean izqVacia = c == 0 || sinBorde(lista, i - 1) && lista.get(i - 1).tipo() != Tipo.RULETA;
				boolean arrVacia = f == 0 || sinBorde(lista, i - cols) && lista.get(i - cols).tipo() != Tipo.RULETA;
				boolean derR = c + 1 < cols && i + 1 < lista.size() && lista.get(i + 1).tipo() == Tipo.RULETA;
				boolean abaR = i + cols < lista.size() && lista.get(i + cols).tipo() == Tipo.RULETA;
				if (!derR) {
					g.fill(x + celda - 1, y, x + celda + 1, y + celda, linea);
				}
				if (!abaR) {
					g.fill(x, y + celda - 1, x + celda, y + celda + 1, linea);
				}
				if (izqVacia) {
					g.fill(x - 1, y, x + 1, y + celda, linea);
				}
				if (arrVacia) {
					g.fill(x, y - 1, x + celda, y + 1, linea);
				}
			}
		}
		return tip;
	}

	/** true si la casilla no lleva borde propio: es un hueco o la ruleta. */
	private static boolean sinBorde(List<Celda> l, int i) {
		Tipo t = l.get(i).tipo();
		return t == Tipo.VACIO || t == Tipo.RULETA;
	}

	private List<Text> tooltipMob(String id) {
		GuiaCliente.Mob m = GuiaCliente.mob(id);
		List<Text> l = new ArrayList<>();
		Identifier i = Identifier.tryParse(id);
		String nombre = m != null && !m.nombre().isEmpty() ? m.nombre()
			: i != null && Registries.ENTITY_TYPE.containsId(i) ? Registries.ENTITY_TYPE.get(i).getName().getString() : id;
		l.add(Text.literal(nombre));
		if (m != null && !m.descripcion().isEmpty()) {
			for (OrderedText o : textRenderer.wrapLines(Text.literal(m.descripcion()).formatted(Formatting.GRAY), 200)) {
				StringBuilder b = new StringBuilder();
				o.accept((idx, estilo, cp) -> {
					b.appendCodePoint(cp);
					return true;
				});
				l.add(Text.literal(b.toString()).formatted(Formatting.GRAY));
			}
		}
		return l;
	}

	private static ItemStack huevo(String id) {
		Identifier i = Identifier.tryParse(id);
		if (i == null || !Registries.ENTITY_TYPE.containsId(i)) {
			return ItemStack.EMPTY;
		}
		SpawnEggItem e = SpawnEggItem.forEntity(Registries.ENTITY_TYPE.get(i));
		return e == null ? ItemStack.EMPTY : new ItemStack(e);
	}

	private static LivingEntity mob(String id) {
		return MOBS.computeIfAbsent(id, k -> {
			try {
				MinecraftClient mc = MinecraftClient.getInstance();
				Identifier i = Identifier.tryParse(k);
				if (mc.world == null || i == null || !Registries.ENTITY_TYPE.containsId(i)) {
					return Optional.empty();
				}
				EntityType<?> tipo = Registries.ENTITY_TYPE.get(i);
				return tipo.create(mc.world) instanceof LivingEntity l ? Optional.of(l) : Optional.empty();
			} catch (Exception e) {
				return Optional.empty();
			}
		}).orElse(null);
	}

	private boolean dibujarMob(DrawContext g, LivingEntity l, float cx, float cy, float caja) {
		try {
			float h = Math.max(0.25F, l.getHeight());
			float w = Math.max(0.25F, l.getWidth());
			float escala = Math.min(caja / h, caja / (w * 1.15F));
			float giro = -28.0F;
			l.age = 0;
			l.bodyYaw = 180.0F + giro;
			l.prevBodyYaw = l.bodyYaw;
			l.setYaw(180.0F + giro);
			l.prevYaw = l.getYaw();
			l.setPitch(0.0F);
			l.prevPitch = 0.0F;
			l.headYaw = l.getYaw();
			l.prevHeadYaw = l.getYaw();
			Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI);
			InventoryScreen.drawEntity(g, cx, cy, escala, new Vector3f(0.0F, h / 2.0F, 0.0F), pose, new Quaternionf(), l);
			return true;
		} catch (Exception e) {
			return false;
		}
	}

	/** La ruleta de cada fila, con el destello que la cruza. */
	private void ruleta(DrawContext g, int x, int y, int tam) {
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		g.drawTexture(RULETA, x, y, tam, tam, 0.0F, 0.0F, 16, 16, 16, 16);
		double ciclo = Util.getMeasuringTimeMs() % 3400L / 3400.0;
		if (ciclo > 0.72) {
			return;
		}
		double p = -0.22 + 1.44 * (ciclo / 0.72);
		float px = tam / 16.0F;
		for (int gy = 0; gy < 16; gy++) {
			for (int gx = 0; gx < 16; gx++) {
				double dd = ((gx + 0.5) / 16.0 + (1.0 - (gy + 0.5) / 16.0)) / 2.0;
				double fo = 1.0 - Math.abs(dd - p) / 0.17;
				if (fo <= 0.0) {
					continue;
				}
				float cre = 1.0F + 0.3F * (float) fo;
				float w = px * cre;
				float bx = x + gx * px - (w - px) / 2.0F;
				float by = y + gy * px - (w - px) / 2.0F;
				g.getMatrices().push();
				g.getMatrices().translate(bx, by, 1.0F);
				g.getMatrices().scale(w / px, w / px, 1.0F);
				RenderSystem.defaultBlendFunc();
				g.drawTexture(RULETA, 0, 0, Math.round(px), Math.round(px), gx, gy, 1, 1, 16, 16);
				RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
				RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, (float) fo * 0.85F);
				g.drawTexture(RULETA, 0, 0, Math.round(px), Math.round(px), gx, gy, 1, 1, 16, 16);
				RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
				RenderSystem.defaultBlendFunc();
				g.getMatrices().pop();
			}
		}
	}

	private void barra(DrawContext g) {
		float max = maximo();
		g.fill(BARRA_X, GRID_Y, BARRA_X + BARRA_W, GRID_Y2, 0xFF0B1220);
		if (max <= 0.0F) {
			return;
		}
		int alto = GRID_Y2 - GRID_Y;
		int th = Math.max(48, (int) (alto * VISTA / alto()));
		int ty = GRID_Y + (int) ((alto - th) * (actual[pestana] / max));
		g.fill(BARRA_X + 2, ty, BARRA_X + BARRA_W - 2, ty + th, arrastrando ? 0xFF9DB6E0 : 0xFF5E7BA8);
	}

	// ---------- el panel de un crafteo ----------

	private boolean rico(String id) {
		return id != null && !id.isEmpty() && !pila(id).isEmpty() && GuiaCliente.receta(id) != null;
	}

	private ItemStack[] receta(String id) {
		GuiaCliente.Receta r = GuiaCliente.receta(id);
		if (r == null) {
			return null;
		}
		ItemStack[] o = new ItemStack[9];
		for (int i = 0; i < 9; i++) {
			o[i] = r.mesa()[i].isEmpty() ? ItemStack.EMPTY : pila(r.mesa()[i]);
		}
		return o;
	}

	private int slotBajo(double lx, double ly) {
		for (int f = 0; f < 3; f++) {
			for (int c = 0; c < 3; c++) {
				int sx = 319 + c * 140, sy = 331 + f * 140;
				if (lx >= sx && lx < sx + 128 && ly >= sy && ly < sy + 128) {
					return f * 3 + c;
				}
			}
		}
		return -1;
	}

	private boolean dentroPanel(double lx, double ly) {
		return lx >= 257.0 && lx < 1373.0 && ly >= 119.0 && ly < 805.0;
	}

	private void panel(DrawContext g, double lx, double ly) {
		String id = panelItem;
		ItemStack st = pila(id);
		GuiaCliente.Receta rc = GuiaCliente.receta(id);
		panelTip = null;
		int col = colorDe(id);
		g.getMatrices().push();
		g.getMatrices().translate(0.0F, 0.0F, 300.0F);
		g.fill(257, 119, 1373, 805, 0xFF2B3151);
		g.fill(265, 127, 1365, 797, 0xFFD9DAE2);
		g.fill(293, 155, 1337, 277, 0xFF0A1220);
		for (int yy = 161; yy < 273; yy += 7) {
			g.fill(299, yy, 1331, yy + 2, 0x16FFFFFF);
		}
		String nombre = st.getName().getString();
		float k = 5.2F;
		float ancho = textRenderer.getWidth(nombre) * k;
		if (ancho > 980.0F) {
			k = 980.0F / Math.max(1, textRenderer.getWidth(nombre));
			ancho = 980.0F;
		}
		texto(g, nombre, Math.round(815.0F - ancho / 2.0F), Math.round(216.0F - 4.0F * k), k, 0xFF000000 | col);
		ItemStack[] rec = receta(id);
		g.fill(305, 317, 741, 753, 0xFFA9ACB8);
		int t = 10;
		int[] cs = {0xFF7CE04A, 0xFFE8E04A, 0xFFF09A3A, 0xFFF0607A, 0xFFE070F0, 0xFF8A7CF0, 0xFF3C7CF0};
		for (int i = 0; i < 4; i++) {
			int x0 = 305 + 436 * i / 4, x1 = 305 + 436 * (i + 1) / 4;
			g.fill(x0, 317 - t, x1, 317, cs[i]);
			g.fill(x0, 753, x1, 753 + t, cs[6 - i]);
			int y0 = 317 + 436 * i / 4, y1 = 317 + 436 * (i + 1) / 4;
			g.fill(305 - t, y0, 305, y1, cs[i]);
			g.fill(741, y0, 741 + t, y1, cs[Math.min(3 + i, 6)]);
		}
		int hover = slotBajo(lx, ly);
		for (int f = 0; f < 3; f++) {
			for (int c = 0; c < 3; c++) {
				int i = f * 3 + c;
				int sx = 319 + c * 140, sy = 331 + f * 140;
				g.fill(sx, sy, sx + 128, sy + 128, 0xFF0B1118);
				ItemStack is = rec != null ? rec[i] : ItemStack.EMPTY;
				if (!is.isEmpty()) {
					float kk = 6.2F;
					g.getMatrices().push();
					g.getMatrices().translate(sx + (128.0F - 16.0F * kk) / 2.0F, sy + (128.0F - 16.0F * kk) / 2.0F, 0.0F);
					g.getMatrices().scale(kk, kk, 1.0F);
					g.drawItem(is, 0, 0);
					g.getMatrices().pop();
				}
				if (hover == i && !is.isEmpty()) {
					g.fill(sx, sy, sx + 128, sy + 128, 0x30FFFFFF);
					panelTip = idDe(is.getItem());
				}
			}
		}
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		int rx = 855, rw = 470;
		g.fill(rx, 307, rx + rw, 763, 0xFFE3E4EB);
		if (!st.isEmpty()) {
			float kk = 13.0F;
			g.getMatrices().push();
			g.getMatrices().translate(rx + (rw - 16.0F * kk) / 2.0F, 321.0F, 0.0F);
			g.getMatrices().scale(kk, kk, 1.0F);
			g.drawItem(st, 0, 0);
			g.getMatrices().pop();
		}
		if (rc != null) {
			String linea = rc.nombreFamilia();
			float kd = 2.3F;
			float w = textRenderer.getWidth(linea) * kd;
			texto(g, linea, Math.round(rx + (rw - w) / 2.0F), 547, kd, 0xFF202030);
			if (rc.cantidad() > 1) {
				String x = "x" + rc.cantidad();
				texto(g, x, Math.round(rx + (rw - textRenderer.getWidth(x) * kd) / 2.0F), 575, kd, 0xFF202030);
			}
		}
		g.getMatrices().pop();
	}

	private void tooltipRico(DrawContext g, String id, int mx, int my) {
		ItemStack st = pila(id);
		ItemStack[] rec = receta(id);
		GuiaCliente.Receta rc = GuiaCliente.receta(id);
		Text nombre = st.getName().copy().styled(e -> e.withColor(colorDe(id)));
		int pad = 8, ancho = 190;
		String familia = rc == null ? "" : rc.nombreFamilia();
		int w = Math.max(ancho, Math.max(textRenderer.getWidth(nombre), textRenderer.getWidth(familia))) + pad * 2;
		int h = pad * 2 + 12 + (rec != null ? 62 : 0) + (familia.isEmpty() ? 0 : 14);
		int x = mx + 12, y = my - 12;
		if (x + w > width - 4) {
			x = mx - w - 12;
		}
		if (y + h > height - 4) {
			y = height - 4 - h;
		}
		if (y < 4) {
			y = 4;
		}
		g.getMatrices().push();
		g.getMatrices().translate(0.0F, 0.0F, 500.0F);
		marcoTooltip(g, x, y, w, h);
		g.drawText(textRenderer, nombre, x + pad, y + pad, 0xFFFFFFFF, true);
		int yy = y + pad + 14;
		if (rec != null) {
			int[] cs = {0xFF7CE04A, 0xFFE8E04A, 0xFFF09A3A, 0xFFF0607A};
			g.fill(x + pad - 2, yy - 2, x + pad + 54 + 2, yy + 54 + 2, 0xFF2A2A3A);
			for (int i = 0; i < 4; i++) {
				g.fill(x + pad - 2 + i * 14, yy - 3, x + pad - 2 + (i + 1) * 14, yy - 2, cs[i]);
				g.fill(x + pad - 3, yy - 2 + i * 14, x + pad - 2, yy - 2 + (i + 1) * 14, cs[i]);
			}
			for (int f = 0; f < 3; f++) {
				for (int c = 0; c < 3; c++) {
					int sx = x + pad + c * 18, sy = yy + f * 18;
					g.fill(sx, sy, sx + 17, sy + 17, 0xFF0B1118);
					ItemStack is = rec[f * 3 + c];
					if (!is.isEmpty()) {
						g.drawItem(is, sx + 1, sy + 1);
					}
				}
			}
			yy += 62;
		}
		if (!familia.isEmpty()) {
			g.drawText(textRenderer, familia, x + pad, yy, 0xFFAAAAAA, true);
		}
		g.getMatrices().pop();
	}

	private static void marcoTooltip(DrawContext g, int x, int y, int w, int h) {
		g.fill(x - 1, y, x + w + 1, y + h, 0xF0100010);
		g.fill(x, y - 1, x + w, y + h + 1, 0xF0100010);
		g.fill(x, y, x + w, y + 1, 0xFF5A18D8);
		g.fill(x, y + h - 1, x + w, y + h, 0xFF30107A);
		g.fill(x, y, x + 1, y + h, 0xFF4814B4);
		g.fill(x + w - 1, y, x + w, y + h, 0xFF4814B4);
	}

	private void tooltipTab(DrawContext g, int i, int mx, int my) {
		int argb = 0xFF000000 | COLOR_TAB[i];
		Text nombre = Text.literal(NOMBRES[i]).formatted(Formatting.BOLD);
		int tw = textRenderer.getWidth(nombre) + 1;
		int ih = 10;
		int iw = Math.round((float) TIP_TAM[i][0] * ih / TIP_TAM[i][1]);
		int h = 20, pad = 7;
		int w = tw + pad * 2 + (iw + 6) * 2;
		int x = mx + 12, y = my + 4;
		if (x + w > width - 4) {
			x = mx - w - 8;
		}
		if (y + h > height - 4) {
			y = my - h - 6;
		}
		g.getMatrices().push();
		g.getMatrices().translate(0.0F, 0.0F, 450.0F);
		marcoTooltip(g, x, y, w, h);
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		g.drawTexture(TIP_ICONO[i], x + pad, y + (h - ih) / 2, iw, ih, 0.0F, 0.0F, TIP_TAM[i][0], TIP_TAM[i][1], TIP_TAM[i][0], TIP_TAM[i][1]);
		int tx = x + pad + iw + 6;
		g.drawText(textRenderer, nombre, tx, y + (h - 8) / 2, argb, true);
		g.drawTexture(TIP_ICONO[i], tx + tw + 6, y + (h - ih) / 2, iw, ih, 0.0F, 0.0F, TIP_TAM[i][0], TIP_TAM[i][1], TIP_TAM[i][0], TIP_TAM[i][1]);
		g.getMatrices().pop();
	}

	// ---------- entrada ----------

	private void arrastrarA(double ly) {
		float max = maximo();
		int alto = GRID_Y2 - GRID_Y;
		int th = Math.max(48, (int) (alto * VISTA / alto()));
		float f = (float) ((ly - GRID_Y - th / 2.0) / Math.max(1, alto - th));
		objetivo[pestana] = Math.max(0.0F, Math.min(max, f * max));
		actual[pestana] = objetivo[pestana];
	}

	private void abrirPanel(String id) {
		if (GuiaCliente.receta(id) != null) {
			panelItem = id;
		}
	}

	@Override
	public boolean mouseClicked(double mx, double my, int boton) {
		if (super.mouseClicked(mx, my, boton)) {
			return true;
		}
		calcular();
		double lx = (mx - ox) / s, ly = (my - oy) / s;
		if (panelItem != null && (boton == 0 || boton == 1)) {
			if (dentroPanel(lx, ly)) {
				sonar("guia.click");
				return true;
			}
			panelItem = null;
			sonar("guia.click");
			if (pestanaBajo(lx, ly) < 0 && indiceCelda(lx, ly) < 0) {
				return true;
			}
		}
		if (boton != 0) {
			return false;
		}
		int t = pestanaBajo(lx, ly);
		if (t >= 0) {
			if (t != pestana) {
				pestana = t;
				objetivo[t] = 0.0F;
				sonar("guia.click");
			}
			return true;
		}
		if (sobreBarra(lx, ly)) {
			arrastrando = true;
			arrastrarA(ly);
			return true;
		}
		int i = indiceCelda(lx, ly);
		if (i >= 0) {
			Celda c = pagina().get(i);
			if (c.tipo() == Tipo.ITEM && !pila(c.id()).isEmpty() && GuiaCliente.receta(c.id()) != null) {
				sonar("guia.click");
				abrirPanel(c.id());
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean mouseDragged(double mx, double my, int boton, double dx, double dy) {
		if (arrastrando) {
			calcular();
			arrastrarA((my - oy) / s);
			return true;
		}
		return super.mouseDragged(mx, my, boton, dx, dy);
	}

	@Override
	public boolean mouseReleased(double mx, double my, int boton) {
		arrastrando = false;
		return super.mouseReleased(mx, my, boton);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
		if (panelItem != null) {
			return super.mouseScrolled(mx, my, horizontal, vertical);
		}
		objetivo[pestana] = Math.max(0.0F, Math.min(maximo(), objetivo[pestana] - (float) vertical * 132.0F));
		return true;
	}

	@Override
	public boolean keyPressed(int key, int scan, int mods) {
		if (key == 256 && panelItem != null) {
			panelItem = null;
			return true;
		}
		if (GuiaCliente.ABRIR.matchesKey(key, scan)) {
			close();
			return true;
		}
		return super.keyPressed(key, scan, mods);
	}

	@Override
	public void close() {
		MinecraftClient.getInstance().setScreen(padre);
	}

	@Override
	public void renderBackground(DrawContext g, int mouseX, int mouseY, float parcialFondo) {
	}

	@Override
	public boolean shouldPause() {
		return false;
	}
}
