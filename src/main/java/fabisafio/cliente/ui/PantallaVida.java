package fabisafio.cliente.ui;

import fabisafio.cliente.ClienteDatos;
import fabisafio.mobs.MobsNuevos;
import fabisafio.red.VidaC2S;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.DefaultAttributeRegistry;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/** Vida, daño y velocidad por mob: hostiles y jefes de vanilla y los mobs nuevos; y la probabilidad de cada mob nuevo. */
public class PantallaVida extends Screen {
	private static final int W = 640, H = 360;
	private static final String[] HOSTILES = {"blaze", "bogged", "breeze", "cave_spider", "creeper", "drowned", "elder_guardian", "enderman",
		"endermite", "evoker", "ghast", "guardian", "hoglin", "husk", "phantom", "piglin", "piglin_brute", "pillager", "ravager", "shulker",
		"silverfish", "skeleton", "spider", "stray", "vex", "vindicator", "witch", "wither_skeleton", "zoglin", "zombie", "zombie_villager",
		"zombified_piglin"};
	private static final String[] JEFES = {"ender_dragon", "warden", "wither"};
	/** Los que no pegan cuerpo a cuerpo: sin casilla de daño (igual que antes). */
	private static final Set<String> SIN_DANO = Set.of("skeleton", "stray", "bogged", "creeper", "ghast", "blaze", "shulker", "pillager", "evoker",
		"witch", "wither", "breeze", "ender_dragon");
	private static final String[] PESTANAS = {"Hostiles", "Jefes", "Nuevos", "Probabilidad"};
	private static int pestana;

	private record Fila(String id, String nombre, double vidaVanilla, double danoVanilla, double velVanilla, boolean conDano) {
	}

	private final List<List<Fila>> grupos = new ArrayList<>();
	private final List<Object[]> zonas = new ArrayList<>();
	private int ox, oy, scroll, alto;
	private String editId;
	private int editCampo;
	private String buffer = "";

	public PantallaVida() {
		super(Text.literal("Vida y daño"));
	}

	@Override
	protected void init() {
		Ui.ajustarEscala(this, W, H);
		ox = (width - W) / 2;
		oy = (height - H) / 2;
		grupos.clear();
		grupos.add(filas(HOSTILES, true));
		grupos.add(filas(JEFES, true));
		List<String> nuevos = new ArrayList<>();
		ClienteDatos.gruposMobs().forEach(g -> nuevos.addAll(g.ids()));
		grupos.add(filas(nuevos.toArray(String[]::new), false));
		grupos.add(filas(nuevos.toArray(String[]::new), false));
	}

	private static List<Fila> filas(String[] ids, boolean vanilla) {
		List<Fila> l = new ArrayList<>();
		for (String s : ids) {
			Identifier i = vanilla ? Identifier.ofVanilla(s) : Identifier.tryParse(s);
			if (i == null || !Registries.ENTITY_TYPE.containsId(i)) {
				continue;
			}
			EntityType<?> t = Registries.ENTITY_TYPE.get(i);
			double vida = base(t, EntityAttributes.GENERIC_MAX_HEALTH), dano = base(t, EntityAttributes.GENERIC_ATTACK_DAMAGE);
			double vel = base(t, EntityAttributes.GENERIC_MOVEMENT_SPEED);
			boolean conDano = dano >= 0 && !(vanilla && SIN_DANO.contains(s));
			l.add(new Fila(i.toString(), t.getName().getString(), vida, dano, vel, conDano));
		}
		return l;
	}

