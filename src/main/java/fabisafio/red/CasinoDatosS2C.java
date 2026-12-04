package fabisafio.red;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** La configuración del tragamonedas, solo para el panel de operador. */
public record CasinoDatosS2C(String json) implements CustomPayload {
	public static final int MAXIMO = 262144;
	public static final CustomPayload.Id<CasinoDatosS2C> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "casino_datos"));
	public static final PacketCodec<PacketByteBuf, CasinoDatosS2C> CODEC = PacketCodec.of((m, b) -> b.writeString(m.json, MAXIMO),
		b -> new CasinoDatosS2C(b.readString(MAXIMO)));

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
