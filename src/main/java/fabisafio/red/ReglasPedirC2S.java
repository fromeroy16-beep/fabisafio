package fabisafio.red;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** El panel pide las reglas (solo las manda a quien es jefe). */
public record ReglasPedirC2S() implements CustomPayload {
	public static final CustomPayload.Id<ReglasPedirC2S> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "reglas_pedir"));
	public static final PacketCodec<PacketByteBuf, ReglasPedirC2S> CODEC = PacketCodec.of((m, b) -> {
	}, b -> new ReglasPedirC2S());

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
