package fabisafio.red;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Skin de un jugador, leída de la carpeta del servidor. png vacío = borrar. */
public record SkinS2C(String nombre, boolean slim, byte[] png) implements CustomPayload {
	public static final CustomPayload.Id<SkinS2C> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "skin"));
	public static final PacketCodec<PacketByteBuf, SkinS2C> CODEC = PacketCodec.of(SkinS2C::escribir, SkinS2C::leer);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}

	private static void escribir(SkinS2C m, PacketByteBuf b) {
		b.writeString(m.nombre);
		b.writeBoolean(m.slim);
		b.writeByteArray(m.png);
	}

	private static SkinS2C leer(PacketByteBuf b) {
		return new SkinS2C(b.readString(), b.readBoolean(), b.readByteArray(1 << 20));
	}
}
