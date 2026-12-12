package fabisafio.roleplay.red;

import fabisafio.roleplay.Roleplay;
import java.util.UUID;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.Uuids;

/** Servidor -> todos: este jugador ahora lleva esta skin ("" = la suya de siempre). */
public record ElegidaS2C(UUID jugador, String id, int huella) implements CustomPayload {
	public static final CustomPayload.Id<ElegidaS2C> ID = new CustomPayload.Id<>(Identifier.of(Roleplay.ID_MOD, "elegida"));
	public static final PacketCodec<RegistryByteBuf, ElegidaS2C> CODEC = PacketCodec.tuple(
		Uuids.PACKET_CODEC, ElegidaS2C::jugador,
		PacketCodecs.string(64), ElegidaS2C::id,
		PacketCodecs.INTEGER, ElegidaS2C::huella,
		ElegidaS2C::new);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
