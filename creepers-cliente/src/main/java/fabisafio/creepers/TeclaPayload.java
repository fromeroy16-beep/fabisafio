package fabisafio.creepers;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record TeclaPayload(String tecla) implements CustomPayload {
	public static final CustomPayload.Id<TeclaPayload> ID = new CustomPayload.Id<>(Identifier.of("fabisafio_creepers", "tecla"));
	public static final PacketCodec<RegistryByteBuf, TeclaPayload> CODEC = PacketCodec.tuple(PacketCodecs.STRING, TeclaPayload::tecla, TeclaPayload::new);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
