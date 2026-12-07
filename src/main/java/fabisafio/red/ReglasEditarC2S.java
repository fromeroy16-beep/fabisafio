package fabisafio.red;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Un cambio a las reglas desde el panel: la acción, el grupo y los objetos o comandos a los que se aplica (de a pocos por paquete). */
public record ReglasEditarC2S(String accion, String grupo, List<String> items) implements CustomPayload {
	public static final int MAXIMO = 300;
	public static final CustomPayload.Id<ReglasEditarC2S> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "reglas_editar"));
	public static final PacketCodec<PacketByteBuf, ReglasEditarC2S> CODEC = PacketCodec.of(ReglasEditarC2S::escribir, ReglasEditarC2S::leer);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}

	private static void escribir(ReglasEditarC2S m, PacketByteBuf b) {
		b.writeString(m.accion, 24);
		b.writeString(m.grupo, 16);
		int n = Math.min(m.items.size(), MAXIMO);
		b.writeVarInt(n);
		for (int i = 0; i < n; i++) {
			b.writeString(m.items.get(i), 80);
		}
	}

	private static ReglasEditarC2S leer(PacketByteBuf b) {
		String accion = b.readString(24);
		String grupo = b.readString(16);
		int n = Math.min(b.readVarInt(), MAXIMO);
		List<String> l = new ArrayList<>(n);
		for (int i = 0; i < n; i++) {
			l.add(b.readString(80));
		}
		return new ReglasEditarC2S(accion, grupo, l);
	}
}
