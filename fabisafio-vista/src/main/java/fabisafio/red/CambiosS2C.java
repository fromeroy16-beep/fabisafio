package fabisafio.red;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Cambios de dificultad activos, para lo que el cliente tiene que saber (p. ej. Sin leche). */
public record CambiosS2C(List<String> ids) implements CustomPayload {
	public static final CustomPayload.Id<CambiosS2C> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "cambios"));
	public static final PacketCodec<PacketByteBuf, CambiosS2C> CODEC = PacketCodec.of(CambiosS2C::escribir, CambiosS2C::leer);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}

	private static void escribir(CambiosS2C m, PacketByteBuf b) {
		b.writeVarInt(m.ids.size());
		for (String s : m.ids) {
			b.writeString(s);
		}
	}

	private static CambiosS2C leer(PacketByteBuf b) {
		int n = Math.min(b.readVarInt(), 256);
		List<String> l = new ArrayList<>(n);
		for (int i = 0; i < n; i++) {
			l.add(b.readString());
		}
		return new CambiosS2C(l);
	}
}
