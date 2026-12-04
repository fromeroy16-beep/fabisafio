package fabisafio.red;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Empieza el baile Chamis. abre: quien sale primero en grande. nombres: los 16 del caleidoscopio, ya barajados. */
public record BaileS2C(String abre, List<String> nombres) implements CustomPayload {
	public static final CustomPayload.Id<BaileS2C> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "baile"));
	public static final PacketCodec<PacketByteBuf, BaileS2C> CODEC = PacketCodec.of(BaileS2C::escribir, BaileS2C::leer);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}

	private static void escribir(BaileS2C m, PacketByteBuf b) {
		b.writeString(m.abre);
		b.writeVarInt(m.nombres.size());
		for (String s : m.nombres) {
			b.writeString(s);
		}
	}

	private static BaileS2C leer(PacketByteBuf b) {
		String abre = b.readString();
		int n = Math.min(b.readVarInt(), 64);
		List<String> l = new ArrayList<>(n);
		for (int i = 0; i < n; i++) {
			l.add(b.readString());
		}
		return new BaileS2C(abre, l);
	}
}
