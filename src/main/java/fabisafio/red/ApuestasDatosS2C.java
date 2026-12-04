package fabisafio.red;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** La configuración de las mesas, solo para el panel de operador. */
public record ApuestasDatosS2C(String json) implements CustomPayload {
	public static final int MAXIMO = 262144;
	public static final CustomPayload.Id<ApuestasDatosS2C> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "apuestas_datos"));
	public static final PacketCodec<PacketByteBuf, ApuestasDatosS2C> CODEC = PacketCodec.of((m, b) -> b.writeString(m.json, MAXIMO),
		b -> new ApuestasDatosS2C(b.readString(MAXIMO)));

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
