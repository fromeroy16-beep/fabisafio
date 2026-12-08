package fabisafio.red;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** La lista de clips de la caja negra y, si hay uno elegido, su línea de tiempo. */
public record ClipsDatosS2C(String json) implements CustomPayload {
	public static final int MAXIMO = 200_000;
	public static final CustomPayload.Id<ClipsDatosS2C> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "clips_datos"));
	public static final PacketCodec<PacketByteBuf, ClipsDatosS2C> CODEC = PacketCodec.of((m, b) -> b.writeString(m.json, MAXIMO),
		b -> new ClipsDatosS2C(b.readString(MAXIMO)));

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
