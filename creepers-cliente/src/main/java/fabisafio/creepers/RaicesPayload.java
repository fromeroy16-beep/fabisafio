package fabisafio.creepers;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record RaicesPayload(boolean activo, int racha, String objetivo, int ticks, int tipo, int meta) implements CustomPayload {
	public static final CustomPayload.Id<RaicesPayload> ID = new CustomPayload.Id<>(Identifier.of("fabisafio_creepers", "raices"));
	public static final PacketCodec<RegistryByteBuf, RaicesPayload> CODEC = PacketCodec.tuple(
		PacketCodecs.BOOL, RaicesPayload::activo,
		PacketCodecs.VAR_INT, RaicesPayload::racha,
		PacketCodecs.STRING, RaicesPayload::objetivo,
		PacketCodecs.VAR_INT, RaicesPayload::ticks,
		PacketCodecs.VAR_INT, RaicesPayload::tipo,
		PacketCodecs.VAR_INT, RaicesPayload::meta,
		RaicesPayload::new
	);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
