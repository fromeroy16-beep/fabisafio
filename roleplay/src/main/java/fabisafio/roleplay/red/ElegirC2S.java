package fabisafio.roleplay.red;

import fabisafio.roleplay.Roleplay;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Roleplayer -> servidor: quiero esta skin ("" = la mía de siempre). */
public record ElegirC2S(String id) implements CustomPayload {
	public static final CustomPayload.Id<ElegirC2S> ID = new CustomPayload.Id<>(Identifier.of(Roleplay.ID_MOD, "elegir"));
	public static final PacketCodec<RegistryByteBuf, ElegirC2S> CODEC = PacketCodec.tuple(PacketCodecs.string(64), ElegirC2S::id, ElegirC2S::new);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
