package fabisafio.cliente.ui;

import fabisafio.economia.casino.ConfigTragamonedas;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;

/** Edita un premio: cuándo gana (combinación o iguales) y qué da. */
public class PantallaPremioEd extends PantallaEditor {
	private final ConfigTragamonedas cfg;
	private final ConfigTragamonedas.Premio premio;

	public PantallaPremioEd(Screen padre, ConfigTragamonedas cfg, ConfigTragamonedas.Premio premio) {
		super("Premio", padre, 600, 400);
		this.cfg = cfg;
		this.premio = premio;
		while (premio.combinacion.size() < 3) {
			premio.combinacion.add(ConfigTragamonedas.COMODIN);
		}
	}

	private void icono(DrawContext c, String id, int x, int y, int lado) {
		ItemStack pila = PantallaObjeto.pila(id);
		if (pila.isEmpty()) {
			Ui.txc(c, "?", x + lado / 2, y + lado / 2, Ui.GRIS, Ui.H2);
		} else {
			c.drawItem(pila, x + (lado - 16) / 2, y + (lado - 16) / 2);
		}
	}

	@Override
	protected void dibujar(DrawContext c, int mx, int my, float d) {
		cabecera(c, "PREMIO", "Gana el primero de la lista que coincida");
		boton(c, mx, my, ox + ancho - 84, oy + 8, 68, 19, "Listo", false, this::close);

		// ---- cuándo gana ----
		Ui.etiqueta(c, "CUÁNDO GANA", ox + 16, oy + 50);
		boolean comb = ConfigTragamonedas.TIPO_COMBINACION.equals(premio.tipo);
		chip(c, mx, my, ox + 16, oy + 60, 110, 22, "Combinación", comb, Ui.ORO, false, () -> premio.tipo = ConfigTragamonedas.TIPO_COMBINACION);
		chip(c, mx, my, ox + 132, oy + 60, 110, 22, "Iguales", !comb, Ui.ORO, false, () -> premio.tipo = ConfigTragamonedas.TIPO_IGUALES);
		if (comb) {
			for (int i = 0; i < 3; i++) {
				int x = ox + 16 + i * 52;
				int idx = i;
				boolean hov = Ui.sobre(mx, my, x, oy + 90, 46, 46);
				Ui.rrb(c, x, oy + 90, 46, 46, 8, hov ? 0xFF2C282D : Ui.CARTA, hov ? Ui.ORO : Ui.LINEA);
				icono(c, premio.combinacion.get(i), x, oy + 90, 46);
				zona(x, oy + 90, 46, 46, () -> abrirObjeto("Rodillo " + (idx + 1), true, false, id -> premio.combinacion.set(idx, id)));
			}
			Ui.tx(c, "Rodillos de izquierda a derecha. «?» = cualquiera.", ox + 180, oy + 106, Ui.GRIS, Ui.CHICA);
			Ui.tx(c, "Tres iguales: pon el mismo objeto en los tres.", ox + 180, oy + 120, Ui.GRIS, Ui.CHICA);
		} else {
			chip(c, mx, my, ox + 252, oy + 60, 80, 22, "2 iguales", premio.iguales < 3, Ui.ORO, false, () -> premio.iguales = 2);
			chip(c, mx, my, ox + 338, oy + 60, 80, 22, "3 iguales", premio.iguales >= 3, Ui.ORO, false, () -> premio.iguales = 3);
			int x = ox + 16;
			for (int i = 0; i < premio.items.size(); i++) {
				int idx = i;
				Ui.rrb(c, x, oy + 90, 46, 46, 8, Ui.CARTA, Ui.LINEA);
				icono(c, premio.items.get(i), x, oy + 90, 46);
				boolean hov = Ui.sobre(mx, my, x + 32, oy + 92, 12, 12);
				Ui.txc(c, "×", x + 38, oy + 98, hov ? Ui.BLANCO : Ui.GRIS, Ui.SEMI);
				zona(x + 32, oy + 92, 12, 12, () -> premio.items.remove(idx));
				x += 52;
			}
			if (premio.items.size() < ConfigTragamonedas.MAX_SIMBOLOS) {
				boolean hov = Ui.sobre(mx, my, x, oy + 90, 46, 46);
				Ui.rrb(c, x, oy + 90, 46, 46, 8, hov ? 0xFF2C282D : Ui.CARTA, hov ? Ui.ORO : Ui.LINEA);
				Ui.txc(c, "+", x + 23, oy + 113, Ui.GRIS, Ui.CABECERA);
				zona(x, oy + 90, 46, 46, () -> abrirObjeto("Objeto repetido", false, false, id -> {
					if (!premio.items.contains(id)) {
						premio.items.add(id);
					}
				}));
			}
			Ui.tx(c, premio.items.isEmpty() ? "Sin objetos: vale cualquiera" : "Solo vale con estos objetos", ox + 16, oy + 148, Ui.GRIS, Ui.CHICA);
		}

		// ---- qué da ----
		Ui.etiqueta(c, "QUÉ DA", ox + 16, oy + 172);
		boolean todas = !ConfigTragamonedas.MODO_UNA.equals(premio.modo);
		chip(c, mx, my, ox + 16, oy + 182, 130, 22, "Todas juntas", todas, Ui.ORO, false, () -> premio.modo = ConfigTragamonedas.MODO_TODAS);
		chip(c, mx, my, ox + 152, oy + 182, 130, 22, "Una al azar", !todas, Ui.ORO, false, () -> premio.modo = ConfigTragamonedas.MODO_UNA);
		Ui.tx(c, todas ? "Da todo lo de la lista" : "Elige una con su peso (más peso, más seguido)", ox + 292, oy + 193, Ui.GRIS, Ui.CHICA);

		int altoFilas = Math.max(1, premio.recompensas.size()) * 32;
		abrirLista(c, ox + 16, oy + 212, ancho - 40, alto - 212 - 64, altoFilas);
		if (premio.recompensas.isEmpty()) {
			Ui.tx(c, "Sin recompensas: este premio no se guardaría", vx + 8, vy + 14, ROJO, Ui.MEDIO);
		}
		for (int i = 0; i < premio.recompensas.size(); i++) {
			ConfigTragamonedas.Recompensa r = premio.recompensas.get(i);
			int idx = i;
			int y = vy + i * 32 - (int) scroll;
			Ui.rrb(c, vx, y, vw, 29, 6, Ui.CARTA, Ui.LINEA);
			boolean hov = Ui.sobre(mx, my, vx + 4, y + 3, 24, 24) && Ui.sobre(mx, my, vx, vy, vw, vh);
			Ui.rrb(c, vx + 4, y + 3, 24, 24, 5, hov ? 0xFF2C282D : Ui.CARTA2, hov ? Ui.ORO : Ui.LINEA);
			ItemStack pila = PantallaObjeto.pila(r.item);
			if (!pila.isEmpty()) {
				c.drawItem(pila, vx + 8, y + 7);
			}
			zonaLista(vx + 4, y + 3, 24, 24, () -> abrirObjeto("Recompensa", false, true, id -> {
				r.item = id;
				if (!r.esLibro()) {
					r.encantamientos.clear();
				}
			}));
			Ui.tx(c, PantallaObjeto.nombre(r.item), vx + 36, y + 15, Ui.TXT, Ui.SEMI);
			int bx = vx + 190;
			Ui.tx(c, "cant.", bx, y + 15, Ui.GRIS, Ui.CHICA);
			int tope = r.esFabitas() ? 1_000_000 : r.esLibro() ? 64 : 2304;
			numero(c, mx, my, bx + 32, y + 5, 52, 19, "cmin" + idx, r.cantidad, 1, tope, true, v -> {
				r.cantidad = v;
				r.maximo = Math.max(r.maximo, v);
			});
			Ui.tx(c, "a", bx + 91, y + 15, Ui.GRIS, Ui.CHICA);
			numero(c, mx, my, bx + 102, y + 5, 52, 19, "cmax" + idx, Math.max(r.maximo, r.cantidad), 1, tope, true, v -> {
				r.maximo = v;
				r.cantidad = Math.min(r.cantidad, v);
			});
			int px = bx + 164;
			if (!todas) {
				Ui.tx(c, "peso", px, y + 15, Ui.GRIS, Ui.CHICA);
				numero(c, mx, my, px + 30, y + 5, 46, 19, "peso" + idx, r.peso, 1, 1000, true, v -> r.peso = v);
				px += 84;
			}
			if (r.esLibro()) {
				String t = r.encantamientos.isEmpty() ? "Encantamientos: al azar" : "Encantamientos: " + r.encantamientos.size();
				boton(c, mx, my, px, y + 4, 128, 21, t, true, () -> client.setScreen(new PantallaEncant(this, r)));
			}
			boolean hovX = Ui.sobre(mx, my, vx + vw - 24, y + 5, 18, 19) && Ui.sobre(mx, my, vx, vy, vw, vh);
			Ui.txc(c, "×", vx + vw - 15, y + 14, hovX ? ROJO : Ui.GRIS, Ui.H2);
			zonaLista(vx + vw - 24, y + 5, 18, 19, () -> premio.recompensas.remove(idx));
		}
		cerrarLista(c);
		if (premio.recompensas.size() < ConfigTragamonedas.MAX_RECOMPENSAS) {
			boton(c, mx, my, ox + 16, oy + alto - 50, 150, 24, "+ Añadir recompensa", false, () -> abrirObjeto("Recompensa", false, true, id -> {
				ConfigTragamonedas.Recompensa nueva = new ConfigTragamonedas.Recompensa(id, 1);
				premio.recompensas.add(nueva);
			}));
		}
		double[] prob = cfg.probabilidades();
		int pos = cfg.premios.indexOf(premio);
		if (pos >= 0 && prob[pos] > 0) {
			Ui.txd(c, "Sale 1 de cada " + Math.max(1, Math.round(1.0 / prob[pos])) + " tiradas", ox + ancho - 16, oy + alto - 38, Ui.GRIS, Ui.MEDIO);
		} else if (pos >= 0) {
			Ui.txd(c, "Con los rodillos actuales no sale nunca (o lo tapa un premio de arriba)", ox + ancho - 16, oy + alto - 38, ROJO, Ui.MEDIO);
		}
	}

	private void abrirObjeto(String titulo, boolean comodin, boolean fabitas, java.util.function.Consumer<String> alElegir) {
		client.setScreen(new PantallaObjeto(this, titulo, comodin, fabitas, alElegir));
	}
}
