package fabisafio.red;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** El panel pide los tratos del Aldeano Fabisafío (solo los operadores reciben respuesta). */
public record AldeanoPedirC2S() implements CustomPayload {
	public static final CustomPayload.Id<AldeanoPedirC2S> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "aldeano_pedir"));
	public static final PacketCodec<PacketByteBuf, AldeanoPedirC2S> CODEC = PacketCodec.of((m, b) -> {
	}, b -> new AldeanoPedirC2S());

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
