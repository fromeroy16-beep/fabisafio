package fabisafio.radio;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** El jugador le manda al servidor la dirección que escribió para una radio ("" apaga). */
public record UrlC2S(BlockPos pos, String url, int volumen) implements CustomPayload {
	public static final CustomPayload.Id<UrlC2S> ID = new CustomPayload.Id<>(Identifier.of(Radio.ID_MOD, "url"));
	public static final PacketCodec<RegistryByteBuf, UrlC2S> CODEC = PacketCodec.tuple(
		BlockPos.PACKET_CODEC, UrlC2S::pos,
		PacketCodecs.string(Radio.MAX_URL), UrlC2S::url,
		PacketCodecs.VAR_INT, UrlC2S::volumen,
		UrlC2S::new);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
