package fabisafio.cliente.ui;

import fabisafio.economia.casino.ConfigTragamonedas;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Qué encantamientos puede traer un libro de premio (si no se elige ninguno, sale uno cualquiera al azar). */
public class PantallaEncant extends PantallaEditor {
	private record Fila(Identifier id, int maximo) {
	}

	private final ConfigTragamonedas.Recompensa recompensa;
	private final List<Fila> filas = new ArrayList<>();

	public PantallaEncant(Screen padre, ConfigTragamonedas.Recompensa recompensa) {
		super("Encantamientos", padre, 560, 380);
		this.recompensa = recompensa;
		if (MinecraftClient.getInstance().world != null) {
			Registry<Enchantment> reg = MinecraftClient.getInstance().world.getRegistryManager().get(RegistryKeys.ENCHANTMENT);
			for (Identifier id : reg.getIds()) {
				Enchantment e = reg.get(id);
				filas.add(new Fila(id, e == null ? 1 : Math.max(1, e.getMaxLevel())));
			}
			filas.sort((a, b) -> nombre(a.id).compareToIgnoreCase(nombre(b.id)));
		}
	}

	private static String nombre(Identifier id) {
		return Text.translatable("enchantment." + id.getNamespace() + "." + id.getPath()).getString();
	}

	private ConfigTragamonedas.Encantamiento buscar(Identifier id) {
		for (ConfigTragamonedas.Encantamiento e : recompensa.encantamientos) {
			if (id.toString().equals(e.id)) {
				return e;
			}
		}
		return null;
	}

	@Override
	protected void dibujar(DrawContext c, int mx, int my, float d) {
		cabecera(c, "ENCANTAMIENTOS DEL LIBRO", recompensa.encantamientos.isEmpty() ? "Ninguno elegido: sale uno cualquiera, con nivel al azar"
			: "Sale uno de los elegidos, con nivel entre el mínimo y el máximo");
		boton(c, mx, my, ox + ancho - 84, oy + 8, 68, 19, "Listo", false, this::close);
		boton(c, mx, my, ox + 16, oy + 44, 190, 22, "Marcar todos (nivel completo)", false, () -> {
			recompensa.encantamientos.clear();
			for (Fila f : filas) {
				if (recompensa.encantamientos.size() < 80) {
					recompensa.encantamientos.add(new ConfigTragamonedas.Encantamiento(f.id.toString(), 1, f.maximo));
				}
			}
		});
		boton(c, mx, my, ox + 212, oy + 44, 120, 22, "Quitar todos", false, () -> recompensa.encantamientos.clear());
		abrirLista(c, ox + 16, oy + 74, ancho - 40, alto - 74 - 14, filas.size() * 28);
		int desde = Math.max(0, (int) scroll / 28);
		int hasta = Math.min(filas.size(), desde + vh / 28 + 2);
		for (int i = desde; i < hasta; i++) {
			Fila f = filas.get(i);
			int y = vy + i * 28 - (int) scroll;
			ConfigTragamonedas.Encantamiento e = buscar(f.id);
			Ui.rrb(c, vx, y, vw, 25, 6, Ui.CARTA, e != null ? Ui.ORO : Ui.LINEA);
			Ui.interruptor(c, vx + 10, y + 6, e != null, 0xF2B83A);
			zonaLista(vx + 4, y, 40, 25, () -> {
				ConfigTragamonedas.Encantamiento actual = buscar(f.id);
				if (actual != null) {
					recompensa.encantamientos.remove(actual);
				} else if (recompensa.encantamientos.size() < 80) {
					recompensa.encantamientos.add(new ConfigTragamonedas.Encantamiento(f.id.toString(), 1, f.maximo));
				}
			});
			Ui.tx(c, nombre(f.id), vx + 48, y + 13, e != null ? Ui.TXT : Ui.GRIS, Ui.MEDIO);
			if (e != null) {
				int bx = vx + vw - 188;
				Ui.tx(c, "nivel", bx, y + 13, Ui.GRIS, Ui.CHICA);
				numero(c, mx, my, bx + 40, y + 3, 40, 19, "emin" + f.id, e.nivelMin, 1, 255, true, v -> {
					e.nivelMin = v;
					e.nivelMax = Math.max(e.nivelMax, v);
				});
				Ui.tx(c, "a", bx + 87, y + 13, Ui.GRIS, Ui.CHICA);
				numero(c, mx, my, bx + 98, y + 3, 40, 19, "emax" + f.id, e.nivelMax, 1, 255, true, v -> {
					e.nivelMax = v;
					e.nivelMin = Math.min(e.nivelMin, v);
				});
			}
		}
		cerrarLista(c);
	}
}
