package fabisafio.red;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** El panel pide la configuración de una tragamonedas (0 clásica, 1 Aurorita, 2 Negra). */
public record CasinoPedirC2S(int nivel) implements CustomPayload {
	public static final CustomPayload.Id<CasinoPedirC2S> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "casino_pedir"));
	public static final PacketCodec<PacketByteBuf, CasinoPedirC2S> CODEC = PacketCodec.of((m, b) -> b.writeVarInt(m.nivel), b -> new CasinoPedirC2S(Math.max(0, Math.min(2, b.readVarInt()))));

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
