package fabisafio.red;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** El panel pide la configuración de las mesas. */
public record ApuestasPedirC2S() implements CustomPayload {
	public static final CustomPayload.Id<ApuestasPedirC2S> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "apuestas_pedir"));
	public static final PacketCodec<PacketByteBuf, ApuestasPedirC2S> CODEC = PacketCodec.of((m, b) -> {
	}, b -> new ApuestasPedirC2S());

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
