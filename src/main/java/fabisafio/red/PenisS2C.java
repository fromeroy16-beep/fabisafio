package fabisafio.red;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * Momento Peñis al cliente. pieza:
 * animacion (1 = con tema después, 0 = sin tema; texto = la cinemática), tema, activo (1/0), musica (segundos de música ya sonados, al entrar),
 * cielo (segundos desde que empezó; -1 = se va), contador (segundos; -1 = quitar), momentos (texto = ids en efecto), parar.
 */
public record PenisS2C(String pieza, int valor, String texto) implements CustomPayload {
	public static final CustomPayload.Id<PenisS2C> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "momento_penis"));
	public static final PacketCodec<PacketByteBuf, PenisS2C> CODEC = PacketCodec.of(PenisS2C::escribir, PenisS2C::leer);

	public PenisS2C(String pieza, int valor) {
		this(pieza, valor, "");
	}

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}

	private static void escribir(PenisS2C m, PacketByteBuf b) {
		b.writeString(m.pieza);
		b.writeVarInt(m.valor);
		b.writeString(m.texto);
	}

	private static PenisS2C leer(PacketByteBuf b) {
		return new PenisS2C(b.readString(), b.readVarInt(), b.readString());
	}
}
