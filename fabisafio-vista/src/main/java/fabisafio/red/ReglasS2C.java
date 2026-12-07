package fabisafio.red;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Lo que este jugador no puede tener en el creativo (para que su pestaña no lo muestre). El servidor es quien lo quita de verdad. */
public record ReglasS2C(boolean soloEsos, List<String> objetos, List<String> excepciones) implements CustomPayload {
	public static final CustomPayload.Id<ReglasS2C> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "reglas"));
	public static final PacketCodec<PacketByteBuf, ReglasS2C> CODEC = PacketCodec.of(ReglasS2C::escribir, ReglasS2C::leer);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}

	private static void lista(PacketByteBuf b, List<String> l) {
		b.writeVarInt(l.size());
		for (String s : l) {
			b.writeString(s, 200);
		}
	}

	private static List<String> leerLista(PacketByteBuf b) {
		int n = Math.min(b.readVarInt(), 4096);
		List<String> l = new ArrayList<>(n);
		for (int i = 0; i < n; i++) {
			l.add(b.readString(200));
		}
		return l;
	}

	private static void escribir(ReglasS2C m, PacketByteBuf b) {
		b.writeBoolean(m.soloEsos);
		lista(b, m.objetos);
		lista(b, m.excepciones);
	}

	private static ReglasS2C leer(PacketByteBuf b) {
		return new ReglasS2C(b.readBoolean(), leerLista(b), leerLista(b));
	}
}
