package fabisafio.red;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** El panel manda la configuración nueva de las mesas (JSON). */
public record ApuestasGuardarC2S(String json) implements CustomPayload {
	/** Un paquete del cliente no puede pasar de ~32 KB. */
	public static final int MAXIMO = 30000;
	public static final CustomPayload.Id<ApuestasGuardarC2S> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "apuestas_guardar"));
	public static final PacketCodec<PacketByteBuf, ApuestasGuardarC2S> CODEC = PacketCodec.of((m, b) -> b.writeString(m.json, MAXIMO),
		b -> new ApuestasGuardarC2S(b.readString(MAXIMO)));

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
