package fabisafio.red;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Los tratos del Aldeano Fabisafío, solo para el panel de operador. */
public record AldeanoDatosS2C(String json) implements CustomPayload {
	public static final int MAXIMO = 262144;
	public static final CustomPayload.Id<AldeanoDatosS2C> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "aldeano_datos"));
	public static final PacketCodec<PacketByteBuf, AldeanoDatosS2C> CODEC = PacketCodec.of((m, b) -> b.writeString(m.json, MAXIMO),
		b -> new AldeanoDatosS2C(b.readString(MAXIMO)));

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
