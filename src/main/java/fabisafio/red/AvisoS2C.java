package fabisafio.red;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Aviso en pantalla (arriba a la izquierda) + campanita. tipo: 0 = poner, 1 = quitar, 2 = parar ruleta. */
public record AvisoS2C(int tipo, int color, String titulo, String texto, String quien) implements CustomPayload {
	public static final CustomPayload.Id<AvisoS2C> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "aviso"));
	public static final PacketCodec<PacketByteBuf, AvisoS2C> CODEC = PacketCodec.of(AvisoS2C::escribir, AvisoS2C::leer);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}

	private static void escribir(AvisoS2C m, PacketByteBuf b) {
		b.writeVarInt(m.tipo);
		b.writeVarInt(m.color);
		b.writeString(m.titulo);
		b.writeString(m.texto);
		b.writeString(m.quien);
	}

	private static AvisoS2C leer(PacketByteBuf b) {
		return new AvisoS2C(b.readVarInt(), b.readVarInt(), b.readString(), b.readString(), b.readString());
	}
}
