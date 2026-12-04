package fabisafio.creepers;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record PastelPayload(int sabor, int ticks, int cobertura, int semilla) implements CustomPayload {
	public static final CustomPayload.Id<PastelPayload> ID = new CustomPayload.Id<>(Identifier.of("fabisafio_creepers", "pastelazo"));
	public static final PacketCodec<RegistryByteBuf, PastelPayload> CODEC = PacketCodec.tuple(
		PacketCodecs.VAR_INT, PastelPayload::sabor,
		PacketCodecs.VAR_INT, PastelPayload::ticks,
		PacketCodecs.VAR_INT, PastelPayload::cobertura,
		PacketCodecs.VAR_INT, PastelPayload::semilla,
		PastelPayload::new
	);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
