package fabisafio.red;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Datos del servidor para el panel. logros: id y título (JSON de Text). activos: cambios activos. mobs: mobs nuevos encendidos. vida: "id vida daño" con valores propios. grupos: mobs nuevos del servidor, "Nombre|id,id" (el cliente no los lee de sus mods). */
public record PanelS2C(List<String> pilares, List<String> logros, List<String> titulos, List<String> activos, List<String> mobs, List<String> vida,
	List<String> grupos) implements CustomPayload {
	public static final CustomPayload.Id<PanelS2C> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "panel_datos"));
	public static final PacketCodec<PacketByteBuf, PanelS2C> CODEC = PacketCodec.of(PanelS2C::escribir, PanelS2C::leer);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}

	private static void lista(PacketByteBuf b, List<String> l) {
		b.writeVarInt(l.size());
		for (String s : l) {
			b.writeString(s);
		}
	}

	private static List<String> lista(PacketByteBuf b) {
		int n = b.readVarInt();
		List<String> l = new ArrayList<>(n);
		for (int i = 0; i < n; i++) {
			l.add(b.readString());
		}
		return l;
	}

	private static void escribir(PanelS2C m, PacketByteBuf b) {
		lista(b, m.pilares);
		lista(b, m.logros);
		lista(b, m.titulos);
		lista(b, m.activos);
		lista(b, m.mobs);
		lista(b, m.vida);
		lista(b, m.grupos);
	}

	private static PanelS2C leer(PacketByteBuf b) {
		return new PanelS2C(lista(b), lista(b), lista(b), lista(b), lista(b), lista(b), lista(b));
	}
}
