package fabisafio.red;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** El panel pide la configuración del tragamonedas. */
public record CasinoPedirC2S() implements CustomPayload {
	public static final CustomPayload.Id<CasinoPedirC2S> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "casino_pedir"));
	public static final PacketCodec<PacketByteBuf, CasinoPedirC2S> CODEC = PacketCodec.of((m, b) -> {
	}, b -> new CasinoPedirC2S());

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
