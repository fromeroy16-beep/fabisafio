package fabisafio.red;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Los objetos que este jugador no puede tener en el creativo (para que su pestaña no los muestre). El servidor es quien los quita de verdad. */
public record ReglasS2C(List<String> bloqueados) implements CustomPayload {
	public static final CustomPayload.Id<ReglasS2C> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "reglas"));
	public static final PacketCodec<PacketByteBuf, ReglasS2C> CODEC = PacketCodec.of(ReglasS2C::escribir, ReglasS2C::leer);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}

	private static void escribir(ReglasS2C m, PacketByteBuf b) {
		b.writeVarInt(m.bloqueados.size());
		for (String s : m.bloqueados) {
			b.writeString(s, 200);
		}
	}

	private static ReglasS2C leer(PacketByteBuf b) {
		int n = Math.min(b.readVarInt(), 512);
		List<String> l = new ArrayList<>(n);
		for (int i = 0; i < n; i++) {
			l.add(b.readString(200));
		}
		return new ReglasS2C(l);
	}
}