	@SuppressWarnings("unchecked")
	private static double base(EntityType<?> t, RegistryEntry<EntityAttribute> a) {
		try {
			DefaultAttributeContainer d = DefaultAttributeRegistry.get((EntityType<? extends LivingEntity>) t);
			return d != null && d.has(a) ? d.getBaseValue(a) : -1;
		} catch (Exception e) {
			return -1;
		}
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
	public void renderBackground(DrawContext c, int mx, int my, float d) {
	}

	private void zona(int x, int y, int w, int h, Runnable r) {
		zonas.add(new Object[] {x, y, w, h, r});
	}

	@Override
	public void render(DrawContext c, int mx, int my, float d) {
		zonas.clear();
		c.fill(0, 0, width, height, 0xE00C0B0D);
		int x0 = ox, y0 = oy;
		c.fill(x0, y0, x0 + W, y0 + 34, 0xFF131113);
		c.fill(x0, y0 + 34, x0 + W, y0 + 35, Ui.LINEA);
		boolean hovV = Ui.sobre(mx, my, x0 + 10, y0 + 8, 56, 19);
		Ui.rrb(c, x0 + 10, y0 + 8, 56, 19, 9, hovV ? 0xFF2C282D : Ui.CARTA2, Ui.LINEA);
		Ui.txc(c, "Volver", x0 + 38, y0 + 18, Ui.TXT, Ui.SEMI);
		zona(x0 + 10, y0 + 8, 56, 19, () -> client.setScreen(new Selector()));
		Ui.tx(c, "VIDA Y DAÑO", x0 + 76, y0 + 18, Ui.ORO, Ui.CABECERA);
		boolean hovR = Ui.sobre(mx, my, x0 + 518, y0 + 8, 110, 19);
		Ui.rrb(c, x0 + 518, y0 + 8, 110, 19, 9, hovR ? 0xFF2C282D : Ui.CARTA2, Ui.LINEA);
		Ui.txc(c, pestana == 3 ? "Todas por defecto" : "Todos a vanilla", x0 + 573, y0 + 18, Ui.TXT, Ui.SEMI);
		zona(x0 + 518, y0 + 8, 110, 19, () -> enviar("", pestana == 3 ? -3 : -2, 0));

		// pestañas
		int tw = 110, tx0 = x0 + 12;
		Ui.rrb(c, tx0, y0 + 44, tw * 4 + 4, 20, 7, Ui.CARTA2, Ui.LINEA);
		for (int i = 0; i < 4; i++) {
			int tx = tx0 + 2 + i * tw;
			boolean on = pestana == i;
			if (on) {
				Ui.rr(c, tx, y0 + 46, tw, 16, 5, Ui.ORO);
			} else if (Ui.sobre(mx, my, tx, y0 + 46, tw, 16)) {
				Ui.rr(c, tx, y0 + 46, tw, 16, 5, 0xFF2A272C);
			}
			String t = PESTANAS[i] + "  " + grupos.get(i).size();
			Ui.txc(c, t, tx + tw / 2, y0 + 54, on ? 0xFF1C1408 : Ui.GRIS, on ? Ui.SEMI : Ui.MEDIO);
			int k = i;
			zona(tx, y0 + 46, tw, 16, () -> {
				pestana = k;
				scroll = 0;
				editId = null;
			});
		}

		// filas en dos columnas
		List<Fila> filas = grupos.get(pestana);
		int top = y0 + 82, bottom = y0 + H - 8, cw = (W - 24 - 8) / 2, rh = 26;
		for (int k = 0; k < 2; k++) {
			int hx = x0 + 12 + k * (cw + 8) + cw - 168;
			if (pestana == 3) {
				Ui.txc(c, "Probabilidad", hx + 118, y0 + 74, Ui.GRIS, Ui.CHICA);
				continue;
			}
			Ui.txc(c, "Vida", hx + 22, y0 + 74, Ui.GRIS, Ui.CHICA);
			Ui.txc(c, "Daño", hx + 70, y0 + 74, Ui.GRIS, Ui.CHICA);
			Ui.txc(c, "Velocidad", hx + 118, y0 + 74, Ui.GRIS, Ui.CHICA);
		}
		alto = ((filas.size() + 1) / 2) * (rh + 4);
		scroll = Math.max(0, Math.min(scroll, Math.max(0, alto - (bottom - top))));
		c.enableScissor(x0, top, x0 + W, bottom);
		for (int i = 0; i < filas.size(); i++) {
			Fila f = filas.get(i);
			int fx = x0 + 12 + (i % 2) * (cw + 8), fy = top + (i / 2) * (rh + 4) - scroll;
			if (fy + rh < top || fy > bottom) {
				continue;
			}
			double[] propio = ClienteDatos.vida.get(f.id);
			Ui.rrb(c, fx, fy, cw, rh, 6, Ui.CARTA, Ui.LINEA);
			Ui.tx(c, f.nombre, fx + 10, fy + rh / 2, Ui.TXT, Ui.SEMI);
			boolean visible = fy >= top && fy + rh <= bottom;
			int bx = fx + cw - 168;
			if (pestana == 3) {
				caja(c, mx, my, bx + 96, fy + 4, f, 3, propio, visible);
				int rx = fx + cw - 24;
				boolean h = Ui.sobre(mx, my, rx, fy + 4, 18, 18);
				Ui.rrb(c, rx, fy + 4, 18, 18, 6, h ? 0xFF2C282D : Ui.CARTA2, Ui.LINEA);
				Ui.txc(c, "×", rx + 9, fy + 13, Ui.TXT, Ui.SEMI);
				if (visible) {
					zona(rx, fy + 4, 18, 18, () -> enviar(f.id, 4, 0));
				}
				continue;
			}
			caja(c, mx, my, bx, fy + 4, f, 0, propio, visible);
			if (f.conDano) {
				caja(c, mx, my, bx + 48, fy + 4, f, 1, propio, visible);
			}
			caja(c, mx, my, bx + 96, fy + 4, f, 2, propio, visible);
			if (propio != null && (propio[0] >= 0 || propio[1] >= 0 || propio[2] >= 0)) {
				int rx = fx + cw - 24;
				boolean h = Ui.sobre(mx, my, rx, fy + 4, 18, 18);
				Ui.rrb(c, rx, fy + 4, 18, 18, 6, h ? 0xFF2C282D : Ui.CARTA2, Ui.LINEA);
				Ui.txc(c, "×", rx + 9, fy + 13, Ui.TXT, Ui.SEMI);
				if (visible) {
					zona(rx, fy + 4, 18, 18, () -> enviar(f.id, -1, 0));
				}
			}
		}
		c.disableScissor();
		if (alto > bottom - top) {
			int barH = Math.max(20, (bottom - top) * (bottom - top) / alto);
			int barY = top + (bottom - top - barH) * scroll / Math.max(1, alto - (bottom - top));
			Ui.rr(c, x0 + W - 6, barY, 3, barH, 1, 0xFF4A4548);
		}
		super.render(c, mx, my, d);
	}

	private void caja(DrawContext c, int mx, int my, int x, int y, Fila f, int campo, double[] propio, boolean visible) {
		boolean ed = f.id.equals(editId) && editCampo == campo;
		boolean mio = propio != null && propio.length > campo && propio[campo] >= 0;
		double v = mio ? propio[campo] : campo == 0 ? f.vidaVanilla : campo == 1 ? f.danoVanilla : campo == 2 ? f.velVanilla : 0;
		boolean hov = Ui.sobre(mx, my, x, y, 44, 18);
		Ui.rrb(c, x, y, 44, 18, 6, 0xFF0E0D0F, ed ? Ui.BLANCO : hov ? 0xFF5A5558 : Ui.LINEA);
		String s = ed ? buffer + ((System.currentTimeMillis() / 400) % 2 == 0 ? "_" : " ") : campo == 2 ? numeroFino(v) : campo == 3 ? numero(v) + "%" : numero(v);
		Ui.txc(c, s, x + 22, y + 9, ed || mio && campo != 3 ? Ui.ORO : campo == 3 ? Ui.TXT : Ui.TENUE, Ui.SEMI);
		if (visible) {
			zona(x, y, 44, 18, () -> {
				confirmar();
				editId = f.id;
				editCampo = campo;
				buffer = "";
			});
		}
	}

	private static String numeroFino(double v) {
		return v < 0 ? "–" : String.format(Locale.ROOT, "%.2f", v);
	}

	private static String numero(double v) {
		if (v < 0) {
			return "–";
		}
		return v == Math.floor(v) ? String.valueOf((long) v) : String.format(Locale.ROOT, "%.1f", v);
	}

	private void enviar(String id, int campo, double valor) {
		if (ClientPlayNetworking.canSend(VidaC2S.ID)) {
			ClientPlayNetworking.send(new VidaC2S(id, campo, valor));
		}
	}

	private void confirmar() {
		if (editId != null && !buffer.isEmpty()) {
			try {
				enviar(editId, editCampo, Double.parseDouble(buffer.replace(',', '.')));
			} catch (NumberFormatException ignorado) {
				// nada
			}
		}
		editId = null;
		buffer = "";
	}

	@Override
	public boolean mouseClicked(double mx, double my, int b) {
		if (b == 0) {
			for (int i = zonas.size() - 1; i >= 0; i--) {
				Object[] z = zonas.get(i);
				if (Ui.sobre(mx, my, (int) z[0], (int) z[1], (int) z[2], (int) z[3])) {
					((Runnable) z[4]).run();
					return true;
				}
			}
			confirmar();
		}
		return super.mouseClicked(mx, my, b);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double h, double v) {
		scroll -= (int) (v * 24.0);
		return true;
	}

	@Override
	public boolean charTyped(char ch, int mods) {
		if (editId != null) {
			if ((Character.isDigit(ch) || (ch == '.' || ch == ',') && !buffer.contains(".") && !buffer.contains(",")) && buffer.length() < 6) {
				buffer += ch;
			}
			return true;
		}
		return super.charTyped(ch, mods);
	}

	@Override
	public boolean keyPressed(int key, int scan, int mods) {
		if (editId != null) {
			if (key == GLFW.GLFW_KEY_BACKSPACE && !buffer.isEmpty()) {
				buffer = buffer.substring(0, buffer.length() - 1);
			} else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_TAB) {
				confirmar();
			} else if (key == GLFW.GLFW_KEY_ESCAPE) {
				editId = null;
				buffer = "";
			}
			return true;
		}
		if (key == GLFW.GLFW_KEY_ESCAPE && client != null) {
			client.setScreen(new Selector());
			return true;
		}
		return super.keyPressed(key, scan, mods);
	}
}
